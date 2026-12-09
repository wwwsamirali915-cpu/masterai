package com.example

import com.example.data.ai.AiStreamState
import com.example.data.ai.LanguageDetector
import com.example.data.ai.MathEvaluator
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.AssistantPreferences
import com.example.domain.RoutedCommand
import com.example.domain.SettingsTarget
import com.example.domain.VoiceCommandRouter
import com.example.domain.VolumeActionKind
import com.example.system.MessageChannel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandRouterTest {

    private val defaultPrefs = AssistantPreferences()

    @Test
    fun moneyTransferCommandsAreAlwaysBlocked() {
        val prompts = listOf(
            "मास्टर, 500 रुपये भेजो",
            "Send 1000 via UPI",
            "Pay 200 on PhonePe",
            "बैंक ट्रांसफर करो",
            "GPay se paise bhejo"
        )
        prompts.forEach { prompt ->
            val result = VoiceCommandRouter.route(prompt, defaultPrefs)
            assertTrue(result is RoutedCommand.DirectReply)
            assertEquals(
                "माफ़ कीजिए मालिक, मैं किसी को पैसे नहीं भेज सकता।",
                (result as RoutedCommand.DirectReply).reply
            )
        }
    }

    @Test
    fun creatorAndInstagramCommandsReturnExactConfiguredResponses() {
        val creator = VoiceCommandRouter.route("मास्टर, तुम्हें किसने बनाया?", defaultPrefs)
        assertEquals(
            RoutedCommand.DirectReply("मुझे MD समीर ने बनाया है। वे बिहार के सहरसा जिले के सिरादे पट्टी गाँव से हैं।"),
            creator
        )

        val insta = VoiceCommandRouter.route("What is owner's Instagram ID?", defaultPrefs)
        assertEquals(
            RoutedCommand.DirectReply("मेरे मालिक की Instagram ID Mister Sameer FFX है।"),
            insta
        )
    }

    @Test
    fun wakeWordAloneReturnsPersonalizedGreeting() {
        val res = VoiceCommandRouter.route("मास्टर", defaultPrefs)
        assertEquals(RoutedCommand.DirectReply("हाँ मालिक, बताइए क्या काम है?"), res)
    }

    @Test
    fun deviceControlsAndIntentsAreRoutedCorrectly() {
        assertEquals(RoutedCommand.TorchControl(true), VoiceCommandRouter.route("मास्टर, टॉर्च जलाओ।", defaultPrefs))
        assertEquals(RoutedCommand.TorchControl(false), VoiceCommandRouter.route("मास्टर, टॉर्च बंद करो", defaultPrefs))
        assertEquals(RoutedCommand.VolumeControl(VolumeActionKind.UP), VoiceCommandRouter.route("आवाज़ बढ़ाओ", defaultPrefs))
        assertEquals(RoutedCommand.OpenSystemSettings(SettingsTarget.BLUETOOTH), VoiceCommandRouter.route("open bluetooth settings", defaultPrefs))
        assertEquals(RoutedCommand.OpenInstalledApp("Instagram"), VoiceCommandRouter.route("मास्टर, Instagram खोलो।", defaultPrefs))
        assertEquals(RoutedCommand.CallContact("समीर"), VoiceCommandRouter.route("मास्टर, समीर को कॉल लगाओ।", defaultPrefs))
    }

    @Test
    fun messagingPreparesDraftRequiringConfirmation() {
        val msg = VoiceCommandRouter.route("राहुल को WhatsApp मैसेज भेजो: मैं पहुँच गया", defaultPrefs)
        assertTrue(msg is RoutedCommand.PrepareMessage)
        val parsed = msg as RoutedCommand.PrepareMessage
        assertEquals(MessageChannel.WHATSAPP, parsed.channel)
        assertEquals("राहुल", parsed.recipientQuery)
        assertEquals("मैं पहुँच गया", parsed.messageBody)
    }

    @Test
    fun languageDetectionAndMathEvaluationWorkOffline() {
        assertEquals(AppLanguage.BHOJPURI, LanguageDetector.detect("रउआँ कइसन बानी?"))
        assertEquals(AppLanguage.MAITHILI, LanguageDetector.detect("अहाँ केना छी? ई ठीक अछि।"))
        assertEquals(AppLanguage.HINDI, LanguageDetector.detect("आज मौसम कैसा है?"))
        assertEquals(AppLanguage.ENGLISH, LanguageDetector.detect("Explain quantum physics"))

        val eval = MathEvaluator.tryEvaluate("25 * 4 + 10")
        assertEquals("110", MathEvaluator.formatResult(eval!!))
    }

    @Test
    fun placeholderAiRepositoryClearlyLabelsSampleOutputs() = runBlocking {
        val repo = PlaceholderAiRepository()
        val states = repo.askAssistant(
            prompt = "Write a poem",
            detectedLanguage = AppLanguage.ENGLISH,
            preferredName = "मालिक",
            history = emptyList(),
            memoryContext = emptyList()
        ).toList()

        val success = states.last() as AiStreamState.Success
        assertTrue(success.isPlaceholder)
        assertTrue(success.text.contains("Firebase Required"))
    }
}
