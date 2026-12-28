package com.lisa.ai.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.lisa.ai.core.common.LanguagePref
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val isFemaleHint: Boolean
)

data class VoiceUiState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialTranscript: String = "",
    val lastFinalTranscript: String = "",
    val rmsLevel: Float = 0f,
    val ttsReady: Boolean = false,
    val speechAvailable: Boolean = false,
    val statusText: String = "Tap mic to talk to Lisa",
    val errorText: String? = null,
    val availableVoices: List<VoiceOption> = emptyList()
)

class LisaSpeechManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private var onFinalTranscript: ((String) -> Unit)? = null
    private var onSpeechComplete: (() -> Unit)? = null

    private val _state = MutableStateFlow(
        VoiceUiState(speechAvailable = SpeechRecognizer.isRecognitionAvailable(context))
    )
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var currentLanguage: LanguagePref = LanguagePref.AUTO
    private var currentVoiceName: String = ""
    private var currentRate: Float = 1.0f
    private var currentPitch: Float = 1.05f

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                val ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeaking = true, statusText = "Lisa is speaking...")
                        }

                        override fun onDone(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeaking = false, statusText = "Ready")
                            mainHandler.post { onSpeechComplete?.invoke() }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeaking = false, statusText = "Ready")
                        }
                    })
                    refreshVoices()
                    applyVoiceSettings(currentLanguage, currentVoiceName, currentRate, currentPitch)
                }
                _state.value = _state.value.copy(
                    ttsReady = ready,
                    statusText = if (ready) "Ready to talk" else "TTS engine unavailable on this device"
                )
            }
        }
    }

    fun refreshVoices() {
        val voices = tts?.voices.orEmpty()
            .filter { !it.isNetworkConnectionRequired || it.locale.language in listOf("en", "hi", "or") }
            .filter { it.locale.language in listOf("en", "hi", "or", "bn") }
            .map { v ->
                val lower = v.name.lowercase()
                val femaleHint = listOf("female", "sfg", "tpd", "iol", "iom", "hie", "hid", "en-in-x-enc", "hi-in-x-hia", "wavenet-a", "wavenet-d")
                    .any { lower.contains(it) }
                VoiceOption(
                    name = v.name,
                    displayLabel = "${v.locale.displayLanguage} (${v.locale.country}) • ${v.name.takeLast(14)}",
                    localeTag = v.locale.toLanguageTag(),
                    isFemaleHint = femaleHint
                )
            }
            .sortedWith(compareByDescending<VoiceOption> { it.isFemaleHint }.thenBy { it.localeTag })
            .take(40)
        _state.value = _state.value.copy(availableVoices = voices)
    }

    fun applyVoiceSettings(
        language: LanguagePref,
        voiceName: String,
        rate: Float,
        pitch: Float
    ) {
        currentLanguage = language
        currentVoiceName = voiceName
        currentRate = rate.coerceIn(0.5f, 1.8f)
        currentPitch = pitch.coerceIn(0.7f, 1.5f)
        val engine = tts ?: return
        engine.setSpeechRate(currentRate)
        engine.setPitch(currentPitch)

        val chosenVoice: Voice? = if (voiceName.isNotBlank()) {
            engine.voices?.firstOrNull { it.name == voiceName }
        } else {
            null
        }
        if (chosenVoice != null) {
            engine.voice = chosenVoice
        } else {
            val locale = when (language) {
                LanguagePref.HINDI -> Locale("hi", "IN")
                LanguagePref.ODIA -> Locale("or", "IN")
                LanguagePref.ENGLISH, LanguagePref.AUTO -> Locale("en", "IN")
            }
            val result = engine.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale("en", "IN"))
            }
        }
    }

    fun speak(text: String, onComplete: (() -> Unit)? = null) {
        val clean = sanitizeForSpeech(text)
        if (clean.isBlank()) return
        onSpeechComplete = onComplete
        stopListening()

        mainHandler.post {
            val engine = tts
            if (engine == null || !_state.value.ttsReady) {
                _state.value = _state.value.copy(errorText = "Text-to-Speech is not ready on this device.")
                return@post
            }
            // Auto-detect Devanagari / Odia script for smoother voice switching
            if (currentLanguage == LanguagePref.AUTO && currentVoiceName.isBlank()) {
                val hasDevanagari = clean.any { it in '\u0900'..'\u097F' }
                val hasOdia = clean.any { it in '\u0B00'..'\u0B7F' }
                val targetLocale = when {
                    hasDevanagari -> Locale("hi", "IN")
                    hasOdia -> Locale("or", "IN")
                    else -> Locale("en", "IN")
                }
                val res = engine.setLanguage(targetLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale("en", "IN"))
                }
            }
            val id = UUID.randomUUID().toString()
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            tts?.stop()
            _state.value = _state.value.copy(isSpeaking = false, statusText = "Stopped")
        }
    }

    fun startListening(language: LanguagePref = currentLanguage, onResult: (String) -> Unit) {
        onFinalTranscript = onResult
        stopSpeaking()

        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = _state.value.copy(
                    speechAvailable = false,
                    errorText = "Speech recognition service is not installed on this device."
                )
                return@post
            }
            runCatching {
                recognizer?.destroy()
                recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _state.value = _state.value.copy(
                                isListening = true,
                                partialTranscript = "",
                                errorText = null,
                                statusText = "Listening..."
                            )
                        }

                        override fun onBeginningOfSpeech() {
                            _state.value = _state.value.copy(statusText = "Hearing you...")
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                            _state.value = _state.value.copy(rmsLevel = normalized)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) = Unit

                        override fun onEndOfSpeech() {
                            _state.value = _state.value.copy(statusText = "Processing speech...", rmsLevel = 0f)
                        }

                        override fun onError(error: Int) {
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during speech recognition"
                                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — try again"
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected"
                                else -> "Speech error ($error)"
                            }
                            _state.value = _state.value.copy(
                                isListening = false,
                                rmsLevel = 0f,
                                statusText = "Tap mic to try again",
                                errorText = msg
                            )
                        }

                        override fun onResults(results: Bundle?) {
                            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull().orEmpty().trim()
                            _state.value = _state.value.copy(
                                isListening = false,
                                rmsLevel = 0f,
                                partialTranscript = "",
                                lastFinalTranscript = text,
                                statusText = if (text.isNotBlank()) "Heard: \"$text\"" else "Tap mic to speak"
                            )
                            if (text.isNotBlank()) {
                                onFinalTranscript?.invoke(text)
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull().orEmpty()
                            if (partial.isNotBlank()) {
                                _state.value = _state.value.copy(partialTranscript = partial)
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                recognizer?.startListening(intent)
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    isListening = false,
                    errorText = "Unable to start microphone: ${err.message}"
                )
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
            _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorText = null)
    }

    fun release() {
        mainHandler.post {
            runCatching { recognizer?.destroy() }
            recognizer = null
            runCatching { tts?.stop(); tts?.shutdown() }
            tts = null
        }
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("""```[\s\S]*?```"""), " Code block omitted. ")
            .replace(Regex("""[*_`#>~]"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(1500)
    }
}
