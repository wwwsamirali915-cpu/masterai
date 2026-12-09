package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.AiStreamState
import com.example.data.ai.ConversationTurn
import com.example.data.ai.LanguageDetector
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.db.MasterDatabase
import com.example.data.db.MemoryEntryEntity
import com.example.data.db.ReminderEntity
import com.example.data.db.ReminderKind
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.AssistantPreferences
import com.example.data.preferences.PreferencesRepository
import com.example.data.preferences.VoiceGender
import com.example.data.repository.MemoryRepository
import com.example.domain.RoutedCommand
import com.example.domain.SettingsTarget
import com.example.domain.VoiceCommandRouter
import com.example.domain.VolumeActionKind
import com.example.service.CapturedNotification
import com.example.service.MasterAccessibilityService
import com.example.service.MasterNotificationListenerService
import com.example.service.MasterWakeWordService
import com.example.system.ActionResult
import com.example.system.AlarmReminderManager
import com.example.system.AppLauncherManager
import com.example.system.ConnectivityObserver
import com.example.system.ContactEntry
import com.example.system.ContactsAndMessagingManager
import com.example.system.DeviceControlManager
import com.example.system.InstalledApp
import com.example.system.PendingMessageDraft
import com.example.voice.VoiceRecognizerManager
import com.example.voice.VoiceTtsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class OrbVisualState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

class MasterViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MasterDatabase.getInstance(application)
    private val memoryRepository = MemoryRepository(database.masterDao())
    private val preferencesRepository = PreferencesRepository(application)
    private val aiRepository: AiRepository = PlaceholderAiRepository()

    private val connectivityObserver = ConnectivityObserver(application)
    private val deviceControlManager = DeviceControlManager(application)
    private val appLauncherManager = AppLauncherManager(application)
    private val contactsAndMessaging = ContactsAndMessagingManager(application)
    private val alarmReminderManager = AlarmReminderManager(application)
    private val ttsManager = VoiceTtsManager(application)
    private val speechRecognizer = VoiceRecognizerManager(application)

    val preferences: StateFlow<AssistantPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AssistantPreferences())

    val memories: StateFlow<List<MemoryEntryEntity>> = memoryRepository.allMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = memoryRepository.allReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
    val isTorchOn: StateFlow<Boolean> = deviceControlManager.isTorchOn
    val isListening: StateFlow<Boolean> = speechRecognizer.isListening
    val partialTranscript: StateFlow<String> = speechRecognizer.partialTranscript
    val rmsLevel: StateFlow<Float> = speechRecognizer.rmsLevel
    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking
    val isWakeServiceRunning: StateFlow<Boolean> = MasterWakeWordService.isRunning
    val isAccessibilityEnabled: StateFlow<Boolean> = MasterAccessibilityService.isEnabled
    val isNotificationAccessEnabled: StateFlow<Boolean> = MasterNotificationListenerService.isConnected
    val recentNotifications: StateFlow<List<CapturedNotification>> = MasterNotificationListenerService.notifications

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _turns = MutableStateFlow<List<ConversationTurn>>(
        listOf(
            ConversationTurn(
                isUser = false,
                text = "हाँ मालिक, बताइए क्या काम है?",
                language = AppLanguage.HINDI
            )
        )
    )
    val turns: StateFlow<List<ConversationTurn>> = _turns.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    private val _pendingMessageDraft = MutableStateFlow<PendingMessageDraft?>(null)
    val pendingMessageDraft: StateFlow<PendingMessageDraft?> = _pendingMessageDraft.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _visionResult = MutableStateFlow<String?>(null)
    val visionResult: StateFlow<String?> = _visionResult.asStateFlow()

    private val _navigateToVision = MutableStateFlow(false)
    val navigateToVision: StateFlow<Boolean> = _navigateToVision.asStateFlow()

    val isCloudAiConnected: Boolean get() = aiRepository.isCloudAiConnected

    init {
        refreshInstalledApps()
        viewModelScope.launch {
            MasterWakeWordService.wakeEvents.collect { command ->
                if (command.isBlank()) {
                    speakAndShow(preferences.value.buildDefaultGreeting(), AppLanguage.HINDI)
                } else {
                    processUserInput(command)
                }
            }
        }
    }

    fun consumeVisionNavigation() {
        _navigateToVision.value = false
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = appLauncherManager.getInstalledApps()
            _installedApps.value = apps
        }
    }

    fun startVoiceListening(hasMicPermission: Boolean) {
        if (!hasMicPermission) {
            _statusBanner.value = "वॉइस कमांड के लिए माइक्रोफ़ोन की अनुमति आवश्यक है।"
            return
        }
        if (isSpeaking.value) {
            ttsManager.stop()
        }
        val langTag = preferences.value.preferredLanguage.bcp47
        speechRecognizer.startListening(
            languageTag = langTag,
            onFinalResult = { recognized ->
                processUserInput(recognized)
            },
            onError = { errorMsg ->
                _statusBanner.value = errorMsg
            }
        )
    }

    fun stopVoiceListening() {
        speechRecognizer.stopListening()
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun processUserInput(rawText: String) {
        val input = rawText.trim()
        if (input.isEmpty()) return

        val prefs = preferences.value
        val detectedLang = LanguageDetector.detect(input, prefs.preferredLanguage)

        _turns.value = _turns.value + ConversationTurn(isUser = true, text = input, language = detectedLang)

        // Handle confirmation voice commands when a message draft is waiting
        val activeDraft = _pendingMessageDraft.value
        if (activeDraft != null) {
            val lower = input.lowercase()
            if (lower in listOf("हाँ", "हां", "भेजो", "yes", "confirm", "send", "ok", "ठीक है")) {
                confirmAndSendPendingMessage()
                return
            } else if (lower in listOf("नहीं", "रद्द", "cancel", "no", "stop", "मत भेजो")) {
                cancelPendingMessage()
                return
            }
        }

        val routed = VoiceCommandRouter.route(input, prefs)
        executeRoutedCommand(routed, detectedLang, prefs)
    }

    private fun executeRoutedCommand(
        command: RoutedCommand,
        detectedLang: AppLanguage,
        prefs: AssistantPreferences
    ) {
        when (command) {
            is RoutedCommand.DirectReply -> {
                speakAndShow(command.reply, detectedLang)
            }

            is RoutedCommand.TorchControl -> {
                val res = deviceControlManager.setTorch(command.enable)
                val msg = when (res) {
                    is ActionResult.Success -> if (command.enable) "जी ${prefs.preferredName}, जला रहा हूँ।" else "जी ${prefs.preferredName}, टॉर्च बंद कर रहा हूँ।"
                    is ActionResult.Failure -> res.message
                }
                speakAndShow(msg, detectedLang)
            }

            is RoutedCommand.VolumeControl -> {
                val pct = when (command.kind) {
                    VolumeActionKind.UP -> if (command.percent != null) {
                        deviceControlManager.setVolumePercent(command.percent)
                    } else {
                        deviceControlManager.adjustVolumeUp()
                    }
                    VolumeActionKind.DOWN -> deviceControlManager.adjustVolumeDown()
                    VolumeActionKind.MUTE -> deviceControlManager.setMute(true)
                    VolumeActionKind.UNMUTE -> deviceControlManager.setMute(false)
                }
                speakAndShow("जी ${prefs.preferredName}, वॉल्यूम अब $pct% पर सेट है।", detectedLang)
            }

            is RoutedCommand.OpenSystemSettings -> {
                val ok = when (command.target) {
                    SettingsTarget.BLUETOOTH -> deviceControlManager.openBluetoothSettings()
                    SettingsTarget.WIFI -> deviceControlManager.openWifiSettings()
                    SettingsTarget.GENERAL -> deviceControlManager.openSystemSettings()
                    SettingsTarget.ACCESSIBILITY -> deviceControlManager.openAccessibilitySettings()
                    SettingsTarget.NOTIFICATIONS -> deviceControlManager.openNotificationListenerSettings()
                    SettingsTarget.CAMERA -> deviceControlManager.openCameraApp()
                }
                val label = when (command.target) {
                    SettingsTarget.BLUETOOTH -> "Bluetooth सेटिंग्स"
                    SettingsTarget.WIFI -> "Wi-Fi / इंटरनेट सेटिंग्स"
                    SettingsTarget.GENERAL -> "सिस्टम सेटिंग्स"
                    SettingsTarget.ACCESSIBILITY -> "Accessibility सेटिंग्स"
                    SettingsTarget.NOTIFICATIONS -> "Notification Access"
                    SettingsTarget.CAMERA -> "कैमरा"
                }
                val reply = if (ok) {
                    "जी ${prefs.preferredName}, $label खोल रहा हूँ।"
                } else {
                    "माफ़ कीजिए ${prefs.preferredName}, $label खोली नहीं जा सकी।"
                }
                speakAndShow(reply, detectedLang)
            }

            is RoutedCommand.OpenInstalledApp -> {
                viewModelScope.launch {
                    val apps = withContext(Dispatchers.IO) {
                        _installedApps.value.ifEmpty { appLauncherManager.getInstalledApps() }
                    }
                    val match = appLauncherManager.findBestMatch(command.appQuery, apps)
                    if (match != null && appLauncherManager.launchApp(match.packageName)) {
                        speakAndShow("जी ${prefs.preferredName}, ${match.label} खोल रहा हूँ।", detectedLang)
                    } else {
                        speakAndShow(
                            "माफ़ कीजिए ${prefs.preferredName}, \"${command.appQuery}\" आपके फ़ोन में इंस्टॉल नहीं मिला।",
                            detectedLang
                        )
                    }
                }
            }

            is RoutedCommand.CallContact -> {
                if (!contactsAndMessaging.hasReadContactsPermission()) {
                    speakAndShow(
                        "संपर्क खोजने के लिए Contacts अनुमति आवश्यक है। कृपया Settings टैब या पॉपअप से अनुमति दें।",
                        detectedLang
                    )
                    return
                }
                viewModelScope.launch {
                    val matches = withContext(Dispatchers.IO) {
                        contactsAndMessaging.searchContacts(command.contactQuery)
                    }
                    val first = matches.firstOrNull()
                    if (first != null && contactsAndMessaging.initiateCall(first.phoneNumber)) {
                        speakAndShow("जी ${prefs.preferredName}, ${first.name} को कॉल लगा रहा हूँ।", detectedLang)
                    } else {
                        speakAndShow(
                            "माफ़ कीजिए ${prefs.preferredName}, \"${command.contactQuery}\" नाम का कोई संपर्क नहीं मिला।",
                            detectedLang
                        )
                    }
                }
            }

            is RoutedCommand.PrepareMessage -> {
                viewModelScope.launch {
                    val contact = if (contactsAndMessaging.hasReadContactsPermission()) {
                        withContext(Dispatchers.IO) {
                            contactsAndMessaging.searchContacts(command.recipientQuery).firstOrNull()
                        }
                    } else null
                    val draft = PendingMessageDraft(
                        channel = command.channel,
                        recipientName = contact?.name ?: command.recipientQuery,
                        phoneNumber = contact?.phoneNumber,
                        messageBody = command.messageBody
                    )
                    _pendingMessageDraft.value = draft
                    speakAndShow(
                        "कृपया पुष्टि करें ${prefs.preferredName}: क्या मैं ${draft.recipientName} को ${draft.channel.label} पर यह संदेश भेज दूँ — \"${draft.messageBody}\"?",
                        detectedLang
                    )
                }
            }

            is RoutedCommand.OpenCameraVision -> {
                _navigateToVision.value = true
                speakAndShow("जी ${prefs.preferredName}, Camera AI विज़न खोल रहा हूँ।", detectedLang)
            }

            RoutedCommand.ReadScreen -> {
                if (!isAccessibilityEnabled.value) {
                    speakAndShow(
                        "स्क्रीन पढ़ने के लिए MASTER AI Accessibility सेवा की अनुमति आवश्यक है। मैं Accessibility सेटिंग्स खोल रहा हूँ।",
                        detectedLang
                    )
                    deviceControlManager.openAccessibilitySettings()
                } else {
                    val screenText = MasterAccessibilityService.readCurrentScreenOnDemand()
                    if (screenText.isNullOrBlank()) {
                        speakAndShow("वर्तमान स्क्रीन पर कोई पठनीय टेक्स्ट नहीं मिला।", detectedLang)
                    } else {
                        speakAndShow("स्क्रीन पर यह दिख रहा है:\n$screenText", detectedLang)
                    }
                }
            }

            RoutedCommand.ReadNotifications -> {
                if (!isNotificationAccessEnabled.value) {
                    speakAndShow(
                        "नोटिफिकेशन पढ़ने के लिए Notification Access अनुमति आवश्यक है। कृपया सेटिंग्स में MASTER AI को सक्षम करें।",
                        detectedLang
                    )
                    deviceControlManager.openNotificationListenerSettings()
                } else {
                    val list = recentNotifications.value
                    if (list.isEmpty()) {
                        speakAndShow("अभी कोई नया नोटिफिकेशन नहीं है।", detectedLang)
                    } else {
                        val summary = list.take(5).joinToString("\n") { "• ${it.title}: ${it.text}" }
                        speakAndShow("हाल के नोटिफिकेशन:\n$summary", detectedLang)
                    }
                }
            }

            is RoutedCommand.SetAlarm -> {
                val ok = alarmReminderManager.launchSystemAlarm(command.hour, command.minute, command.label)
                viewModelScope.launch {
                    memoryRepository.addReminder(
                        ReminderEntity(
                            title = "Alarm ${command.hour}:${command.minute.toString().padStart(2, '0')}",
                            triggerAtMillis = System.currentTimeMillis() + 3_600_000L,
                            kind = ReminderKind.ALARM.name
                        )
                    )
                }
                val reply = if (ok) {
                    "जी ${prefs.preferredName}, ${command.hour}:${command.minute.toString().padStart(2, '0')} का अलार्म सेट कर रहा हूँ।"
                } else {
                    "अलार्म स्थानीय सूची में सेव किया गया है।"
                }
                speakAndShow(reply, detectedLang)
            }

            is RoutedCommand.SetTimer -> {
                val ok = alarmReminderManager.launchSystemTimer(command.seconds, command.label)
                val mins = command.seconds / 60
                val reply = if (ok) {
                    "जी ${prefs.preferredName}, ${if (mins > 0) "$mins मिनट" else "${command.seconds} सेकंड"} का टाइमर शुरू कर रहा हूँ।"
                } else {
                    "टाइमर ऐप उपलब्ध नहीं है।"
                }
                speakAndShow(reply, detectedLang)
            }

            is RoutedCommand.SaveReminder -> {
                addReminder(command.title, command.delayMinutes)
                speakAndShow(
                    "जी ${prefs.preferredName}, ${command.delayMinutes} मिनट बाद \"${command.title}\" का रिमाइंडर सेट कर दिया गया है।",
                    detectedLang
                )
            }

            is RoutedCommand.SaveMemory -> {
                addMemory(command.label, command.content, "Voice Memory")
                speakAndShow("जी ${prefs.preferredName}, मैंने यह बात याद रख ली है: \"${command.content}\"।", detectedLang)
            }

            is RoutedCommand.WebSearch -> {
                if (!isOnline.value) {
                    speakAndShow("अभी इंटरनेट ऑफलाइन है। ऑनलाइन होने पर वेब खोज की जा सकेगी।", detectedLang)
                } else {
                    deviceControlManager.openWebSearch(command.query)
                    speakAndShow("जी ${prefs.preferredName}, \"${command.query}\" इंटरनेट पर खोज रहा हूँ।", detectedLang)
                }
            }

            is RoutedCommand.AskAi -> {
                if (!isOnline.value) {
                    speakAndShow(
                        "अभी आप ऑफलाइन हैं। ऑफलाइन मोड में ऐप खोलना, टॉर्च, वॉल्यूम, कैलकुलेटर, लोकल रिमाइंडर और मेमोरी काम करते हैं।",
                        detectedLang
                    )
                    return
                }
                runAiQuery(command.prompt, detectedLang, prefs)
            }
        }
    }

    private fun runAiQuery(prompt: String, lang: AppLanguage, prefs: AssistantPreferences) {
        viewModelScope.launch {
            val memoryContext = memories.value.map { "${it.label}: ${it.content}" }
            aiRepository.askAssistant(
                prompt = prompt,
                detectedLanguage = lang,
                preferredName = prefs.preferredName,
                history = _turns.value.takeLast(8),
                memoryContext = memoryContext,
                screenContext = if (isAccessibilityEnabled.value) {
                    MasterAccessibilityService.readCurrentScreenOnDemand()
                } else null
            ).collect { state ->
                when (state) {
                    AiStreamState.Loading -> _isThinking.value = true
                    is AiStreamState.Streaming -> _isThinking.value = true
                    is AiStreamState.Success -> {
                        _isThinking.value = false
                        speakAndShow(state.text, lang, isPlaceholderAi = state.isPlaceholder)
                    }
                    is AiStreamState.Error -> {
                        _isThinking.value = false
                        speakAndShow(state.message, lang)
                    }
                }
            }
        }
    }

    fun analyzeCameraImage(bitmap: Bitmap, prompt: String) {
        val prefs = preferences.value
        val lang = LanguageDetector.detect(prompt, prefs.preferredLanguage)
        viewModelScope.launch {
            aiRepository.analyzeImage(
                bitmap = bitmap,
                prompt = prompt.ifBlank { "What is in this image and what text is visible?" },
                detectedLanguage = lang,
                preferredName = prefs.preferredName
            ).collect { state ->
                when (state) {
                    AiStreamState.Loading -> {
                        _isThinking.value = true
                        _visionResult.value = "विश्लेषण हो रहा है…"
                    }
                    is AiStreamState.Streaming -> _visionResult.value = state.partialText
                    is AiStreamState.Success -> {
                        _isThinking.value = false
                        _visionResult.value = state.text
                        if (prefs.autoSpeakReplies) {
                            ttsManager.speak(state.text, lang, prefs.voiceGender, prefs.speechRate)
                        }
                    }
                    is AiStreamState.Error -> {
                        _isThinking.value = false
                        _visionResult.value = state.message
                    }
                }
            }
        }
    }

    fun confirmAndSendPendingMessage() {
        val draft = _pendingMessageDraft.value ?: return
        _pendingMessageDraft.value = null
        val res = contactsAndMessaging.dispatchConfirmedMessage(draft)
        val msg = when (res) {
            is ActionResult.Success -> res.message
            is ActionResult.Failure -> res.message
        }
        speakAndShow(msg, preferences.value.preferredLanguage)
    }

    fun cancelPendingMessage() {
        _pendingMessageDraft.value = null
        speakAndShow("ठीक है ${preferences.value.preferredName}, संदेश रद्द कर दिया गया है।", AppLanguage.HINDI)
    }

    fun launchInstalledApp(app: InstalledApp) {
        if (appLauncherManager.launchApp(app.packageName)) {
            speakAndShow("जी ${preferences.value.preferredName}, ${app.label} खोल रहा हूँ।", AppLanguage.HINDI)
        } else {
            _statusBanner.value = "${app.label} खोला नहीं जा सका।"
        }
    }

    fun toggleTorch() {
        val target = !isTorchOn.value
        val res = deviceControlManager.setTorch(target)
        if (res is ActionResult.Failure) {
            _statusBanner.value = res.message
        }
    }

    fun adjustVolumeUp() {
        deviceControlManager.adjustVolumeUp()
    }

    fun adjustVolumeDown() {
        deviceControlManager.adjustVolumeDown()
    }

    fun openBluetoothSettings() = deviceControlManager.openBluetoothSettings()
    fun openWifiSettings() = deviceControlManager.openWifiSettings()
    fun openAccessibilitySettings() = deviceControlManager.openAccessibilitySettings()
    fun openNotificationListenerSettings() = deviceControlManager.openNotificationListenerSettings()

    fun searchContacts(query: String): List<ContactEntry> = contactsAndMessaging.searchContacts(query)
    fun callContact(phone: String) = contactsAndMessaging.initiateCall(phone)

    fun toggleWakeWordService(enable: Boolean, hasMicPermission: Boolean) {
        if (enable && !hasMicPermission) {
            _statusBanner.value = "वेक वर्ड सेवा के लिए माइक्रोफ़ोन की अनुमति आवश्यक है।"
            return
        }
        val app = getApplication<Application>()
        viewModelScope.launch {
            preferencesRepository.updateWakeWordEnabled(enable)
        }
        val intent = Intent(app, MasterWakeWordService::class.java)
        if (enable) {
            ContextCompat.startForegroundService(app, intent)
        } else {
            intent.action = MasterWakeWordService.ACTION_STOP
            app.startService(intent)
        }
    }

    fun addMemory(label: String, content: String, category: String = "Preference") {
        if (label.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            memoryRepository.addMemory(label, content, category)
        }
    }

    fun updateMemory(entry: MemoryEntryEntity) {
        viewModelScope.launch {
            memoryRepository.updateMemory(entry)
        }
    }

    fun deleteMemory(id: Int) {
        viewModelScope.launch {
            memoryRepository.deleteMemory(id)
        }
    }

    fun addReminder(title: String, delayMinutes: Int) {
        val triggerAt = System.currentTimeMillis() + delayMinutes.coerceAtLeast(1) * 60_000L
        viewModelScope.launch {
            val id = memoryRepository.addReminder(
                ReminderEntity(
                    title = title.ifBlank { "MASTER Reminder" },
                    triggerAtMillis = triggerAt,
                    kind = ReminderKind.REMINDER.name
                )
            ).toInt()
            alarmReminderManager.scheduleLocalReminder(id, title, triggerAt)
        }
    }

    fun toggleReminderCompleted(reminder: ReminderEntity) {
        viewModelScope.launch {
            memoryRepository.setReminderCompleted(reminder.id, !reminder.isCompleted)
        }
    }

    fun deleteReminder(id: Int) {
        alarmReminderManager.cancelLocalReminder(id)
        viewModelScope.launch {
            memoryRepository.deleteReminder(id)
        }
    }

    fun updatePreferredName(name: String) = viewModelScope.launch { preferencesRepository.updatePreferredName(name) }
    fun updateLanguage(lang: AppLanguage) = viewModelScope.launch { preferencesRepository.updateLanguage(lang) }
    fun updateVoiceGender(gender: VoiceGender) = viewModelScope.launch { preferencesRepository.updateVoiceGender(gender) }
    fun updateSpeechRate(rate: Float) = viewModelScope.launch { preferencesRepository.updateSpeechRate(rate) }
    fun updateAutoSpeak(enabled: Boolean) = viewModelScope.launch { preferencesRepository.updateAutoSpeak(enabled) }
    fun updateCreatorInfo(name: String, village: String, district: String, instagram: String) =
        viewModelScope.launch { preferencesRepository.updateCreatorInfo(name, village, district, instagram) }

    private fun speakAndShow(text: String, language: AppLanguage, isPlaceholderAi: Boolean = false) {
        _turns.value = _turns.value + ConversationTurn(
            isUser = false,
            text = text,
            language = language,
            isPlaceholderAi = isPlaceholderAi
        )
        val prefs = preferences.value
        if (prefs.autoSpeakReplies) {
            ttsManager.speak(text, language, prefs.voiceGender, prefs.speechRate)
        }
    }

    override fun onCleared() {
        super.onCleared()
        connectivityObserver.release()
        deviceControlManager.release()
        speechRecognizer.destroy()
        ttsManager.shutdown()
    }
}
