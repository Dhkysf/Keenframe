package io.github.dhkysf.keenframe.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.dhkysf.keenframe.camera.CameraAspectRatio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore by preferencesDataStore(name = "keenframe_settings")

class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val MIRROR_FRONT_CAMERA = booleanPreferencesKey("mirror_front_camera")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
    }

    private val preferences: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val mirrorFrontCamera: Flow<Boolean> = preferences.map { prefs ->
        prefs[Keys.MIRROR_FRONT_CAMERA] ?: true
    }

    val aspectRatio: Flow<CameraAspectRatio> = preferences.map { prefs ->
        parseAspectRatio(prefs[Keys.ASPECT_RATIO])
    }

    suspend fun setMirrorFrontCamera(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.MIRROR_FRONT_CAMERA] = enabled }
    }

    suspend fun setAspectRatio(ratio: CameraAspectRatio) {
        dataStore.edit { prefs -> prefs[Keys.ASPECT_RATIO] = ratio.name }
    }
}

internal fun parseAspectRatio(name: String?): CameraAspectRatio =
    CameraAspectRatio.entries.firstOrNull { it.name == name } ?: CameraAspectRatio.RATIO_3_4
