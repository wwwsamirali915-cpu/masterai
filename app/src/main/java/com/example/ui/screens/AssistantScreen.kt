package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.ScreenSearchDesktop
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ai.ConversationTurn
import com.example.data.preferences.AssistantPreferences
import com.example.system.PendingMessageDraft
import com.example.ui.components.MasterAiOrb
import com.example.ui.components.MasterLogoBadge
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MintOnline
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.VoidBackground
import com.example.ui.viewmodel.OrbVisualState

private data class QuickChip(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun AssistantScreen(
    preferences: AssistantPreferences,
    isOnline: Boolean,
    isTorchOn: Boolean,
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    isWakeServiceRunning: Boolean,
    isCloudAiConnected: Boolean,
    partialTranscript: String,
    rmsLevel: Float,
    turns: List<ConversationTurn>,
    pendingMessageDraft: PendingMessageDraft?,
    statusBanner: String?,
    onStartVoice: (Boolean) -> Unit,
    onStopVoice: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSubmitTextCommand: (String) -> Unit,
    onConfirmMessage: () -> Unit,
    onCancelMessage: () -> Unit,
    onToggleTorch: () -> Unit,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenVision: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var commandText by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onStartVoice(granted)
    }

    val orbState = when {
        isListening -> OrbVisualState.LISTENING
        isThinking -> OrbVisualState.THINKING
        isSpeaking -> OrbVisualState.SPEAKING
        else -> OrbVisualState.IDLE
    }

    val latestAssistantTurn = turns.lastOrNull { !it.isUser }
    val latestUserTurn = turns.lastOrNull { it.isUser }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VoidBackground, Color(0xFF0A1024), VoidBackground)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: MASTER Logo + Online/Offline & Wake Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MasterLogoBadge()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isWakeServiceRunning) {
                        Surface(
                            shape = CircleShape,
                            color = NeonPurple.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = "Wake word active",
                                    tint = PlasmaCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "मास्टर",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (isOnline) MintOnline.copy(alpha = 0.16f) else AmberWarn.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (isOnline) MintOnline.copy(alpha = 0.6f) else AmberWarn.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.testTag("network_status_pill")
                    ) {
                        Text(
                            text = if (isOnline) stringResource(R.string.status_online) else stringResource(R.string.status_offline),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOnline) MintOnline else AmberWarn,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Transparent Firebase Notice when Cloud Gemini is in placeholder mode
            if (!isCloudAiConnected) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NebulaSurface.copy(alpha = 0.85f)),
                    border = BorderStroke(1.dp, CosmicBorder),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = PlasmaCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.firebase_notice_banner),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(visible = statusBanner != null) {
                statusBanner?.let { banner ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = RoseAlert.copy(alpha = 0.16f)),
                        border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = onDismissBanner) {
                                Text("OK")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Central Glowing AI Orb
            MasterAiOrb(
                orbState = orbState,
                rmsLevel = rmsLevel,
                isOnline = isOnline,
                onClick = {
                    when {
                        isListening -> onStopVoice()
                        isSpeaking -> onStopSpeaking()
                        else -> {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onStartVoice(true)
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = when (orbState) {
                    OrbVisualState.LISTENING -> if (partialTranscript.isNotBlank()) partialTranscript else stringResource(R.string.orb_listening)
                    OrbVisualState.THINKING -> stringResource(R.string.orb_thinking)
                    OrbVisualState.SPEAKING -> stringResource(R.string.orb_speaking)
                    OrbVisualState.IDLE -> stringResource(R.string.orb_tap_to_speak)
                },
                style = MaterialTheme.typography.titleMedium,
                color = PlasmaCyan,
                textAlign = TextAlign.Center
            )

            if (isSpeaking) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = onStopSpeaking) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Stop speaking", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("रोकें / Stop")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Confirmation Card Before Sending Any Message (Rule 8)
            AnimatedVisibility(visible = pendingMessageDraft != null) {
                pendingMessageDraft?.let { draft ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NebulaSurfaceElevated),
                        border = BorderStroke(1.dp, PlasmaCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .testTag("message_confirmation_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.msg_confirm_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = PlasmaCyan
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${draft.channel.label} → ${draft.recipientName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "\"${draft.messageBody}\"",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onCancelMessage,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cancel_message_button")
                                ) {
                                    Text(stringResource(R.string.msg_confirm_cancel))
                                }
                                Button(
                                    onClick = onConfirmMessage,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("confirm_message_button")
                                ) {
                                    Text(stringResource(R.string.msg_confirm_send))
                                }
                            }
                        }
                    }
                }
            }

            // Voice-first Response Card (Shows current spoken reply cleanly)
            Card(
                colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                border = BorderStroke(1.dp, CosmicBorder),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_response_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (latestUserTurn != null) {
                        Text(
                            text = "${preferences.preferredName}: ${latestUserTurn.text}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = latestAssistantTurn?.text ?: preferences.buildDefaultGreeting(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Real Device Action Chips
            val quickChips = listOf(
                QuickChip(
                    label = if (isTorchOn) "टॉर्च बंद" else "टॉर्च जलाओ",
                    icon = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    onClick = onToggleTorch
                ),
                QuickChip("Vol +", Icons.AutoMirrored.Rounded.VolumeUp, onVolumeUp),
                QuickChip("Vol -", Icons.AutoMirrored.Rounded.VolumeDown, onVolumeDown),
                QuickChip("Bluetooth", Icons.Rounded.Bluetooth, onOpenBluetooth),
                QuickChip("Wi-Fi", Icons.Rounded.Wifi, onOpenWifi),
                QuickChip("Vision AI", Icons.Rounded.CameraAlt, onOpenVision),
                QuickChip("स्क्रीन पढ़ो", Icons.Rounded.ScreenSearchDesktop) {
                    onSubmitTextCommand("स्क्रीन पढ़ो")
                },
                QuickChip("नोटिफिकेशन", Icons.Rounded.NotificationsActive) {
                    onSubmitTextCommand("नोटिफिकेशन पढ़ो")
                }
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(quickChips) { chip ->
                    AssistChip(
                        onClick = chip.onClick,
                        label = { Text(chip.label, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(
                                imageVector = chip.icon,
                                contentDescription = chip.label,
                                tint = PlasmaCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = NebulaSurfaceElevated,
                            labelColor = Color.White
                        ),
                        border = BorderStroke(1.dp, CosmicBorder)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Compact Fallback Command Bar (useful in silent environments or devices without Mic)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commandText,
                    onValueChange = { commandText = it },
                    placeholder = {
                        Text(
                            text = "बोलें या लिखें: \"मास्टर, टॉर्च जलाओ\"",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PlasmaCyan,
                        unfocusedBorderColor = CosmicBorder,
                        focusedContainerColor = NebulaSurface,
                        unfocusedContainerColor = NebulaSurface
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (commandText.isNotBlank()) {
                                onSubmitTextCommand(commandText)
                                commandText = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_input")
                )

                FilledTonalIconButton(
                    onClick = {
                        if (commandText.isNotBlank()) {
                            onSubmitTextCommand(commandText)
                            commandText = ""
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("send_command_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send voice or text command",
                        tint = PlasmaCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
