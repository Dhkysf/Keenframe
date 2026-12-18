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
import io.github.dhkysf.keenframe.core.scan.ModelChoice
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
    val composition: Composition = Composition.THIRDS,
    val scanModelChoice: ModelChoice = ModelChoice.FAST,
    val scanCustomModelId: String = "",
    val scanPrivacyAccepted: Boolean = false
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
        val SCAN_MODEL_CHOICE = stringPreferencesKey("scan_model_choice")
        val SCAN_CUSTOM_MODEL_ID = stringPreferencesKey("scan_custom_model_id")
        val SCAN_PRIVACY_ACCEPTED = booleanPreferencesKey("scan_privacy_accepted")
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
            composition = parseComposition(prefs[Keys.GUIDE_COMPOSITION]),
            scanModelChoice = parseModelChoice(prefs[Keys.SCAN_MODEL_CHOICE]),
            scanCustomModelId = prefs[Keys.SCAN_CUSTOM_MODEL_ID].orEmpty(),
            scanPrivacyAccepted = prefs[Keys.SCAN_PRIVACY_ACCEPTED] ?: false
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

    suspend fun setScanModelChoice(choice: ModelChoice) {
        dataStore.edit { prefs -> prefs[Keys.SCAN_MODEL_CHOICE] = choice.name }
    }

    suspend fun setScanCustomModelId(modelId: String) {
        dataStore.edit { prefs -> prefs[Keys.SCAN_CUSTOM_MODEL_ID] = modelId }
    }

    suspend fun setScanPrivacyAccepted(accepted: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.SCAN_PRIVACY_ACCEPTED] = accepted }
    }
}

internal fun parseAspectRatio(name: String?): CameraAspectRatio =
    CameraAspectRatio.entries.firstOrNull { it.name == name } ?: CameraAspectRatio.RATIO_3_4

internal fun parseComposition(name: String?): Composition =
    Composition.entries.firstOrNull { it.name == name } ?: Composition.THIRDS

internal fun parseModelChoice(name: String?): ModelChoice =
    ModelChoice.entries.firstOrNull { it.name == name } ?: ModelChoice.FAST
