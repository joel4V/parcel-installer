package dev.parcel.installer.util

import android.app.Activity
import android.os.Build
import android.view.Display

/**
 * Selects the highest supported refresh rate (e.g. 120 Hz / 144 Hz) matching the
 * display's active physical resolution so Parcel stays crisp and fluid on high-refresh
 * phones and foldables when switching between cover and inner screens.
 */
object DisplayRefreshRate {
    fun applyHighestRefreshRate(activity: Activity, enabled: Boolean) {
        val window = activity.window ?: return
        val params = window.attributes

        if (!enabled) {
            params.preferredDisplayModeId = 0
            params.preferredRefreshRate = 0f
            window.attributes = params
            return
        }

        val currentDisplay: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { activity.display }.getOrNull()
        } else {
            null
        } ?: @Suppress("DEPRECATION") activity.windowManager.defaultDisplay ?: return

        val activeMode = currentDisplay.mode ?: return
        val bestMode = currentDisplay.supportedModes
            .filter {
                it.physicalWidth == activeMode.physicalWidth &&
                    it.physicalHeight == activeMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: currentDisplay.supportedModes.maxByOrNull { it.refreshRate }
            ?: return

        if (params.preferredDisplayModeId != bestMode.modeId ||
            params.preferredRefreshRate != bestMode.refreshRate
        ) {
            params.preferredDisplayModeId = bestMode.modeId
            params.preferredRefreshRate = bestMode.refreshRate
            window.attributes = params
        }
    }

    fun getMaxRefreshRate(activity: Activity): Float {
        val currentDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { activity.display }.getOrNull()
        } else {
            @Suppress("DEPRECATION") activity.windowManager.defaultDisplay
        }
        return currentDisplay?.supportedModes?.maxOfOrNull { it.refreshRate } ?: 60f
    }
}
