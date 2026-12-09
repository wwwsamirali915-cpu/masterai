package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.preferences.AppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Fallback AiRepository used when Firebase setup is declined.
 * Clearly labels all generative outputs as sample responses requiring Firebase AI Logic,
 * while preserving language-matched formatting and on-device context awareness.
 */
class PlaceholderAiRepository : AiRepository {
    override val isCloudAiConnected: Boolean = false

    override fun askAssistant(
        prompt: String,
        detectedLanguage: AppLanguage,
        preferredName: String,
        history: List<ConversationTurn>,
        memoryContext: List<String>,
        screenContext: String?
    ): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading)
        delay(350)

        val memoryHint = if (memoryContext.isNotEmpty()) {
            memoryContext.take(3).joinToString("; ")
        } else {
            null
        }

        val response = when (detectedLanguage) {
            AppLanguage.BHOJPURI -> buildString {
                append("[Firebase ज़रूरी बा — नमूना जवाब]\n")
                append("प्रणाम $preferredName, रउआँ के सवाल \"$prompt\" मिलल बा। ")
                append("क्लाउड Gemini AI से असली जवाब खातिर Firebase सेटअप चालू करे के पड़ी। ")
                if (memoryHint != null) {
                    append("हमरा याद बा: $memoryHint। ")
                }
                append("बाकी ऐप खोले, टॉर्च, कॉल, अलार्म आ लोकल मेमोरी पूरा काम करत बा।")
            }
            AppLanguage.MAITHILI -> buildString {
                append("[Firebase आवश्यक अछि — नमूना उत्तर]\n")
                append("प्रणाम $preferredName, अहाँक प्रश्न \"$prompt\" प्राप्त भेल। ")
                append("क्लाउड Gemini AI सँ वास्तविक उत्तर लेल Firebase सेटअप सक्षम करब आवश्यक अछि। ")
                if (memoryHint != null) {
                    append("संरक्षित स्मृति: $memoryHint। ")
                }
                append("लोकल डिवाइस कमांड, ऐप लॉन्च, टॉर्च आ रिमाइंडर पूर्ण रूप सँ सक्रिय अछि।")
            }
            AppLanguage.HINDI -> buildString {
                append("[Firebase आवश्यक — नमूना उत्तर]\n")
                append("जी $preferredName, आपका प्रश्न \"$prompt\" प्राप्त हुआ। ")
                append("क्लाउड Gemini AI से लाइव उत्तर, वेब सारांश और लेखन के लिए Firebase AI Logic सक्षम करना आवश्यक है। ")
                if (memoryHint != null) {
                    append("आपकी सेव की गई मेमोरी: $memoryHint। ")
                }
                if (!screenContext.isNullOrBlank()) {
                    append("\n\nस्क्रीन से पढ़ा गया टेक्स्ट:\n${screenContext.take(280)}")
                }
            }
            AppLanguage.ENGLISH, AppLanguage.AUTO -> buildString {
                append("[Firebase Required — Sample Response]\n")
                append("Hello $preferredName, I received your request: \"$prompt\". ")
                append("Live Gemini AI reasoning, writing, coding, and translation require Firebase AI Logic to be enabled. ")
                if (memoryHint != null) {
                    append("Saved memory context: $memoryHint. ")
                }
                if (!screenContext.isNullOrBlank()) {
                    append("\n\nCaptured on-screen text:\n${screenContext.take(280)}")
                }
                append("All on-device voice controls, app launching, torch, calls, alarms, and local Room memory are active.")
            }
        }

        emit(AiStreamState.Success(text = response, isPlaceholder = true))
    }

    override fun analyzeImage(
        bitmap: Bitmap,
        prompt: String,
        detectedLanguage: AppLanguage,
        preferredName: String
    ): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading)
        delay(350)

        val resolution = "${bitmap.width}x${bitmap.height}"
        val response = when (detectedLanguage) {
            AppLanguage.HINDI, AppLanguage.BHOJPURI, AppLanguage.MAITHILI ->
                "[Firebase आवश्यक — नमूना कैमरा विश्लेषण]\n" +
                    "जी $preferredName, CameraX से $resolution रिज़ॉल्यूशन की फ़ोटो सफलतापूर्वक कैप्चर हो गई है (प्रश्न: \"$prompt\")। " +
                    "फ़ोटो में वस्तु पहचान और टेक्स्ट पढ़ने के लिए Firebase AI Logic को सक्षम करना आवश्यक है।"
            else ->
                "[Firebase Required — Sample Vision Response]\n" +
                    "Captured $resolution frame via CameraX for prompt: \"$prompt\". " +
                    "Cloud multimodal object identification and OCR via Gemini require Firebase AI Logic to be enabled."
        }

        emit(AiStreamState.Success(text = response, isPlaceholder = true))
    }
}
