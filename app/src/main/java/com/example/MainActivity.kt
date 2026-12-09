package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.service.MasterWakeWordService
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CameraVisionScreen
import com.example.ui.screens.DeviceHubScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MasterAiTheme
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.VoidBackground
import com.example.ui.viewmodel.MasterViewModel

private data class NavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItem("assistant", R.string.nav_assistant, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    NavItem("camera", R.string.nav_camera, Icons.Rounded.CameraAlt, Icons.Outlined.CameraAlt),
    NavItem("apps", R.string.nav_apps, Icons.Rounded.Apps, Icons.Outlined.Apps),
    NavItem("memory", R.string.nav_memory, Icons.Rounded.Memory, Icons.Outlined.Memory),
    NavItem("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MasterAiTheme {
                MasterAiApp(initialIntent = intent)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
fun MasterAiApp(
    initialIntent: Intent? = null,
    viewModel: MasterViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isWakeRunning by viewModel.isWakeServiceRunning.collectAsStateWithLifecycle()
    val isAccessibilityEnabled by viewModel.isAccessibilityEnabled.collectAsStateWithLifecycle()
    val isNotificationEnabled by viewModel.isNotificationAccessEnabled.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val turns by viewModel.turns.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val pendingMessageDraft by viewModel.pendingMessageDraft.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val visionResult by viewModel.visionResult.collectAsStateWithLifecycle()
    val navigateToVision by viewModel.navigateToVision.collectAsStateWithLifecycle()

    LaunchedEffect(initialIntent) {
        if (initialIntent?.action == MasterWakeWordService.ACTION_WAKE_TRIGGERED) {
            val wakeCmd = initialIntent.getStringExtra(MasterWakeWordService.EXTRA_WAKE_COMMAND).orEmpty()
            if (wakeCmd.isNotBlank()) {
                viewModel.processUserInput(wakeCmd)
            }
        }
    }

    LaunchedEffect(navigateToVision) {
        if (navigateToVision) {
            navController.navigate("camera") {
                launchSingleTop = true
            }
            viewModel.consumeVisionNavigation()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = VoidBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = NebulaSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            val label = stringResource(item.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PlasmaCyan,
                                    selectedTextColor = PlasmaCyan,
                                    indicatorColor = NeonPurple.copy(alpha = 0.24f),
                                    unselectedIconColor = Color(0xFF94A3B8),
                                    unselectedTextColor = Color(0xFF94A3B8)
                                ),
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = NebulaSurface) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            val label = stringResource(item.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PlasmaCyan,
                                    selectedTextColor = PlasmaCyan,
                                    indicatorColor = NeonPurple.copy(alpha = 0.24f)
                                ),
                                modifier = Modifier.testTag("nav_rail_${item.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = "assistant",
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable("assistant") {
                        AssistantScreen(
                            preferences = preferences,
                            isOnline = isOnline,
                            isTorchOn = isTorchOn,
                            isListening = isListening,
                            isThinking = isThinking,
                            isSpeaking = isSpeaking,
                            isWakeServiceRunning = isWakeRunning,
                            isCloudAiConnected = viewModel.isCloudAiConnected,
                            partialTranscript = partialTranscript,
                            rmsLevel = rmsLevel,
                            turns = turns,
                            pendingMessageDraft = pendingMessageDraft,
                            statusBanner = statusBanner,
                            onStartVoice = viewModel::startVoiceListening,
                            onStopVoice = viewModel::stopVoiceListening,
                            onStopSpeaking = viewModel::stopSpeaking,
                            onSubmitTextCommand = viewModel::processUserInput,
                            onConfirmMessage = viewModel::confirmAndSendPendingMessage,
                            onCancelMessage = viewModel::cancelPendingMessage,
                            onToggleTorch = viewModel::toggleTorch,
                            onVolumeUp = viewModel::adjustVolumeUp,
                            onVolumeDown = viewModel::adjustVolumeDown,
                            onOpenBluetooth = { viewModel.openBluetoothSettings() },
                            onOpenWifi = { viewModel.openWifiSettings() },
                            onOpenVision = { navController.navigate("camera") { launchSingleTop = true } },
                            onDismissBanner = viewModel::clearStatusBanner
                        )
                    }
                    composable("camera") {
                        CameraVisionScreen(
                            visionResult = visionResult,
                            isCloudAiConnected = viewModel.isCloudAiConnected,
                            onAnalyzeBitmap = viewModel::analyzeCameraImage
                        )
                    }
                    composable("apps") {
                        DeviceHubScreen(
                            installedApps = installedApps,
                            reminders = reminders,
                            onRefreshApps = viewModel::refreshInstalledApps,
                            onLaunchApp = viewModel::launchInstalledApp,
                            onSearchContacts = viewModel::searchContacts,
                            onCallContact = { viewModel.callContact(it) },
                            onAddReminder = viewModel::addReminder,
                            onToggleReminder = viewModel::toggleReminderCompleted,
                            onDeleteReminder = viewModel::deleteReminder
                        )
                    }
                    composable("memory") {
                        MemoryScreen(
                            memories = memories,
                            onAddMemory = viewModel::addMemory,
                            onUpdateMemory = viewModel::updateMemory,
                            onDeleteMemory = viewModel::deleteMemory
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            preferences = preferences,
                            isWakeServiceRunning = isWakeRunning,
                            isAccessibilityEnabled = isAccessibilityEnabled,
                            isNotificationAccessEnabled = isNotificationEnabled,
                            onUpdatePreferredName = viewModel::updatePreferredName,
                            onUpdateLanguage = viewModel::updateLanguage,
                            onUpdateVoiceGender = viewModel::updateVoiceGender,
                            onUpdateSpeechRate = viewModel::updateSpeechRate,
                            onUpdateAutoSpeak = viewModel::updateAutoSpeak,
                            onToggleWakeWordService = viewModel::toggleWakeWordService,
                            onUpdateCreatorInfo = viewModel::updateCreatorInfo,
                            onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                            onOpenNotificationSettings = { viewModel.openNotificationListenerSettings() }
                        )
                    }
                }
            }
        }
    }
}
