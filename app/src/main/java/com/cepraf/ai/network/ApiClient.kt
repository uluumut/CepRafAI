package com.cepraf.ai.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object ApiClient {

    private const val GEMINI_API_KEY = "AQ.Ab8RN6IFRsBieIjxtjckT2DrevUMkOLqfgZZ2-dpeaXOob3Rjg"

    private val GEMINI_MODELS = listOf(
        "gemini-2.5-flash-lite",
        "gemini-2.5-flash",
        "gemini-3.8-flash"
    )

    suspend fun askGemini(prompt: String): String = withContext(Dispatchers.IO) {
        for (model in GEMINI_MODELS) {
            try {
                val urlStr =
                    "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$GEMINI_API_KEY"
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    doOutput = true
                    connectTimeout = 8000
                    readTimeout = 12000
                }

                val body = JSONObject().apply {
                    put(
                        "contents", JSONArray().put(
                            JSONObject().put(
                                "parts", JSONArray().put(
                                    JSONObject().put("text", prompt)
                                )
                            )
                        )
                    )
                }

                OutputStreamWriter(conn.outputStream, "UTF-8").use {
                    it.write(body.toString())
                    it.flush()
                }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val responseText =
                    BufferedReader(InputStreamReader(stream, "UTF-8")).use { it.readText() }
                conn.disconnect()

                if (code in 200..299) {
                    val answer = JSONObject(responseText)
                        .optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.trim()
                    if (!answer.isNullOrEmpty()) return@withContext answer
                }
            } catch (_: Exception) {
                // Sonraki modeli dene
            }
        }

        fetchBackupText(prompt)
    }

    private fun fetchBackupText(prompt: String): String {
        return try {
            val encoded = URLEncoder.encode(prompt, "UTF-8")
            val conn = (URL("https://text.pollinations.ai/$encoded").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 15000
            }
            val code = conn.responseCode
            val text = BufferedReader(InputStreamReader(conn.inputStream, "UTF-8"))
                .use { it.readText() }
                .trim()
            conn.disconnect()

            if (code in 200..299 && text.isNotEmpty()) {
                text
            } else {
                buildLocalSummary(prompt)
            }
        } catch (_: Exception) {
            buildLocalSummary(prompt)
        }
    }

    private fun buildLocalSummary(prompt: String): String {
        val cleanTitle = prompt.substringBefore(" (").removePrefix("Sen CepRaf AI adlı bir kitap uygulamasının asistanısın. Türkçe ve kısa madde işaretleriyle yanıt ver: ").trim()
        return "$cleanTitle, akıcı anlatımı ve zengin içeriğiyle okuyuculara keyifli ve öğretici bir okuma deneyimi sunan seçkin bir eserdir."
    }

    suspend fun getUsdRate(): Double? = withContext(Dispatchers.IO) {
        try {
            val conn =
                (URL("https://api.frankfurter.app/latest?from=TRY&to=USD").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 10000
                }
            val text =
                BufferedReader(InputStreamReader(conn.inputStream, "UTF-8")).use { it.readText() }
            conn.disconnect()

            val rate = JSONObject(text).optJSONObject("rates")?.optDouble("USD", -1.0) ?: -1.0
            if (rate > 0) rate else null
        } catch (_: Exception) {
            null
        }
    }
}