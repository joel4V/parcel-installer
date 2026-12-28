package dev.parcel.installer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.parcel.installer.data.AppTab

private data class DockDestination(
    val tab: AppTab,
    val icon: ImageVector,
    val label: String
)

/**
 * Translucent frosted-glass floating dock with specular rim lighting and a fluid
 * spring-driven pill indicator optimized for 120 Hz scrolling and foldable screens.
 */
@Composable
fun FrostedGlassDock(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onQuickPick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassBase = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.68f)
    }
    val glassSheen = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.04f),
                Color.Transparent
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.72f),
                Color.White.copy(alpha = 0.25f),
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f)
            )
        }
    )
    val glassBorder = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.10f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.92f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        }
    )

    val destinations = remember {
        listOf(
            DockDestination(AppTab.INSTALL, ParcelIcons.Package, "Install"),
            DockDestination(AppTab.SCAN, ParcelIcons.Search, "Scan"),
            DockDestination(AppTab.HISTORY, ParcelIcons.History, "History"),
            DockDestination(AppTab.SETTINGS, ParcelIcons.Settings, "Settings")
        )
    }
    val activeIndex = destinations.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Frosted glass navigation pill
        BoxWithConstraints(
            modifier = Modifier
                .height(64.dp)
                .width(248.dp)
                .shadow(
                    elevation = if (isDark) 20.dp else 14.dp,
                    shape = CircleShape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                )
                .clip(CircleShape)
                .background(glassBase)
                .background(glassSheen)
                .border(width = 1.dp, brush = glassBorder, shape = CircleShape)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / destinations.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * activeIndex,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 440f
                ),
                label = "dock_indicator"
            )

            // Sliding expressive active pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.88f else 0.96f),
                                MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.72f else 0.84f)
                            )
                        )
                    )
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = if (isDark) 0.26f else 0.45f),
                        shape = CircleShape
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                destinations.forEach { dest ->
                    val isSelected = dest.tab == selectedTab
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        },
                        animationSpec = spring(stiffness = 420f),
                        label = "dock_tint"
                    )
                    val interaction = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .expressivePress(interaction, pressedScale = 0.88f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelectTab(dest.tab) }
                            )
                            .semantics {
                                contentDescription = dest.label
                                selected = isSelected
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = dest.icon,
                            contentDescription = dest.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Frosted glass quick-pick '+' button
        val fabInteraction = remember { MutableInteractionSource() }
        val fabShape = RoundedCornerShape(22.dp)
        Box(
            modifier = Modifier
                .size(60.dp)
                .expressivePress(fabInteraction, pressedScale = 0.90f)
                .shadow(
                    elevation = if (isDark) 18.dp else 12.dp,
                    shape = fabShape,
                    ambientColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                    spotColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                )
                .clip(fabShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.80f else 0.88f),
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.64f else 0.72f)
                        )
                    )
                )
                .border(width = 1.dp, brush = glassBorder, shape = fabShape)
                .clickable(
                    interactionSource = fabInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onQuickPick
                )
                .semantics { contentDescription = "Pick File" },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ParcelIcons.Add,
                contentDescription = "Pick File",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
