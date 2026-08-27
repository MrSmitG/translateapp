package com.smitg.translateapp.translate

import com.smitg.translateapp.core.MyMemoryParser
import com.smitg.translateapp.core.TranslateException
import com.smitg.translateapp.core.TranslateRequest
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class TranslationResult(
    val translatedText: String,
    val provider: String
)

object TranslateClient {
    fun translate(text: String, source: String, target: String): TranslationResult {
        val request = TranslateRequest.of(text, source, target)
        if (request.isIdentity()) {
            return TranslationResult(request.text, "identity")
        }
        val encoded = URLEncoder.encode(request.text, StandardCharsets.UTF_8)
        val url = URL(
            "https://api.mymemory.translated.net/get?q=$encoded" +
                "&langpair=${request.source}|${request.target}"
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
        }
        try {
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(StandardCharsets.UTF_8)
                ?.use { it.readText() }
                .orEmpty()
            if (code !in 200..299) {
                throw TranslateException("Translation service returned HTTP $code")
            }
            return TranslationResult(MyMemoryParser.translatedText(body), "mymemory")
        } catch (e: TranslateException) {
            throw e
        } catch (e: Exception) {
            throw TranslateException("Network error while translating.", e)
        } finally {
            connection.disconnect()
        }
    }
}
