package com.example.domain

import com.example.data.ai.MathEvaluator
import com.example.data.preferences.AssistantPreferences
import com.example.system.MessageChannel

enum class VolumeActionKind {
    UP,
    DOWN,
    MUTE,
    UNMUTE
}

enum class SettingsTarget {
    BLUETOOTH,
    WIFI,
    GENERAL,
    ACCESSIBILITY,
    NOTIFICATIONS,
    CAMERA
}

sealed interface RoutedCommand {
    data class DirectReply(val reply: String) : RoutedCommand
    data class TorchControl(val enable: Boolean) : RoutedCommand
    data class VolumeControl(val kind: VolumeActionKind, val percent: Int? = null) : RoutedCommand
    data class OpenSystemSettings(val target: SettingsTarget) : RoutedCommand
    data class OpenInstalledApp(val appQuery: String) : RoutedCommand
    data class CallContact(val contactQuery: String) : RoutedCommand
    data class PrepareMessage(
        val channel: MessageChannel,
        val recipientQuery: String,
        val messageBody: String
    ) : RoutedCommand
    data class OpenCameraVision(val prompt: String, val autoCapture: Boolean) : RoutedCommand
    data object ReadScreen : RoutedCommand
    data object ReadNotifications : RoutedCommand
    data class SetAlarm(val hour: Int, val minute: Int, val label: String) : RoutedCommand
    data class SetTimer(val seconds: Int, val label: String) : RoutedCommand
    data class SaveReminder(val title: String, val delayMinutes: Int) : RoutedCommand
    data class SaveMemory(val label: String, val content: String) : RoutedCommand
    data class WebSearch(val query: String) : RoutedCommand
    data class AskAi(val prompt: String) : RoutedCommand
}

object VoiceCommandRouter {

    private val moneyTransferKeywords = listOf(
        "upi", "gpay", "google pay", "phonepe", "phone pe", "paytm", "bhim",
        "bank transfer", "wire transfer", "send money", "transfer money", "pay ",
        "neft", "imps", "rtgs", "पैसे भेज", "पैसा भेज", "रुपये भेज", "रुपया भेज",
        "पैसे ट्रांसफर", "बैंक ट्रांसफर", "यूपीआई", "पेमेंट भेज", "पेमेंट कर",
        "खाते में भेज", "पैसा ट्रांसफर"
    )

    fun route(rawInput: String, prefs: AssistantPreferences): RoutedCommand {
        val cleaned = rawInput
            .replace(Regex("^(हे\\s*)?(मास्टर|master)[,।:\\s]*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[।.,!?]+$"), "")
            .trim()

        if (cleaned.isEmpty()) {
            return RoutedCommand.DirectReply(prefs.buildDefaultGreeting())
        }

        val lower = cleaned.lowercase()

        // 1. ABSOLUTE PERMANENT RULE: Block all money transfer / UPI / bank payment requests
        if (isMoneyTransferRequest(lower)) {
            return RoutedCommand.DirectReply("माफ़ कीजिए मालिक, मैं किसी को पैसे नहीं भेज सकता।")
        }

        // 2. Owner Instagram ID
        if (lower.contains("instagram id") ||
            lower.contains("insta id") ||
            lower.contains("इंस्टाग्राम आईडी") ||
            lower.contains("इंस्टा आईडी") ||
            (lower.contains("owner") && lower.contains("instagram")) ||
            (lower.contains("मालिक") && lower.contains("इंस्टाग्राम"))
        ) {
            return RoutedCommand.DirectReply(prefs.buildOwnerInstagramReply())
        }

        // 3. Creator Information
        if (lower.contains("किसने बनाया") ||
            lower.contains("किसने विकसित") ||
            lower.contains("तुम्हारे निर्माता") ||
            lower.contains("तुम्हारा मालिक कौन") ||
            lower.contains("who created") ||
            lower.contains("who made") ||
            lower.contains("who built") ||
            lower.contains("your creator") ||
            lower.contains("your owner")
        ) {
            return RoutedCommand.DirectReply(prefs.buildCreatorReply())
        }

        // 4. Torch ON / OFF
        if (lower.contains("टॉर्च") || lower.contains("torch") || lower.contains("flashlight") || lower.contains("फ्लैश")) {
            val turnOff = lower.contains("बंद") || lower.contains("off") || lower.contains("बुझा")
            return RoutedCommand.TorchControl(enable = !turnOff)
        }

        // 5. Volume Controls
        if (lower.contains("volume") || lower.contains("आवाज़") || lower.contains("वॉल्यूम") || lower.contains("sound") || lower.contains("mute")) {
            return when {
                lower.contains("unmute") || lower.contains("अनम्यूट") ->
                    RoutedCommand.VolumeControl(VolumeActionKind.UNMUTE)
                lower.contains("mute") || lower.contains("म्यूट") || lower.contains("चुप") ->
                    RoutedCommand.VolumeControl(VolumeActionKind.MUTE)
                lower.contains("up") || lower.contains("increase") || lower.contains("बढ़ा") || lower.contains("तेज़") || lower.contains("ज़्यादा") ->
                    RoutedCommand.VolumeControl(VolumeActionKind.UP)
                lower.contains("down") || lower.contains("decrease") || lower.contains("कम") || lower.contains("धीमा") ->
                    RoutedCommand.VolumeControl(VolumeActionKind.DOWN)
                else -> {
                    val pctMatch = Regex("(\\d{1,3})").find(lower)?.groupValues?.get(1)?.toIntOrNull()
                    if (pctMatch != null) {
                        RoutedCommand.VolumeControl(VolumeActionKind.UP, percent = pctMatch.coerceIn(0, 100))
                    } else {
                        RoutedCommand.VolumeControl(VolumeActionKind.UP)
                    }
                }
            }
        }

        // 6. Camera AI / Take Photo
        if (lower.contains("फोटो खींच") || lower.contains("photo") && (lower.contains("take") || lower.contains("click")) ||
            lower.contains("यह क्या है") || lower.contains("what is this") || lower.contains("camera ai") ||
            lower.contains("स्कैन") || lower.contains("scan")
        ) {
            val autoCapture = lower.contains("खींच") || lower.contains("take") || lower.contains("click")
            return RoutedCommand.OpenCameraVision(prompt = cleaned, autoCapture = autoCapture)
        }

        // 7. Screen Reading (Accessibility)
        if (lower.contains("स्क्रीन पढ़") || lower.contains("स्क्रीन बता") ||
            lower.contains("read screen") || lower.contains("read the screen") ||
            lower.contains("explain screen") || lower.contains("what's on my screen")
        ) {
            return RoutedCommand.ReadScreen
        }

        // 8. Notification Reading
        if (lower.contains("नोटिफिकेशन पढ़") || lower.contains("read notification") ||
            lower.contains("check notification") || lower.contains("कोई मैसेज आया")
        ) {
            return RoutedCommand.ReadNotifications
        }

        // 9. Settings Panels (Bluetooth / Wi-Fi / Accessibility / General)
        if (lower.contains("bluetooth") || lower.contains("ब्लूटूथ")) {
            return RoutedCommand.OpenSystemSettings(SettingsTarget.BLUETOOTH)
        }
        if (lower.contains("wifi") || lower.contains("wi-fi") || lower.contains("वाईफाई") || lower.contains("वाई-फाई")) {
            return RoutedCommand.OpenSystemSettings(SettingsTarget.WIFI)
        }

        // 10. Messaging (SMS, WhatsApp, Instagram) — always confirmation-gated
        parseMessagingIntent(cleaned, lower)?.let { return it }

        // 11. Contacts & Calling
        parseCallIntent(cleaned, lower)?.let { return it }

        // 12. Alarms, Timers, Reminders
        parseAlarmTimerReminder(cleaned, lower)?.let { return it }

        // 13. Save Memory
        if (lower.startsWith("याद रखो") || lower.startsWith("remember that") || lower.startsWith("remember ")) {
            val fact = cleaned
                .replace(Regex("^(याद रखो|remember that|remember)\\s*[:\\-]?\\s*", RegexOption.IGNORE_CASE), "")
                .trim()
            if (fact.isNotEmpty()) {
                return RoutedCommand.SaveMemory(label = "Voice Note", content = fact)
            }
        }

        // 14. Web Search
        if (lower.startsWith("search ") || lower.startsWith("google ") ||
            lower.contains("गूगल पर खोज") || lower.contains("इंटरनेट पर खोज") ||
            lower.contains("search on google")
        ) {
            val query = cleaned
                .replace(Regex("(?i)(search on google|search|google|गूगल पर खोजो|गूगल पर खोज|इंटरनेट पर खोजो)"), "")
                .trim()
                .ifEmpty { cleaned }
            return RoutedCommand.WebSearch(query)
        }

        // 15. Open Camera or Settings or Any Installed App
        if (lower.contains("खोलो") || lower.contains("खोल") || lower.startsWith("open ") || lower.startsWith("launch ")) {
            if (lower.contains("सेटिंग") || lower.contains("settings")) {
                return RoutedCommand.OpenSystemSettings(SettingsTarget.GENERAL)
            }
            if (lower.contains("कैमरा") || lower.contains("camera")) {
                return RoutedCommand.OpenSystemSettings(SettingsTarget.CAMERA)
            }
            val appQuery = cleaned
                .replace(Regex("(?i)(खोलो|खोल|ऐप|app|open|launch|please|कृपया)"), "")
                .trim()
            if (appQuery.isNotEmpty()) {
                return RoutedCommand.OpenInstalledApp(appQuery)
            }
        }

        // 16. Local Exact Math Calculation
        MathEvaluator.tryEvaluate(cleaned)?.let { result ->
            val formatted = MathEvaluator.formatResult(result)
            return RoutedCommand.DirectReply("जी ${prefs.preferredName}, इसका उत्तर $formatted है।")
        }

        // 17. General Gemini / AI Brain Query
        return RoutedCommand.AskAi(cleaned)
    }

    private fun isMoneyTransferRequest(lower: String): Boolean {
        if (moneyTransferKeywords.any { lower.contains(it) }) return true
        val hasMoneyNoun = lower.contains("money") || lower.contains("rupees") || lower.contains("पैसा") || lower.contains("पैसे") || lower.contains("रुपये")
        val hasSendVerb = lower.contains("send") || lower.contains("transfer") || lower.contains("pay") || lower.contains("भेज") || lower.contains("ट्रांसफर")
        return hasMoneyNoun && hasSendVerb
    }

    private fun parseCallIntent(cleaned: String, lower: String): RoutedCommand.CallContact? {
        val hindiMatch = Regex("(.+?)\\s*को\\s*(कॉल|फ़ोन|फोन)\\s*(लगाओ|करो|मिलाओ)?").find(cleaned)
        if (hindiMatch != null) {
            val target = hindiMatch.groupValues[1].trim()
            if (target.isNotEmpty()) return RoutedCommand.CallContact(target)
        }
        val enMatch = Regex("(?i)^(?:call|dial|phone)\\s+(.+)$").find(cleaned)
        if (enMatch != null) {
            val target = enMatch.groupValues[1].trim()
            if (target.isNotEmpty()) return RoutedCommand.CallContact(target)
        }
        if (lower.contains("कॉल लगाओ") || lower.contains("call ")) {
            val stripped = cleaned
                .replace(Regex("(?i)(कॉल लगाओ|कॉल करो|फ़ोन लगाओ|call)"), "")
                .trim()
            if (stripped.isNotEmpty()) return RoutedCommand.CallContact(stripped)
        }
        return null
    }

    private fun parseMessagingIntent(cleaned: String, lower: String): RoutedCommand.PrepareMessage? {
        val hasMsgCue = lower.contains("मैसेज") || lower.contains("संदेश") ||
            lower.contains("message") || lower.contains("sms") ||
            lower.contains("whatsapp") || lower.contains("व्हाट्सएप")
        if (!hasMsgCue) return null
        if (lower.contains("खोलो") || lower.startsWith("open ")) return null

        val channel = when {
            lower.contains("whatsapp") || lower.contains("व्हाट्सएप") -> MessageChannel.WHATSAPP
            lower.contains("instagram") || lower.contains("इंस्टाग्राम") -> MessageChannel.INSTAGRAM
            else -> MessageChannel.SMS
        }

        // Pattern: "<name> को <channel?> मैसेज भेजो <body?>"
        val hiMatch = Regex("(.+?)\\s*को\\s*(?:व्हाट्सएप|whatsapp|इंस्टाग्राम|instagram|एसएमएस|sms)?\\s*(?:मैसेज|संदेश|message)\\s*(?:भेजो|लिखो|करो)?\\s*[:\\-]?\\s*(.*)", RegexOption.IGNORE_CASE)
            .find(cleaned)
        if (hiMatch != null) {
            val recipient = hiMatch.groupValues[1].trim()
            val body = hiMatch.groupValues[2].trim().ifEmpty { "नमस्ते!" }
            if (recipient.isNotEmpty()) {
                return RoutedCommand.PrepareMessage(channel, recipient, body)
            }
        }

        // Pattern: "send whatsapp/sms to <name> saying <body>" or "message <name> <body>"
        val enMatch = Regex("(?i)(?:send\\s+)?(?:whatsapp|instagram|sms|message)\\s+(?:to\\s+)?(\\S+)(?:\\s+(?:saying|that|:)\\s*(.+))?").find(cleaned)
        if (enMatch != null) {
            val recipient = enMatch.groupValues[1].trim()
            val body = enMatch.groupValues[2].trim().ifEmpty { "Hello!" }
            if (recipient.isNotEmpty()) {
                return RoutedCommand.PrepareMessage(channel, recipient, body)
            }
        }
        return null
    }

    private fun parseAlarmTimerReminder(cleaned: String, lower: String): RoutedCommand? {
        if (lower.contains("अलार्म") || lower.contains("alarm")) {
            val timeMatch = Regex("(\\d{1,2})(?::(\\d{2}))?").find(lower)
            val hour = timeMatch?.groupValues?.get(1)?.toIntOrNull() ?: 7
            val minute = timeMatch?.groupValues?.get(2)?.toIntOrNull() ?: 0
            val adjustedHour = if (lower.contains("pm") || lower.contains("शाम") || lower.contains("रात")) {
                if (hour < 12) hour + 12 else hour
            } else {
                hour
            }
            return RoutedCommand.SetAlarm(adjustedHour.coerceIn(0, 23), minute.coerceIn(0, 59), "MASTER AI Alarm")
        }

        if (lower.contains("टाइमर") || lower.contains("timer")) {
            val num = Regex("(\\d+)").find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 5
            val seconds = if (lower.contains("second") || lower.contains("सेकंड")) num else num * 60
            return RoutedCommand.SetTimer(seconds, "MASTER AI Timer")
        }

        if (lower.contains("रिमाइंडर") || lower.contains("याद दिला") || lower.contains("remind me")) {
            val mins = Regex("(\\d+)\\s*(?:min|minute|मिनट)").find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 10
            val title = cleaned
                .replace(Regex("(?i)(रिमाइंडर लगाओ|याद दिलाना|remind me to|remind me|in \\d+ minutes?|\\d+ मिनट में)"), "")
                .trim()
                .ifEmpty { "MASTER AI Reminder" }
            return RoutedCommand.SaveReminder(title = title, delayMinutes = mins)
        }
        return null
    }
}
