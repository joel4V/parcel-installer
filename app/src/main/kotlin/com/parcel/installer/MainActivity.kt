package com.parcel.installer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.parcel.installer.data.AppTab
import com.parcel.installer.data.InstallState
import com.parcel.installer.data.ShizukuStatus
import com.parcel.installer.ui.components.FrostedGlassDock
import com.parcel.installer.ui.components.TopScrollFadeOverlay
import com.parcel.installer.ui.screens.AwaitingConfirmationScreen
import com.parcel.installer.ui.screens.HistoryScreen
import com.parcel.installer.ui.screens.InstallFailedScreen
import com.parcel.installer.ui.screens.InstallHomeScreen
import com.parcel.installer.ui.screens.InstallSuccessScreen
import com.parcel.installer.ui.screens.InstallingScreen
import com.parcel.installer.ui.screens.PackageReviewScreen
import com.parcel.installer.ui.screens.ParsingScreen
import com.parcel.installer.ui.screens.ScannerScreen
import com.parcel.installer.ui.screens.SettingsScreen
import com.parcel.installer.ui.theme.ParcelTheme
import com.parcel.installer.util.DisplayRefreshRate

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var maxRefreshRateHz by mutableFloatStateOf(60f)

    private val pickPackageLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.handleIncomingUri(uri)
        }
    }

    private val pickFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.scanFolderTree(treeUri)
        }
    }

    private val unknownSourcesLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshInstallPermission()
    }

    private val storageAccessLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshStorageAccess()
    }

    private val legacyStoragePermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.scanDeviceStorage()
        } else {
            viewModel.notify("Storage permission denied — use Pick Folder to scan instead")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        updateRefreshRate()
        handleExternalIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            ParcelTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ParcelApp(
                        viewModel = viewModel,
                        maxRefreshRateHz = maxRefreshRateHz,
                        onPickFile = { openDocumentPicker() },
                        onScanDevice = { triggerDeviceScan() },
                        onScanFolder = { pickFolderLauncher.launch(null) },
                        onGrantInstallPermission = { openUnknownSourcesSettings() },
                        onGrantStorageAccess = { openAllFilesAccessSettings() },
                        onShizukuAction = { handleShizukuAction() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateRefreshRate()
        viewModel.refreshInstallPermission()
        viewModel.refreshStorageAccess()
        viewModel.refreshShizukuStatus()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateRefreshRate()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleExternalIntent(intent)
    }

    private fun updateRefreshRate() {
        maxRefreshRateHz = DisplayRefreshRate.getMaxRefreshRate(this)
        // Always prefer the highest refresh rate supported at native resolution.
        DisplayRefreshRate.applyHighestRefreshRate(this, enabled = true)
    }

    private fun handleShizukuAction() {
        viewModel.refreshShizukuStatus()
        when (viewModel.shizukuStatus.value) {
            ShizukuStatus.NOT_INSTALLED -> {
                runCatching {
                    startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://shizuku.rikka.app/")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
            ShizukuStatus.STOPPED -> {
                val launch = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if (launch != null) {
                    startActivity(launch)
                } else {
                    viewModel.notify("Start Shizuku, then tap Refresh")
                }
            }
            ShizukuStatus.PERMISSION_REQUIRED -> {
                viewModel.requestShizukuPermission()
            }
            ShizukuStatus.READY -> {
                viewModel.refreshShizukuStatus()
                viewModel.notify("Shizuku is ready for silent installs")
            }
        }
    }

    private fun handleExternalIntent(intent: Intent?) {
        if (intent == null) return
        val uri: Uri? = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            else -> null
        }
        if (uri != null) {
            viewModel.handleIncomingUri(uri)
        }
    }

    private fun openDocumentPicker() {
        pickPackageLauncher.launch(
            arrayOf(
                "application/vnd.android.package-archive",
                "application/zip",
                "application/x-zip-compressed",
                "application/octet-stream",
                "application/apks",
                "application/xapk",
                "application/vnd.apkm",
                "*/*"
            )
        )
    }

    private fun triggerDeviceScan() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                legacyStoragePermLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                return
            }
        }
        viewModel.scanDeviceStorage()
    }

    private fun openUnknownSourcesSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:$packageName")
        )
        unknownSourcesLauncher.launch(intent)
    }

    private fun openAllFilesAccessSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:$packageName")
            )
            storageAccessLauncher.launch(intent)
        } else {
            legacyStoragePermLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
}

@Composable
private fun ParcelApp(
    viewModel: MainViewModel,
    maxRefreshRateHz: Float,
    onPickFile: () -> Unit,
    onScanDevice: () -> Unit,
    onScanFolder: () -> Unit,
    onGrantInstallPermission: () -> Unit,
    onGrantStorageAccess: () -> Unit,
    onShizukuAction: () -> Unit
) {
    val context = LocalContext.current
    val hazeState = rememberHazeState()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val installState by viewModel.installState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val canInstall by viewModel.canInstallPackages.collectAsStateWithLifecycle()
    val hasFullStorage by viewModel.hasFullStorageAccess.collectAsStateWithLifecycle()
    val shizukuStatus by viewModel.shizukuStatus.collectAsStateWithLifecycle()
    val shizukuUidLabel by viewModel.shizukuUidLabel.collectAsStateWithLifecycle()
    val cacheSize by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
    val deviceSpec by viewModel.deviceSpec.collectAsStateWithLifecycle()
    val vtState by viewModel.virusTotalState.collectAsStateWithLifecycle()
    val scannedFiles by viewModel.scannedFiles.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanningStorage.collectAsStateWithLifecycle()
    val scanFoundCount by viewModel.scanFoundCount.collectAsStateWithLifecycle()
    val hasScannedOnce by viewModel.hasScannedOnce.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.confirmationIntentEvents.collect { confirmIntent ->
            runCatching {
                context.startActivity(confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    val isFullFocusFlow = selectedTab == AppTab.INSTALL && installState !is InstallState.Idle

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .hazeSource(state = hazeState)
                .then(
                    if (!isFullFocusFlow) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                    else Modifier
                ),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (isFullFocusFlow) 96.dp else 100.dp)
                )
            },
            topBar = {
                if (!isFullFocusFlow) {
                    val titleText = when (selectedTab) {
                        AppTab.INSTALL -> "Parcel"
                        AppTab.SCAN -> "Search"
                        AppTab.HISTORY -> "History"
                        AppTab.SETTINGS -> "Settings"
                    }
                    val subtitleText = when (selectedTab) {
                        AppTab.INSTALL -> if (settings.useShizuku && shizukuStatus == ShizukuStatus.READY) {
                            "Shizuku silent install ready"
                        } else {
                            "APK & split bundle installer"
                        }
                        AppTab.SCAN -> "Scan storage for supported app files"
                        AppTab.HISTORY -> "${history.size} recorded ${if (history.size == 1) "install" else "installs"}"
                        AppTab.SETTINGS -> "Display, Shizuku & VirusTotal"
                    }
                    LargeFlexibleTopAppBar(
                        title = { Text(text = titleText, fontWeight = FontWeight.Bold) },
                        subtitle = { Text(text = subtitleText) },
                        scrollBehavior = scrollBehavior,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
                        )
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = selectedTab to installState,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f))) togetherWith
                            (fadeOut(tween(160)) + scaleOut(targetScale = 0.98f, animationSpec = tween(160)))
                    },
                    label = "main_content"
                ) { (tab, state) ->
                    when (tab) {
                        AppTab.SCAN -> ScannerScreen(
                            files = scannedFiles,
                            isScanning = isScanning,
                            foundCount = scanFoundCount,
                            hasScannedOnce = hasScannedOnce,
                            hasFullStorageAccess = hasFullStorage,
                            onScanDevice = onScanDevice,
                            onScanFolder = onScanFolder,
                            onGrantStorageAccess = onGrantStorageAccess,
                            onOpenFile = viewModel::openScannedFile,
                            contentPadding = innerPadding
                        )
                        AppTab.HISTORY -> HistoryScreen(
                            history = history,
                            onDeleteItem = viewModel::deleteHistoryItem,
                            onClearHistory = viewModel::clearHistory,
                            contentPadding = innerPadding
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            canInstallPackages = canInstall,
                            shizukuStatus = shizukuStatus,
                            shizukuUidLabel = shizukuUidLabel,
                            cacheSizeBytes = cacheSize,
                            onUpdateSettings = viewModel::updateSettings,
                            onGrantPermission = onGrantInstallPermission,
                            onShizukuAction = onShizukuAction,
                            onClearCache = viewModel::clearStagedCache,
                            onNotify = viewModel::notify,
                            contentPadding = innerPadding
                        )
                        AppTab.INSTALL -> {
                            when (state) {
                                is InstallState.Idle -> InstallHomeScreen(
                                    canInstallPackages = canInstall || (settings.useShizuku && shizukuStatus == ShizukuStatus.READY),
                                    deviceSpec = deviceSpec,
                                    recentHistory = history,
                                    maxRefreshRateHz = maxRefreshRateHz,
                                    onPickFile = onPickFile,
                                    onGrantPermission = onGrantInstallPermission,
                                    onViewAllHistory = { viewModel.selectTab(AppTab.HISTORY) },
                                    contentPadding = innerPadding
                                )
                                is InstallState.Parsing -> ParsingScreen(state = state)
                                is InstallState.Ready -> PackageReviewScreen(
                                    pkg = state.pkg,
                                    canInstallPackages = canInstall,
                                    shizukuReady = settings.useShizuku && shizukuStatus == ShizukuStatus.READY,
                                    warnSignatureMismatch = settings.warnSignatureMismatch,
                                    hasVirusTotalKey = settings.virusTotalApiKey.isNotBlank(),
                                    virusTotalState = vtState,
                                    onToggleSplit = viewModel::toggleSplit,
                                    onSelectRecommended = viewModel::selectRecommendedSplits,
                                    onSelectAll = viewModel::selectAllSplits,
                                    onSelectRequiredOnly = viewModel::selectRequiredOnly,
                                    onScanVirusTotal = { viewModel.scanWithVirusTotal(state.pkg) },
                                    onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                                    onInstall = viewModel::startInstall,
                                    onGrantPermission = onGrantInstallPermission,
                                    onCancel = viewModel::dismissCurrentPackage,
                                    onNotify = viewModel::notify,
                                    contentPadding = innerPadding
                                )
                                is InstallState.Installing -> InstallingScreen(state = state)
                                is InstallState.AwaitingUserConfirmation -> AwaitingConfirmationScreen(
                                    state = state,
                                    onCancel = viewModel::dismissCurrentPackage
                                )
                                is InstallState.Success -> InstallSuccessScreen(
                                    state = state,
                                    onOpenApp = {
                                        val launched = viewModel.launchInstalledApp(state.pkg.packageName)
                                        if (!launched) {
                                            viewModel.dismissCurrentPackage()
                                        }
                                    },
                                    onDone = viewModel::dismissCurrentPackage
                                )
                                is InstallState.Failed -> InstallFailedScreen(
                                    state = state,
                                    onRetry = state.recoverablePackage?.let { { viewModel.startInstall() } },
                                    onPickAnother = onPickFile,
                                    onDone = viewModel::dismissCurrentPackage
                                )
                            }
                        }
                    }
                }

                // Soft progressive top edge fade while content scrolls underneath
                TopScrollFadeOverlay(
                    height = 48.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = innerPadding.calculateTopPadding())
                )
            }
        }

        // Translucent Frosted Glass Floating Dock with live Haze blur & Search button
        AnimatedVisibility(
            visible = !isFullFocusFlow,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f)
            ) + fadeIn(tween(220)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(180)
            ) + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            FrostedGlassDock(
                selectedTab = selectedTab,
                hazeState = hazeState,
                blurDp = settings.dockBlurDp,
                onSelectTab = viewModel::selectTab,
                onSearchClick = { viewModel.selectTab(AppTab.SCAN) }
            )
        }
    }
}
