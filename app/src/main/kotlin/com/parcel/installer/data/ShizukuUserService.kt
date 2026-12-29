package com.parcel.installer.data

import android.os.ParcelFileDescriptor
import com.parcel.installer.IShizukuInstallerService
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * Runs inside Shizuku's privileged server process (UID 2000 shell or UID 0 root).
 * Executes Android's `pm install-create`, `pm install-write`, and `pm install-commit`
 * so both standalone APKs and multi-split bundles install silently without system popups.
 */
class ShizukuUserService : IShizukuInstallerService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun createSession(totalSizeBytes: Long, installerPackage: String?): String {
        val cmd = mutableListOf("pm", "install-create", "-r", "-S", totalSizeBytes.coerceAtLeast(1L).toString())
        if (!installerPackage.isNullOrBlank()) {
            cmd.add("-i")
            cmd.add(installerPackage)
        }
        return runCommand(cmd)
    }

    override fun writeSplit(
        sessionId: Int,
        splitName: String,
        sizeBytes: Long,
        pfd: ParcelFileDescriptor
    ): String {
        val safeName = splitName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "split.apk" }
        val process = ProcessBuilder(
            "pm", "install-write",
            "-S", sizeBytes.coerceAtLeast(0L).toString(),
            sessionId.toString(),
            safeName,
            "-"
        ).redirectErrorStream(true).start()

        ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
            process.outputStream.use { output ->
                val buffer = ByteArray(64 * 1024)
                var read = input.read(buffer)
                while (read >= 0) {
                    if (read > 0) {
                        output.write(buffer, 0, read)
                    }
                    read = input.read(buffer)
                }
                output.flush()
            }
        }

        val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText().trim() }
        val exitCode = process.waitFor()
        return if (exitCode == 0 && output.contains("Success", ignoreCase = true)) {
            "OK"
        } else {
            output.ifBlank { "pm install-write exited with code $exitCode" }
        }
    }

    override fun commitSession(sessionId: Int): String {
        return runCommand(listOf("pm", "install-commit", sessionId.toString()))
    }

    override fun abandonSession(sessionId: Int) {
        runCatching {
            runCommand(listOf("pm", "install-abandon", sessionId.toString()))
        }
    }

    private fun runCommand(command: List<String>): String {
        return try {
            val process = ProcessBuilder(command).redirectErrorStream(true).start()
            val text = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText().trim() }
            val code = process.waitFor()
            if (code == 0) text.ifBlank { "Success" } else "ERROR($code): ${text.ifBlank { "Command failed" }}"
        } catch (t: Throwable) {
            "ERROR: ${t.message ?: t::class.java.simpleName}"
        }
    }
}
