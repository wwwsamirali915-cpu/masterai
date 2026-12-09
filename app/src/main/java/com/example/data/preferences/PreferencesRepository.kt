package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.masterDataStore: DataStore<Preferences> by preferencesDataStore(name = "master_ai_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val PREFERRED_NAME = stringPreferencesKey("preferred_name")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val CREATOR_NAME = stringPreferencesKey("creator_name")
        val CREATOR_VILLAGE = stringPreferencesKey("creator_village")
        val CREATOR_DISTRICT = stringPreferencesKey("creator_district")
        val CREATOR_INSTAGRAM = stringPreferencesKey("creator_instagram")
    }

    val preferencesFlow: Flow<AssistantPreferences> = context.masterDataStore.data.map { prefs ->
        val langCode = prefs[Keys.PREFERRED_LANGUAGE] ?: AppLanguage.AUTO.code
        val genderName = prefs[Keys.VOICE_GENDER] ?: VoiceGender.FEMALE.name
        AssistantPreferences(
            preferredName = prefs[Keys.PREFERRED_NAME]?.ifBlank { "मालिक" } ?: "मालिक",
            preferredLanguage = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.AUTO,
            voiceGender = VoiceGender.entries.firstOrNull { it.name == genderName } ?: VoiceGender.FEMALE,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.8f),
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            creatorName = prefs[Keys.CREATOR_NAME]?.ifBlank { "MD समीर" } ?: "MD समीर",
            creatorVillage = prefs[Keys.CREATOR_VILLAGE]?.ifBlank { "सिरादे पट्टी" } ?: "सिरादे पट्टी",
            creatorDistrict = prefs[Keys.CREATOR_DISTRICT]?.ifBlank { "बिहार के सहरसा जिले" } ?: "बिहार के सहरसा जिले",
            creatorInstagram = prefs[Keys.CREATOR_INSTAGRAM]?.ifBlank { "Mister Sameer FFX" } ?: "Mister Sameer FFX"
        )
    }

    suspend fun updatePreferredName(name: String) {
        context.masterDataStore.edit { it[Keys.PREFERRED_NAME] = name.trim().ifEmpty { "मालिक" } }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        context.masterDataStore.edit { it[Keys.PREFERRED_LANGUAGE] = language.code }
    }

    suspend fun updateVoiceGender(gender: VoiceGender) {
        context.masterDataStore.edit { it[Keys.VOICE_GENDER] = gender.name }
    }

    suspend fun updateSpeechRate(rate: Float) {
        context.masterDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.8f) }
    }

    suspend fun updateWakeWordEnabled(enabled: Boolean) {
        context.masterDataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun updateAutoSpeak(enabled: Boolean) {
        context.masterDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun updateCreatorInfo(
        name: String,
        village: String,
        district: String,
        instagram: String
    ) {
        context.masterDataStore.edit {
            it[Keys.CREATOR_NAME] = name.trim().ifEmpty { "MD समीर" }
            it[Keys.CREATOR_VILLAGE] = village.trim().ifEmpty { "सिरादे पट्टी" }
            it[Keys.CREATOR_DISTRICT] = district.trim().ifEmpty { "बिहार के सहरसा जिले" }
            it[Keys.CREATOR_INSTAGRAM] = instagram.trim().ifEmpty { "Mister Sameer FFX" }
        }
    }
}
