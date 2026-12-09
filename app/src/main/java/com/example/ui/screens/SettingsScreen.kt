package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.AssistantPreferences
import com.example.data.preferences.VoiceGender
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MintOnline
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.VoidBackground

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: AssistantPreferences,
    isWakeServiceRunning: Boolean,
    isAccessibilityEnabled: Boolean,
    isNotificationAccessEnabled: Boolean,
    onUpdatePreferredName: (String) -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onUpdateVoiceGender: (VoiceGender) -> Unit,
    onUpdateSpeechRate: (Float) -> Unit,
    onUpdateAutoSpeak: (Boolean) -> Unit,
    onToggleWakeWordService: (Boolean, Boolean) -> Unit,
    onUpdateCreatorInfo: (String, String, String, String) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val micGranted = result[Manifest.permission.RECORD_AUDIO] == true
        onToggleWakeWordService(micGranted, micGranted)
    }

    var preferredName by remember(preferences.preferredName) { mutableStateOf(preferences.preferredName) }
    var creatorName by remember(preferences.creatorName) { mutableStateOf(preferences.creatorName) }
    var creatorVillage by remember(preferences.creatorVillage) { mutableStateOf(preferences.creatorVillage) }
    var creatorDistrict by remember(preferences.creatorDistrict) { mutableStateOf(preferences.creatorDistrict) }
    var creatorInstagram by remember(preferences.creatorInstagram) { mutableStateOf(preferences.creatorInstagram) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Personalisation & Privacy",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )

            // Personalisation Card
            Card(
                colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                border = BorderStroke(1.dp, CosmicBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("वॉइस और व्यक्तिगत सेटिंग्स", style = MaterialTheme.typography.titleMedium, color = PlasmaCyan)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = preferredName,
                            onValueChange = { preferredName = it },
                            label = { Text("पसंदीदा संबोधन (Default: मालिक)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PlasmaCyan,
                                unfocusedBorderColor = CosmicBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onUpdatePreferredName(preferredName) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                        ) {
                            Text("Save")
                        }
                    }

                    Text("भाषा (Language)", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = preferences.preferredLanguage == lang,
                                onClick = { onUpdateLanguage(lang) },
                                label = { Text(lang.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonPurple.copy(alpha = 0.35f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text("आवाज़ का प्रकार (Voice Option)", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceGender.entries.forEach { gender ->
                            FilterChip(
                                selected = preferences.voiceGender == gender,
                                onClick = { onUpdateVoiceGender(gender) },
                                label = { Text(gender.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlue.copy(alpha = 0.35f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text(
                        text = "बोलने की गति (Speech Rate): ${"%.1f".format(preferences.speechRate)}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                    Slider(
                        value = preferences.speechRate,
                        onValueChange = onUpdateSpeechRate,
                        valueRange = 0.6f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = PlasmaCyan, activeTrackColor = NeonPurple)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("उत्तर ज़ोर से बोलें (Auto Speak)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Switch(
                            checked = preferences.autoSpeakReplies,
                            onCheckedChange = onUpdateAutoSpeak
                        )
                    }
                }
            }

            // Wake Word Foreground Service Card
            Card(
                colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                border = BorderStroke(1.dp, CosmicBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wake Word: \"मास्टर\"", style = MaterialTheme.typography.titleMedium, color = PlasmaCyan)
                            Text(
                                text = if (isWakeServiceRunning) "Foreground Mic Listener सक्रिय" else "निष्क्रिय",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isWakeServiceRunning) MintOnline else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isWakeServiceRunning,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        onToggleWakeWordService(true, true)
                                    } else {
                                        val perms = buildList {
                                            add(Manifest.permission.RECORD_AUDIO)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                add(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }.toTypedArray()
                                        micPermLauncher.launch(perms)
                                    }
                                } else {
                                    onToggleWakeWordService(false, true)
                                }
                            },
                            modifier = Modifier.testTag("wake_word_switch")
                        )
                    }
                    Text(
                        text = "Android नीति व सुरक्षा जानकारी: स्क्रीन अनलॉक होने पर Foreground Microphone Service \"मास्टर\" सुन सकती है। स्क्रीन पूरी तरह बंद/लॉक होने पर हार्डवेयर DSP हॉटवर्ड केवल सिस्टम असिस्टेंट के लिए आरक्षित होता है; कुछ डिवाइस बैटरी व OEM नीति के अनुसार बैकग्राउंड माइक रोक सकते हैं।",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Optional Accessibility & Notification Permissions
            Card(
                colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                border = BorderStroke(1.dp, CosmicBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ऐच्छिक सिस्टम अनुमतियाँ (Opt-In)", style = MaterialTheme.typography.titleMedium, color = PlasmaCyan)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Screen Reading (Accessibility)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text(
                                text = if (isAccessibilityEnabled) "सक्षम" else "अक्षम (केवल आदेश पर स्क्रीन पढ़ता है)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isAccessibilityEnabled) MintOnline else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = onOpenAccessibilitySettings) {
                            Text("Configure")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notification Reader", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text(
                                text = if (isNotificationAccessEnabled) "सक्षम" else "अक्षम",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isNotificationAccessEnabled) MintOnline else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = onOpenNotificationSettings) {
                            Text("Configure")
                        }
                    }
                }
            }

            // Configurable Creator Information
            Card(
                colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                border = BorderStroke(1.dp, CosmicBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Creator & Owner Information", style = MaterialTheme.typography.titleMedium, color = PlasmaCyan)
                    OutlinedTextField(
                        value = creatorName,
                        onValueChange = { creatorName = it },
                        label = { Text("Creator Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = creatorVillage,
                        onValueChange = { creatorVillage = it },
                        label = { Text("Village") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = creatorDistrict,
                        onValueChange = { creatorDistrict = it },
                        label = { Text("District / State") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = creatorInstagram,
                        onValueChange = { creatorInstagram = it },
                        label = { Text("Instagram ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUpdateCreatorInfo(creatorName, creatorVillage, creatorDistrict, creatorInstagram) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Update Creator Info")
                    }
                }
            }

            // Security & Signed APK Guide
            Card(
                colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                border = BorderStroke(1.dp, CosmicBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Security & Signed APK Policy", style = MaterialTheme.typography.titleMedium, color = PlasmaCyan)
                    Text(
                        text = "• स्थायी नियम: MASTER AI कभी भी पैसे, UPI या बैंक ट्रांसफर नहीं करता।\n" +
                            "• APK सुरक्षा: स्रोत कोड में कोई हार्डकोडेड API Key शामिल नहीं है।\n" +
                            "• Signed Release APK: Android Studio में Build > Generate Signed Bundle / APK चुनें या KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD सेट करके `gradle assembleRelease` चलाएँ।",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
