package dev.parcel.installer.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.parcel.installer.data.PackageFormat
import dev.parcel.installer.data.ScanSort
import dev.parcel.installer.data.ScannedPackageFile
import dev.parcel.installer.ui.components.ExpressiveBadge
import dev.parcel.installer.ui.components.ParcelIcons
import dev.parcel.installer.ui.components.expressivePress
import dev.parcel.installer.ui.components.segmentedCardShape
import dev.parcel.installer.ui.components.staggeredEntrance
import dev.parcel.installer.util.ByteFormatter
import java.text.DateFormat
import java.util.Date

@Composable
fun ScannerScreen(
    files: List<ScannedPackageFile>,
    isScanning: Boolean,
    foundCount: Int,
    hasScannedOnce: Boolean,
    hasFullStorageAccess: Boolean,
    onScanDevice: () -> Unit,
    onScanFolder: () -> Unit,
    onGrantStorageAccess: () -> Unit,
    onOpenFile: (ScannedPackageFile) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var selectedFormat by remember { mutableStateOf<PackageFormat?>(null) }
    var sort by remember { mutableStateOf(ScanSort.NEWEST) }

    val filteredFiles = remember(files, selectedFormat, sort) {
        val base = if (selectedFormat == null) files else files.filter { it.format == selectedFormat }
        when (sort) {
            ScanSort.NEWEST -> base.sortedByDescending { it.lastModifiedMillis }
            ScanSort.LARGEST -> base.sortedByDescending { it.sizeBytes }
            ScanSort.NAME -> base.sortedBy { it.name.lowercase() }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp
        val maxContentWidth = if (isWide) 960.dp else 640.dp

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Controls card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(0)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Find installable packages",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Scan your device or pick a specific folder (like Downloads) for .apk, .apks, .xapk, and .apkm files.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val deviceInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = onScanDevice,
                                enabled = !isScanning,
                                interactionSource = deviceInteraction,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .expressivePress(deviceInteraction)
                            ) {
                                Icon(ParcelIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan Storage", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                            val folderInteraction = remember { MutableInteractionSource() }
                            FilledTonalButton(
                                onClick = onScanFolder,
                                enabled = !isScanning,
                                interactionSource = folderInteraction,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .expressivePress(folderInteraction)
                            ) {
                                Icon(ParcelIcons.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick Folder", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (!hasFullStorageAccess) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        ParcelIcons.Storage,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Grant All Files access to catch .apks, .xapk & .apkm hidden from MediaStore.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = onGrantStorageAccess,
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("Allow", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Filter & sort bar when files exist
            if (files.isNotEmpty() && !isScanning) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ToggleButton(
                                checked = selectedFormat == null,
                                onCheckedChange = { selectedFormat = null },
                                shapes = ToggleButtonDefaults.shapes()
                            ) {
                                Text("All (${files.size})", maxLines = 1)
                            }
                            PackageFormat.entries.forEach { fmt ->
                                val count = files.count { it.format == fmt }
                                if (count > 0) {
                                    ToggleButton(
                                        checked = selectedFormat == fmt,
                                        onCheckedChange = {
                                            selectedFormat = if (selectedFormat == fmt) null else fmt
                                        },
                                        shapes = ToggleButtonDefaults.shapes()
                                    ) {
                                        Text(".${fmt.badge} ($count)", maxLines = 1)
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${filteredFiles.size} package${if (filteredFiles.size == 1) "" else "s"} ready",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ScanSort.entries.forEach { option ->
                                    val active = sort == option
                                    Surface(
                                        color = if (active) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = if (active) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { sort = option }
                                    ) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Scanning / Empty / Results states
            item {
                AnimatedContent(
                    targetState = Triple(isScanning, hasScannedOnce, filteredFiles.isEmpty()),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "scanner_state"
                ) { (scanning, scanned, empty) ->
                    when {
                        scanning -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 64.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ContainedLoadingIndicator(modifier = Modifier.size(76.dp))
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = "Scanning for packages…",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "$foundCount found so far",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        empty -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 56.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val shape = MaterialShapes.Sunny.toShape()
                                Box(
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(shape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = ParcelIcons.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = if (!scanned) "Ready to scan" else "No matching packages found",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (!scanned) {
                                        "Tap Scan Storage or Pick Folder to list every APK and split bundle on your device."
                                    } else {
                                        "Try picking a different folder or switching the format filter."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        else -> Spacer(Modifier.height(0.dp))
                    }
                }
            }

            if (!isScanning && filteredFiles.isNotEmpty()) {
                if (isWide) {
                    val rows = filteredFiles.chunked(2)
                    itemsIndexed(rows, key = { idx, pair -> "${idx}_${pair.first().id}" }) { rowIdx, pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(rowIdx),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { file ->
                                ScannedFileCard(
                                    file = file,
                                    shape = RoundedCornerShape(22.dp),
                                    onClick = { onOpenFile(file) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    itemsIndexed(filteredFiles, key = { _, file -> file.id }) { index, file ->
                        ScannedFileCard(
                            file = file,
                            shape = segmentedCardShape(index, filteredFiles.size),
                            onClick = { onOpenFile(file) },
                            modifier = Modifier.staggeredEntrance(index)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannedFileCard(
    file: ScannedPackageFile,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateLabel = remember(file.lastModifiedMillis) {
        if (file.lastModifiedMillis > 0L) {
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(file.lastModifiedMillis))
        } else {
            "Unknown date"
        }
    }
    val interaction = remember { MutableInteractionSource() }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .expressivePress(interaction, pressedScale = 0.97f)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (file.format == PackageFormat.APK) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (file.format == PackageFormat.APK) ParcelIcons.AndroidBox else ParcelIcons.Layers,
                    contentDescription = null,
                    tint = if (file.format == PackageFormat.APK) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpressiveBadge(
                        text = file.format.badge,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${ByteFormatter.format(file.sizeBytes)} • $dateLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = file.locationLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = ParcelIcons.Download,
                contentDescription = "Inspect",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
