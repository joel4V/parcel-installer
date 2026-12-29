package com.parcel.installer.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.parcel.installer.data.CompatibilityStatus
import com.parcel.installer.data.InstallActionKind
import com.parcel.installer.data.ParsedPackage
import com.parcel.installer.data.SplitCategory
import com.parcel.installer.data.SplitEntry
import com.parcel.installer.data.VirusTotalState
import com.parcel.installer.ui.components.ExpressiveBadge
import com.parcel.installer.ui.components.PackageIconBackdrop
import com.parcel.installer.ui.components.ParcelIcons
import com.parcel.installer.ui.components.SectionHeader
import com.parcel.installer.ui.components.segmentedCardShape
import com.parcel.installer.ui.components.staggeredEntrance
import com.parcel.installer.util.ByteFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PackageReviewScreen(
    pkg: ParsedPackage,
    canInstallPackages: Boolean,
    shizukuReady: Boolean,
    warnSignatureMismatch: Boolean,
    hasVirusTotalKey: Boolean,
    virusTotalState: VirusTotalState,
    onToggleSplit: (String) -> Unit,
    onSelectRecommended: () -> Unit,
    onSelectAll: () -> Unit,
    onSelectRequiredOnly: () -> Unit,
    onScanVirusTotal: () -> Unit,
    onOpenSettings: () -> Unit,
    onInstall: () -> Unit,
    onGrantPermission: () -> Unit,
    onCancel: () -> Unit,
    onNotify: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedCategory by remember(pkg.id) { mutableStateOf<SplitCategory?>(null) }
    var permissionsExpanded by remember(pkg.id) { mutableStateOf(false) }
    var splitMenuExpanded by remember { mutableStateOf(false) }

    val availableCategories = remember(pkg.splits) {
        pkg.splits.map { it.category }.distinct()
    }
    val filteredSplits = remember(pkg.splits, selectedCategory) {
        if (selectedCategory == null) pkg.splits else pkg.splits.filter { it.category == selectedCategory }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isDualPane = maxWidth >= 720.dp && pkg.isBundle

        if (isDualPane) {
            // Unfolded foldable / tablet two-pane layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = contentPadding.calculateTopPadding() + 4.dp)
            ) {
                ReviewTopHeader(
                    pkg = pkg,
                    onCancel = onCancel,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 128.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { PackageHeroCard(pkg = pkg, modifier = Modifier.staggeredEntrance(0)) }
                        if (warnSignatureMismatch && pkg.signatureMismatch) {
                            item { SignatureMismatchBanner() }
                        }
                        item { PackageSpecGrid(pkg = pkg, modifier = Modifier.staggeredEntrance(1)) }
                        item {
                            VirusTotalCard(
                                sha256 = pkg.fileSha256,
                                hasApiKey = hasVirusTotalKey,
                                state = virusTotalState,
                                onScan = onScanVirusTotal,
                                onOpenSettings = onOpenSettings,
                                onOpenUrl = { url -> openExternalUrl(context, url) },
                                modifier = Modifier.staggeredEntrance(2)
                            )
                        }
                        if (pkg.permissions.isNotEmpty()) {
                            item {
                                PermissionsCard(
                                    pkg = pkg,
                                    expanded = permissionsExpanded,
                                    onToggleExpand = { permissionsExpanded = !permissionsExpanded }
                                )
                            }
                        }
                        if (pkg.signatureSha256 != null) {
                            item {
                                FingerprintCard(
                                    title = "Signing certificate (SHA-256)",
                                    hash = pkg.signatureSha256,
                                    onCopy = {
                                        copyToClipboard(context, "SHA-256 Fingerprint", pkg.signatureSha256)
                                        onNotify("SHA-256 fingerprint copied")
                                    }
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 128.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            SplitModulesSection(
                                pkg = pkg,
                                availableCategories = availableCategories,
                                selectedCategory = selectedCategory,
                                filteredSplits = filteredSplits,
                                onSelectCategory = { selectedCategory = it },
                                onSelectRecommended = onSelectRecommended,
                                onToggleSplit = onToggleSplit
                            )
                        }
                    }
                }
            }
        } else {
            // Phone single-column layout (with readable max-width on wide single APKs)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = contentPadding.calculateTopPadding() + 4.dp,
                        bottom = 132.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item { ReviewTopHeader(pkg = pkg, onCancel = onCancel) }
                    item { PackageHeroCard(pkg = pkg, modifier = Modifier.staggeredEntrance(0)) }
                    if (warnSignatureMismatch && pkg.signatureMismatch) {
                        item { SignatureMismatchBanner() }
                    }
                    item { PackageSpecGrid(pkg = pkg, modifier = Modifier.staggeredEntrance(1)) }
                    item {
                        VirusTotalCard(
                            sha256 = pkg.fileSha256,
                            hasApiKey = hasVirusTotalKey,
                            state = virusTotalState,
                            onScan = onScanVirusTotal,
                            onOpenSettings = onOpenSettings,
                            onOpenUrl = { url -> openExternalUrl(context, url) },
                            modifier = Modifier.staggeredEntrance(2)
                        )
                    }
                    if (pkg.isBundle) {
                        item {
                            SplitModulesSection(
                                pkg = pkg,
                                availableCategories = availableCategories,
                                selectedCategory = selectedCategory,
                                filteredSplits = filteredSplits,
                                onSelectCategory = { selectedCategory = it },
                                onSelectRecommended = onSelectRecommended,
                                onToggleSplit = onToggleSplit,
                                modifier = Modifier.staggeredEntrance(3)
                            )
                        }
                    }
                    if (pkg.permissions.isNotEmpty()) {
                        item {
                            PermissionsCard(
                                pkg = pkg,
                                expanded = permissionsExpanded,
                                onToggleExpand = { permissionsExpanded = !permissionsExpanded }
                            )
                        }
                    }
                    if (pkg.signatureSha256 != null) {
                        item {
                            FingerprintCard(
                                title = "Signing certificate (SHA-256)",
                                hash = pkg.signatureSha256,
                                onCopy = {
                                    copyToClipboard(context, "SHA-256 Fingerprint", pkg.signatureSha256)
                                    onNotify("SHA-256 fingerprint copied")
                                }
                            )
                        }
                    }
                }
            }
        }

        // Sticky bottom action bar with Material 3 Expressive SplitButtonLayout
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Box {
                    SplitButtonLayout(
                        leadingButton = {
                            val readyToInstall = shizukuReady || canInstallPackages
                            SplitButtonDefaults.LeadingButton(
                                onClick = {
                                    if (readyToInstall) onInstall() else onGrantPermission()
                                },
                                modifier = Modifier
                                    .height(56.dp)
                                    .width(260.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        shizukuReady -> ParcelIcons.Sparkle
                                        canInstallPackages -> ParcelIcons.Download
                                        else -> ParcelIcons.Shield
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(ButtonDefaults.IconSize)
                                )
                                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                Text(
                                    text = when {
                                        shizukuReady -> "${if (pkg.actionKind == InstallActionKind.UPDATE) "Silent Update" else "Silent Install"} • ${ByteFormatter.format(pkg.selectedSizeBytes)}"
                                        canInstallPackages -> "${if (pkg.actionKind == InstallActionKind.UPDATE) "Update" else "Install"} • ${ByteFormatter.format(pkg.selectedSizeBytes)}"
                                        else -> "Allow Unknown Apps"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        trailingButton = {
                            SplitButtonDefaults.TrailingButton(
                                checked = splitMenuExpanded,
                                onCheckedChange = { splitMenuExpanded = it },
                                modifier = Modifier.height(56.dp)
                            ) {
                                Icon(
                                    imageVector = ParcelIcons.ChevronDown,
                                    contentDescription = "More install actions"
                                )
                            }
                        }
                    )

                    DropdownMenu(
                        expanded = splitMenuExpanded,
                        onDismissRequest = { splitMenuExpanded = false }
                    ) {
                        if (pkg.isBundle) {
                            DropdownMenuItem(
                                text = { Text("Select recommended splits") },
                                leadingIcon = { Icon(ParcelIcons.Sparkle, contentDescription = null) },
                                onClick = {
                                    splitMenuExpanded = false
                                    onSelectRecommended()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Select all splits") },
                                leadingIcon = { Icon(ParcelIcons.CheckAll, contentDescription = null) },
                                onClick = {
                                    splitMenuExpanded = false
                                    onSelectAll()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Base APK only") },
                                leadingIcon = { Icon(ParcelIcons.Layers, contentDescription = null) },
                                onClick = {
                                    splitMenuExpanded = false
                                    onSelectRequiredOnly()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Copy file SHA-256") },
                            leadingIcon = { Icon(ParcelIcons.Copy, contentDescription = null) },
                            onClick = {
                                splitMenuExpanded = false
                                copyToClipboard(context, "File SHA-256", pkg.fileSha256)
                                onNotify("Copied file SHA-256")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy package name") },
                            leadingIcon = { Icon(ParcelIcons.Copy, contentDescription = null) },
                            onClick = {
                                splitMenuExpanded = false
                                copyToClipboard(context, "Package Name", pkg.packageName)
                                onNotify("Copied ${pkg.packageName}")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Discard package") },
                            leadingIcon = { Icon(ParcelIcons.Close, contentDescription = null) },
                            onClick = {
                                splitMenuExpanded = false
                                onCancel()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewTopHeader(
    pkg: ParsedPackage,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onCancel) {
            Icon(ParcelIcons.ArrowBack, contentDescription = "Back")
        }
        Text(
            text = "Inspect package",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        ExpressiveBadge(
            text = pkg.format.badge,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            icon = if (pkg.isBundle) ParcelIcons.Layers else ParcelIcons.AndroidBox
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackageHeroCard(
    pkg: ParsedPackage,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(32.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PackageIconBackdrop(
                    icon = pkg.icon,
                    fallbackIcon = ParcelIcons.AndroidBox,
                    size = 72.dp
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pkg.appName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pkg.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val (badgeBg, badgeFg) = when (pkg.actionKind) {
                            InstallActionKind.NEW_INSTALL ->
                                MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                            InstallActionKind.UPDATE ->
                                MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                            InstallActionKind.REINSTALL ->
                                MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
                            InstallActionKind.DOWNGRADE ->
                                MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                        }
                        ExpressiveBadge(
                            text = pkg.actionKind.label,
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )
                        ExpressiveBadge(
                            text = "v${pkg.versionName} (${pkg.versionCode})",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (pkg.installedVersion != null) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Installed on device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "v${pkg.installedVersion.versionName} → v${pkg.versionName}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SignatureMismatchBanner() {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = ParcelIcons.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Signing key mismatch",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "This package is signed with a different certificate than the version currently installed. Uninstall the existing app first before installing.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun PackageSpecGrid(
    pkg: ParsedPackage,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniSpecTile(
                label = "Selected size",
                value = ByteFormatter.format(pkg.selectedSizeBytes),
                sub = if (pkg.isBundle) "${pkg.selectedSplits.size} of ${pkg.splits.size} splits" else "Single APK",
                modifier = Modifier.weight(1f)
            )
            MiniSpecTile(
                label = "Android SDK",
                value = "API ${pkg.minSdk} → ${pkg.targetSdk}",
                sub = "Min → Target",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniSpecTile(
                label = "Native ABIs",
                value = pkg.nativeAbis.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "Universal",
                sub = "Architectures",
                modifier = Modifier.weight(1f)
            )
            MiniSpecTile(
                label = "Permissions",
                value = "${pkg.permissions.size} requested",
                sub = "${pkg.permissions.count { it.sensitive }} sensitive",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VirusTotalCard(
    sha256: String,
    hasApiKey: Boolean,
    state: VirusTotalState,
    onScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when (state) {
        is VirusTotalState.Report -> if (state.report.isClean) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.errorContainer
        }
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            when (state) {
                                is VirusTotalState.Report -> if (state.report.isClean) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                                else -> MaterialTheme.colorScheme.primaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (state) {
                            is VirusTotalState.Report -> if (state.report.isClean) ParcelIcons.ShieldCheck else ParcelIcons.Warning
                            else -> ParcelIcons.Shield
                        },
                        contentDescription = null,
                        tint = when (state) {
                            is VirusTotalState.Report -> if (state.report.isClean) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onError
                            }
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VirusTotal Security Check",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Hash lookup only • APK is never uploaded",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "vt_state"
            ) { vtState ->
                when (vtState) {
                    is VirusTotalState.Idle -> {
                        if (!hasApiKey) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Add your free API key in Settings to check this file against security engines.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                FilledTonalButton(onClick = onOpenSettings, shape = CircleShape) {
                                    Text("Set Key", maxLines = 1)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "SHA-256: ${sha256.take(16)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FilledTonalButton(onClick = onScan, shape = CircleShape) {
                                    Icon(ParcelIcons.ShieldCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan Hash", maxLines = 1)
                                }
                            }
                        }
                    }

                    is VirusTotalState.Scanning -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ContainedLoadingIndicator(modifier = Modifier.size(38.dp))
                            Text(
                                text = "Querying VirusTotal report…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is VirusTotalState.Report -> {
                        val r = vtState.report
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (r.isClean) {
                                    "Clean — 0 of ${r.totalEngines} engines flagged this file"
                                } else {
                                    "Warning — ${r.flaggedCount} of ${r.totalEngines} engines flagged this file"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (r.isClean) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onErrorContainer
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ExpressiveBadge(
                                    text = "Malicious: ${r.malicious}",
                                    containerColor = if (r.malicious > 0) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentColor = if (r.malicious > 0) MaterialTheme.colorScheme.onError
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ExpressiveBadge(
                                    text = "Suspicious: ${r.suspicious}",
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ExpressiveBadge(
                                    text = "Undetected: ${r.undetected}",
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onOpenUrl(r.permalink) }) {
                                Icon(ParcelIcons.OpenExternal, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("View full report")
                            }
                        }
                    }

                    is VirusTotalState.NotFound -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Not yet in VirusTotal's database.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = { onOpenUrl(vtState.permalink) }) {
                                Icon(ParcelIcons.OpenExternal, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open VirusTotal")
                            }
                        }
                    }

                    is VirusTotalState.Error -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = vtState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            if (vtState.recoverable) {
                                TextButton(onClick = onScan) { Text("Retry") }
                            } else {
                                TextButton(onClick = onOpenSettings) { Text("Settings") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitModulesSection(
    pkg: ParsedPackage,
    availableCategories: List<SplitCategory>,
    selectedCategory: SplitCategory?,
    filteredSplits: List<SplitEntry>,
    onSelectCategory: (SplitCategory?) -> Unit,
    onSelectRecommended: () -> Unit,
    onToggleSplit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Split modules (${pkg.selectedSplits.size}/${pkg.splits.size})",
            trailing = {
                TextButton(onClick = onSelectRecommended) {
                    Icon(
                        ParcelIcons.Sparkle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Recommended")
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ToggleButton(
                checked = selectedCategory == null,
                onCheckedChange = { onSelectCategory(null) },
                shapes = ToggleButtonDefaults.shapes()
            ) {
                Text("All (${pkg.splits.size})", maxLines = 1)
            }
            availableCategories.forEach { cat ->
                val count = pkg.splits.count { it.category == cat }
                ToggleButton(
                    checked = selectedCategory == cat,
                    onCheckedChange = {
                        onSelectCategory(if (selectedCategory == cat) null else cat)
                    },
                    shapes = ToggleButtonDefaults.shapes()
                ) {
                    Text("${cat.label} ($count)", maxLines = 1)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            filteredSplits.forEachIndexed { index, split ->
                SplitModuleRow(
                    split = split,
                    shape = segmentedCardShape(index, filteredSplits.size),
                    onToggle = { onToggleSplit(split.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PermissionsCard(
    pkg: ParsedPackage,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = ParcelIcons.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Requested permissions",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val sensitiveCount = pkg.permissions.count { it.sensitive }
                    Text(
                        text = if (sensitiveCount > 0) "$sensitiveCount sensitive • ${pkg.permissions.size} total"
                        else "${pkg.permissions.size} standard permissions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) ParcelIcons.ChevronUp else ParcelIcons.ChevronDown,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = expanded) {
                FlowRow(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pkg.permissions.forEach { perm ->
                        ExpressiveBadge(
                            text = perm.shortName,
                            containerColor = if (perm.sensitive) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (perm.sensitive) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FingerprintCard(
    title: String,
    hash: String,
    onCopy: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onCopy)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = ParcelIcons.Fingerprint,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = hash,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = ParcelIcons.Copy,
                contentDescription = "Copy",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MiniSpecTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SplitModuleRow(
    split: SplitEntry,
    shape: Shape,
    onToggle: () -> Unit
) {
    val isRequired = split.compatibility == CompatibilityStatus.REQUIRED
    val categoryIcon: ImageVector = when (split.category) {
        SplitCategory.BASE -> ParcelIcons.AndroidBox
        SplitCategory.ABI -> ParcelIcons.Cpu
        SplitCategory.DENSITY -> ParcelIcons.Phone
        SplitCategory.LANGUAGE -> ParcelIcons.Globe
        SplitCategory.FEATURE -> ParcelIcons.Puzzle
        SplitCategory.OTHER -> ParcelIcons.Layers
    }

    Surface(
        color = if (split.selected) MaterialTheme.colorScheme.surfaceContainerHigh
        else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = !isRequired, onClick = onToggle)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        when (split.compatibility) {
                            CompatibilityStatus.REQUIRED -> MaterialTheme.colorScheme.primaryContainer
                            CompatibilityStatus.MATCH -> MaterialTheme.colorScheme.secondaryContainer
                            CompatibilityStatus.OPTIONAL_OTHER -> MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    tint = when (split.compatibility) {
                        CompatibilityStatus.REQUIRED -> MaterialTheme.colorScheme.onPrimaryContainer
                        CompatibilityStatus.MATCH -> MaterialTheme.colorScheme.onSecondaryContainer
                        CompatibilityStatus.OPTIONAL_OTHER -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = split.qualifier,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isRequired) {
                        ExpressiveBadge(
                            text = "Required",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else if (split.compatibility == CompatibilityStatus.MATCH) {
                        ExpressiveBadge(
                            text = "Match",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            icon = ParcelIcons.Check
                        )
                    }
                }
                Text(
                    text = "${split.fileName} • ${ByteFormatter.format(split.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = split.reason,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Checkbox(
                checked = split.selected,
                onCheckedChange = { if (!isRequired) onToggle() },
                enabled = !isRequired
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
