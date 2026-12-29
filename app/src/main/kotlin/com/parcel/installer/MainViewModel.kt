package com.parcel.installer

import android.app.Application
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.StatFs
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.parcel.installer.data.ApkInstaller
import com.parcel.installer.data.AppSettings
import com.parcel.installer.data.AppTab
import com.parcel.installer.data.CompatibilityStatus
import com.parcel.installer.data.HistoryStore
import com.parcel.installer.data.InstallActionKind
import com.parcel.installer.data.InstallHistoryItem
import com.parcel.installer.data.InstallResultReceiver
import com.parcel.installer.data.InstallState
import com.parcel.installer.data.PackageParser
import com.parcel.installer.data.ParsedPackage
import com.parcel.installer.data.ScannedPackageFile
import com.parcel.installer.data.SettingsStore
import com.parcel.installer.data.ShizukuInstallResult
import com.parcel.installer.data.ShizukuManager
import com.parcel.installer.data.ShizukuStatus
import com.parcel.installer.data.SplitCategory
import com.parcel.installer.data.SplitClassifier
import com.parcel.installer.data.StorageScanner
import com.parcel.installer.data.VirusTotalClient
import com.parcel.installer.data.VirusTotalState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

data class DeviceSpecSnapshot(
    val primaryAbi: String,
    val densityBucket: String,
    val densityDpi: Int,
    val androidVersion: String,
    val sdkInt: Int,
    val freeStorageBytes: Long,
    val languageTag: String
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val parser = PackageParser(application)
    private val installer = ApkInstaller(application)
    private val shizukuManager = ShizukuManager(application)
    private val historyStore = HistoryStore(application)
    private val settingsStore = SettingsStore(application)

    val shizukuStatus: StateFlow<ShizukuStatus> = shizukuManager.status
    val shizukuUidLabel: StateFlow<String?> = shizukuManager.uidLabel

    private val _selectedTab = MutableStateFlow(AppTab.INSTALL)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _installState = MutableStateFlow<InstallState>(InstallState.Idle)
    val installState: StateFlow<InstallState> = _installState.asStateFlow()

    private val _history = MutableStateFlow(historyStore.load())
    val history: StateFlow<List<InstallHistoryItem>> = _history.asStateFlow()

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _canInstallPackages = MutableStateFlow(installer.canRequestPackageInstalls())
    val canInstallPackages: StateFlow<Boolean> = _canInstallPackages.asStateFlow()

    private val _hasFullStorageAccess = MutableStateFlow(StorageScanner.hasFullStorageAccess())
    val hasFullStorageAccess: StateFlow<Boolean> = _hasFullStorageAccess.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _deviceSpec = MutableStateFlow(readDeviceSpec())
    val deviceSpec: StateFlow<DeviceSpecSnapshot> = _deviceSpec.asStateFlow()

    private val _virusTotalState = MutableStateFlow<VirusTotalState>(VirusTotalState.Idle)
    val virusTotalState: StateFlow<VirusTotalState> = _virusTotalState.asStateFlow()

    private val _scannedFiles = MutableStateFlow<List<ScannedPackageFile>>(emptyList())
    val scannedFiles: StateFlow<List<ScannedPackageFile>> = _scannedFiles.asStateFlow()

    private val _isScanningStorage = MutableStateFlow(false)
    val isScanningStorage: StateFlow<Boolean> = _isScanningStorage.asStateFlow()

    private val _scanFoundCount = MutableStateFlow(0)
    val scanFoundCount: StateFlow<Int> = _scanFoundCount.asStateFlow()

    private val _hasScannedOnce = MutableStateFlow(false)
    val hasScannedOnce: StateFlow<Boolean> = _hasScannedOnce.asStateFlow()

    private val _confirmationIntentEvents = MutableSharedFlow<Intent>(extraBufferCapacity = 4)
    val confirmationIntentEvents: SharedFlow<Intent> = _confirmationIntentEvents.asSharedFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var activeSessionId: Int? = null
    private var activePackage: ParsedPackage? = null
    private var virusTotalJob: Job? = null
    private var storageScanJob: Job? = null

    init {
        refreshCacheSize()
        observeInstallCallbacks()
    }

    private fun observeInstallCallbacks() {
        viewModelScope.launch {
            InstallResultReceiver.events.collect { event ->
                val expectedSession = activeSessionId
                if (expectedSession != null && event.sessionId != -1 && event.sessionId != expectedSession) {
                    return@collect
                }
                val pkg = activePackage
                when (event.status) {
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                        val confirm = event.confirmationIntent
                        if (confirm != null) {
                            if (pkg != null) {
                                _installState.value = InstallState.AwaitingUserConfirmation(pkg, event.sessionId)
                            }
                            _confirmationIntentEvents.tryEmit(confirm)
                        } else {
                            handleFailure(
                                status = PackageInstaller.STATUS_FAILURE,
                                message = "System confirmation dialog could not be started.",
                                pkg = pkg
                            )
                        }
                    }
                    PackageInstaller.STATUS_SUCCESS -> {
                        activeSessionId = null
                        if (pkg != null) {
                            recordHistory(pkg, success = true, statusMessage = "Installed successfully")
                            _installState.value = InstallState.Success(
                                pkg = pkg,
                                message = when (pkg.actionKind) {
                                    InstallActionKind.UPDATE -> "Updated to v${pkg.versionName}"
                                    InstallActionKind.DOWNGRADE -> "Installed v${pkg.versionName}"
                                    InstallActionKind.REINSTALL -> "Reinstalled v${pkg.versionName}"
                                    InstallActionKind.NEW_INSTALL -> "Ready to launch"
                                }
                            )
                            if (_settings.value.autoCleanCache) {
                                cleanupPackageStaging(pkg)
                            }
                        } else {
                            _installState.value = InstallState.Idle
                        }
                        refreshCacheSize()
                    }
                    else -> {
                        activeSessionId = null
                        handleFailure(event.status, event.message, pkg)
                    }
                }
            }
        }
    }

    private fun handleFailure(status: Int, message: String?, pkg: ParsedPackage?) {
        val info = ApkInstaller.describeFailure(status, message)
        if (pkg != null) {
            recordHistory(pkg, success = false, statusMessage = info.title)
        }
        _installState.value = InstallState.Failed(
            title = info.title,
            detail = info.detail,
            suggestion = info.suggestion,
            statusCode = status,
            recoverablePackage = pkg?.takeIf { it.stagingDir.exists() }
        )
        refreshCacheSize()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun notify(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun refreshInstallPermission() {
        _canInstallPackages.value = installer.canRequestPackageInstalls()
    }

    fun refreshStorageAccess() {
        _hasFullStorageAccess.value = StorageScanner.hasFullStorageAccess()
    }

    fun refreshShizukuStatus() {
        shizukuManager.refreshStatus()
    }

    fun requestShizukuPermission() {
        shizukuManager.requestPermission()
    }

    override fun onCleared() {
        super.onCleared()
        shizukuManager.release()
    }

    fun handleIncomingUri(uri: Uri) {
        _selectedTab.value = AppTab.INSTALL
        virusTotalJob?.cancel()
        _virusTotalState.value = VirusTotalState.Idle

        val previous = activePackage
        viewModelScope.launch {
            if (previous != null && _installState.value !is InstallState.Installing) {
                cleanupPackageStaging(previous)
            }
            val displayHint = uri.lastPathSegment?.substringAfterLast('/') ?: "package"
            _installState.value = InstallState.Parsing(fileName = displayHint)
            try {
                val parsed = parser.parseUri(
                    uri = uri,
                    autoSelectCompatible = _settings.value.autoSelectCompatibleSplits,
                    onProgress = { msg ->
                        _installState.value = InstallState.Parsing(fileName = displayHint, statusText = msg)
                    }
                )
                activePackage = parsed
                _installState.value = InstallState.Ready(parsed)
                refreshCacheSize()

                if (_settings.value.autoScanVirusTotal && _settings.value.virusTotalApiKey.isNotBlank()) {
                    scanWithVirusTotal(parsed)
                }
            } catch (t: Throwable) {
                activePackage = null
                _installState.value = InstallState.Failed(
                    title = "Couldn't read package",
                    detail = t.message ?: "Unknown error while reading archive.",
                    suggestion = "Make sure the file is a valid .apk, .apks, .xapk, or .apkm package and not partially downloaded."
                )
                refreshCacheSize()
            }
        }
    }

    fun scanWithVirusTotal(targetPkg: ParsedPackage? = activePackage) {
        val pkg = targetPkg ?: return
        val apiKey = _settings.value.virusTotalApiKey.trim()
        if (apiKey.isBlank()) {
            _virusTotalState.value = VirusTotalState.Error(
                message = "Add your VirusTotal API key in Settings to scan package hashes.",
                recoverable = false
            )
            return
        }
        virusTotalJob?.cancel()
        _virusTotalState.value = VirusTotalState.Scanning
        virusTotalJob = viewModelScope.launch {
            val result = VirusTotalClient.lookupHash(pkg.fileSha256, apiKey)
            if (activePackage?.id == pkg.id) {
                _virusTotalState.value = result
            }
        }
    }

    fun scanDeviceStorage() {
        refreshStorageAccess()
        storageScanJob?.cancel()
        _isScanningStorage.value = true
        _scanFoundCount.value = 0
        storageScanJob = viewModelScope.launch {
            try {
                val found = StorageScanner.scanDeviceStorage(getApplication()) { count ->
                    _scanFoundCount.value = count
                }
                _scannedFiles.value = found
                _hasScannedOnce.value = true
            } catch (t: Throwable) {
                _snackbarEvents.tryEmit(t.message ?: "Storage scan failed")
            } finally {
                _isScanningStorage.value = false
            }
        }
    }

    fun scanFolderTree(treeUri: Uri) {
        storageScanJob?.cancel()
        _isScanningStorage.value = true
        _scanFoundCount.value = 0
        storageScanJob = viewModelScope.launch {
            try {
                val found = StorageScanner.scanFolderTree(getApplication(), treeUri) { count ->
                    _scanFoundCount.value = count
                }
                _scannedFiles.value = found
                _hasScannedOnce.value = true
                _snackbarEvents.tryEmit("Found ${found.size} supported package${if (found.size == 1) "" else "s"}")
            } catch (t: Throwable) {
                _snackbarEvents.tryEmit(t.message ?: "Folder scan failed")
            } finally {
                _isScanningStorage.value = false
            }
        }
    }

    fun openScannedFile(file: ScannedPackageFile) {
        handleIncomingUri(file.uri)
    }

    fun toggleSplit(splitId: String) {
        val current = (_installState.value as? InstallState.Ready)?.pkg ?: return
        val updatedSplits = current.splits.map { split ->
            if (split.id == splitId && split.compatibility != CompatibilityStatus.REQUIRED) {
                split.copy(selected = !split.selected)
            } else {
                split
            }
        }
        val updatedPkg = current.copy(splits = updatedSplits)
        activePackage = updatedPkg
        _installState.value = InstallState.Ready(updatedPkg)
    }

    fun selectRecommendedSplits() {
        val current = (_installState.value as? InstallState.Ready)?.pkg ?: return
        val updatedPkg = current.copy(
            splits = current.splits.map { split ->
                split.copy(
                    selected = split.compatibility == CompatibilityStatus.REQUIRED || split.recommended
                )
            }
        )
        activePackage = updatedPkg
        _installState.value = InstallState.Ready(updatedPkg)
        _snackbarEvents.tryEmit("Selected recommended splits for this device")
    }

    fun selectAllSplits() {
        val current = (_installState.value as? InstallState.Ready)?.pkg ?: return
        val updatedPkg = current.copy(splits = current.splits.map { it.copy(selected = true) })
        activePackage = updatedPkg
        _installState.value = InstallState.Ready(updatedPkg)
    }

    fun selectRequiredOnly() {
        val current = (_installState.value as? InstallState.Ready)?.pkg ?: return
        val updatedPkg = current.copy(
            splits = current.splits.map { split ->
                split.copy(selected = split.compatibility == CompatibilityStatus.REQUIRED || split.category == SplitCategory.BASE)
            }
        )
        activePackage = updatedPkg
        _installState.value = InstallState.Ready(updatedPkg)
    }

    fun startInstall() {
        val pkg = when (val state = _installState.value) {
            is InstallState.Ready -> state.pkg
            is InstallState.Failed -> state.recoverablePackage
            else -> null
        } ?: return

        val shouldUseShizuku = _settings.value.useShizuku && shizukuManager.isReady()
        if (!shouldUseShizuku) {
            refreshInstallPermission()
            if (!_canInstallPackages.value) {
                _snackbarEvents.tryEmit(
                    if (_settings.value.useShizuku) "Shizuku isn't ready — allow 'Install unknown apps' or start Shizuku"
                    else "Allow 'Install unknown apps' first to continue"
                )
                return
            }
        }

        if (pkg.selectedSplits.isEmpty()) {
            _snackbarEvents.tryEmit("Select at least one APK split to install")
            return
        }

        activePackage = pkg
        viewModelScope.launch {
            _installState.value = InstallState.Installing(
                pkg = pkg,
                progress = 0f,
                currentFileName = pkg.selectedSplits.first().fileName,
                bytesWritten = 0L,
                totalBytes = pkg.selectedSizeBytes.coerceAtLeast(1L),
                stageLabel = if (shouldUseShizuku) "Starting silent Shizuku install…" else "Preparing install session…"
            )

            if (shouldUseShizuku) {
                val result = shizukuManager.installSilently(
                    pkg = pkg,
                    onProgress = { progress, fileName, written, total, stage ->
                        _installState.value = InstallState.Installing(
                            pkg = pkg,
                            progress = progress,
                            currentFileName = fileName,
                            bytesWritten = written,
                            totalBytes = total,
                            stageLabel = stage
                        )
                    }
                )
                when (result) {
                    is ShizukuInstallResult.Success -> {
                        recordHistory(pkg, success = true, statusMessage = "Installed silently via Shizuku")
                        _installState.value = InstallState.Success(
                            pkg = pkg,
                            message = when (pkg.actionKind) {
                                InstallActionKind.UPDATE -> "Updated silently to v${pkg.versionName}"
                                InstallActionKind.DOWNGRADE -> "Installed silently v${pkg.versionName}"
                                InstallActionKind.REINSTALL -> "Reinstalled silently v${pkg.versionName}"
                                InstallActionKind.NEW_INSTALL -> "Installed silently via Shizuku"
                            }
                        )
                        if (_settings.value.autoCleanCache) {
                            cleanupPackageStaging(pkg)
                        }
                        refreshCacheSize()
                    }
                    is ShizukuInstallResult.Failure -> {
                        recordHistory(pkg, success = false, statusMessage = "Shizuku: ${result.message}")
                        _installState.value = InstallState.Failed(
                            title = "Silent install failed",
                            detail = result.message,
                            suggestion = "Verify Shizuku is running and has permission, or disable Shizuku mode to use the standard Android installer.",
                            recoverablePackage = pkg.takeIf { it.stagingDir.exists() }
                        )
                        refreshCacheSize()
                    }
                }
                return@launch
            }

            try {
                val sessionId = installer.installPackage(
                    pkg = pkg,
                    settings = _settings.value,
                    onProgress = { progress, fileName, written, total, stage ->
                        _installState.value = InstallState.Installing(
                            pkg = pkg,
                            progress = progress,
                            currentFileName = fileName,
                            bytesWritten = written,
                            totalBytes = total,
                            stageLabel = stage
                        )
                    }
                )
                activeSessionId = sessionId
            } catch (t: Throwable) {
                activeSessionId = null
                _installState.value = InstallState.Failed(
                    title = "Session failed to start",
                    detail = t.message ?: "Unable to stream package to Android PackageInstaller.",
                    suggestion = "Check available storage space and ensure the file is still accessible.",
                    recoverablePackage = pkg.takeIf { it.stagingDir.exists() }
                )
            }
        }
    }

    fun dismissCurrentPackage() {
        virusTotalJob?.cancel()
        _virusTotalState.value = VirusTotalState.Idle
        activeSessionId?.let { installer.abandonSession(it) }
        activeSessionId = null
        activePackage?.let { pkg ->
            if (_settings.value.autoCleanCache) {
                viewModelScope.launch { cleanupPackageStaging(pkg) }
            }
        }
        activePackage = null
        _installState.value = InstallState.Idle
        refreshCacheSize()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        settingsStore.save(next)
    }

    fun deleteHistoryItem(itemId: String) {
        val current = _history.value
        val target = current.firstOrNull { it.id == itemId } ?: return
        historyStore.deleteIcon(target.iconPath)
        val updated = current.filterNot { it.id == itemId }
        _history.value = updated
        historyStore.save(updated)
        _snackbarEvents.tryEmit("Removed ${target.appName} from history")
    }

    fun clearHistory() {
        historyStore.clear()
        _history.value = emptyList()
        _snackbarEvents.tryEmit("Install history cleared")
    }

    fun clearStagedCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val stagedDir = File(getApplication<Application>().cacheDir, "staged")
            val activeDir = activePackage?.stagingDir?.canonicalPath
            if (stagedDir.exists()) {
                stagedDir.listFiles()?.forEach { child ->
                    if (activeDir == null || child.canonicalPath != activeDir) {
                        child.deleteRecursively()
                    }
                }
            }
            withContext(Dispatchers.Main) {
                refreshCacheSize()
                _snackbarEvents.tryEmit("Temporary cache cleared")
            }
        }
    }

    fun launchInstalledApp(packageName: String): Boolean {
        val pm = getApplication<Application>().packageManager
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        getApplication<Application>().startActivity(intent)
        return true
    }

    private fun recordHistory(pkg: ParsedPackage, success: Boolean, statusMessage: String) {
        if (!_settings.value.saveInstallHistory) return
        val id = UUID.randomUUID().toString()
        val iconPath = historyStore.saveIcon(id, pkg.icon)
        val item = InstallHistoryItem(
            id = id,
            appName = pkg.appName,
            packageName = pkg.packageName,
            versionName = pkg.versionName,
            versionCode = pkg.versionCode,
            format = pkg.format,
            splitCount = pkg.selectedSplits.size,
            sizeBytes = pkg.selectedSizeBytes,
            timestampMillis = System.currentTimeMillis(),
            success = success,
            statusMessage = statusMessage,
            iconPath = iconPath
        )
        val updated = listOf(item) + _history.value
        _history.value = updated.take(100)
        historyStore.save(_history.value)
    }

    private suspend fun cleanupPackageStaging(pkg: ParsedPackage) = withContext(Dispatchers.IO) {
        runCatching { pkg.stagingDir.deleteRecursively() }
    }

    private fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            val stagedDir = File(getApplication<Application>().cacheDir, "staged")
            _cacheSizeBytes.value = folderSize(stagedDir)
        }
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun readDeviceSpec(): DeviceSpecSnapshot {
        val app = getApplication<Application>()
        val dpi = app.resources.displayMetrics.densityDpi
        val bucket = SplitClassifier.closestDensityBucket(dpi)
        val freeBytes = runCatching {
            StatFs(app.filesDir.absolutePath).availableBytes
        }.getOrDefault(0L)
        return DeviceSpecSnapshot(
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
            densityBucket = bucket,
            densityDpi = dpi,
            androidVersion = Build.VERSION.RELEASE ?: "?",
            sdkInt = Build.VERSION.SDK_INT,
            freeStorageBytes = freeBytes,
            languageTag = Locale.getDefault().toLanguageTag()
        )
    }
}
