package com.example.data.preferences

enum class AppLanguage(val code: String, val displayName: String, val bcp47: String) {
    AUTO("auto", "Auto Detect (स्वतः पहचान)", "hi-IN"),
    HINDI("hi", "हिन्दी (Hindi)", "hi-IN"),
    ENGLISH("en", "English", "en-IN"),
    BHOJPURI("bho", "भोजपुरी (Bhojpuri)", "hi-IN"),
    MAITHILI("mai", "मैथिली (Maithili)", "hi-IN")
}

enum class VoiceGender(val displayName: String) {
    FEMALE("Female (महिला आवाज़)"),
    MALE("Male (पुरुष आवाज़)")
}

data class AssistantPreferences(
    val preferredName: String = "मालिक",
    val preferredLanguage: AppLanguage = AppLanguage.AUTO,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val speechRate: Float = 1.0f,
    val wakeWordEnabled: Boolean = false,
    val autoSpeakReplies: Boolean = true,
    val creatorName: String = "MD समीर",
    val creatorVillage: String = "सिरादे पट्टी",
    val creatorDistrict: String = "बिहार के सहरसा जिले",
    val creatorInstagram: String = "Mister Sameer FFX"
) {
    fun buildDefaultGreeting(): String = "हाँ $preferredName, बताइए क्या काम है?"

    fun buildCreatorReply(): String =
        "मुझे $creatorName ने बनाया है। वे $creatorDistrict के $creatorVillage गाँव से हैं।"

    fun buildOwnerInstagramReply(): String =
        "मेरे $preferredName की Instagram ID $creatorInstagram है।"
}
