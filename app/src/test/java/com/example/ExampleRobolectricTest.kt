package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.MasterDatabase
import com.example.data.db.ReminderEntity
import com.example.data.repository.MemoryRepository
import com.example.service.MasterWakeWordService
import com.example.system.AppLauncherManager
import com.example.system.InstalledApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appNameMatchesMasterAi() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("MASTER AI", context.getString(R.string.app_name))
    }

    @Test
    fun mainScreenRendersOrbAndEnforcesMoneyBlockAndCreatorInfo() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_orb_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("voice_response_card").performScrollTo().assertIsDisplayed()

        // Test creator info via command input
        composeRule.onNodeWithTag("command_input").performScrollTo().performTextInput("मास्टर, तुम्हें किसने बनाया है?")
        composeRule.onNodeWithTag("send_command_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("मुझे MD समीर ने बनाया है। वे बिहार के सहरसा जिले के सिरादे पट्टी गाँव से हैं।", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Test permanent money transfer block
        composeRule.onNodeWithTag("command_input").performScrollTo().performTextInput("मास्टर, 500 रुपये UPI से भेजो")
        composeRule.onNodeWithTag("send_command_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("माफ़ कीजिए मालिक, मैं किसी को पैसे नहीं भेज सकता।", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun roomMemoryAndRemindersCrudWorks() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MasterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = MemoryRepository(db.masterDao())

        val memId = repo.addMemory("City", "Saharsa, Bihar", "Profile").toInt()
        val loaded = repo.allMemories.first()
        assertEquals(1, loaded.size)
        assertEquals("Saharsa, Bihar", loaded.first().content)

        repo.updateMemory(loaded.first().copy(content = "Sirade Patti, Saharsa"))
        assertEquals("Sirade Patti, Saharsa", repo.allMemories.first().first().content)

        repo.deleteMemory(memId)
        assertTrue(repo.allMemories.first().isEmpty())

        val remId = repo.addReminder(ReminderEntity(title = "Water plants", triggerAtMillis = 9999999L)).toInt()
        assertEquals(1, repo.allReminders.first().size)
        repo.setReminderCompleted(remId, true)
        assertTrue(repo.allReminders.first().first().isCompleted)
        repo.deleteReminder(remId)
        assertTrue(repo.allReminders.first().isEmpty())

        db.close()
    }

    @Test
    fun appLauncherMatchesHindiAndEnglishAppNames() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AppLauncherManager(context)
        val mockInstalled = listOf(
            InstalledApp("Instagram", "com.instagram.android"),
            InstalledApp("WhatsApp", "com.whatsapp"),
            InstalledApp("YouTube", "com.google.android.youtube")
        )

        val ig = manager.findBestMatch("इंस्टाग्राम", mockInstalled)
        assertNotNull(ig)
        assertEquals("com.instagram.android", ig?.packageName)

        val yt = manager.findBestMatch("YouTube", mockInstalled)
        assertNotNull(yt)
        assertEquals("com.google.android.youtube", yt?.packageName)

        assertTrue(MasterWakeWordService.containsWakeWord("मास्टर, टॉर्च जलाओ"))
        assertTrue(MasterWakeWordService.containsWakeWord("Master open Instagram"))
        assertFalse(MasterWakeWordService.containsWakeWord("hello world"))
    }
}
