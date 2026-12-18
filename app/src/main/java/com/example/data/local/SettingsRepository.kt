package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioOption
import com.example.data.model.DefaultLens
import com.example.data.model.ThemeMode
import com.example.data.model.WatermarkPosition
import com.example.data.model.WatermarkStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pinoraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pinora_preferences"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val TUTORIAL_SEEN = booleanPreferencesKey("tutorial_seen")
        val DEFAULT_LENS = stringPreferencesKey("default_lens")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val DEFAULT_ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val CAPTURE_SOUND = booleanPreferencesKey("capture_sound")
        val AUTO_GEOTAG = booleanPreferencesKey("auto_geotag")
        val REVERSE_GEOCODING = booleanPreferencesKey("reverse_geocoding")
        val WATERMARK_STYLE = stringPreferencesKey("watermark_style")
        val WATERMARK_POSITION = stringPreferencesKey("watermark_position")
        val WATERMARK_SHOW_COORDS = booleanPreferencesKey("watermark_show_coords")
        val WATERMARK_SHOW_ALTITUDE = booleanPreferencesKey("watermark_show_altitude")
        val WATERMARK_SHOW_ACCURACY = booleanPreferencesKey("watermark_show_accuracy")
        val SAVE_ORIGINAL_ALSO = booleanPreferencesKey("save_original_also")
        val IMAGE_QUALITY = intPreferencesKey("image_quality")
        val EXPORT_WATERMARKED_DEFAULT = booleanPreferencesKey("export_watermarked_default")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_LABEL = stringPreferencesKey("language_label")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.pinoraDataStore.data.map { prefs ->
        AppSettings(
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            hasSeenTutorial = prefs[Keys.TUTORIAL_SEEN] ?: false,
            defaultLens = prefs[Keys.DEFAULT_LENS]?.let {
                runCatching { DefaultLens.valueOf(it) }.getOrNull()
            } ?: DefaultLens.REAR,
            showGrid = prefs[Keys.SHOW_GRID] ?: true,
            defaultAspectRatio = prefs[Keys.DEFAULT_ASPECT_RATIO]?.let {
                runCatching { AspectRatioOption.valueOf(it) }.getOrNull()
            } ?: AspectRatioOption.RATIO_4_3,
            captureSoundEnabled = prefs[Keys.CAPTURE_SOUND] ?: true,
            autoGeotagEnabled = prefs[Keys.AUTO_GEOTAG] ?: true,
            reverseGeocodingEnabled = prefs[Keys.REVERSE_GEOCODING] ?: true,
            defaultWatermarkStyle = prefs[Keys.WATERMARK_STYLE]?.let {
                runCatching { WatermarkStyle.valueOf(it) }.getOrNull()
            } ?: WatermarkStyle.SIGNATURE,
            defaultWatermarkPosition = prefs[Keys.WATERMARK_POSITION]?.let {
                runCatching { WatermarkPosition.valueOf(it) }.getOrNull()
            } ?: WatermarkPosition.BOTTOM_CENTER,
            watermarkShowCoords = prefs[Keys.WATERMARK_SHOW_COORDS] ?: true,
            watermarkShowAltitude = prefs[Keys.WATERMARK_SHOW_ALTITUDE] ?: true,
            watermarkShowAccuracy = prefs[Keys.WATERMARK_SHOW_ACCURACY] ?: true,
            saveOriginalAlso = prefs[Keys.SAVE_ORIGINAL_ALSO] ?: true,
            imageQualityPercent = prefs[Keys.IMAGE_QUALITY] ?: 92,
            exportWatermarkedByDefault = prefs[Keys.EXPORT_WATERMARKED_DEFAULT] ?: true,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.DARK,
            languageLabel = prefs[Keys.LANGUAGE_LABEL] ?: "English",
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun setOnboardingCompleted() {
        context.pinoraDataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }

    suspend fun setTutorialSeen() {
        context.pinoraDataStore.edit { it[Keys.TUTORIAL_SEEN] = true }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.pinoraDataStore.edit { prefs ->
            val current = AppSettings(
                hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
                hasSeenTutorial = prefs[Keys.TUTORIAL_SEEN] ?: false,
                defaultLens = prefs[Keys.DEFAULT_LENS]?.let {
                    runCatching { DefaultLens.valueOf(it) }.getOrNull()
                } ?: DefaultLens.REAR,
                showGrid = prefs[Keys.SHOW_GRID] ?: true,
                defaultAspectRatio = prefs[Keys.DEFAULT_ASPECT_RATIO]?.let {
                    runCatching { AspectRatioOption.valueOf(it) }.getOrNull()
                } ?: AspectRatioOption.RATIO_4_3,
                captureSoundEnabled = prefs[Keys.CAPTURE_SOUND] ?: true,
                autoGeotagEnabled = prefs[Keys.AUTO_GEOTAG] ?: true,
                reverseGeocodingEnabled = prefs[Keys.REVERSE_GEOCODING] ?: true,
                defaultWatermarkStyle = prefs[Keys.WATERMARK_STYLE]?.let {
                    runCatching { WatermarkStyle.valueOf(it) }.getOrNull()
                } ?: WatermarkStyle.SIGNATURE,
                defaultWatermarkPosition = prefs[Keys.WATERMARK_POSITION]?.let {
                    runCatching { WatermarkPosition.valueOf(it) }.getOrNull()
                } ?: WatermarkPosition.BOTTOM_CENTER,
                watermarkShowCoords = prefs[Keys.WATERMARK_SHOW_COORDS] ?: true,
                watermarkShowAltitude = prefs[Keys.WATERMARK_SHOW_ALTITUDE] ?: true,
                watermarkShowAccuracy = prefs[Keys.WATERMARK_SHOW_ACCURACY] ?: true,
                saveOriginalAlso = prefs[Keys.SAVE_ORIGINAL_ALSO] ?: true,
                imageQualityPercent = prefs[Keys.IMAGE_QUALITY] ?: 92,
                exportWatermarkedByDefault = prefs[Keys.EXPORT_WATERMARKED_DEFAULT] ?: true,
                themeMode = prefs[Keys.THEME_MODE]?.let {
                    runCatching { ThemeMode.valueOf(it) }.getOrNull()
                } ?: ThemeMode.DARK,
                languageLabel = prefs[Keys.LANGUAGE_LABEL] ?: "English",
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
            )
            val updated = transform(current)
            prefs[Keys.ONBOARDING_DONE] = updated.hasCompletedOnboarding
            prefs[Keys.TUTORIAL_SEEN] = updated.hasSeenTutorial
            prefs[Keys.DEFAULT_LENS] = updated.defaultLens.name
            prefs[Keys.SHOW_GRID] = updated.showGrid
            prefs[Keys.DEFAULT_ASPECT_RATIO] = updated.defaultAspectRatio.name
            prefs[Keys.CAPTURE_SOUND] = updated.captureSoundEnabled
            prefs[Keys.AUTO_GEOTAG] = updated.autoGeotagEnabled
            prefs[Keys.REVERSE_GEOCODING] = updated.reverseGeocodingEnabled
            prefs[Keys.WATERMARK_STYLE] = updated.defaultWatermarkStyle.name
            prefs[Keys.WATERMARK_POSITION] = updated.defaultWatermarkPosition.name
            prefs[Keys.WATERMARK_SHOW_COORDS] = updated.watermarkShowCoords
            prefs[Keys.WATERMARK_SHOW_ALTITUDE] = updated.watermarkShowAltitude
            prefs[Keys.WATERMARK_SHOW_ACCURACY] = updated.watermarkShowAccuracy
            prefs[Keys.SAVE_ORIGINAL_ALSO] = updated.saveOriginalAlso
            prefs[Keys.IMAGE_QUALITY] = updated.imageQualityPercent
            prefs[Keys.EXPORT_WATERMARKED_DEFAULT] = updated.exportWatermarkedByDefault
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.LANGUAGE_LABEL] = updated.languageLabel
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
        }
    }
}
