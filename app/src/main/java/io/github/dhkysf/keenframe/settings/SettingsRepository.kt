package io.github.dhkysf.keenframe.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.dhkysf.keenframe.camera.CameraAspectRatio
import io.github.dhkysf.keenframe.core.guide.Composition
import io.github.dhkysf.keenframe.core.scan.ModelChoice
import io.github.dhkysf.keenframe.core.scan.ScanProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore by preferencesDataStore(name = "keenframe_settings")

data class AppSettings(
    val mirrorFrontCamera: Boolean = true,
    val glassBlurEnabled: Boolean = true,
    val aspectRatio: CameraAspectRatio = CameraAspectRatio.RATIO_3_4,
    val gridEnabled: Boolean = true,
    val levelEnabled: Boolean = true,
    val exposureHintsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val subjectGuideEnabled: Boolean = true,
    val composition: Composition = Composition.THIRDS,
    val scanProvider: ScanProvider = ScanProvider.GEMINI,
    val scanModelChoices: Map<ScanProvider, ModelChoice> = emptyMap(),
    val scanCustomModelIds: Map<ScanProvider, String> = emptyMap(),
    val scanPrivacyAcceptedProviders: Set<ScanProvider> = emptySet(),
    val onboardingDone: Boolean = false
) {
    val scanModelChoice: ModelChoice
        get() = scanModelChoices[scanProvider] ?: ModelChoice.FAST

    val scanCustomModelId: String
        get() = scanCustomModelIds[scanProvider].orEmpty()

    val scanPrivacyAccepted: Boolean
        get() = scanProvider in scanPrivacyAcceptedProviders
}

class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val MIRROR_FRONT_CAMERA = booleanPreferencesKey("mirror_front_camera")
        val GLASS_BLUR = booleanPreferencesKey("glass_blur")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val GUIDE_GRID = booleanPreferencesKey("guide_grid")
        val GUIDE_LEVEL = booleanPreferencesKey("guide_level")
        val GUIDE_EXPOSURE = booleanPreferencesKey("guide_exposure")
        val GUIDE_HAPTICS = booleanPreferencesKey("guide_haptics")
        val GUIDE_SUBJECT = booleanPreferencesKey("guide_subject")
        val GUIDE_COMPOSITION = stringPreferencesKey("guide_composition")
        val SCAN_PROVIDER = stringPreferencesKey("scan_provider")
        val SCAN_MODEL_CHOICE = stringPreferencesKey("scan_model_choice")
        val SCAN_CUSTOM_MODEL_ID = stringPreferencesKey("scan_custom_model_id")
        val SCAN_PRIVACY_ACCEPTED = booleanPreferencesKey("scan_privacy_accepted")
        val SCAN_PRIVACY_ACCEPTED_PROVIDERS = stringSetPreferencesKey("scan_privacy_accepted_providers")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")

        fun modelChoiceKey(provider: ScanProvider): Preferences.Key<String> =
            if (provider == ScanProvider.GEMINI) SCAN_MODEL_CHOICE
            else stringPreferencesKey("scan_model_choice_${provider.name}")

        fun customModelIdKey(provider: ScanProvider): Preferences.Key<String> =
            if (provider == ScanProvider.GEMINI) SCAN_CUSTOM_MODEL_ID
            else stringPreferencesKey("scan_custom_model_id_${provider.name}")
    }

    private val preferences: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val settings: Flow<AppSettings> = preferences.map { prefs ->
        AppSettings(
            mirrorFrontCamera = prefs[Keys.MIRROR_FRONT_CAMERA] ?: true,
            glassBlurEnabled = prefs[Keys.GLASS_BLUR] ?: true,
            aspectRatio = parseAspectRatio(prefs[Keys.ASPECT_RATIO]),
            gridEnabled = prefs[Keys.GUIDE_GRID] ?: true,
            levelEnabled = prefs[Keys.GUIDE_LEVEL] ?: true,
            exposureHintsEnabled = prefs[Keys.GUIDE_EXPOSURE] ?: true,
            hapticsEnabled = prefs[Keys.GUIDE_HAPTICS] ?: true,
            subjectGuideEnabled = prefs[Keys.GUIDE_SUBJECT] ?: true,
            composition = parseComposition(prefs[Keys.GUIDE_COMPOSITION]),
            scanProvider = parseScanProvider(prefs[Keys.SCAN_PROVIDER]),
            scanModelChoices = ScanProvider.entries.associateWith { provider ->
                parseModelChoice(prefs[Keys.modelChoiceKey(provider)])
            },
            scanCustomModelIds = ScanProvider.entries.associateWith { provider ->
                prefs[Keys.customModelIdKey(provider)].orEmpty()
            },
            scanPrivacyAcceptedProviders = buildSet {
                if (prefs[Keys.SCAN_PRIVACY_ACCEPTED] == true) add(ScanProvider.GEMINI)
                prefs[Keys.SCAN_PRIVACY_ACCEPTED_PROVIDERS]?.forEach { name ->
                    ScanProvider.entries.firstOrNull { it.name == name }?.let(::add)
                }
            },
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false
        )
    }

    suspend fun setMirrorFrontCamera(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.MIRROR_FRONT_CAMERA] = enabled }
    }

    suspend fun setGlassBlurEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.GLASS_BLUR] = enabled }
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

    suspend fun setScanProvider(provider: ScanProvider) {
        dataStore.edit { prefs -> prefs[Keys.SCAN_PROVIDER] = provider.name }
    }

    suspend fun setScanModelChoice(provider: ScanProvider, choice: ModelChoice) {
        dataStore.edit { prefs -> prefs[Keys.modelChoiceKey(provider)] = choice.name }
    }

    suspend fun setScanCustomModelId(provider: ScanProvider, modelId: String) {
        dataStore.edit { prefs -> prefs[Keys.customModelIdKey(provider)] = modelId }
    }

    suspend fun setScanPrivacyAccepted(provider: ScanProvider, accepted: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.SCAN_PRIVACY_ACCEPTED_PROVIDERS].orEmpty().toMutableSet()
            if (accepted) current.add(provider.name) else current.remove(provider.name)
            prefs[Keys.SCAN_PRIVACY_ACCEPTED_PROVIDERS] = current
            if (provider == ScanProvider.GEMINI) {
                prefs[Keys.SCAN_PRIVACY_ACCEPTED] = accepted
            }
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.ONBOARDING_DONE] = done }
    }
}

internal fun parseAspectRatio(name: String?): CameraAspectRatio =
    CameraAspectRatio.entries.firstOrNull { it.name == name } ?: CameraAspectRatio.RATIO_3_4

internal fun parseComposition(name: String?): Composition =
    Composition.entries.firstOrNull { it.name == name } ?: Composition.THIRDS

internal fun parseModelChoice(name: String?): ModelChoice =
    ModelChoice.entries.firstOrNull { it.name == name } ?: ModelChoice.FAST

internal fun parseScanProvider(name: String?): ScanProvider =
    ScanProvider.entries.firstOrNull { it.name == name } ?: ScanProvider.GEMINI
