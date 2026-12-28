package com.lisa.ai.core.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lisa.ai.core.common.LanguagePref
import com.lisa.ai.core.common.LisaSettings
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.core.common.SecurityLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.lisaDataStore: DataStore<Preferences> by preferencesDataStore(name = "lisa_settings")

/**
 * Manages user preferences in DataStore and encrypts sensitive credentials
 * (Gemini API key & Voice Guardian PIN hash) using Android Keystore AES-256-GCM.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_gemini_api_key")
        val ENCRYPTED_PIN_HASH = stringPreferencesKey("encrypted_pin_hash")
        val SELECTED_MODEL = stringPreferencesKey("selected_model")
        val DEFAULT_PERSONALITY = stringPreferencesKey("default_personality")
        val AUTO_SWITCH = booleanPreferencesKey("auto_switch_personality")
        val LANGUAGE = stringPreferencesKey("language_pref")
        val NICKNAME = stringPreferencesKey("user_nickname")
        val CUSTOM_PROMPT = stringPreferencesKey("custom_system_prompt")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val MAX_TOKENS = intPreferencesKey("max_output_tokens")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val VOICE_NAME = stringPreferencesKey("voice_name")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice")
        val BG_NOTIFICATIONS = booleanPreferencesKey("bg_notifications")
        val SECURITY_LEVEL = stringPreferencesKey("security_level")
        val VOICE_PROFILE_LABEL = stringPreferencesKey("voice_profile_label")
    }

    val settingsFlow: Flow<LisaSettings> = context.lisaDataStore.data.map { prefs ->
        val rawModel = prefs[Keys.SELECTED_MODEL] ?: LisaSettings.DEFAULT_GEMINI_MODEL
        val migratedModel = if (rawModel.removePrefix("models/") in LisaSettings.LEGACY_DEPRECATED_MODELS) {
            LisaSettings.DEFAULT_GEMINI_MODEL
        } else {
            rawModel
        }
        LisaSettings(
            selectedModel = migratedModel,
            defaultPersonality = PersonalityMode.fromId(prefs[Keys.DEFAULT_PERSONALITY]),
            autoSwitchPersonality = prefs[Keys.AUTO_SWITCH] ?: true,
            language = LanguagePref.fromCode(prefs[Keys.LANGUAGE]),
            nickname = prefs[Keys.NICKNAME] ?: "Jaan",
            customSystemPrompt = prefs[Keys.CUSTOM_PROMPT] ?: "",
            temperature = (prefs[Keys.TEMPERATURE] ?: 0.7f).coerceIn(0.0f, 1.5f),
            maxOutputTokens = (prefs[Keys.MAX_TOKENS] ?: 1024).coerceIn(256, 4096),
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            voiceName = prefs[Keys.VOICE_NAME] ?: "",
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 1.8f),
            speechPitch = (prefs[Keys.SPEECH_PITCH] ?: 1.05f).coerceIn(0.7f, 1.5f),
            continuousVoiceMode = prefs[Keys.CONTINUOUS_VOICE] ?: false,
            backgroundNotificationsEnabled = prefs[Keys.BG_NOTIFICATIONS] ?: true,
            securityLevel = SecurityLevel.fromId(prefs[Keys.SECURITY_LEVEL]),
            voiceProfileLabel = prefs[Keys.VOICE_PROFILE_LABEL] ?: "",
            hasApiKey = !prefs[Keys.ENCRYPTED_API_KEY].isNullOrBlank(),
            hasPin = !prefs[Keys.ENCRYPTED_PIN_HASH].isNullOrBlank()
        )
    }

    suspend fun getSettings(): LisaSettings = settingsFlow.first()

    suspend fun saveApiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        val encrypted = if (trimmed.isEmpty()) "" else KeystoreCipher.encrypt(trimmed)
        context.lisaDataStore.edit { prefs ->
            if (encrypted.isEmpty()) prefs.remove(Keys.ENCRYPTED_API_KEY)
            else prefs[Keys.ENCRYPTED_API_KEY] = encrypted
        }
    }

    suspend fun getDecryptedApiKey(): String {
        val encrypted = context.lisaDataStore.data.first()[Keys.ENCRYPTED_API_KEY].orEmpty()
        return if (encrypted.isBlank()) "" else KeystoreCipher.decrypt(encrypted)
    }

    suspend fun savePin(rawPin: String) {
        val hashed = PinHasher.hashPin(rawPin)
        val encrypted = KeystoreCipher.encrypt(hashed)
        context.lisaDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_PIN_HASH] = encrypted
        }
    }

    suspend fun clearPin() {
        context.lisaDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_PIN_HASH)
        }
    }

    suspend fun verifyPin(rawPin: String): Boolean {
        val encrypted = context.lisaDataStore.data.first()[Keys.ENCRYPTED_PIN_HASH].orEmpty()
        if (encrypted.isBlank()) return false
        val storedHash = KeystoreCipher.decrypt(encrypted)
        return PinHasher.verifyPin(rawPin, storedHash)
    }

    suspend fun updateSelectedModel(modelId: String) {
        context.lisaDataStore.edit { it[Keys.SELECTED_MODEL] = modelId.trim() }
    }

    suspend fun updateDefaultPersonality(mode: PersonalityMode) {
        context.lisaDataStore.edit { it[Keys.DEFAULT_PERSONALITY] = mode.id }
    }

    suspend fun updateAutoSwitch(enabled: Boolean) {
        context.lisaDataStore.edit { it[Keys.AUTO_SWITCH] = enabled }
    }

    suspend fun updateLanguage(language: LanguagePref) {
        context.lisaDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun updateNickname(nickname: String) {
        context.lisaDataStore.edit { it[Keys.NICKNAME] = nickname.trim().ifEmpty { "Friend" } }
    }

    suspend fun updateCustomSystemPrompt(prompt: String) {
        context.lisaDataStore.edit { it[Keys.CUSTOM_PROMPT] = prompt.trim() }
    }

    suspend fun updateModelParams(temperature: Float, maxTokens: Int) {
        context.lisaDataStore.edit {
            it[Keys.TEMPERATURE] = temperature.coerceIn(0.0f, 1.5f)
            it[Keys.MAX_TOKENS] = maxTokens.coerceIn(256, 4096)
        }
    }

    suspend fun updateMemoryEnabled(enabled: Boolean) {
        context.lisaDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun updateVoiceSettings(voiceName: String, rate: Float, pitch: Float, continuous: Boolean) {
        context.lisaDataStore.edit {
            it[Keys.VOICE_NAME] = voiceName
            it[Keys.SPEECH_RATE] = rate.coerceIn(0.5f, 1.8f)
            it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.7f, 1.5f)
            it[Keys.CONTINUOUS_VOICE] = continuous
        }
    }

    suspend fun updateSecurityLevel(level: SecurityLevel) {
        context.lisaDataStore.edit { it[Keys.SECURITY_LEVEL] = level.id }
    }

    suspend fun updateVoiceProfileLabel(label: String) {
        context.lisaDataStore.edit { it[Keys.VOICE_PROFILE_LABEL] = label.trim() }
    }

    suspend fun updateBackgroundNotifications(enabled: Boolean) {
        context.lisaDataStore.edit { it[Keys.BG_NOTIFICATIONS] = enabled }
    }
}
