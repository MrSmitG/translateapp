package com.smitg.translateapp.prefs

import android.content.Context

class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("translate", Context.MODE_PRIVATE)

    var sourceLang: String
        get() = prefs.getString(KEY_SOURCE, "en") ?: "en"
        set(value) { prefs.edit().putString(KEY_SOURCE, value).apply() }

    var targetLang: String
        get() = prefs.getString(KEY_TARGET, "es") ?: "es"
        set(value) { prefs.edit().putString(KEY_TARGET, value).apply() }

    companion object {
        private const val KEY_SOURCE = "source"
        private const val KEY_TARGET = "target"

        val LANGUAGES = listOf(
            "en" to "English",
            "es" to "Spanish",
            "fr" to "French",
            "de" to "German",
            "it" to "Italian",
            "pt" to "Portuguese",
            "nl" to "Dutch",
            "hi" to "Hindi",
            "ja" to "Japanese",
            "ko" to "Korean",
            "zh" to "Chinese",
            "ar" to "Arabic"
        )
    }
}
