package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ArieAiRepository
import com.example.data.local.ArieDatabase
import com.example.data.local.BlenderAddonEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.SkillEntity
import com.example.data.model.AddonForgeState
import com.example.data.model.AiStreamState
import com.example.data.model.AppThemeId
import com.example.data.model.BlenderCategory
import com.example.data.model.ForgeTargetType
import com.example.data.model.TtsLanguageMode
import com.example.data.model.UiLanguage
import com.example.data.model.UserPreferences
import com.example.data.model.VoiceVisualizerStyle
import com.example.tts.ArieTtsManager
import com.example.tts.TtsPlaybackState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "ArieViewModel"

class ArieViewModel(application: Application) : AndroidViewModel(application) {

    private val db = ArieDatabase.getInstance(application)
    private val skillDao = db.skillDao()
    private val addonDao = db.addonDao()
    private val chatDao = db.chatDao()
    private val prefsRepo = PreferencesRepository(application)
    private val aiRepo = ArieAiRepository()
    private val ttsManager = ArieTtsManager(application)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val skills: StateFlow<List<SkillEntity>> = skillDao.observeAllSkills()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSkill: StateFlow<SkillEntity?> = combine(skills, preferences) { list, prefs ->
        list.find { it.id == prefs.activeSkillId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val savedAddons: StateFlow<List<BlenderAddonEntity>> = addonDao.observeAllAddons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<ChatMessageEntity>> = chatDao.observeMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ttsState: StateFlow<TtsPlaybackState> = ttsManager.state

    private val _streamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val streamState: StateFlow<AiStreamState> = _streamState.asStateFlow()

    private val _forgeState = MutableStateFlow<AddonForgeState>(AddonForgeState.Idle)
    val forgeState: StateFlow<AddonForgeState> = _forgeState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            if (skillDao.getBuiltInCount() < ArieDatabase.defaultSkills.size) {
                skillDao.insertAll(ArieDatabase.defaultSkills)
            }
        }
    }

    fun sendChatMessage(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        val current = _streamState.value
        if (current is AiStreamState.Loading || current is AiStreamState.Streaming || current is AiStreamState.AgentRunning) {
            return
        }

        viewModelScope.launch {
            val currentPrefs = preferences.value
            val currentSkill = activeSkill.value ?: ArieDatabase.defaultSkills.first()
            val historySnapshot = chatDao.getRecentMessages(10).reversed()

            chatDao.insert(
                ChatMessageEntity(
                    role = "user",
                    text = trimmed,
                    skillName = currentSkill.name,
                    usedDeepThinking = currentPrefs.deepThinkingEnabled,
                    usedAgentMode = currentPrefs.agentModeEnabled
                )
            )

            _streamState.value = AiStreamState.Loading
            try {
                if (currentPrefs.agentModeEnabled) {
                    val result = aiRepo.runAutonomousAgent(
                        userGoal = trimmed,
                        historyEntities = historySnapshot,
                        skill = currentSkill,
                        uiLanguage = currentPrefs.uiLanguage,
                        deepThinkingEnabled = currentPrefs.deepThinkingEnabled,
                        onPhaseUpdate = { phase, plan, output ->
                            _streamState.value = AiStreamState.AgentRunning(
                                phase = phase,
                                planPreview = plan,
                                liveOutput = output
                            )
                        }
                    )

                    if (result.finalResponse.isNotBlank()) {
                        val insertedId = chatDao.insert(
                            ChatMessageEntity(
                                role = "model",
                                text = result.finalResponse,
                                skillName = currentSkill.name,
                                usedDeepThinking = currentPrefs.deepThinkingEnabled,
                                usedAgentMode = true,
                                agentPlanSummary = result.planSummary
                            )
                        )
                        _streamState.value = AiStreamState.Idle
                        if (currentPrefs.autoSpeakReplies) {
                            speakText(result.finalResponse, "msg_$insertedId")
                        }
                    } else {
                        _streamState.value = AiStreamState.Error(
                            if (currentPrefs.uiLanguage == UiLanguage.INDONESIAN) {
                                "Agen Arie.7.8 mengembalikan respons kosong."
                            } else {
                                "Arie.7.8 Agent returned an empty response."
                            }
                        )
                    }
                } else {
                    val reply = aiRepo.streamChatReply(
                        userMessage = trimmed,
                        historyEntities = historySnapshot,
                        skill = currentSkill,
                        uiLanguage = currentPrefs.uiLanguage,
                        deepThinkingEnabled = currentPrefs.deepThinkingEnabled,
                        onChunk = { accumulated ->
                            _streamState.value = AiStreamState.Streaming(accumulated)
                        }
                    )

                    if (reply.isNotBlank()) {
                        val insertedId = chatDao.insert(
                            ChatMessageEntity(
                                role = "model",
                                text = reply,
                                skillName = currentSkill.name,
                                usedDeepThinking = currentPrefs.deepThinkingEnabled,
                                usedAgentMode = false
                            )
                        )
                        _streamState.value = AiStreamState.Idle

                        if (currentPrefs.autoSpeakReplies) {
                            speakText(reply, "msg_$insertedId")
                        }
                    } else {
                        _streamState.value = AiStreamState.Error(
                            if (currentPrefs.uiLanguage == UiLanguage.INDONESIAN) {
                                "Arie.7.8 mengembalikan respons kosong."
                            } else {
                                "Arie.7.8 returned an empty response."
                            }
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out after fallback", e)
                _streamState.value = AiStreamState.Error(
                    if (currentPrefs.uiLanguage == UiLanguage.INDONESIAN) {
                        "Waktu permintaan habis. Coba nonaktifkan Mode Agen/Deep Think atau ulangi."
                    } else {
                        "Request timed out. Please retry or switch to Fast Mode."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _streamState.value = AiStreamState.Error(
                    e.localizedMessage ?: "AI generation failed."
                )
            }
        }
    }

    fun forgeArtifact(
        titleName: String,
        targetType: ForgeTargetType,
        category: BlenderCategory,
        runtimeVersion: String,
        goalDescription: String
    ) {
        if (titleName.isBlank() || goalDescription.isBlank()) return

        viewModelScope.launch {
            val currentPrefs = preferences.value
            val currentSkill = activeSkill.value ?: ArieDatabase.defaultSkills.first()
            _forgeState.value = AddonForgeState.Generating

            try {
                val pkg = aiRepo.forgeStructuredArtifact(
                    titleName = titleName.trim(),
                    targetType = targetType,
                    category = category,
                    runtimeVersion = runtimeVersion.trim().ifBlank { "4.2.0" },
                    goalDescription = goalDescription.trim(),
                    skill = currentSkill,
                    uiLanguage = currentPrefs.uiLanguage,
                    deepThinkingEnabled = currentPrefs.deepThinkingEnabled
                )

                if (pkg.sourceCode.isBlank()) {
                    _forgeState.value = AddonForgeState.Error(
                        if (currentPrefs.uiLanguage == UiLanguage.INDONESIAN) {
                            "Gagal menghasilkan kode sumber."
                        } else {
                            "Failed to generate source code."
                        }
                    )
                    return@launch
                }

                addonDao.insert(
                    BlenderAddonEntity(
                        title = pkg.title,
                        blIdname = pkg.identifier,
                        targetType = pkg.targetType.id,
                        fileName = pkg.fileName,
                        category = pkg.category,
                        blenderVersion = pkg.runtimeVersion,
                        summary = pkg.summary,
                        installSteps = pkg.installSteps.joinToString("\n"),
                        pythonCode = pkg.sourceCode,
                        skillUsed = currentSkill.name
                    )
                )

                _forgeState.value = AddonForgeState.Success(pkg)
                _toastEvents.emit(
                    if (currentPrefs.uiLanguage == UiLanguage.INDONESIAN) {
                        "'${pkg.fileName}' berhasil dibuat & disimpan ke Vault!"
                    } else {
                        "'${pkg.fileName}' created & saved to Vault!"
                    }
                )
                if (currentPrefs.autoSpeakReplies && pkg.summary.isNotBlank()) {
                    speakText(pkg.summary, "forge_${System.currentTimeMillis()}")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Forge timed out", e)
                _forgeState.value = AddonForgeState.Error(
                    if (currentPrefs.uiLanguage == UiLanguage.INDONESIAN) {
                        "Waktu pembuatan habis. Coba deskripsi yang lebih ringkas."
                    } else {
                        "Generation timed out. Try a more concise prompt."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Forge failed", e)
                _forgeState.value = AddonForgeState.Error(
                    e.localizedMessage ?: "Code generation failed."
                )
            }
        }
    }

    fun resetForgeState() {
        _forgeState.value = AddonForgeState.Idle
    }

    fun saveSnippetToVault(title: String, languageTag: String, sourceCode: String) {
        viewModelScope.launch {
            val prefs = preferences.first()
            val skill = activeSkill.value?.name ?: "Arie.7.8 Agent"
            val targetType = resolveTargetType(languageTag, sourceCode)
            val cleanTitle = title.ifBlank {
                when (targetType) {
                    ForgeTargetType.JAVA_CLASS -> "ArieJavaClass"
                    ForgeTargetType.BLENDER_ADDON -> "Arie Blender Add-on"
                    ForgeTargetType.PYTHON_SCRIPT -> "Arie Python Script"
                }
            }
            val fileName = deriveFileName(cleanTitle, targetType, sourceCode)

            addonDao.insert(
                BlenderAddonEntity(
                    title = cleanTitle,
                    blIdname = extractIdentifier(targetType, sourceCode),
                    targetType = targetType.id,
                    fileName = fileName,
                    category = when (targetType) {
                        ForgeTargetType.JAVA_CLASS -> "Java"
                        ForgeTargetType.BLENDER_ADDON -> "Blender Add-on"
                        ForgeTargetType.PYTHON_SCRIPT -> "Python"
                    },
                    blenderVersion = when (targetType) {
                        ForgeTargetType.JAVA_CLASS -> "Java 21"
                        ForgeTargetType.BLENDER_ADDON -> "4.2.0"
                        ForgeTargetType.PYTHON_SCRIPT -> "Python 3.12"
                    },
                    summary = if (prefs.uiLanguage == UiLanguage.INDONESIAN) {
                        "Disimpan dari Agen Arie.7.8 ($skill)"
                    } else {
                        "Saved from Arie.7.8 Agent ($skill)"
                    },
                    installSteps = when (targetType) {
                        ForgeTargetType.JAVA_CLASS -> if (prefs.uiLanguage == UiLanguage.INDONESIAN) {
                            "1. Ekspor sebagai $fileName\n2. Kompilasi dengan javac $fileName\n3. Jalankan dengan java"
                        } else {
                            "1. Export as $fileName\n2. Compile via javac $fileName\n3. Run with java"
                        }
                        ForgeTargetType.BLENDER_ADDON -> if (prefs.uiLanguage == UiLanguage.INDONESIAN) {
                            "1. Ekspor sebagai $fileName\n2. Buka Blender > Edit > Preferences > Add-ons\n3. Klik Install from Disk dan aktifkan add-on"
                        } else {
                            "1. Export as $fileName\n2. Open Blender > Edit > Preferences > Add-ons\n3. Click Install from Disk and enable the add-on"
                        }
                        ForgeTargetType.PYTHON_SCRIPT -> if (prefs.uiLanguage == UiLanguage.INDONESIAN) {
                            "1. Ekspor sebagai $fileName\n2. Jalankan dengan python3 $fileName"
                        } else {
                            "1. Export as $fileName\n2. Run with python3 $fileName"
                        }
                    },
                    pythonCode = sourceCode,
                    skillUsed = skill
                )
            )
            _toastEvents.emit(
                if (prefs.uiLanguage == UiLanguage.INDONESIAN) {
                    "$fileName disimpan ke Vault!"
                } else {
                    "$fileName saved to Vault!"
                }
            )
        }
    }

    fun deleteAddon(id: Long) {
        viewModelScope.launch { addonDao.deleteById(id) }
    }

    fun clearChat() {
        viewModelScope.launch {
            chatDao.clearAll()
            _streamState.value = AiStreamState.Idle
        }
    }

    fun selectSkill(skillId: Long) {
        viewModelScope.launch { prefsRepo.setActiveSkillId(skillId) }
    }

    fun saveCustomSkill(
        existingId: Long? = null,
        name: String,
        category: String,
        description: String,
        systemPrompt: String,
        preferredLanguage: String
    ) {
        if (name.isBlank() || systemPrompt.isBlank()) return
        viewModelScope.launch {
            val entity = SkillEntity(
                id = existingId ?: 0L,
                name = name.trim(),
                category = category.trim().ifBlank { "Custom" },
                descriptionEn = description.trim().ifBlank { systemPrompt.take(100) },
                descriptionId = description.trim().ifBlank { systemPrompt.take(100) },
                systemPrompt = systemPrompt.trim(),
                preferredLanguage = preferredLanguage,
                isBuiltIn = false
            )
            val newId = if (existingId != null && existingId > 0L) {
                skillDao.update(entity)
                existingId
            } else {
                skillDao.insert(entity)
            }
            prefsRepo.setActiveSkillId(newId)
        }
    }

    fun deleteCustomSkill(id: Long) {
        viewModelScope.launch {
            if (preferences.value.activeSkillId == id) {
                prefsRepo.setActiveSkillId(1L)
            }
            skillDao.deleteCustomSkill(id)
        }
    }

    fun setTheme(themeId: AppThemeId) {
        viewModelScope.launch { prefsRepo.setTheme(themeId) }
    }

    fun setUiLanguage(language: UiLanguage) {
        viewModelScope.launch { prefsRepo.setUiLanguage(language) }
    }

    fun setTtsLanguageMode(mode: TtsLanguageMode) {
        viewModelScope.launch { prefsRepo.setTtsLanguageMode(mode) }
    }

    fun setVoiceVisualizerStyle(style: VoiceVisualizerStyle) {
        viewModelScope.launch { prefsRepo.setVoiceVisualizerStyle(style) }
    }

    fun setVoiceProfile(profile: com.example.data.model.ArieVoiceProfile) {
        viewModelScope.launch { prefsRepo.setVoiceProfile(profile) }
    }

    fun setNeuralTtsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNeuralTtsEnabled(enabled) }
    }

    fun setTtsSpeechRate(rate: Float) {
        viewModelScope.launch { prefsRepo.setTtsSpeechRate(rate) }
    }

    fun setTtsPitch(pitch: Float) {
        viewModelScope.launch { prefsRepo.setTtsPitch(pitch) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoSpeak(enabled) }
    }

    fun setDeepThinking(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDeepThinking(enabled) }
    }

    fun setAgentMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAgentMode(enabled) }
    }

    fun speakText(text: String, utteranceId: String = "arie_${System.currentTimeMillis()}") {
        val prefs = preferences.value
        ttsManager.speak(
            rawText = text,
            utteranceId = utteranceId,
            languageMode = prefs.ttsLanguageMode,
            voiceProfile = prefs.voiceProfile,
            useNeuralVoice = prefs.neuralTtsEnabled,
            speechRate = prefs.ttsSpeechRate,
            pitch = prefs.ttsPitch
        )
    }

    fun speakWithExplicitLocale(text: String, mode: TtsLanguageMode) {
        val prefs = preferences.value
        ttsManager.speak(
            rawText = text,
            utteranceId = "sample_${System.currentTimeMillis()}",
            languageMode = mode,
            voiceProfile = prefs.voiceProfile,
            useNeuralVoice = prefs.neuralTtsEnabled,
            speechRate = prefs.ttsSpeechRate,
            pitch = prefs.ttsPitch
        )
    }

    fun playAvatarReferenceSample() {
        ttsManager.playAvatarReferenceSample()
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun buildExportCodeIntent(title: String, languageOrFileName: String, sourceCode: String): Intent {
        val context = getApplication<Application>()
        val targetType = resolveTargetType(languageOrFileName, sourceCode)
        val fileName = if (languageOrFileName.endsWith(".py") || languageOrFileName.endsWith(".java")) {
            languageOrFileName
        } else {
            deriveFileName(title, targetType, sourceCode)
        }

        val exportDir = File(context.cacheDir, "addons").apply { mkdirs() }
        val file = File(exportDir, fileName)
        file.writeText(sourceCode)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val mime = if (fileName.endsWith(".java")) "text/x-java-source" else "text/x-python"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            putExtra(Intent.EXTRA_TEXT, sourceCode)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Export $fileName")
    }

    private fun resolveTargetType(languageTag: String, code: String): ForgeTargetType {
        val tag = languageTag.lowercase()
        return when {
            tag.contains("java") -> ForgeTargetType.JAVA_CLASS
            "bl_info" in code || "import bpy" in code -> ForgeTargetType.BLENDER_ADDON
            else -> ForgeTargetType.PYTHON_SCRIPT
        }
    }

    private fun deriveFileName(title: String, targetType: ForgeTargetType, code: String): String {
        if (targetType == ForgeTargetType.JAVA_CLASS) {
            val classMatch = Regex("public\\s+(?:class|interface|record|enum)\\s+([A-Za-z_][A-Za-z0-9_]*)").find(code)
            val className = classMatch?.groupValues?.getOrNull(1)
                ?: title.replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "ArieJavaTool" }
            return "$className.java"
        }
        val safe = title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "arie_script" }
        return "$safe.py"
    }

    private fun extractIdentifier(targetType: ForgeTargetType, code: String): String {
        if (targetType == ForgeTargetType.JAVA_CLASS) {
            val classMatch = Regex("public\\s+(?:class|interface|record|enum)\\s+([A-Za-z_][A-Za-z0-9_]*)").find(code)
            return classMatch?.groupValues?.getOrNull(1) ?: "ArieJavaClass"
        }
        val match = Regex("bl_idname\\s*=\\s*[\"']([^\"']+)[\"']").find(code)
        return match?.groupValues?.getOrNull(1) ?: "arie.python.script"
    }

    override fun onCleared() {
        ttsManager.shutdown()
        super.onCleared()
    }
}
