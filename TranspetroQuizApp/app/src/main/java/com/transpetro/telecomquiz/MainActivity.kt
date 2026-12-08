package com.transpetro.telecomquiz

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.transpetro.telecomquiz.model.QuizSessionMode
import com.transpetro.telecomquiz.ui.AppScreen
import com.transpetro.telecomquiz.ui.QuizViewModel
import com.transpetro.telecomquiz.ui.screens.HomeScreen
import com.transpetro.telecomquiz.ui.screens.QuizScreen
import com.transpetro.telecomquiz.ui.screens.SummaryScreen
import com.transpetro.telecomquiz.ui.theme.TranspetroQuizTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TranspetroQuizTheme {
                val vm: QuizViewModel = viewModel()
                val state by vm.uiState.collectAsState()
                val lifecycleOwner = LocalLifecycleOwner.current

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            vm.retryTtsInit()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                BackHandler(enabled = state.screen != AppScreen.HOME) {
                    vm.backToHome()
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val screenModifier = Modifier.padding(innerPadding)
                    when (state.screen) {
                        AppScreen.HOME -> HomeScreen(
                            state = state,
                            onSelectArea = vm::setAreaFilter,
                            onSelectTimerPace = vm::setTimerPace,
                            onSelectSpeed = vm::setSpeechRate,
                            onToggleVoice = vm::toggleVoiceEnabled,
                            onToggleReadQuestion = vm::toggleReadQuestionAloud,
                            onToggleAutoAdvance = vm::toggleAutoAdvance,
                            onToggleTimer = vm::toggleShowTimer,
                            onToggleShuffle = vm::toggleShuffleQuestions,
                            onRetryTts = vm::retryTtsInit,
                            onOpenTtsSettings = ::openAndroidTtsSettings,
                            onStartSession = vm::startSession,
                            modifier = screenModifier
                        )

                        AppScreen.QUIZ -> QuizScreen(
                            state = state,
                            onSelectOption = vm::selectOption,
                            onNextOrSkip = vm::nextQuestionOrFinish,
                            onSpeakQuestion = vm::speakCurrentQuestionNow,
                            onToggleListenPause = vm::toggleListenPause,
                            onSkipListenStep = vm::skipListenStep,
                            onCycleSpeed = vm::cycleSpeechRate,
                            onToggleVoice = vm::toggleVoiceEnabled,
                            onExit = vm::backToHome,
                            modifier = screenModifier
                        )

                        AppScreen.SUMMARY -> SummaryScreen(
                            state = state,
                            onRetryWrongOnly = vm::retryWrongOnly,
                            onStartNewListenSprint = { vm.startSession(QuizSessionMode.LISTEN_SPRINT_10) },
                            onBackHome = vm::backToHome,
                            modifier = screenModifier
                        )
                    }
                }
            }
        }
    }

    private fun openAndroidTtsSettings() {
        val candidates = listOf(
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
            }
        }
    }
}
