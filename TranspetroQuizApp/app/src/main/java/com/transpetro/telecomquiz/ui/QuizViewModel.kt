package com.transpetro.telecomquiz.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.transpetro.telecomquiz.audio.QuizAudioEngine
import com.transpetro.telecomquiz.data.QuestionRepository
import com.transpetro.telecomquiz.model.AnswerRecord
import com.transpetro.telecomquiz.model.Question
import com.transpetro.telecomquiz.model.QuestionSpeechFormatter
import com.transpetro.telecomquiz.model.QuizSessionMode
import com.transpetro.telecomquiz.model.QuizStatsCalculator
import com.transpetro.telecomquiz.model.TimerPace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    HOME,
    QUIZ,
    SUMMARY
}

enum class ListenStage {
    NONE,
    READING_QUESTION,
    PREPARING_ANSWER,
    READING_ANSWER
}

data class QuizUiState(
    val screen: AppScreen = AppScreen.HOME,
    val allQuestions: List<Question> = emptyList(),
    val availableAreas: List<String> = emptyList(),
    val selectedAreaFilter: String? = null,
    val sessionMode: QuizSessionMode = QuizSessionMode.FULL_40,
    val sessionQuestions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isRevealed: Boolean = false,
    val records: List<AnswerRecord> = emptyList(),
    val timerPace: TimerPace = TimerPace.FAST_2X_4H_IN_2H,
    val currentQuestionElapsedSec: Int = 0,
    val remainingQuestionSec: Int = TimerPace.FAST_2X_4H_IN_2H.secondsPerQuestion,
    val speechRate: Float = 1.25f,
    val voiceEnabled: Boolean = true,
    val readQuestionAloud: Boolean = true,
    val soundEnabled: Boolean = true,
    val autoAdvance: Boolean = true,
    val showTimer: Boolean = true,
    val shuffleQuestions: Boolean = false,
    val listenStage: ListenStage = ListenStage.NONE,
    val isListenPaused: Boolean = false,
    val isTtsReady: Boolean = false,
    val ttsStatusMessage: String = "Inicializando voz pt-BR offline...",
    val isSpeaking: Boolean = false,
    val loadError: String? = null
) {
    val currentQuestion: Question?
        get() = sessionQuestions.getOrNull(currentIndex)

    val isTimeout: Boolean
        get() = isRevealed && selectedOptionIndex == -1

    val isPassiveAudioMode: Boolean
        get() = sessionMode.isPassiveAudio

    val spokenFeedbackText: String?
        get() {
            val q = currentQuestion ?: return null
            if (isPassiveAudioMode) {
                return if (isRevealed) QuestionSpeechFormatter.formatPassiveAnswerAndExplanation(q) else null
            }
            val selected = selectedOptionIndex ?: return null
            return when {
                selected == q.correta -> q.audioAcerto
                selected == -1 -> "Tempo esgotado! ${q.audioErro.removePrefix("Opa, ").replaceFirstChar { it.uppercase() }}"
                else -> q.audioErro
            }
        }
}

class QuizViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = QuestionRepository(application)
    private val audioEngine = QuizAudioEngine(application)

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var listenStepJob: Job? = null
    private var questionStartedAtMs: Long = 0L
    private var sequenceToken: Long = 0L

    init {
        observeAudioState()
        loadQuestions()
    }

    private fun observeAudioState() {
        viewModelScope.launch {
            audioEngine.isTtsReady.collect { ready ->
                _uiState.update { it.copy(isTtsReady = ready) }
            }
        }
        viewModelScope.launch {
            audioEngine.ttsStatusMessage.collect { msg ->
                _uiState.update { it.copy(ttsStatusMessage = msg) }
            }
        }
        viewModelScope.launch {
            audioEngine.isSpeaking.collect { speaking ->
                _uiState.update { it.copy(isSpeaking = speaking) }
            }
        }
    }

    private fun loadQuestions() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val list = repository.loadQuestions()
                val areas = list.map { it.area }.distinct().sorted()
                _uiState.update {
                    it.copy(
                        allQuestions = list,
                        availableAreas = areas,
                        loadError = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(loadError = "Erro ao carregar questões: ${e.message}")
                }
            }
        }
    }

    fun retryTtsInit() {
        audioEngine.reinitializeIfNeeded()
    }

    fun setAreaFilter(area: String?) {
        _uiState.update { it.copy(selectedAreaFilter = area) }
    }

    fun setTimerPace(pace: TimerPace) {
        _uiState.update {
            it.copy(
                timerPace = pace,
                remainingQuestionSec = pace.secondsPerQuestion
            )
        }
    }

    fun setSpeechRate(rate: Float) {
        audioEngine.setSpeechRate(rate)
        _uiState.update { it.copy(speechRate = rate) }
    }

    fun cycleSpeechRate() {
        val rates = listOf(1.0f, 1.25f, 1.35f, 1.5f)
        val current = _uiState.value.speechRate
        val idx = rates.indexOfFirst { kotlin.math.abs(it - current) < 0.05f }
        val next = rates[(idx + 1) % rates.size]
        setSpeechRate(next)
    }

    fun toggleVoiceEnabled() {
        val next = !_uiState.value.voiceEnabled
        if (!next) {
            audioEngine.stopSpeaking()
        }
        _uiState.update { it.copy(voiceEnabled = next) }
    }

    fun toggleReadQuestionAloud() {
        val next = !_uiState.value.readQuestionAloud
        _uiState.update { it.copy(readQuestionAloud = next) }
    }

    fun toggleAutoAdvance() {
        _uiState.update { it.copy(autoAdvance = !it.autoAdvance) }
    }

    fun toggleShowTimer() {
        _uiState.update { it.copy(showTimer = !it.showTimer) }
    }

    fun toggleShuffleQuestions() {
        _uiState.update { it.copy(shuffleQuestions = !it.shuffleQuestions) }
    }

    fun startSession(mode: QuizSessionMode) {
        val state = _uiState.value
        val pool = if (state.selectedAreaFilter != null) {
            state.allQuestions.filter { it.area == state.selectedAreaFilter }
        } else {
            state.allQuestions
        }
        if (pool.isEmpty()) return

        val ordered = if (state.shuffleQuestions || mode == QuizSessionMode.SPRINT_10 || mode == QuizSessionMode.LISTEN_SPRINT_10) {
            pool.shuffled()
        } else {
            pool
        }

        val chosen = when (mode) {
            QuizSessionMode.FULL_40 -> ordered
            QuizSessionMode.SPRINT_10, QuizSessionMode.LISTEN_SPRINT_10 -> ordered.take(10)
            QuizSessionMode.RETRY_WRONG -> ordered
        }

        beginQuestions(chosen, mode)
    }

    fun retryWrongOnly() {
        val state = _uiState.value
        val wrongIds = QuizStatsCalculator.wrongQuestionIds(state.records)
        val wrongQuestions = state.sessionQuestions.filter { it.id in wrongIds }
        if (wrongQuestions.isEmpty()) return
        beginQuestions(wrongQuestions, QuizSessionMode.RETRY_WRONG)
    }

    private fun beginQuestions(questions: List<Question>, mode: QuizSessionMode) {
        timerJob?.cancel()
        listenStepJob?.cancel()
        sequenceToken++
        audioEngine.stopSpeaking()

        val limitSec = _uiState.value.timerPace.secondsPerQuestion
        _uiState.update {
            it.copy(
                screen = AppScreen.QUIZ,
                sessionMode = mode,
                sessionQuestions = questions,
                currentIndex = 0,
                selectedOptionIndex = null,
                isRevealed = false,
                records = emptyList(),
                currentQuestionElapsedSec = 0,
                remainingQuestionSec = limitSec,
                listenStage = if (mode.isPassiveAudio) ListenStage.READING_QUESTION else ListenStage.NONE,
                isListenPaused = false
            )
        }
        startCurrentQuestionFlow()
    }

    private fun startCurrentQuestionFlow() {
        val state = _uiState.value
        if (state.screen != AppScreen.QUIZ) return
        val question = state.currentQuestion ?: return
        val token = ++sequenceToken

        if (state.isPassiveAudioMode) {
            questionStartedAtMs = System.currentTimeMillis()
            runPassiveListenQuestion(token = token)
        } else {
            startQuestionTimer(token)
            if (state.voiceEnabled && state.readQuestionAloud) {
                val prompt = QuestionSpeechFormatter.formatQuestionPrompt(
                    question = question,
                    indexOneBased = state.currentIndex + 1,
                    total = state.sessionQuestions.size
                )
                audioEngine.speak(prompt, silentFallbackMs = 0L)
            }
        }
    }

    fun speakCurrentQuestionNow() {
        val state = _uiState.value
        if (state.screen != AppScreen.QUIZ) return
        val question = state.currentQuestion ?: return
        if (!state.isTtsReady) {
            audioEngine.reinitializeIfNeeded()
        }
        if (state.isSpeaking && !state.isRevealed) {
            audioEngine.stopSpeaking()
            return
        }
        val prompt = QuestionSpeechFormatter.formatQuestionPrompt(
            question = question,
            indexOneBased = state.currentIndex + 1,
            total = state.sessionQuestions.size
        )
        audioEngine.speak(prompt, silentFallbackMs = 0L)
    }

    private fun runPassiveListenQuestion(token: Long) {
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        val answeredIndex = state.currentIndex

        listenStepJob?.cancel()
        _uiState.update {
            it.copy(
                listenStage = ListenStage.READING_QUESTION,
                isRevealed = false,
                selectedOptionIndex = null,
                isListenPaused = false
            )
        }

        val prompt = QuestionSpeechFormatter.formatQuestionPrompt(
            question = question,
            indexOneBased = answeredIndex + 1,
            total = state.sessionQuestions.size
        )
        val visualFallbackMs = estimateVisualReadMs(prompt, state.speechRate, minMs = 4200L, maxMs = 11000L)

        speakOrVisualWait(prompt, visualFallbackMs, token) {
            val current = _uiState.value
            if (token != sequenceToken || current.isListenPaused || current.screen != AppScreen.QUIZ) {
                return@speakOrVisualWait
            }
            listenStepJob?.cancel()
            listenStepJob = viewModelScope.launch {
                _uiState.update { it.copy(listenStage = ListenStage.PREPARING_ANSWER) }
                delay(650L)
                val afterDelay = _uiState.value
                if (token == sequenceToken && !afterDelay.isListenPaused && afterDelay.screen == AppScreen.QUIZ) {
                    revealAndSpeakPassiveAnswer(question, answeredIndex, token)
                }
            }
        }
    }

    private fun revealAndSpeakPassiveAnswer(question: Question, answeredIndex: Int, token: Long) {
        if (token != sequenceToken) return
        val state = _uiState.value
        if (state.screen != AppScreen.QUIZ || state.currentIndex != answeredIndex) return

        val elapsedMs = (System.currentTimeMillis() - questionStartedAtMs).coerceAtLeast(100L)
        val newRecords = if (state.records.size == answeredIndex) {
            state.records + AnswerRecord(
                questionId = question.id,
                area = question.area,
                selectedIndex = question.correta,
                correctIndex = question.correta,
                isCorrect = true,
                elapsedMs = elapsedMs
            )
        } else {
            state.records
        }

        _uiState.update {
            it.copy(
                selectedOptionIndex = question.correta,
                isRevealed = true,
                listenStage = ListenStage.READING_ANSWER,
                isListenPaused = false,
                records = newRecords
            )
        }

        audioEngine.playFeedbackCue(
            isCorrect = true,
            soundEnabled = state.soundEnabled,
            hapticEnabled = false
        )

        val explanation = QuestionSpeechFormatter.formatPassiveAnswerAndExplanation(question)
        val visualFallbackMs = estimateVisualReadMs(explanation, state.speechRate, minMs = 4500L, maxMs = 12000L)

        speakOrVisualWait(explanation, visualFallbackMs, token) {
            val current = _uiState.value
            if (token != sequenceToken || current.isListenPaused || current.screen != AppScreen.QUIZ) {
                return@speakOrVisualWait
            }
            listenStepJob?.cancel()
            listenStepJob = viewModelScope.launch {
                delay(550L)
                val afterDelay = _uiState.value
                if (token == sequenceToken &&
                    !afterDelay.isListenPaused &&
                    afterDelay.screen == AppScreen.QUIZ &&
                    afterDelay.currentIndex == answeredIndex
                ) {
                    advanceInternal()
                }
            }
        }
    }

    private fun speakOrVisualWait(text: String, visualFallbackMs: Long, token: Long, onDone: () -> Unit) {
        if (_uiState.value.voiceEnabled) {
            audioEngine.speak(text, silentFallbackMs = visualFallbackMs) {
                if (token == sequenceToken) {
                    onDone()
                }
            }
        } else {
            listenStepJob?.cancel()
            listenStepJob = viewModelScope.launch {
                delay(visualFallbackMs)
                if (token == sequenceToken) {
                    onDone()
                }
            }
        }
    }

    private fun estimateVisualReadMs(text: String, speechRate: Float, minMs: Long, maxMs: Long): Long {
        val ms = ((text.length * 42L) / speechRate.coerceAtLeast(0.8f)).toLong()
        return ms.coerceIn(minMs, maxMs)
    }

    fun toggleListenPause() {
        val state = _uiState.value
        if (!state.isPassiveAudioMode || state.screen != AppScreen.QUIZ) return
        val question = state.currentQuestion ?: return

        if (!state.isListenPaused) {
            sequenceToken++
            listenStepJob?.cancel()
            audioEngine.stopSpeaking()
            _uiState.update { it.copy(isListenPaused = true) }
        } else {
            val token = ++sequenceToken
            _uiState.update { it.copy(isListenPaused = false) }
            if (!state.isRevealed) {
                runPassiveListenQuestion(token)
            } else {
                revealAndSpeakPassiveAnswer(question, state.currentIndex, token)
            }
        }
    }

    fun skipListenStep() {
        val state = _uiState.value
        if (!state.isPassiveAudioMode || state.screen != AppScreen.QUIZ) return
        val question = state.currentQuestion ?: return

        listenStepJob?.cancel()
        audioEngine.stopSpeaking()
        val token = ++sequenceToken
        if (!state.isRevealed) {
            revealAndSpeakPassiveAnswer(question, state.currentIndex, token)
        } else {
            advanceInternal()
        }
    }

    private fun startQuestionTimer(token: Long) {
        timerJob?.cancel()
        questionStartedAtMs = System.currentTimeMillis()
        val limitSec = _uiState.value.timerPace.secondsPerQuestion
        _uiState.update {
            it.copy(
                currentQuestionElapsedSec = 0,
                remainingQuestionSec = limitSec
            )
        }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                if (token != sequenceToken) break
                val elapsedSec = ((System.currentTimeMillis() - questionStartedAtMs) / 1000L).toInt()
                if (limitSec > 0) {
                    val remaining = (limitSec - elapsedSec).coerceAtLeast(0)
                    _uiState.update {
                        it.copy(
                            currentQuestionElapsedSec = elapsedSec,
                            remainingQuestionSec = remaining
                        )
                    }
                    if (remaining == 0) {
                        handleQuestionTimeout()
                        break
                    }
                } else {
                    _uiState.update { it.copy(currentQuestionElapsedSec = elapsedSec) }
                }
            }
        }
    }

    fun selectOption(optionIndex: Int) {
        val state = _uiState.value
        if (state.isRevealed || state.isPassiveAudioMode) return
        val question = state.currentQuestion ?: return
        if (optionIndex !in question.alternativas.indices) return
        submitAnswer(optionIndex = optionIndex, isTimeout = false)
    }

    private fun handleQuestionTimeout() {
        val state = _uiState.value
        if (state.isRevealed || state.isPassiveAudioMode || state.screen != AppScreen.QUIZ) return
        submitAnswer(optionIndex = -1, isTimeout = true)
    }

    private fun submitAnswer(optionIndex: Int, isTimeout: Boolean) {
        val state = _uiState.value
        if (state.isRevealed) return
        val question = state.currentQuestion ?: return

        timerJob?.cancel()
        val token = ++sequenceToken
        val limitSec = state.timerPace.secondsPerQuestion
        val elapsedMs = if (isTimeout && limitSec > 0) {
            limitSec * 1000L
        } else {
            (System.currentTimeMillis() - questionStartedAtMs).coerceAtLeast(100L)
        }
        val isCorrect = !isTimeout && (optionIndex == question.correta)
        val record = AnswerRecord(
            questionId = question.id,
            area = question.area,
            selectedIndex = optionIndex,
            correctIndex = question.correta,
            isCorrect = isCorrect,
            elapsedMs = elapsedMs
        )

        val answeredIndex = state.currentIndex
        _uiState.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                isRevealed = true,
                records = it.records + record
            )
        }

        audioEngine.playFeedbackCue(
            isCorrect = isCorrect,
            soundEnabled = state.soundEnabled,
            hapticEnabled = true
        )

        val feedbackText = _uiState.value.spokenFeedbackText ?: question.audioErro
        if (state.voiceEnabled) {
            audioEngine.speak(feedbackText, silentFallbackMs = 1400L) {
                val latest = _uiState.value
                if (token == sequenceToken &&
                    latest.screen == AppScreen.QUIZ &&
                    latest.autoAdvance &&
                    latest.isRevealed &&
                    latest.currentIndex == answeredIndex
                ) {
                    advanceInternal()
                }
            }
        } else if (state.autoAdvance) {
            viewModelScope.launch {
                delay(1500L)
                val latest = _uiState.value
                if (token == sequenceToken &&
                    latest.screen == AppScreen.QUIZ &&
                    latest.autoAdvance &&
                    latest.isRevealed &&
                    latest.currentIndex == answeredIndex
                ) {
                    advanceInternal()
                }
            }
        }
    }

    fun nextQuestionOrFinish() {
        listenStepJob?.cancel()
        audioEngine.stopSpeaking()
        sequenceToken++
        advanceInternal()
    }

    private fun advanceInternal() {
        val state = _uiState.value
        if (state.screen != AppScreen.QUIZ) return
        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.sessionQuestions.size) {
            timerJob?.cancel()
            listenStepJob?.cancel()
            sequenceToken++
            audioEngine.stopSpeaking()
            _uiState.update {
                it.copy(
                    screen = AppScreen.SUMMARY,
                    isRevealed = false,
                    selectedOptionIndex = null,
                    listenStage = ListenStage.NONE,
                    isListenPaused = false
                )
            }
        } else {
            val limitSec = state.timerPace.secondsPerQuestion
            _uiState.update {
                it.copy(
                    currentIndex = nextIndex,
                    selectedOptionIndex = null,
                    isRevealed = false,
                    currentQuestionElapsedSec = 0,
                    remainingQuestionSec = limitSec,
                    listenStage = if (state.isPassiveAudioMode) ListenStage.READING_QUESTION else ListenStage.NONE,
                    isListenPaused = false
                )
            }
            startCurrentQuestionFlow()
        }
    }

    fun backToHome() {
        timerJob?.cancel()
        listenStepJob?.cancel()
        sequenceToken++
        audioEngine.stopSpeaking()
        _uiState.update {
            it.copy(
                screen = AppScreen.HOME,
                selectedOptionIndex = null,
                isRevealed = false,
                listenStage = ListenStage.NONE,
                isListenPaused = false
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        listenStepJob?.cancel()
        sequenceToken++
        audioEngine.shutdown()
    }
}
