package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeId
import com.example.data.model.ArieVoiceProfile
import com.example.data.model.TtsLanguageMode
import com.example.data.model.UiLanguage
import com.example.data.model.UserPreferences
import com.example.data.model.VoiceVisualizerStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "arie_ai_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val TTS_LANGUAGE = stringPreferencesKey("tts_language")
        val VOICE_VISUALIZER = stringPreferencesKey("voice_visualizer")
        val VOICE_PROFILE = stringPreferencesKey("voice_profile")
        val NEURAL_TTS = booleanPreferencesKey("neural_tts")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val DEEP_THINKING = booleanPreferencesKey("deep_thinking")
        val AGENT_MODE = booleanPreferencesKey("agent_mode")
        val ACTIVE_SKILL_ID = longPreferencesKey("active_skill_id")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val BACKUP_FOLDER_URI = stringPreferencesKey("backup_folder_uri")
        val BACKUP_FOLDER_LABEL = stringPreferencesKey("backup_folder_label")
        val CUSTOM_CUTSCENE_URI = stringPreferencesKey("custom_cutscene_uri")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeId = AppThemeId.fromId(prefs[Keys.THEME_ID] ?: AppThemeId.BLENDER_STUDIO.id),
            uiLanguage = UiLanguage.fromCode(prefs[Keys.UI_LANGUAGE] ?: UiLanguage.INDONESIAN.code),
            ttsLanguageMode = TtsLanguageMode.fromCode(prefs[Keys.TTS_LANGUAGE] ?: TtsLanguageMode.AUTO.code),
            voiceVisualizerStyle = VoiceVisualizerStyle.fromId(prefs[Keys.VOICE_VISUALIZER] ?: VoiceVisualizerStyle.WAVE_PULSE.id),
            voiceProfile = ArieVoiceProfile.fromId(prefs[Keys.VOICE_PROFILE] ?: ArieVoiceProfile.FENRIR_ANIME.id),
            neuralTtsEnabled = prefs[Keys.NEURAL_TTS] ?: true,
            ttsSpeechRate = prefs[Keys.TTS_RATE] ?: 1.0f,
            ttsPitch = prefs[Keys.TTS_PITCH] ?: 0.88f,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            deepThinkingEnabled = prefs[Keys.DEEP_THINKING] ?: true,
            agentModeEnabled = prefs[Keys.AGENT_MODE] ?: true,
            activeSkillId = prefs[Keys.ACTIVE_SKILL_ID] ?: 1L,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            backupFolderUri = prefs[Keys.BACKUP_FOLDER_URI] ?: "",
            backupFolderLabel = prefs[Keys.BACKUP_FOLDER_LABEL] ?: "",
            customCutsceneUri = prefs[Keys.CUSTOM_CUTSCENE_URI] ?: ""
        )
    }

    suspend fun setTheme(themeId: AppThemeId) {
        context.dataStore.edit { it[Keys.THEME_ID] = themeId.id }
    }

    suspend fun setUiLanguage(language: UiLanguage) {
        context.dataStore.edit { it[Keys.UI_LANGUAGE] = language.code }
    }

    suspend fun setTtsLanguageMode(mode: TtsLanguageMode) {
        context.dataStore.edit { it[Keys.TTS_LANGUAGE] = mode.code }
    }

    suspend fun setVoiceVisualizerStyle(style: VoiceVisualizerStyle) {
        context.dataStore.edit { it[Keys.VOICE_VISUALIZER] = style.id }
    }

    suspend fun setVoiceProfile(profile: ArieVoiceProfile) {
        context.dataStore.edit { it[Keys.VOICE_PROFILE] = profile.id }
    }

    suspend fun setNeuralTtsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NEURAL_TTS] = enabled }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setTtsPitch(pitch: Float) {
        context.dataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setDeepThinking(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEEP_THINKING] = enabled }
    }

    suspend fun setAgentMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AGENT_MODE] = enabled }
    }

    suspend fun setActiveSkillId(skillId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_SKILL_ID] = skillId }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setBackupFolder(uri: String, label: String) {
        context.dataStore.edit {
            it[Keys.BACKUP_FOLDER_URI] = uri
            it[Keys.BACKUP_FOLDER_LABEL] = label
        }
    }

    suspend fun setCustomCutsceneUri(uri: String) {
        context.dataStore.edit { it[Keys.CUSTOM_CUTSCENE_URI] = uri }
    }
}
