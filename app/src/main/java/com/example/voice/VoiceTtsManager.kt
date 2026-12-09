package com.example.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.VoiceGender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class VoiceTtsManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                }
            })
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        gender: VoiceGender,
        speechRate: Float
    ) {
        val engine = tts ?: return
        if (!isReady || text.isBlank()) return

        val targetLocale = when (language) {
            AppLanguage.ENGLISH -> Locale("en", "IN")
            AppLanguage.HINDI, AppLanguage.BHOJPURI, AppLanguage.MAITHILI, AppLanguage.AUTO -> Locale("hi", "IN")
        }

        val langRes = engine.setLanguage(targetLocale)
        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.ENGLISH)
        }

        val selectedVoice = findMatchingVoice(engine, targetLocale, gender)
        if (selectedVoice != null) {
            engine.voice = selectedVoice
            engine.setPitch(1.0f)
        } else {
            // Modulate pitch cleanly when the device TTS engine only provides a single voice
            engine.setPitch(if (gender == VoiceGender.MALE) 0.84f else 1.12f)
        }

        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.8f))

        // Strip bracketed system notice prefix so speech sounds natural
        val spokenText = text
            .replace(Regex("\\[.*?\\]\\s*"), "")
            .trim()
        if (spokenText.isEmpty()) return

        val params = Bundle()
        engine.speak(spokenText, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
    }

    private fun findMatchingVoice(
        engine: TextToSpeech,
        locale: Locale,
        gender: VoiceGender
    ): Voice? {
        val voices = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
        val matchingLang = voices.filter {
            it.locale.language.equals(locale.language, ignoreCase = true)
        }
        if (matchingLang.isEmpty()) return null

        val genderHints = if (gender == VoiceGender.MALE) {
            listOf("male", "-m-", "iom", "iob", "hid", "rjs", "man")
        } else {
            listOf("female", "-f-", "iof", "hie", "woman")
        }
        return matchingLang.firstOrNull { voice ->
            val n = voice.name.lowercase()
            genderHints.any { hint -> n.contains(hint) }
        }
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
        _isSpeaking.value = false
    }
}
