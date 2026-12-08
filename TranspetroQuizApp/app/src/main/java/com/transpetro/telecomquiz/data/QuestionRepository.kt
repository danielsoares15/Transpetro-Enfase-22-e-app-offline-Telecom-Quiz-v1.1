package com.transpetro.telecomquiz.data

import android.content.Context
import com.transpetro.telecomquiz.model.Question
import org.json.JSONArray

class QuestionRepository(private val context: Context) {

    @Volatile
    private var cachedQuestions: List<Question>? = null

    fun loadQuestions(): List<Question> {
        cachedQuestions?.let { return it }
        val jsonText = context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        val parsed = parseQuestionsJson(jsonText)
        cachedQuestions = parsed
        return parsed
    }

    companion object {
        const val ASSET_FILE_NAME = "questoes_transpetro.json"

        fun parseQuestionsJson(jsonText: String): List<Question> {
            val array = JSONArray(jsonText)
            val result = ArrayList<Question>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val altsJson = obj.getJSONArray("alternativas")
                val alts = ArrayList<String>(altsJson.length())
                for (j in 0 until altsJson.length()) {
                    alts.add(altsJson.getString(j))
                }
                val correta = obj.getInt("correta")
                require(correta in 0 until alts.size) {
                    "Índice 'correta' inválido ($correta) na questão ${obj.getInt("id")}"
                }
                result.add(
                    Question(
                        id = obj.getInt("id"),
                        banca = obj.getString("banca"),
                        area = obj.getString("area"),
                        enunciado = obj.getString("enunciado"),
                        alternativas = alts,
                        correta = correta,
                        audioAcerto = obj.getString("audio_acerto"),
                        audioErro = obj.getString("audio_erro")
                    )
                )
            }
            return result
        }
    }
}
