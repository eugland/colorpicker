package com.primortex.color.service

import android.content.Context
import android.util.Log
import androidx.core.os.LocaleListCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.data.enums.AppLanguage
import com.primortex.color.data.enums.CrosshairShape
import com.primortex.color.data.enums.CrosshairSize
import com.primortex.color.data.enums.PickerSensitivity
import com.primortex.color.data.enums.ThemeMode
import com.primortex.color.i18n.AppStrings
import com.primortex.color.i18n.LanguageCache
import com.primortex.color.i18n.LocaleManagerBridge
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

@Singleton
class SettingsService @Inject constructor(
    @ApplicationContext context: Context,
    private val colorCatalogCoordinator: ColorCatalogCoordinator,
    private val analyticsTracker: AnalyticsTracker
) {
    private val KEY_CROSSHAIR_SIZE = stringPreferencesKey("crosshair_size")
    private val KEY_CROSSHAIR_SHAPE = stringPreferencesKey("crosshair_shape")
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_PICKER_SENSITIVITY = stringPreferencesKey("picker_sensitivity")
    private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
    private val KEY_FIRST_USE_LOGGED = booleanPreferencesKey("first_use_logged_v1")
    private val TRADITIONAL_CHINESE_REGIONS = setOf("TW", "HK", "MO")

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _crosshairSize = MutableStateFlow(CrosshairSize.Medium)
    val crosshairSize: StateFlow<CrosshairSize> = _crosshairSize

    private val _crosshairShape = MutableStateFlow(CrosshairShape.Circle)
    val crosshairShape: StateFlow<CrosshairShape> = _crosshairShape

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _pickerSensitivity = MutableStateFlow(PickerSensitivity.Medium)
    val pickerSensitivity: StateFlow<PickerSensitivity> = _pickerSensitivity.asStateFlow()

    private val _appLanguage = MutableStateFlow(AppLanguage.SystemDefault)
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    init {
        scope.launch {
            val prefs = appContext.settingsDataStore.data.first()
            val systemLocales = LocaleManagerBridge.getApplicationLocales(appContext)
            val systemTag = if (systemLocales.isEmpty) null else systemLocales[0]?.toLanguageTag()

            _crosshairSize.value = prefs[KEY_CROSSHAIR_SIZE]
                ?.let { runCatching { CrosshairSize.valueOf(it) }.getOrNull() }
                ?: CrosshairSize.Medium

            _crosshairShape.value = prefs[KEY_CROSSHAIR_SHAPE]
                ?.let { runCatching { CrosshairShape.valueOf(it) }.getOrNull() }
                ?: CrosshairShape.Circle

            _themeMode.value = prefs[KEY_THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM

            _pickerSensitivity.value = prefs[KEY_PICKER_SENSITIVITY]
                ?.let { runCatching { PickerSensitivity.valueOf(it) }.getOrNull() }
                ?: PickerSensitivity.Medium

            val storedLanguage = prefs[KEY_APP_LANGUAGE]
                ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.SystemDefault

            val resolvedLanguage = systemTag?.let { tag ->
                findLanguageForTag(tag) ?: AppLanguage.SystemDefault
            } ?: storedLanguage

            _appLanguage.value = resolvedLanguage

            val tagToCache = systemTag ?: resolvedLanguage.languageTag
            if (tagToCache != null) {
                LanguageCache.set(appContext, tagToCache)
            }

            syncPlatformLocale(resolvedLanguage)
            AppStrings.clear()
            Log.d("AppLanguage", "init: ${_appLanguage.value}")
            syncColorCatalogSelection(tagToCache)

            if (prefs[KEY_FIRST_USE_LOGGED] != true) {
                analyticsTracker.logFirstUse()
                appContext.settingsDataStore.edit { updated ->
                    updated[KEY_FIRST_USE_LOGGED] = true
                }
            }
        }
    }

    fun setCrosshairSize(size: CrosshairSize) {
        _crosshairSize.value = size
        persist()
    }

    fun setCrosshairShape(shape: CrosshairShape) {
        _crosshairShape.value = shape
        persist()
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        persist()
    }

    fun setPickerSensitivity(sensitivity: PickerSensitivity) {
        _pickerSensitivity.value = sensitivity
        persist()
    }

    fun setAppLanguage(language: AppLanguage) {
        _appLanguage.value = language
        Log.d("AppLanguage", "setAppLanguage: $language")
        LanguageCache.set(appContext, language.languageTag)
        syncPlatformLocale(language)
        AppStrings.clear()
        syncColorCatalogSelection(language.languageTag)
        persist()
    }

    private fun syncColorCatalogSelection(languageTag: String? = null) {
        scope.launch {
            colorCatalogCoordinator.setLanguageOverride(languageTag)
        }
    }

    private fun syncPlatformLocale(language: AppLanguage) {
        val locales = language.languageTag
            ?.let { LocaleListCompat.forLanguageTags(it) }
            ?: LocaleListCompat.getEmptyLocaleList()

        LocaleManagerBridge.setApplicationLocales(appContext, locales)
    }

    private fun findLanguageForTag(tag: String): AppLanguage? {
        // "zh-TW", "zh-HK" and "zh-MO" are Traditional Chinese, but they do not start with "zh-Hant".
        val locale = java.util.Locale.forLanguageTag(tag)
        if (locale.language == "zh" && (locale.script == "Hant" || locale.country in TRADITIONAL_CHINESE_REGIONS)) {
            return AppLanguage.ChineseTraditional
        }
        return AppLanguage.entries.firstOrNull { candidate ->
            candidate.languageTag != null && tag.equals(candidate.languageTag, ignoreCase = true)
        } ?: AppLanguage.entries.firstOrNull { candidate ->
            // The "-" stops "fil-PH" (Filipino) from matching "fi" (Finnish).
            candidate.languageTag != null && tag.startsWith(
                candidate.languageTag + "-",
                ignoreCase = true
            )
        }
    }

    private fun persist() {
        val size = _crosshairSize.value.name
        val shape = _crosshairShape.value.name
        val theme = _themeMode.value.name
        val sensitivity = _pickerSensitivity.value.name
        val language = _appLanguage.value.name

        scope.launch {
            appContext.settingsDataStore.edit { prefs ->
                prefs[KEY_CROSSHAIR_SIZE] = size
                prefs[KEY_CROSSHAIR_SHAPE] = shape
                prefs[KEY_THEME_MODE] = theme
                prefs[KEY_PICKER_SENSITIVITY] = sensitivity
                prefs[KEY_APP_LANGUAGE] = language
            }
        }
    }
}

