package com.parcel.installer.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.parcel.installer.DeviceSpecSnapshot
import com.parcel.installer.data.InstallHistoryItem
import com.parcel.installer.ui.components.ExpressiveBadge
import com.parcel.installer.ui.components.PackageIconBackdrop
import com.parcel.installer.ui.components.ParcelIcons
import com.parcel.installer.ui.components.SectionHeader
import com.parcel.installer.ui.components.expressivePress
import com.parcel.installer.ui.components.rememberHeroMotion
import com.parcel.installer.ui.components.rememberHistoryIcon
import com.parcel.installer.ui.components.segmentedCardShape
import com.parcel.installer.ui.components.staggeredEntrance
import com.parcel.installer.util.ByteFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InstallHomeScreen(
    canInstallPackages: Boolean,
    deviceSpec: DeviceSpecSnapshot,
    recentHistory: List<InstallHistoryItem>,
    maxRefreshRateHz: Float,
    onPickFile: () -> Unit,
    onGrantPermission: () -> Unit,
    onViewAllHistory: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isExpanded = maxWidth >= 720.dp
        val maxContentWidth = if (isExpanded) 1040.dp else 640.dp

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
            // Unknown apps permission prompt card
            item {
                AnimatedVisibility(
                    visible = !canInstallPackages,
                    enter = fadeIn() + scaleIn(initialScale = 0.94f),
                    exit = fadeOut()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = ParcelIcons.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Install permission needed",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Allow Parcel to install APKs and split bundles from your device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            val permInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = onGrantPermission,
                                interactionSource = permInteraction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.expressivePress(permInteraction)
                            ) {
                                Text("Allow", maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (isExpanded) {
                // Foldable / tablet two-pane layout
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        HeroPickCard(
                            onPickFile = onPickFile,
                            modifier = Modifier
                                .weight(1.1f)
                                .staggeredEntrance(0)
                        )
                        Column(
                            modifier = Modifier
                                .weight(0.9f)
                                .staggeredEntrance(1),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DeviceSpecSection(deviceSpec = deviceSpec, maxRefreshRateHz = maxRefreshRateHz)
                            if (recentHistory.isNotEmpty()) {
                                RecentHistorySection(
                                    recentHistory = recentHistory,
                                    onViewAllHistory = onViewAllHistory
                                )
                            }
                        }
                    }
                }
            } else {
                // Compact phone single-column layout
                item {
                    HeroPickCard(
                        onPickFile = onPickFile,
                        modifier = Modifier.staggeredEntrance(0)
                    )
                }

                item {
                    DeviceSpecSection(
                        deviceSpec = deviceSpec,
                        maxRefreshRateHz = maxRefreshRateHz,
                        modifier = Modifier.staggeredEntrance(1)
                    )
                }

                if (recentHistory.isNotEmpty()) {
                    item {
                        RecentHistorySection(
                            recentHistory = recentHistory,
                            onViewAllHistory = onViewAllHistory,
                            modifier = Modifier.staggeredEntrance(2)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroPickCard(
    onPickFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cookieShape = MaterialShapes.Cookie9Sided.toShape()
    val (heroScale, heroRotation) = rememberHeroMotion()
    val pickInteraction = remember { MutableInteractionSource() }

    // Non-clickable surface: only the Pick File button triggers the file chooser.
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        shape = RoundedCornerShape(36.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(106.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .graphicsLayer {
                            scaleX = heroScale
                            scaleY = heroScale
                            rotationZ = heroRotation
                        }
                        .clip(cookieShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Icon(
                    imageVector = ParcelIcons.Upload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "Install apps your way",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Choose any APK or split app bundle to inspect permissions, check security, match CPU splits, and install cleanly.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(".APK", ".APKS", ".XAPK", ".APKM").forEach { ext ->
                    ExpressiveBadge(
                        text = ext,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = onPickFile,
                interactionSource = pickInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 280.dp)
                    .height(56.dp)
                    .expressivePress(pickInteraction, pressedScale = 0.94f),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = ParcelIcons.FileDoc,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Pick File",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceSpecSection(
    deviceSpec: DeviceSpecSnapshot,
    maxRefreshRateHz: Float,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = "This device")
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeviceSpecChip(ParcelIcons.Cpu, deviceSpec.primaryAbi)
            DeviceSpecChip(ParcelIcons.Phone, "${deviceSpec.densityBucket} (${deviceSpec.densityDpi})")
            DeviceSpecChip(ParcelIcons.Speed, "${maxRefreshRateHz.toInt()} Hz")
            DeviceSpecChip(ParcelIcons.AndroidBox, "Android ${deviceSpec.androidVersion} (API ${deviceSpec.sdkInt})")
            DeviceSpecChip(ParcelIcons.Globe, deviceSpec.languageTag.ifBlank { "en" })
            DeviceSpecChip(ParcelIcons.Storage, "${ByteFormatter.format(deviceSpec.freeStorageBytes)} free")
        }
    }
}

@Composable
private fun RecentHistorySection(
    recentHistory: List<InstallHistoryItem>,
    onViewAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        SectionHeader(
            title = "Recent installs",
            trailing = {
                TextButton(onClick = onViewAllHistory) {
                    Text("See all")
                }
            }
        )
        val shown = recentHistory.take(3)
        shown.forEachIndexed { index, item ->
            RecentHistoryRow(
                item = item,
                shape = segmentedCardShape(index, shown.size)
            )
        }
    }
}

@Composable
private fun DeviceSpecChip(icon: ImageVector, label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun RecentHistoryRow(
    item: InstallHistoryItem,
    shape: Shape
) {
    val appIcon = rememberHistoryIcon(item.iconPath)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(44.dp)) {
                PackageIconBackdrop(
                    icon = appIcon,
                    fallbackIcon = if (item.success) ParcelIcons.CheckCircle else ParcelIcons.Alert,
                    size = 42.dp,
                    backdropColor = if (item.success) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.errorContainer,
                    tintColor = if (item.success) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onErrorContainer
                )
                if (appIcon != null) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(
                                if (item.success) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.error
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (item.success) ParcelIcons.Check else ParcelIcons.Close,
                            contentDescription = null,
                            tint = if (item.success) MaterialTheme.colorScheme.onSecondary
                            else MaterialTheme.colorScheme.onError,
                            modifier = Modifier.size(9.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.appName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "v${item.versionName} • ${item.format.badge}" +
                        if (item.splitCount > 1) " (${item.splitCount} splits)" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = ByteFormatter.format(item.sizeBytes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
