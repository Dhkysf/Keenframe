package io.github.dhkysf.keenframe.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.dhkysf.keenframe.camera.CameraAspectRatio
import io.github.dhkysf.keenframe.core.guide.Composition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore by preferencesDataStore(name = "keenframe_settings")

data class AppSettings(
    val mirrorFrontCamera: Boolean = true,
    val aspectRatio: CameraAspectRatio = CameraAspectRatio.RATIO_3_4,
    val gridEnabled: Boolean = true,
    val levelEnabled: Boolean = true,
    val exposureHintsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val subjectGuideEnabled: Boolean = true,
    val composition: Composition = Composition.THIRDS
)

class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val MIRROR_FRONT_CAMERA = booleanPreferencesKey("mirror_front_camera")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val GUIDE_GRID = booleanPreferencesKey("guide_grid")
        val GUIDE_LEVEL = booleanPreferencesKey("guide_level")
        val GUIDE_EXPOSURE = booleanPreferencesKey("guide_exposure")
        val GUIDE_HAPTICS = booleanPreferencesKey("guide_haptics")
        val GUIDE_SUBJECT = booleanPreferencesKey("guide_subject")
        val GUIDE_COMPOSITION = stringPreferencesKey("guide_composition")
    }

    private val preferences: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val settings: Flow<AppSettings> = preferences.map { prefs ->
        AppSettings(
            mirrorFrontCamera = prefs[Keys.MIRROR_FRONT_CAMERA] ?: true,
            aspectRatio = parseAspectRatio(prefs[Keys.ASPECT_RATIO]),
            gridEnabled = prefs[Keys.GUIDE_GRID] ?: true,
            levelEnabled = prefs[Keys.GUIDE_LEVEL] ?: true,
            exposureHintsEnabled = prefs[Keys.GUIDE_EXPOSURE] ?: true,
            hapticsEnabled = prefs[Keys.GUIDE_HAPTICS] ?: true,
            subjectGuideEnabled = prefs[Keys.GUIDE_SUBJECT] ?: true,
            composition = parseComposition(prefs[Keys.GUIDE_COMPOSITION])
        )
    }

    suspend fun setMirrorFrontCamera(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.MIRROR_FRONT_CAMERA] = enabled }
    }

    suspend fun setAspectRatio(ratio: CameraAspectRatio) {
        dataStore.edit { prefs -> prefs[Keys.ASPECT_RATIO] = ratio.name }
    }

    suspend fun setGridEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.GUIDE_GRID] = enabled }
    }

    suspend fun setLevelEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.GUIDE_LEVEL] = enabled }
    }

    suspend fun setExposureHintsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.GUIDE_EXPOSURE] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.GUIDE_HAPTICS] = enabled }
    }

    suspend fun setSubjectGuideEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.GUIDE_SUBJECT] = enabled }
    }

    suspend fun setComposition(composition: Composition) {
        dataStore.edit { prefs -> prefs[Keys.GUIDE_COMPOSITION] = composition.name }
    }
}

internal fun parseAspectRatio(name: String?): CameraAspectRatio =
    CameraAspectRatio.entries.firstOrNull { it.name == name } ?: CameraAspectRatio.RATIO_3_4

internal fun parseComposition(name: String?): Composition =
    Composition.entries.firstOrNull { it.name == name } ?: Composition.THIRDS
