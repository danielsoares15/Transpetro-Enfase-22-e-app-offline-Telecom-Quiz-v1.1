package com.transpetro.telecomquiz.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.transpetro.telecomquiz.ui.ListenStage
import com.transpetro.telecomquiz.ui.QuizUiState
import com.transpetro.telecomquiz.ui.theme.HitGreen
import com.transpetro.telecomquiz.ui.theme.HitGreenContainerDark
import com.transpetro.telecomquiz.ui.theme.HitGreenContainerLight
import com.transpetro.telecomquiz.ui.theme.MissRed
import com.transpetro.telecomquiz.ui.theme.MissRedContainerDark
import com.transpetro.telecomquiz.ui.theme.MissRedContainerLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizScreen(
    state: QuizUiState,
    onSelectOption: (Int) -> Unit,
    onNextOrSkip: () -> Unit,
    onSpeakQuestion: () -> Unit,
    onToggleListenPause: () -> Unit,
    onSkipListenStep: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleVoice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val question = state.currentQuestion ?: return
    val total = state.sessionQuestions.size.coerceAtLeast(1)
    val progressTarget = (state.currentIndex + if (state.isRevealed) 1 else 0).toFloat() / total.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget.coerceIn(0f, 1f),
        animationSpec = tween(300),
        label = "quizProgress"
    )
    val haptic = LocalHapticFeedback.current
    val darkTheme = isSystemInDarkTheme()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top HUD bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExit) {
                    Icon(Icons.Rounded.Close, contentDescription = "Sair do simulado")
                }

                Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Questão ${state.currentIndex + 1}/$total",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.isPassiveAudioMode) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Headphones,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "OUVINTE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        } else if (state.showTimer) {
                            val isCountdown = state.timerPace.secondsPerQuestion > 0
                            val displaySec = if (isCountdown) state.remainingQuestionSec else state.currentQuestionElapsedSec
                            val timerColor = when {
                                !isCountdown -> MaterialTheme.colorScheme.onSurfaceVariant
                                displaySec <= 10 -> MissRed
                                displaySec <= 25 -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = timerColor.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = timerColor
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = formatSeconds(displaySec),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = timerColor
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                val speedLabel = if (state.speechRate == 1.0f) "1x" else "${state.speechRate}x"
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onCycleSpeed)
                ) {
                    Text(
                        text = speedLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                IconButton(onClick = onToggleVoice) {
                    Icon(
                        imageVector = if (state.voiceEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = if (state.voiceEnabled) "Silenciar voz" else "Ativar voz"
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Scrollable Question + Alternatives
            AnimatedContent(
                targetState = question,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                },
                modifier = Modifier.weight(1f),
                label = "questionTransition"
            ) { q ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Metadata chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = q.area,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = q.banca,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        if (!state.isPassiveAudioMode) {
                            val isReadingQuestion = state.isSpeaking && !state.isRevealed
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isReadingQuestion) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onSpeakQuestion)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isReadingQuestion) {
                                            Icons.Rounded.Stop
                                        } else {
                                            Icons.AutoMirrored.Rounded.VolumeUp
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isReadingQuestion) "Parar" else "Ouvir",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Enunciado
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = q.enunciado,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.18f,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    // Alternatives with crisp circular letter badges
                    q.alternativas.forEachIndexed { index, rawAltText ->
                        val isSelected = state.selectedOptionIndex == index
                        val isCorrectOption = index == q.correta

                        val letter = "ABCDE".getOrNull(index)?.toString() ?: "${index + 1}"
                        val cleanBody = rawAltText.removePrefix("$letter) ").trim()

                        val targetBg = when {
                            !state.isRevealed -> MaterialTheme.colorScheme.surface
                            isCorrectOption -> if (darkTheme) HitGreenContainerDark else HitGreenContainerLight
                            isSelected && !isCorrectOption -> if (darkTheme) MissRedContainerDark else MissRedContainerLight
                            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                        }
                        val targetBorder = when {
                            !state.isRevealed -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            isCorrectOption -> HitGreen
                            isSelected && !isCorrectOption -> MissRed
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        }
                        val badgeBg = when {
                            !state.isRevealed -> MaterialTheme.colorScheme.surfaceVariant
                            isCorrectOption -> HitGreen
                            isSelected && !isCorrectOption -> MissRed
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        }
                        val badgeFg = when {
                            state.isRevealed && (isCorrectOption || isSelected) -> Color.White
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        val bgColor by animateColorAsState(targetBg, tween(220), label = "altBg$index")
                        val borderColor by animateColorAsState(targetBorder, tween(220), label = "altBorder$index")

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = bgColor),
                            border = BorderStroke(
                                width = if (state.isRevealed && (isCorrectOption || isSelected)) 2.dp else 1.dp,
                                color = borderColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !state.isRevealed && !state.isPassiveAudioMode) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectOption(index)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(badgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeFg
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = cleanBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (state.isRevealed && isCorrectOption) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                if (state.isRevealed && isCorrectOption) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Correta",
                                        tint = HitGreen
                                    )
                                } else if (state.isRevealed && isSelected && !isCorrectOption) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Incorreta",
                                        tint = MissRed
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }

            // Bottom drawer: Passive Listen Sprint OR Interactive Feedback
            if (state.isPassiveAudioMode) {
                val isLast = state.currentIndex + 1 >= total
                val accent = if (state.isRevealed) HitGreen else MaterialTheme.colorScheme.primary
                val bgColor = if (state.isRevealed) {
                    if (darkTheme) HitGreenContainerDark else HitGreenContainerLight
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
                val stageTitle = when {
                    state.isListenPaused && !state.isRevealed -> "Pausado na pergunta"
                    state.isListenPaused && state.isRevealed -> "Pausado na explicação"
                    state.listenStage == ListenStage.READING_QUESTION -> "1/2 • Lendo a pergunta..."
                    state.listenStage == ListenStage.PREPARING_ANSWER -> "Revelando a resposta..."
                    state.listenStage == ListenStage.READING_ANSWER -> "2/2 • Resposta e explicação"
                    else -> "Sprint Ouvinte ativo"
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = bgColor),
                    border = BorderStroke(1.5.dp, accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.isSpeaking && !state.isListenPaused) {
                                PulsingVoiceIcon(tint = accent)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = stageTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }

                        if (!state.isTtsReady && state.voiceEnabled) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${state.ttsStatusMessage} • avanço automático por leitura visual.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        state.spokenFeedbackText?.let { feedback ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = feedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onToggleListenPause,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.isListenPaused) {
                                        Icons.Rounded.PlayArrow
                                    } else {
                                        Icons.Rounded.Pause
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.isListenPaused) "Retomar" else "Pausar",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = onSkipListenStep,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = when {
                                        !state.isRevealed -> "Ver resposta"
                                        isLast -> "Finalizar"
                                        else -> "Próxima"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            }
                        }
                    }
                }
            } else {
                // Bottom Voice Feedback + Skip/Next Drawer
                AnimatedVisibility(
                    visible = state.isRevealed,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(200))
            ) {
                val isHit = state.selectedOptionIndex == question.correta
                val accent = if (isHit) HitGreen else MissRed
                val bannerBg = if (isHit) {
                    if (darkTheme) HitGreenContainerDark else HitGreenContainerLight
                } else {
                    if (darkTheme) MissRedContainerDark else MissRedContainerLight
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = bannerBg),
                    border = BorderStroke(1.5.dp, accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onNextOrSkip)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.isSpeaking) {
                                PulsingVoiceIcon(tint = accent)
                            } else {
                                Icon(
                                    imageVector = if (isHit) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = when {
                                    state.isSpeaking && state.isTimeout -> "Tempo esgotado! Falando explicação... (toque para pular)"
                                    state.isSpeaking -> "Falando explicação... (toque para pular)"
                                    state.isTimeout -> "Tempo esgotado!"
                                    isHit -> "Acertou em ${state.currentQuestionElapsedSec}s!"
                                    else -> "Resposta incorreta (${state.currentQuestionElapsedSec}s)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }

                        state.spokenFeedbackText?.let { feedback ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = feedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        val isLast = state.currentIndex + 1 >= total
                        Button(
                            onClick = onNextOrSkip,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(
                                text = when {
                                    isLast -> "Finalizar e ver resumo"
                                    state.isSpeaking -> "Pular fala e ir para próxima"
                                    else -> "Próxima questão"
                                },
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun PulsingVoiceIcon(tint: Color) {
    val transition = rememberInfiniteTransition(label = "voicePulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Box(modifier = Modifier.alpha(alpha)) {
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = "Voz ativa",
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun formatSeconds(totalSec: Int): String {
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%02d:%02d".format(mins, secs)
}
