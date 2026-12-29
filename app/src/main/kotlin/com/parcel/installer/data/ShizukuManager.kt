package com.parcel.installer.data

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.ParcelFileDescriptor
import com.parcel.installer.BuildConfig
import com.parcel.installer.IShizukuInstallerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.io.FileInputStream
import kotlin.coroutines.resume

enum class ShizukuStatus(val label: String) {
    NOT_INSTALLED("Not installed"),
    STOPPED("Service not running"),
    PERMISSION_REQUIRED("Permission needed"),
    READY("Ready")
}

sealed interface ShizukuInstallResult {
    data object Success : ShizukuInstallResult
    data class Failure(val message: String) : ShizukuInstallResult
}

/**
 * Manages Shizuku binder lifecycle, permission checks, UserService binding, and
 * silent single/multi-split package installation with smooth byte-level progress
 * streamed through a ParcelFileDescriptor pipe.
 */
class ShizukuManager(private val context: Context) {

    private val _status = MutableStateFlow(ShizukuStatus.NOT_INSTALLED)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private val _uidLabel = MutableStateFlow<String?>(null)
    val uidLabel: StateFlow<String?> = _uidLabel.asStateFlow()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener { refreshStatus() }
    private val binderDeadListener = Shizuku.OnBinderDeadListener { refreshStatus() }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
        if (requestCode == REQUEST_CODE_SHIZUKU) {
            refreshStatus()
        }
    }

    init {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionListener)
        }
        refreshStatus()
    }

    fun release() {
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionListener)
        }
    }

    fun refreshStatus() {
        if (!isShizukuInstalled()) {
            _status.value = ShizukuStatus.NOT_INSTALLED
            _uidLabel.value = null
            return
        }
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!alive) {
            _status.value = ShizukuStatus.STOPPED
            _uidLabel.value = null
            return
        }
        val granted = runCatching {
            !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (granted) {
            val uid = runCatching { Shizuku.getUid() }.getOrDefault(-1)
            _uidLabel.value = when (uid) {
                0 -> "Root (UID 0)"
                2000 -> "Shell / ADB (UID 2000)"
                else -> if (uid >= 0) "UID $uid" else null
            }
            _status.value = ShizukuStatus.READY
        } else {
            _uidLabel.value = null
            _status.value = ShizukuStatus.PERMISSION_REQUIRED
        }
    }

    fun requestPermission() {
        refreshStatus()
        if (_status.value == ShizukuStatus.PERMISSION_REQUIRED) {
            runCatching { Shizuku.requestPermission(REQUEST_CODE_SHIZUKU) }
        }
    }

    fun isReady(): Boolean {
        refreshStatus()
        return _status.value == ShizukuStatus.READY
    }

    suspend fun installSilently(
        pkg: ParsedPackage,
        onProgress: (progress: Float, currentFileName: String, bytesWritten: Long, totalBytes: Long, stage: String) -> Unit
    ): ShizukuInstallResult = withContext(Dispatchers.IO) {
        val selected = pkg.selectedSplits
        if (selected.isEmpty()) {
            return@withContext ShizukuInstallResult.Failure("No APK splits selected.")
        }

        val serviceArgs = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shizuku_installer")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

        val bound = bindService(serviceArgs)
            ?: return@withContext ShizukuInstallResult.Failure("Could not bind Shizuku privileged service. Make sure Shizuku is running.")

        val (service, connection) = bound
        var sessionId = -1
        try {
            val totalBytes = selected.sumOf { it.sizeBytes }.coerceAtLeast(1L)
            onProgress(0.01f, selected.first().fileName, 0L, totalBytes, "Preparing install session…")

            val createOutput = service.createSession(totalBytes, context.packageName)
            sessionId = parseSessionId(createOutput)
                ?: return@withContext ShizukuInstallResult.Failure("Failed to create session: $createOutput")

            var writtenTotal = 0L
            val buffer = ByteArray(64 * 1024)

            for ((index, split) in selected.withIndex()) {
                val stage = if (selected.size == 1) {
                    "Writing package…"
                } else {
                    "Writing split ${index + 1} of ${selected.size}…"
                }
                val baseWritten = writtenTotal

                // Stream via pipe so we emit smooth live byte-level progress matching standard installs.
                val pipe = ParcelFileDescriptor.createPipe()
                val pipeRead = pipe[0]
                val pipeWrite = pipe[1]

                val writeResult = coroutineScope {
                    val pumpJob = launch(Dispatchers.IO) {
                        var splitWritten = 0L
                        ParcelFileDescriptor.AutoCloseOutputStream(pipeWrite).use { out ->
                            FileInputStream(split.file).use { input ->
                                var read = input.read(buffer)
                                while (read >= 0) {
                                    if (read > 0) {
                                        out.write(buffer, 0, read)
                                        splitWritten += read
                                        val currentTotal = (baseWritten + splitWritten).coerceAtMost(totalBytes)
                                        val ratio = (currentTotal.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.96f)
                                        onProgress(ratio, split.fileName, currentTotal, totalBytes, stage)
                                    }
                                    read = input.read(buffer)
                                }
                                out.flush()
                            }
                        }
                    }

                    val remoteCall = async(Dispatchers.IO) {
                        pipeRead.use { readFd ->
                            service.writeSplit(sessionId, "${index}_${split.fileName}", split.sizeBytes, readFd)
                        }
                    }

                    val result = remoteCall.await()
                    pumpJob.join()
                    result
                }

                if (writeResult != "OK") {
                    service.abandonSession(sessionId)
                    return@withContext ShizukuInstallResult.Failure("Split write failed (${split.fileName}): $writeResult")
                }

                writtenTotal += split.sizeBytes
            }

            onProgress(0.98f, selected.last().fileName, totalBytes, totalBytes, "Verifying package…")
            val commitOutput = service.commitSession(sessionId)
            if (commitOutput.contains("Success", ignoreCase = true)) {
                onProgress(1f, selected.last().fileName, totalBytes, totalBytes, "Finalizing install…")
                ShizukuInstallResult.Success
            } else {
                service.abandonSession(sessionId)
                ShizukuInstallResult.Failure(commitOutput.ifBlank { "pm install-commit failed." })
            }
        } catch (t: Throwable) {
            if (sessionId >= 0) {
                runCatching { service.abandonSession(sessionId) }
            }
            ShizukuInstallResult.Failure(t.message ?: "Shizuku install failed.")
        } finally {
            runCatching { Shizuku.unbindUserService(serviceArgs, connection, true) }
        }
    }

    private suspend fun bindService(
        args: Shizuku.UserServiceArgs
    ): Pair<IShizukuInstallerService, ServiceConnection>? = withTimeoutOrNull(8_000L) {
        suspendCancellableCoroutine { cont ->
            val connection = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    if (cont.isActive) {
                        val svc = IShizukuInstallerService.Stub.asInterface(binder)
                        if (svc != null) {
                            cont.resume(svc to this)
                        } else {
                            cont.resume(null)
                        }
                    }
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    if (cont.isActive) {
                        cont.resume(null)
                    }
                }
            }
            try {
                Shizuku.bindUserService(args, connection)
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
            cont.invokeOnCancellation {
                runCatching { Shizuku.unbindUserService(args, connection, true) }
            }
        }
    }

    private fun isShizukuInstalled(): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        }.getOrDefault(false)
    }

    companion object {
        private const val REQUEST_CODE_SHIZUKU = 4102

        fun parseSessionId(output: String): Int? {
            if (output.startsWith("ERROR", ignoreCase = true)) return null
            val match = Regex("\\[(\\d+)]").find(output) ?: return null
            return match.groupValues[1].toIntOrNull()
        }
    }
}
