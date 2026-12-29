package dev.parcel.installer.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.parcel.installer.BuildConfig
import dev.parcel.installer.data.AppSettings
import dev.parcel.installer.data.ShizukuStatus
import dev.parcel.installer.data.ThemeMode
import dev.parcel.installer.ui.components.ExpressiveBadge
import dev.parcel.installer.ui.components.ParcelIcons
import dev.parcel.installer.ui.components.SectionHeader
import dev.parcel.installer.ui.components.segmentedCardShape
import dev.parcel.installer.ui.components.staggeredEntrance
import dev.parcel.installer.util.ByteFormatter
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    canInstallPackages: Boolean,
    shizukuStatus: ShizukuStatus,
    shizukuUidLabel: String?,
    cacheSizeBytes: Long,
    maxRefreshRateHz: Float,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onGrantPermission: () -> Unit,
    onShizukuAction: () -> Unit,
    onClearCache: () -> Unit,
    onNotify: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var apiKeyDraft by remember(settings.virusTotalApiKey) { mutableStateOf(settings.virusTotalApiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val maxContentWidth = if (maxWidth >= 700.dp) 760.dp else 640.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = maxContentWidth)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance & Display group (with Dock blur slider, no wavy toggle)
            item {
                val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                val itemCount = if (dynamicAvailable) 4 else 3
                Column(
                    modifier = Modifier.staggeredEntrance(0),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    SectionHeader(title = "Appearance & display")

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = segmentedCardShape(0, itemCount),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Theme mode",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                ThemeMode.entries.forEachIndexed { index, mode ->
                                    val shapes = when (index) {
                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        ThemeMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }
                                    ToggleButton(
                                        checked = settings.themeMode == mode,
                                        onCheckedChange = {
                                            onUpdateSettings { it.copy(themeMode = mode) }
                                        },
                                        shapes = shapes,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(mode.label, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    var idx = 1
                    if (dynamicAvailable) {
                        SettingsToggleRow(
                            icon = ParcelIcons.Palette,
                            title = "Dynamic color",
                            subtitle = "Match wallpaper palette with Material You",
                            checked = settings.dynamicColor,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(dynamicColor = checked) }
                            },
                            shape = segmentedCardShape(idx, itemCount)
                        )
                        idx++
                    }

                    SettingsToggleRow(
                        icon = ParcelIcons.Speed,
                        title = "High refresh rate (120 Hz)",
                        subtitle = "Prefer up to ${maxRefreshRateHz.toInt()} Hz on this display",
                        checked = settings.preferHighRefreshRate,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(preferHighRefreshRate = checked) }
                        },
                        shape = segmentedCardShape(idx, itemCount)
                    )
                    idx++

                    // Dock blur control slider
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = segmentedCardShape(idx, itemCount),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val blurRounded = settings.dockBlurDp.roundToInt()
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = ParcelIcons.Layers,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = "Dock blur",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                "Adjust frosted glass blur behind dock"
                                            } else {
                                                "Translucent tint fallback on Android 11 and below"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                ExpressiveBadge(
                                    text = if (blurRounded == 0) "Off" else "$blurRounded dp",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Slider(
                                value = settings.dockBlurDp,
                                onValueChange = { value ->
                                    onUpdateSettings { it.copy(dockBlurDp = value.roundToInt().toFloat()) }
                                },
                                valueRange = 0f..24f,
                                steps = 11,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Shizuku Silent Install section
            item {
                Column(
                    modifier = Modifier.staggeredEntrance(1),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    SectionHeader(title = "Shizuku silent install")

                    val statusSubtitle = when (shizukuStatus) {
                        ShizukuStatus.NOT_INSTALLED -> "Install Shizuku to enable silent installs without root"
                        ShizukuStatus.STOPPED -> "Start the Shizuku service, then tap Refresh"
                        ShizukuStatus.PERMISSION_REQUIRED -> "Grant Parcel permission inside Shizuku"
                        ShizukuStatus.READY -> shizukuUidLabel ?: "Connected & ready for silent installs"
                    }
                    val actionLabel = when (shizukuStatus) {
                        ShizukuStatus.NOT_INSTALLED -> "Get"
                        ShizukuStatus.STOPPED -> "Refresh"
                        ShizukuStatus.PERMISSION_REQUIRED -> "Allow"
                        ShizukuStatus.READY -> "Refresh"
                    }

                    SettingsActionRow(
                        icon = ParcelIcons.Sparkle,
                        title = "Shizuku status: ${shizukuStatus.label}",
                        subtitle = statusSubtitle,
                        actionLabel = actionLabel,
                        onClick = onShizukuAction,
                        shape = segmentedCardShape(0, 2)
                    )

                    SettingsToggleRow(
                        icon = ParcelIcons.Download,
                        title = "Silent install via Shizuku",
                        subtitle = "Install single APKs & split bundles without system popups",
                        checked = settings.useShizuku,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(useShizuku = checked) }
                            if (checked && shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED) {
                                onShizukuAction()
                            }
                        },
                        shape = segmentedCardShape(1, 2)
                    )
                }
            }

            // VirusTotal Security Integration
            item {
                Column(
                    modifier = Modifier.staggeredEntrance(2),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    SectionHeader(title = "VirusTotal security")

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = segmentedCardShape(0, 2),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = ParcelIcons.Key,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Personal API key",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (settings.virusTotalApiKey.isNotBlank()) "Key configured • stored locally only"
                                        else "Optional — bring your own VirusTotal v3 key",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            OutlinedTextField(
                                value = apiKeyDraft,
                                onValueChange = { apiKeyDraft = it },
                                label = { Text("VirusTotal API key") },
                                placeholder = { Text("Paste 64-character v3 key") },
                                singleLine = true,
                                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showApiKey = !showApiKey }) {
                                        Icon(ParcelIcons.Eye, contentDescription = "Toggle visibility")
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = "Parcel only sends the file's SHA-256 hash to VirusTotal — your APKs are never uploaded.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse("https://www.virustotal.com/gui/join-us")
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                ) {
                                    Text("Get free key")
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (settings.virusTotalApiKey.isNotBlank() || apiKeyDraft.isNotBlank()) {
                                        FilledTonalButton(
                                            onClick = {
                                                apiKeyDraft = ""
                                                onUpdateSettings { it.copy(virusTotalApiKey = "", autoScanVirusTotal = false) }
                                                onNotify("VirusTotal key removed")
                                            },
                                            shape = CircleShape
                                        ) {
                                            Text("Clear")
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            val clean = apiKeyDraft.trim()
                                            onUpdateSettings { it.copy(virusTotalApiKey = clean) }
                                            onNotify(if (clean.isNotEmpty()) "VirusTotal API key saved" else "VirusTotal key cleared")
                                        },
                                        shape = CircleShape
                                    ) {
                                        Text("Save")
                                    }
                                }
                            }
                        }
                    }

                    SettingsToggleRow(
                        icon = ParcelIcons.ShieldCheck,
                        title = "Auto-check hash on open",
                        subtitle = "Automatically query VirusTotal when inspecting a package",
                        checked = settings.autoScanVirusTotal && settings.virusTotalApiKey.isNotBlank(),
                        enabled = settings.virusTotalApiKey.isNotBlank(),
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autoScanVirusTotal = checked) }
                        },
                        shape = segmentedCardShape(1, 2)
                    )
                }
            }

            // Installer behavior group
            item {
                Column(
                    modifier = Modifier.staggeredEntrance(3),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    SectionHeader(title = "Installer")
                    SettingsToggleRow(
                        icon = ParcelIcons.Sparkle,
                        title = "Auto-select matching splits",
                        subtitle = "Pick only your device's ABI, density, and language from bundles",
                        checked = settings.autoSelectCompatibleSplits,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autoSelectCompatibleSplits = checked) }
                        },
                        shape = segmentedCardShape(0, 3)
                    )
                    SettingsToggleRow(
                        icon = ParcelIcons.ShieldCheck,
                        title = "Warn on signature mismatch",
                        subtitle = "Alert before updating an app signed with a different certificate",
                        checked = settings.warnSignatureMismatch,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(warnSignatureMismatch = checked) }
                        },
                        shape = segmentedCardShape(1, 3)
                    )
                    SettingsActionRow(
                        icon = ParcelIcons.Shield,
                        title = "Install unknown apps",
                        subtitle = if (canInstallPackages) "Allowed for Parcel" else "Tap to grant permission in Settings",
                        actionLabel = if (canInstallPackages) "Manage" else "Allow",
                        onClick = onGrantPermission,
                        shape = segmentedCardShape(2, 3)
                    )
                }
            }

            // Storage & History
            item {
                Column(
                    modifier = Modifier.staggeredEntrance(4),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    SectionHeader(title = "Storage & history")
                    SettingsToggleRow(
                        icon = ParcelIcons.Broom,
                        title = "Auto-clean staged cache",
                        subtitle = "Delete temporary extracted APKs after install finishes",
                        checked = settings.autoCleanCache,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autoCleanCache = checked) }
                        },
                        shape = segmentedCardShape(0, 3)
                    )
                    SettingsToggleRow(
                        icon = ParcelIcons.History,
                        title = "Save install history",
                        subtitle = "Keep a local log of completed and failed installs",
                        checked = settings.saveInstallHistory,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(saveInstallHistory = checked) }
                        },
                        shape = segmentedCardShape(1, 3)
                    )
                    SettingsActionRow(
                        icon = ParcelIcons.Broom,
                        title = "Temporary cache",
                        subtitle = "${ByteFormatter.format(cacheSizeBytes)} currently staged",
                        actionLabel = "Clear",
                        onClick = onClearCache,
                        shape = segmentedCardShape(2, 3)
                    )
                }
            }

            // About
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(5)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = ParcelIcons.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Parcel Installer",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} • Material 3 Expressive • Shizuku & 120 Hz",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shape: Shape,
    enabled: Boolean = true
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.55f)
                )
            }
            Spacer(Modifier.width(10.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
    shape: Shape
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            FilledTonalButton(
                onClick = onClick,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(actionLabel, maxLines = 1)
            }
        }
    }
}
