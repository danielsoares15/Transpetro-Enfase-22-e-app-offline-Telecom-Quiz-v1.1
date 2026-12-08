package com.transpetro.telecomquiz

import com.transpetro.telecomquiz.model.AnswerRecord
import com.transpetro.telecomquiz.model.Question
import com.transpetro.telecomquiz.model.QuestionSpeechFormatter
import com.transpetro.telecomquiz.model.QuizSessionMode
import com.transpetro.telecomquiz.model.QuizStatsCalculator
import com.transpetro.telecomquiz.model.TimerPace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizLogicTest {

    @Test
    fun summarizeByArea_calculatesAccuracyAndOrdersAscending() {
        val records = listOf(
            AnswerRecord(1, "Antenas e Propagação", 1, 1, isCorrect = true, elapsedMs = 2000L),
            AnswerRecord(2, "Antenas e Propagação", 0, 2, isCorrect = false, elapsedMs = 3000L),
            AnswerRecord(3, "Redes IP e QoS", 4, 4, isCorrect = true, elapsedMs = 1500L),
            AnswerRecord(4, "Redes IP e QoS", 3, 3, isCorrect = true, elapsedMs = 1800L)
        )

        val stats = QuizStatsCalculator.summarizeByArea(records)
        assertEquals(2, stats.size)
        assertEquals("Antenas e Propagação", stats[0].area)
        assertEquals(50, stats[0].accuracyPercent)
        assertEquals("Redes IP e QoS", stats[1].area)
        assertEquals(100, stats[1].accuracyPercent)
    }

    @Test
    fun wrongQuestionIds_includesMissedAndTimedOutQuestions() {
        val records = listOf(
            AnswerRecord(10, "Segurança", 0, 0, isCorrect = true, elapsedMs = 1200L),
            AnswerRecord(15, "Satélites", 1, 3, isCorrect = false, elapsedMs = 4500L),
            AnswerRecord(22, "SDH", -1, 0, isCorrect = false, elapsedMs = 103_000L)
        )

        val wrongIds = QuizStatsCalculator.wrongQuestionIds(records)
        assertEquals(setOf(15, 22), wrongIds)
        assertEquals(1, QuizStatsCalculator.timeoutCount(records))
    }

    @Test
    fun timerPace_fast2x_matchesHalfOfFourHoursFor70Questions() {
        // 4h = 14,400s -> half (2h) = 7,200s -> 7,200 / 70 ≈ 103s per question
        assertEquals(103, TimerPace.FAST_2X_4H_IN_2H.secondsPerQuestion)
        // 4h30 = 16,200s -> half (2h15) = 8,100s -> 8,100 / 70 ≈ 116s per question
        assertEquals(116, TimerPace.FAST_2X_4H30_IN_2H15.secondsPerQuestion)
        // 4h = 14,400s / 70 ≈ 206s per question
        assertEquals(206, TimerPace.REAL_4H.secondsPerQuestion)
    }

    @Test
    fun speechFormatter_formatsQuestionAndPassiveAnswerExplanationCleanly() {
        val question = Question(
            id = 3,
            banca = "Cesgranrio - Transpetro 2023 (Q24)",
            area = "Sistemas Ópticos e SDH",
            enunciado = "Qual a duração do quadro\nSTS-1?",
            alternativas = listOf(
                "A) 64 µs",
                "B) 100 µs",
                "C) 125 µs"
            ),
            correta = 2,
            audioAcerto = "Isso mesmo! Dura 125 microssegundos.",
            audioErro = "Opa, a correta é a letra C. O quadro STS-1 dura cento e vinte e cinco microssegundos."
        )

        val prompt = QuestionSpeechFormatter.formatQuestionPrompt(question, indexOneBased = 1, total = 10)
        assertEquals("Questão 1 de 10. Qual a duração do quadro STS-1?", prompt)

        val passiveScript = QuestionSpeechFormatter.formatPassiveAnswerAndExplanation(question)
        assertEquals(
            "Resposta correta, letra C: 125 microssegundos. Explicando o porquê: O quadro STS-1 dura cento e vinte e cinco microssegundos.",
            passiveScript
        )

        assertTrue(QuizSessionMode.LISTEN_SPRINT_10.isPassiveAudio)
        assertFalse(QuizSessionMode.SPRINT_10.isPassiveAudio)
    }
}
