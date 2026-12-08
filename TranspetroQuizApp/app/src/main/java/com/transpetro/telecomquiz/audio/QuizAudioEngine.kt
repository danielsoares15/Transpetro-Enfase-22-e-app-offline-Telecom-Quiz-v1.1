package com.transpetro.telecomquiz.audio

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class QuizAudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isTtsReady = MutableStateFlow(false)
    val isTtsReady: StateFlow<Boolean> = _isTtsReady.asStateFlow()

    private val _ttsStatusMessage = MutableStateFlow("Inicializando voz pt-BR offline...")
    val ttsStatusMessage: StateFlow<String> = _ttsStatusMessage.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var tts: TextToSpeech? = null
    private var toneGenerator: ToneGenerator? = null
    private var initAttemptGeneration = 0

    @Volatile
    private var speechRate: Float = 1.25f

    @Volatile
    private var activeUtteranceId: String? = null

    @Volatile
    private var activeOnDone: (() -> Unit)? = null

    private var activeFallbackRunnable: Runnable? = null

    init {
        initToneGenerator()
        initTextToSpeech()
    }

    private fun initToneGenerator() {
        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (_: RuntimeException) {
            null
        }
    }

    fun reinitializeIfNeeded() {
        if (_isTtsReady.value && tts != null) return
        _ttsStatusMessage.value = "Procurando motor de voz pt-BR..."
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        val generation = ++initAttemptGeneration
        shutdownTtsOnly()

        val installedEngines = findInstalledTtsEnginePackages()
        val candidates = buildEngineCandidateOrder(installedEngines)
        tryNextTtsCandidate(candidates, index = 0, generation = generation, sawMissingLanguage = false)
    }

    private fun findInstalledTtsEnginePackages(): List<String> {
        val intent = Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE)
        val services = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.queryIntentServices(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.queryIntentServices(intent, 0)
            }
        } catch (_: RuntimeException) {
            emptyList()
        }
        return services.mapNotNull { it.serviceInfo?.packageName }.distinct()
    }

    private fun buildEngineCandidateOrder(installed: List<String>): List<String?> {
        val ordered = mutableListOf<String?>(null) // null = system default engine
        val preferred = listOf("com.google.android.tts", "com.reecedunn.espeak", "com.redzoc.tts.espeak")
        for (pkg in preferred) {
            if (pkg in installed && pkg !in ordered) ordered.add(pkg)
        }
        for (pkg in installed) {
            if (pkg !in ordered) ordered.add(pkg)
        }
        return ordered
    }

    private fun tryNextTtsCandidate(
        candidates: List<String?>,
        index: Int,
        generation: Int,
        sawMissingLanguage: Boolean
    ) {
        if (generation != initAttemptGeneration) return

        if (index >= candidates.size) {
            _isTtsReady.value = false
            _ttsStatusMessage.value = when {
                candidates.size <= 1 -> "Sem motor TTS neste Android (instale Reconhecimento e Voz do Google ou eSpeak)"
                sawMissingLanguage -> "Motor TTS sem pacote de voz português (ative pt-BR nas Config. de Voz)"
                else -> "Motor TTS indisponível neste dispositivo"
            }
            return
        }

        val enginePackage = candidates[index]
        val holder = arrayOfNulls<TextToSpeech>(1)
        val listener = TextToSpeech.OnInitListener { status ->
            mainHandler.post {
                if (generation != initAttemptGeneration) {
                    try {
                        holder[0]?.shutdown()
                    } catch (_: RuntimeException) {
                    }
                    return@post
                }

                val instance = holder[0]
                if (status != TextToSpeech.SUCCESS || instance == null) {
                    try {
                        instance?.shutdown()
                    } catch (_: RuntimeException) {
                    }
                    tryNextTtsCandidate(candidates, index + 1, generation, sawMissingLanguage)
                    return@post
                }

                val selectedLocale = selectBestPortugueseLocale(instance)
                if (selectedLocale == null) {
                    try {
                        instance.shutdown()
                    } catch (_: RuntimeException) {
                    }
                    tryNextTtsCandidate(candidates, index + 1, generation, sawMissingLanguage = true)
                    return@post
                }

                configureReadyEngine(instance, selectedLocale)
                tts = instance
                _isTtsReady.value = true
                _ttsStatusMessage.value = if (selectedLocale.country.equals("BR", ignoreCase = true)) {
                    "Voz pt-BR offline pronta"
                } else {
                    "Voz português (${selectedLocale.language}) pronta"
                }
            }
        }

        val created = try {
            if (enginePackage == null) {
                TextToSpeech(appContext, listener)
            } else {
                TextToSpeech(appContext, listener, enginePackage)
            }
        } catch (_: RuntimeException) {
            null
        }
        holder[0] = created
        if (created == null) {
            tryNextTtsCandidate(candidates, index + 1, generation, sawMissingLanguage)
        }
    }

    private fun selectBestPortugueseLocale(engine: TextToSpeech): Locale? {
        val locales = listOf(Locale("pt", "BR"), Locale("pt", "PT"), Locale("pt"))
        for (locale in locales) {
            val res = try {
                engine.setLanguage(locale)
            } catch (_: RuntimeException) {
                TextToSpeech.LANG_NOT_SUPPORTED
            }
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return locale
            }
        }
        return null
    }

    private fun configureReadyEngine(engine: TextToSpeech, locale: Locale) {
        engine.language = locale
        engine.setSpeechRate(speechRate)
        engine.setPitch(1.02f)
        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == activeUtteranceId) {
                    mainHandler.post {
                        if (utteranceId == activeUtteranceId) {
                            _isSpeaking.value = true
                        }
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                handleUtteranceFinished(utteranceId, invokeCallback = true)
            }

            @Deprecated("Deprecated in API 21")
            override fun onError(utteranceId: String?) {
                handleUtteranceFinished(utteranceId, invokeCallback = true)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleUtteranceFinished(utteranceId, invokeCallback = true)
            }
        })
    }

    private fun handleUtteranceFinished(utteranceId: String?, invokeCallback: Boolean) {
        mainHandler.post {
            if (utteranceId != null && utteranceId == activeUtteranceId) {
                val callback = activeOnDone
                activeUtteranceId = null
                activeOnDone = null
                activeFallbackRunnable = null
                _isSpeaking.value = false
                if (invokeCallback) {
                    callback?.invoke()
                }
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.8f, 1.8f)
        try {
            tts?.setSpeechRate(speechRate)
        } catch (_: RuntimeException) {
        }
    }

    fun playFeedbackCue(isCorrect: Boolean, soundEnabled: Boolean, hapticEnabled: Boolean) {
        if (soundEnabled) {
            try {
                val tone = if (isCorrect) {
                    ToneGenerator.TONE_PROP_ACK
                } else {
                    ToneGenerator.TONE_PROP_NACK
                }
                val durationMs = if (isCorrect) 110 else 160
                toneGenerator?.startTone(tone, durationMs)
            } catch (_: RuntimeException) {
                // Ignore audio hardware failures
            }
        }
        if (hapticEnabled) {
            triggerHaptic(isCorrect)
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerHaptic(isCorrect: Boolean) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (isCorrect) {
                    vibrator.vibrate(VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0L, 45L, 45L, 55L), -1)
                    )
                }
            } else {
                vibrator.vibrate(if (isCorrect) 35L else 95L)
            }
        } catch (_: SecurityException) {
            // Ignore if vibration is blocked by system policy
        }
    }

    fun speak(text: String, silentFallbackMs: Long = 1400L, onDone: () -> Unit = {}) {
        cancelPendingFallback()
        val engine = tts
        if (!_isTtsReady.value || engine == null) {
            _isSpeaking.value = false
            if (silentFallbackMs <= 0L) {
                activeUtteranceId = null
                activeOnDone = null
                return
            }
            val token = UUID.randomUUID().toString()
            activeUtteranceId = token
            activeOnDone = onDone
            val runnable = Runnable {
                handleUtteranceFinished(token, invokeCallback = true)
            }
            activeFallbackRunnable = runnable
            mainHandler.postDelayed(runnable, silentFallbackMs)
            return
        }

        val utteranceId = UUID.randomUUID().toString()
        activeUtteranceId = utteranceId
        activeOnDone = onDone
        _isSpeaking.value = true

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        try {
            engine.setSpeechRate(speechRate)
            val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (result == TextToSpeech.ERROR) {
                handleUtteranceFinished(utteranceId, invokeCallback = true)
            }
        } catch (_: RuntimeException) {
            handleUtteranceFinished(utteranceId, invokeCallback = true)
        }
    }

    private fun cancelPendingFallback() {
        activeFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        activeFallbackRunnable = null
    }

    fun stopSpeaking() {
        cancelPendingFallback()
        activeUtteranceId = null
        activeOnDone = null
        _isSpeaking.value = false
        try {
            tts?.stop()
        } catch (_: RuntimeException) {
            // Ignore if TTS already shut down
        }
    }

    private fun shutdownTtsOnly() {
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (_: RuntimeException) {
            // Ignore
        }
        tts = null
    }

    fun shutdown() {
        initAttemptGeneration++
        shutdownTtsOnly()
        mainHandler.removeCallbacksAndMessages(null)
        try {
            toneGenerator?.release()
        } catch (_: RuntimeException) {
            // Ignore
        }
        toneGenerator = null
    }
}
