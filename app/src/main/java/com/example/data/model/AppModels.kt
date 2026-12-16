package com.example.data.model

enum class AppThemeId(
    val id: String,
    val titleEn: String,
    val titleId: String,
    val subtitleEn: String,
    val subtitleId: String,
    val isDark: Boolean
) {
    BLENDER_STUDIO(
        id = "blender_studio",
        titleEn = "Blender Studio",
        titleId = "Studio Blender",
        subtitleEn = "Charcoal viewport with Blender Orange & Cyan",
        subtitleId = "Viewport arang klasik dengan Oranye Blender & Sian",
        isDark = true
    ),
    CYBER_NEON(
        id = "cyber_neon",
        titleEn = "Cyber Neon",
        titleId = "Neon Siber",
        subtitleEn = "Obsidian night with electric cyan & violet",
        subtitleId = "Malam obsidian dengan aksen sian & ungu neon",
        isDark = true
    ),
    WARM_DAYLIGHT(
        id = "warm_daylight",
        titleEn = "Warm Daylight",
        titleId = "Siang Hangat",
        subtitleEn = "Crisp studio paper with terracotta & ink",
        subtitleId = "Kertas studio cerah dengan terakota & tinta gelap",
        isDark = false
    ),
    EMERALD_TERMINAL(
        id = "emerald_terminal",
        titleEn = "Emerald Code",
        titleId = "Kode Zamrud",
        subtitleEn = "Deep terminal green with amber highlights",
        subtitleId = "Terminal hijau gelap dengan sorotan kuning amber",
        isDark = true
    ),
    SUNSET_PLUM(
        id = "sunset_plum",
        titleEn = "Sunset Render",
        titleId = "Senja Render",
        subtitleEn = "Velvet plum studio with coral & warm gold",
        subtitleId = "Studio ungu beludru dengan koral & emas hangat",
        isDark = true
    );

    companion object {
        fun fromId(id: String): AppThemeId = entries.find { it.id == id } ?: BLENDER_STUDIO
    }
}

enum class UiLanguage(val code: String, val label: String) {
    INDONESIAN("id", "Indonesia"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String): UiLanguage = entries.find { it.code == code } ?: INDONESIAN
    }
}

enum class TtsLanguageMode(val code: String, val labelEn: String, val labelId: String) {
    AUTO("auto", "Auto Detect (EN / ID)", "Deteksi Otomatis (ID / EN)"),
    INDONESIAN("id-ID", "Bahasa Indonesia", "Bahasa Indonesia"),
    ENGLISH("en-US", "English (US)", "Bahasa Inggris (US)");

    companion object {
        fun fromCode(code: String): TtsLanguageMode = entries.find { it.code == code } ?: AUTO
    }
}

enum class VoiceVisualizerStyle(val id: String, val labelEn: String, val labelId: String) {
    WAVE_PULSE("wave", "Waveform Pulse", "Denyut Gelombang"),
    EQUALIZER("bars", "Studio Equalizer", "Ekualizer Studio"),
    MINIMAL_PILL("pill", "Minimal Pill", "Kapsul Minimal");

    companion object {
        fun fromId(id: String): VoiceVisualizerStyle = entries.find { it.id == id } ?: WAVE_PULSE
    }
}

enum class ForgeTargetType(
    val id: String,
    val extension: String,
    val labelEn: String,
    val labelId: String
) {
    BLENDER_ADDON("blender_py", ".py", "Blender Add-on", "Add-on Blender"),
    PYTHON_SCRIPT("python", ".py", "Python Script", "Skrip Python"),
    JAVA_CLASS("java", ".java", "Java Class", "Kelas Java");

    companion object {
        fun fromId(id: String): ForgeTargetType = entries.find { it.id == id } ?: BLENDER_ADDON
    }
}

enum class BlenderCategory(val id: String, val labelEn: String, val labelId: String) {
    MESH_MODELING("Mesh", "Mesh & Modeling", "Mesh & Modeling"),
    OBJECT_TOOLS("Object", "Object & Layout", "Objek & Tata Letak"),
    SHADER_NODES("Shader", "Shader & Material", "Shader & Material"),
    GEOMETRY_NODES("GeometryNodes", "Geometry Nodes", "Geometry Nodes"),
    RIGGING_ANIM("Rigging", "Rigging & Animation", "Rigging & Animasi"),
    IMPORT_EXPORT("Pipeline", "Import / Export", "Impor / Ekspor"),
    JAVA_BACKEND("Java Core", "Java OOP / CLI / API", "Java OOP / CLI / API"),
    PYTHON_AUTO("Python Auto", "Python Automation / AI", "Otomasi Python / AI");
}

enum class ArieVoiceProfile(
    val id: String,
    val voiceName: String,
    val labelEn: String,
    val labelId: String,
    val subtitleEn: String,
    val subtitleId: String
) {
    CHARON_WARM(
        id = "charon_warm",
        voiceName = "Charon",
        labelEn = "Arie Warm Male (Reference Style)",
        labelId = "Arie Pria Hangat (Mirip Contoh)",
        subtitleEn = "Natural, calm conversational male voice for ID & EN",
        subtitleId = "Suara pria natural, santai, & hangat untuk ID & EN"
    ),
    ORUS_STUDIO(
        id = "orus_studio",
        voiceName = "Orus",
        labelEn = "Arie Studio Deep",
        labelId = "Arie Studio Dalam",
        subtitleEn = "Steady, authoritative developer voice",
        subtitleId = "Suara pria studio yang tegas dan tenang"
    ),
    PUCK_FRIENDLY(
        id = "puck_friendly",
        voiceName = "Puck",
        labelEn = "Arie Upbeat Companion",
        labelId = "Arie Ramah Energik",
        subtitleEn = "Lively, expressive conversational tone",
        subtitleId = "Nada ceria dan ekspresif untuk diskusi cepat"
    ),
    AOEDE_CLEAR(
        id = "aoede_clear",
        voiceName = "Aoede",
        labelEn = "Arie Clear Female",
        labelId = "Arie Wanita Jernih",
        subtitleEn = "Articulate, bright studio narrator",
        subtitleId = "Suara narator wanita jernih dan artikulatif"
    ),
    DEVICE_OFFLINE(
        id = "device_offline",
        voiceName = "device",
        labelEn = "Device Offline TTS",
        labelId = "TTS Offline Perangkat",
        subtitleEn = "Instant local Android speech engine (no network)",
        subtitleId = "Mesin suara lokal Android instan tanpa internet"
    );

    companion object {
        fun fromId(id: String): ArieVoiceProfile = entries.find { it.id == id } ?: CHARON_WARM
    }
}

enum class AgentPhase {
    PLANNING,
    CODING,
    VERIFYING,
    COMPLETED
}

data class UserPreferences(
    val themeId: AppThemeId = AppThemeId.BLENDER_STUDIO,
    val uiLanguage: UiLanguage = UiLanguage.INDONESIAN,
    val ttsLanguageMode: TtsLanguageMode = TtsLanguageMode.AUTO,
    val voiceVisualizerStyle: VoiceVisualizerStyle = VoiceVisualizerStyle.WAVE_PULSE,
    val voiceProfile: ArieVoiceProfile = ArieVoiceProfile.CHARON_WARM,
    val neuralTtsEnabled: Boolean = true,
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 0.94f,
    val autoSpeakReplies: Boolean = true,
    val deepThinkingEnabled: Boolean = true,
    val agentModeEnabled: Boolean = true,
    val activeSkillId: Long = 1L
)

data class GeneratedAddonPackage(
    val title: String,
    val identifier: String,
    val targetType: ForgeTargetType,
    val category: String,
    val runtimeVersion: String,
    val fileName: String,
    val summary: String,
    val installSteps: List<String>,
    val sourceCode: String
)

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class AgentRunning(
        val phase: AgentPhase,
        val planPreview: String = "",
        val liveOutput: String = ""
    ) : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

sealed interface AddonForgeState {
    data object Idle : AddonForgeState
    data object Generating : AddonForgeState
    data class Success(val addon: GeneratedAddonPackage) : AddonForgeState
    data class Error(val message: String) : AddonForgeState
}
