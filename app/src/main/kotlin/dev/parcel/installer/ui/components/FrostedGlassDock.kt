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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.parcel.installer.data.AppTab

private data class DockDestination(
    val tab: AppTab,
    val icon: ImageVector,
    val label: String
)

/**
 * Translucent frosted-glass floating dock with real GPU backdrop blur (via Haze on API 31+),
 * specular rim lighting, spring sliding active pill, and a dedicated Search/Scanner button.
 */
@Composable
fun FrostedGlassDock(
    selectedTab: AppTab,
    hazeState: HazeState,
    blurDp: Float,
    onSelectTab: (AppTab) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val clampedBlur = blurDp.coerceIn(0f, 24f)

    val tintColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = if (clampedBlur > 0f) 0.42f else 0.72f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (clampedBlur > 0f) 0.50f else 0.78f)
    }
    val hazeStyle = remember(tintColor, clampedBlur) {
        HazeStyle(
            backgroundColor = Color.Transparent,
            tint = HazeTint(color = tintColor),
            blurRadius = clampedBlur.dp,
            noiseFactor = 0.04f
        )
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
                Color.White.copy(alpha = 0.62f),
                Color.White.copy(alpha = 0.18f),
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)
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
                Color.White.copy(alpha = 0.90f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
            )
        }
    )

    val destinations = remember {
        listOf(
            DockDestination(AppTab.INSTALL, ParcelIcons.Package, "Install"),
            DockDestination(AppTab.HISTORY, ParcelIcons.History, "History"),
            DockDestination(AppTab.SETTINGS, ParcelIcons.Settings, "Settings")
        )
    }
    val isScanActive = selectedTab == AppTab.SCAN
    val activeIndex = destinations.indexOfFirst { it.tab == selectedTab }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Frosted blurred navigation pill (Install | History | Settings)
        BoxWithConstraints(
            modifier = Modifier
                .height(64.dp)
                .width(214.dp)
                .shadow(
                    elevation = if (isDark) 18.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                )
                .clip(CircleShape)
                .then(
                    if (clampedBlur > 0f) {
                        Modifier.hazeEffect(state = hazeState, style = hazeStyle)
                    } else {
                        Modifier.background(tintColor)
                    }
                )
                .background(glassSheen)
                .border(width = 1.dp, brush = glassBorder, shape = CircleShape)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / destinations.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * activeIndex.coerceAtLeast(0),
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 440f
                ),
                label = "dock_indicator"
            )

            // Sliding expressive active pill (hidden cleanly when Search button is active)
            if (activeIndex >= 0) {
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.90f else 0.96f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.74f else 0.84f)
                                )
                            )
                        )
                        .border(
                            width = 0.75.dp,
                            color = Color.White.copy(alpha = if (isDark) 0.28f else 0.45f),
                            shape = CircleShape
                        )
                )
            }

            Row(modifier = Modifier.fillMaxSize()) {
                destinations.forEach { dest ->
                    val isSelected = dest.tab == selectedTab
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.80f)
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

        // Dedicated frosted blurred Search / Storage Scanner button (replaces '+')
        val searchInteraction = remember { MutableInteractionSource() }
        val searchBg by animateColorAsState(
            targetValue = if (isScanActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.94f)
            } else {
                tintColor
            },
            animationSpec = spring(stiffness = 400f),
            label = "search_bg"
        )
        val searchTint by animateColorAsState(
            targetValue = if (isScanActive) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
            },
            animationSpec = spring(stiffness = 400f),
            label = "search_tint"
        )

        Box(
            modifier = Modifier
                .size(64.dp)
                .expressivePress(searchInteraction, pressedScale = 0.90f)
                .shadow(
                    elevation = if (isDark) 18.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                )
                .clip(CircleShape)
                .then(
                    if (clampedBlur > 0f && !isScanActive) {
                        Modifier.hazeEffect(state = hazeState, style = hazeStyle)
                    } else {
                        Modifier.background(searchBg)
                    }
                )
                .background(glassSheen)
                .border(width = 1.dp, brush = glassBorder, shape = CircleShape)
                .clickable(
                    interactionSource = searchInteraction,
                    indication = null,
                    role = Role.Tab,
                    onClick = onSearchClick
                )
                .semantics {
                    contentDescription = "Search packages"
                    selected = isScanActive
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ParcelIcons.Search,
                contentDescription = "Search packages",
                tint = searchTint,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}
