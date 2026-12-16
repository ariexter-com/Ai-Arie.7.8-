package com.example.tts

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice as AndroidTtsVoice
import android.util.Log
import com.example.R
import com.example.data.model.ArieVoiceProfile
import com.example.data.model.TtsLanguageMode
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

private const val TAG = "ArieTtsManager"
private const val MODEL_GEMINI_TTS = "gemini-3.1-flash-tts-preview"
private const val NEURAL_TTS_TIMEOUT_MS = 20_000L

data class TtsPlaybackState(
    val isReady: Boolean = false,
    val isSynthesizing: Boolean = false,
    val isSpeaking: Boolean = false,
    val isUsingNeuralVoice: Boolean = false,
    val activeUtteranceId: String? = null,
    val detectedLocaleTag: String = "id-ID",
    val errorMessage: String? = null
)

class ArieTtsManager(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var mediaPlayer: MediaPlayer? = null
    private var activeSpeakJob: Job? = null

    private val _state = MutableStateFlow(TtsPlaybackState())
    val state: StateFlow<TtsPlaybackState> = _state.asStateFlow()

    private val indonesianLocale = Locale("id", "ID")
    private val englishLocale = Locale.US

    private val indonesianHints = setOf(
        "yang", "dan", "untuk", "dengan", "ini", "itu", "pada", "dari",
        "akan", "bisa", "dapat", "membuat", "buat", "atau", "adalah",
        "dalam", "anda", "kamu", "saya", "sudah", "tidak", "jika",
        "cara", "langkah", "buka", "klik", "pilih", "tambahkan", "ubah",
        "suara", "tema", "bahasa", "skrip", "silakan", "halo", "selamat",
        "kode", "rencana", "agen", "selesai", "siap", "bagian", "berikut",
        "nah", "oke", "baik", "versi", "blender"
    )

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _state.value = _state.value.copy(
                        isSynthesizing = false,
                        isSpeaking = true,
                        isUsingNeuralVoice = false,
                        activeUtteranceId = utteranceId,
                        errorMessage = null
                    )
                }

                override fun onDone(utteranceId: String?) {
                    _state.value = _state.value.copy(
                        isSynthesizing = false,
                        isSpeaking = false,
                        activeUtteranceId = null
                    )
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _state.value = _state.value.copy(
                        isSynthesizing = false,
                        isSpeaking = false,
                        activeUtteranceId = null,
                        errorMessage = "TTS playback error"
                    )
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _state.value = _state.value.copy(
                        isSynthesizing = false,
                        isSpeaking = false,
                        activeUtteranceId = null,
                        errorMessage = "TTS playback error ($errorCode)"
                    )
                }
            })
            _state.value = _state.value.copy(isReady = true, errorMessage = null)
        } else {
            Log.e(TAG, "TextToSpeech initialization failed with status: $status")
            _state.value = _state.value.copy(
                isReady = false,
                errorMessage = "Local TTS engine unavailable"
            )
        }
    }

    fun speak(
        rawText: String,
        utteranceId: String = "arie_${System.currentTimeMillis()}",
        languageMode: TtsLanguageMode,
        voiceProfile: ArieVoiceProfile = ArieVoiceProfile.CHARON_WARM,
        useNeuralVoice: Boolean = true,
        speechRate: Float = 1.0f,
        pitch: Float = 0.94f
    ) {
        val cleanText = sanitizeForSpeech(rawText, languageMode)
        if (cleanText.isBlank()) return

        stop()

        val targetLocale = resolveLocale(cleanText, languageMode)
        val localeTag = targetLocale.toLanguageTag()

        if (useNeuralVoice && voiceProfile != ArieVoiceProfile.DEVICE_OFFLINE) {
            activeSpeakJob = scope.launch {
                _state.value = _state.value.copy(
                    isSynthesizing = true,
                    isSpeaking = false,
                    isUsingNeuralVoice = true,
                    activeUtteranceId = utteranceId,
                    detectedLocaleTag = localeTag,
                    errorMessage = null
                )

                val neuralSucceeded = tryPlayNeuralVoice(
                    cleanText = cleanText,
                    utteranceId = utteranceId,
                    voiceProfile = voiceProfile,
                    targetLocale = targetLocale
                )

                if (!neuralSucceeded) {
                    Log.w(TAG, "Falling back to enhanced local TextToSpeech for utterance=$utteranceId")
                    speakWithDeviceTts(cleanText, utteranceId, targetLocale, speechRate, pitch)
                }
            }
        } else {
            speakWithDeviceTts(cleanText, utteranceId, targetLocale, speechRate, pitch)
        }
    }

    fun playAvatarReferenceSample() {
        stop()
        try {
            val mp = MediaPlayer.create(appContext, R.raw.arie_voice_sample)
            if (mp == null) {
                Log.e(TAG, "Failed to create MediaPlayer for R.raw.arie_voice_sample")
                return
            }
            mediaPlayer = mp
            _state.value = _state.value.copy(
                isSynthesizing = false,
                isSpeaking = true,
                isUsingNeuralVoice = true,
                activeUtteranceId = "avatar_reference_sample",
                detectedLocaleTag = "id-ID",
                errorMessage = null
            )
            mp.setOnCompletionListener {
                releaseMediaPlayer()
                _state.value = _state.value.copy(
                    isSpeaking = false,
                    activeUtteranceId = null
                )
            }
            mp.setOnErrorListener { _, what, extra ->
                Log.e(TAG, "Reference sample MediaPlayer error what=$what extra=$extra")
                releaseMediaPlayer()
                _state.value = _state.value.copy(
                    isSpeaking = false,
                    activeUtteranceId = null
                )
                true
            }
            mp.start()
        } catch (e: Exception) {
            Log.e(TAG, "Error playing avatar reference sample", e)
            releaseMediaPlayer()
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun tryPlayNeuralVoice(
        cleanText: String,
        utteranceId: String,
        voiceProfile: ArieVoiceProfile,
        targetLocale: Locale
    ): Boolean {
        return try {
            // Pass natural conversational text directly so Gemini Neural TTS speaks warmly
            // without reading meta-instructions aloud or sounding robotic.
            val spokenSnippet = cleanText.take(1400)

            val audioPart: InlineDataPart? = withTimeout(NEURAL_TTS_TIMEOUT_MS) {
                val ttsModel = Firebase.ai.generativeModel(
                    modelName = MODEL_GEMINI_TTS,
                    generationConfig = generationConfig {
                        responseModalities = listOf(ResponseModality.AUDIO)
                        speechConfig = SpeechConfig(voice = Voice(voiceProfile.voiceName))
                    }
                )
                val response = ttsModel.generateContent(spokenSnippet)
                response.candidates.firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.firstOrNull()
            }

            if (audioPart == null || audioPart.inlineData.isEmpty()) {
                Log.w(TAG, "Gemini TTS returned no inline audio bytes")
                return false
            }

            val audioFile = withContext(Dispatchers.IO) {
                writePlayableAudioFile(audioPart.inlineData, audioPart.mimeType)
            }

            playAudioFile(audioFile, utteranceId, targetLocale.toLanguageTag())
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Neural TTS failed; falling back to local TTS", e)
            false
        }
    }

    private fun writePlayableAudioFile(bytes: ByteArray, mimeType: String): File {
        val dir = File(appContext.cacheDir, "arie_tts").apply { mkdirs() }
        val lowerMime = mimeType.lowercase()
        return when {
            lowerMime.contains("l16") || lowerMime.contains("pcm") -> {
                val sampleRate = Regex("rate=(\\d+)").find(lowerMime)
                    ?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24000
                val wavBytes = wrapPcmAsWav(bytes, sampleRate = sampleRate, channels = 1, bitsPerSample = 16)
                File(dir, "arie_neural.wav").apply { writeBytes(wavBytes) }
            }
            lowerMime.contains("wav") -> File(dir, "arie_neural.wav").apply { writeBytes(bytes) }
            lowerMime.contains("ogg") -> File(dir, "arie_neural.ogg").apply { writeBytes(bytes) }
            else -> File(dir, "arie_neural.mp3").apply { writeBytes(bytes) }
        }
    }

    private fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        return ByteArrayOutputStream(44 + dataSize).apply {
            write(header)
            write(pcmData)
        }.toByteArray()
    }

    private fun playAudioFile(file: File, utteranceId: String, localeTag: String) {
        releaseMediaPlayer()
        val mp = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            prepare()
        }
        mediaPlayer = mp
        _state.value = _state.value.copy(
            isSynthesizing = false,
            isSpeaking = true,
            isUsingNeuralVoice = true,
            activeUtteranceId = utteranceId,
            detectedLocaleTag = localeTag,
            errorMessage = null
        )
        mp.setOnCompletionListener {
            releaseMediaPlayer()
            _state.value = _state.value.copy(
                isSpeaking = false,
                activeUtteranceId = null
            )
        }
        mp.setOnErrorListener { _, what, extra ->
            Log.e(TAG, "Neural TTS MediaPlayer error what=$what extra=$extra")
            releaseMediaPlayer()
            _state.value = _state.value.copy(
                isSpeaking = false,
                activeUtteranceId = null
            )
            true
        }
        mp.start()
    }

    private fun speakWithDeviceTts(
        cleanText: String,
        utteranceId: String,
        targetLocale: Locale,
        speechRate: Float,
        pitch: Float
    ) {
        val engine = tts ?: return
        if (!_state.value.isReady) {
            Log.w(TAG, "Local TTS not ready yet")
            _state.value = _state.value.copy(isSynthesizing = false, isSpeaking = false)
            return
        }

        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "Locale ${targetLocale.toLanguageTag()} not supported, falling back to default")
            engine.language = Locale.getDefault()
        } else {
            selectBestNaturalVoice(engine, targetLocale)?.let { bestVoice ->
                engine.voice = bestVoice
            }
        }

        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
        engine.setPitch(pitch.coerceIn(0.6f, 1.5f))

        _state.value = _state.value.copy(
            isSynthesizing = false,
            isSpeaking = true,
            isUsingNeuralVoice = false,
            detectedLocaleTag = targetLocale.toLanguageTag(),
            activeUtteranceId = utteranceId
        )

        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun selectBestNaturalVoice(engine: TextToSpeech, targetLocale: Locale): AndroidTtsVoice? {
        return try {
            val matching = engine.voices
                ?.filter { v ->
                    v.locale.language.equals(targetLocale.language, ignoreCase = true) &&
                        AndroidTtsVoice.LATENCY_VERY_HIGH >= v.latency
                }
                .orEmpty()

            matching.maxByOrNull { v ->
                val name = v.name.lowercase()
                var score = v.quality
                if ("neural" in name || "wavenet" in name || "natural" in name || "studio" in name) score += 500
                if ("x-" in name || "language" in name) score += 50
                if (!v.isNetworkConnectionRequired) score += 100
                score
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not inspect local TTS voices", e)
            null
        }
    }

    fun stop() {
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        releaseMediaPlayer()
        tts?.stop()
        _state.value = _state.value.copy(
            isSynthesizing = false,
            isSpeaking = false,
            activeUtteranceId = null
        )
    }

    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
    }

    private fun resolveLocale(text: String, mode: TtsLanguageMode): Locale {
        return when (mode) {
            TtsLanguageMode.INDONESIAN -> indonesianLocale
            TtsLanguageMode.ENGLISH -> englishLocale
            TtsLanguageMode.AUTO -> {
                val words = text.lowercase()
                    .split(Regex("[^a-zA-Z]+"))
                    .filter { it.length >= 2 }
                val idMatches = words.count { it in indonesianHints }
                if (idMatches >= 2) indonesianLocale else englishLocale
            }
        }
    }

    private fun sanitizeForSpeech(rawText: String, mode: TtsLanguageMode): String {
        val codeReplacement = when (mode) {
            TtsLanguageMode.ENGLISH -> ", alright, the full code is ready in the card right below. "
            else -> ", nah, skrip lengkapnya sudah saya taruh rapi di kartu kode di bawah ya. "
        }
        val withoutFences = rawText.replace(Regex("```[\\s\\S]*?```"), codeReplacement)
        return withoutFences
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("(?m)^\\s*[-*•]+\\s+"), "")
            .replace(Regex("(?m)^\\s*\\d+\\.\\s+"), "")
            .replace(Regex("[*_#>~|]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3200)
    }
}
