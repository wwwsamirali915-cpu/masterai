package com.example.data.ai

import com.example.data.preferences.AppLanguage

object LanguageDetector {
    private val devanagariRegex = Regex("[\\u0900-\\u097F]")
    private val bhojpuriHints = listOf(
        "बा", "बानी", "रउआ", "रउआँ", "हमरा", "खातिर", "काहे", "केहू", "कइसन", "ठीक बा", "हमार", "तोहार", "कईल"
    )
    private val maithiliHints = listOf(
        "अछि", "छी", "अहाँ", "हमर", "किएक", "केना", "सँ", "लेल", "भेल", "तखन", "की हाल"
    )
    private val hinglishHints = listOf(
        "kya", "kaise", "kahan", "kab", "kyun", "bhai", "malik", "kholo", "jalao", "band", "batao",
        "lagao", "bhejo", "karo", "mera", "meri", "tum", "aap", "hai", "hain", "nahi", "haan"
    )

    fun detect(text: String, preferred: AppLanguage = AppLanguage.AUTO): AppLanguage {
        if (preferred != AppLanguage.AUTO) return preferred
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return AppLanguage.HINDI

        val lower = trimmed.lowercase()
        if (maithiliHints.any { lower.contains(it) }) {
            return AppLanguage.MAITHILI
        }
        if (bhojpuriHints.any { lower.contains(it) }) {
            return AppLanguage.BHOJPURI
        }
        if (devanagariRegex.containsMatchIn(trimmed)) {
            return AppLanguage.HINDI
        }
        val words = lower.split(Regex("\\s+"))
        if (words.any { it in hinglishHints }) {
            return AppLanguage.HINDI
        }
        return AppLanguage.ENGLISH
    }
}
