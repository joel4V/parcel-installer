package dev.parcel.installer.data

import android.content.Context

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("parcel_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
        return AppSettings(
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, true),
            themeMode = themeMode,
            autoSelectCompatibleSplits = prefs.getBoolean(KEY_AUTO_SELECT_SPLITS, true),
            autoCleanCache = prefs.getBoolean(KEY_AUTO_CLEAN_CACHE, true),
            saveInstallHistory = prefs.getBoolean(KEY_SAVE_HISTORY, true),
            warnSignatureMismatch = prefs.getBoolean(KEY_WARN_SIG, true),
            expressiveWavyProgress = prefs.getBoolean(KEY_WAVY_PROGRESS, true),
            preferHighRefreshRate = prefs.getBoolean(KEY_HIGH_REFRESH, true),
            virusTotalApiKey = prefs.getString(KEY_VT_API_KEY, "") ?: "",
            autoScanVirusTotal = prefs.getBoolean(KEY_VT_AUTO_SCAN, false)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_DYNAMIC_COLOR, settings.dynamicColor)
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putBoolean(KEY_AUTO_SELECT_SPLITS, settings.autoSelectCompatibleSplits)
            .putBoolean(KEY_AUTO_CLEAN_CACHE, settings.autoCleanCache)
            .putBoolean(KEY_SAVE_HISTORY, settings.saveInstallHistory)
            .putBoolean(KEY_WARN_SIG, settings.warnSignatureMismatch)
            .putBoolean(KEY_WAVY_PROGRESS, settings.expressiveWavyProgress)
            .putBoolean(KEY_HIGH_REFRESH, settings.preferHighRefreshRate)
            .putString(KEY_VT_API_KEY, settings.virusTotalApiKey.trim())
            .putBoolean(KEY_VT_AUTO_SCAN, settings.autoScanVirusTotal)
            .apply()
    }

    companion object {
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_AUTO_SELECT_SPLITS = "auto_select_splits"
        private const val KEY_AUTO_CLEAN_CACHE = "auto_clean_cache"
        private const val KEY_SAVE_HISTORY = "save_history"
        private const val KEY_WARN_SIG = "warn_sig"
        private const val KEY_WAVY_PROGRESS = "wavy_progress"
        private const val KEY_HIGH_REFRESH = "high_refresh_rate"
        private const val KEY_VT_API_KEY = "virustotal_api_key"
        private const val KEY_VT_AUTO_SCAN = "virustotal_auto_scan"
    }
}
