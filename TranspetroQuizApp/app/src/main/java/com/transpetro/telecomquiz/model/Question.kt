package com.transpetro.telecomquiz.model

data class Question(
    val id: Int,
    val banca: String,
    val area: String,
    val enunciado: String,
    val alternativas: List<String>,
    val correta: Int,
    val audioAcerto: String,
    val audioErro: String
)

data class AnswerRecord(
    val questionId: Int,
    val area: String,
    val selectedIndex: Int,
    val correctIndex: Int,
    val isCorrect: Boolean,
    val elapsedMs: Long
)

data class AreaStats(
    val area: String,
    val total: Int,
    val hits: Int
) {
    val accuracyPercent: Int
        get() = if (total == 0) 0 else (hits * 100) / total
}

enum class QuizSessionMode(val label: String) {
    FULL_40("Simulado Completo (40)"),
    SPRINT_10("Sprint Rápido (10)"),
    LISTEN_SPRINT_10("Sprint Ouvinte (10)"),
    RETRY_WRONG("Revisão de Erros");

    val isPassiveAudio: Boolean
        get() = this == LISTEN_SPRINT_10
}

enum class TimerPace(
    val label: String,
    val subtitle: String,
    val secondsPerQuestion: Int
) {
    FAST_2X_4H_IN_2H(
        label = "2x (4h em 2h)",
        subtitle = "1m43s por questão",
        secondsPerQuestion = 103
    ),
    FAST_2X_4H30_IN_2H15(
        label = "2x Bruto (4h30 em 2h15)",
        subtitle = "1m56s por questão",
        secondsPerQuestion = 116
    ),
    REAL_4H(
        label = "Real (4h úteis)",
        subtitle = "3m26s por questão",
        secondsPerQuestion = 206
    ),
    FREE(
        label = "Livre",
        subtitle = "Sem limite por questão",
        secondsPerQuestion = 0
    )
}

object QuizStatsCalculator {
    fun summarizeByArea(records: List<AnswerRecord>): List<AreaStats> {
        return records
            .groupBy { it.area }
            .map { (area, list) ->
                AreaStats(
                    area = area,
                    total = list.size,
                    hits = list.count { it.isCorrect }
                )
            }
            .sortedBy { it.accuracyPercent }
    }

    fun wrongQuestionIds(records: List<AnswerRecord>): Set<Int> {
        return records.filterNot { it.isCorrect }.map { it.questionId }.toSet()
    }

    fun timeoutCount(records: List<AnswerRecord>): Int {
        return records.count { it.selectedIndex == -1 }
    }
}

object QuestionSpeechFormatter {
    private val erroPrefixRegex = Regex("^Opa,\\s*a correta é a letra [A-E]\\.?\\s*", RegexOption.IGNORE_CASE)
    private val multiSpaceRegex = Regex("\\s+")

    fun cleanForSpeech(raw: String): String {
        return raw
            .replace("µs", " microssegundos")
            .replace("µm", " micrômetros")
            .replace("µ", " micro ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    fun correctOptionLetter(question: Question): String {
        return "ABCDE".getOrNull(question.correta)?.toString() ?: "${question.correta + 1}"
    }

    fun cleanAlternativeText(question: Question, index: Int): String {
        val raw = question.alternativas.getOrNull(index).orEmpty()
        val letter = "ABCDE".getOrNull(index)?.toString() ?: "${index + 1}"
        return cleanForSpeech(raw.removePrefix("$letter) "))
    }

    fun formatQuestionPrompt(question: Question, indexOneBased: Int, total: Int? = null): String {
        val header = if (total != null) {
            "Questão $indexOneBased de $total."
        } else {
            "Questão $indexOneBased."
        }
        return "$header ${cleanForSpeech(question.enunciado)}"
    }

    fun formatPassiveAnswerAndExplanation(question: Question): String {
        val letter = correctOptionLetter(question)
        val correctText = cleanAlternativeText(question, question.correta)
        val strippedExplanation = question.audioErro
            .replace(erroPrefixRegex, "")
            .trim()
            .let { cleanForSpeech(it) }
        val why = if (strippedExplanation.isNotEmpty()) {
            strippedExplanation
        } else {
            cleanForSpeech(question.audioAcerto)
        }
        return "Resposta correta, letra $letter: $correctText. Explicando o porquê: $why"
    }
}
