package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.db.ReminderEntity
import com.example.system.ContactEntry
import com.example.system.InstalledApp
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MintOnline
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.VoidBackground
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DeviceHubScreen(
    installedApps: List<InstalledApp>,
    reminders: List<ReminderEntity>,
    onRefreshApps: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onSearchContacts: (String) -> List<ContactEntry>,
    onCallContact: (String) -> Unit,
    onAddReminder: (String, Int) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Installed Apps", "Contacts", "Reminders")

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
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Apps, Contacts & Reminders",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(10.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = NebulaSurface,
                contentColor = PlasmaCyan
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                0 -> AppsListSection(
                    apps = installedApps,
                    onRefresh = onRefreshApps,
                    onLaunchApp = onLaunchApp
                )
                1 -> ContactsSection(
                    onSearchContacts = onSearchContacts,
                    onCallContact = onCallContact
                )
                2 -> RemindersSection(
                    reminders = reminders,
                    onAddReminder = onAddReminder,
                    onToggleReminder = onToggleReminder,
                    onDeleteReminder = onDeleteReminder
                )
            }
        }
    }
}

@Composable
private fun AppsListSection(
    apps: List<InstalledApp>,
    onRefresh: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ऐप खोजें (Instagram, WhatsApp, YouTube…)") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PlasmaCyan,
                    unfocusedBorderColor = CosmicBorder,
                    focusedContainerColor = NebulaSurface,
                    unfocusedContainerColor = NebulaSurface
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("app_search_input")
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh installed apps", tint = PlasmaCyan)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Text(
                text = "कोई मिलता-जुलता ऐप नहीं मिला। आप बोलकर भी किसी ऐप को खोल सकते हैं।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                        border = BorderStroke(1.dp, CosmicBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchApp(app) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Launch,
                                contentDescription = "Launch ${app.label}",
                                tint = PlasmaCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsSection(
    onSearchContacts: (String) -> List<ContactEntry>,
    onCallContact: (String) -> Unit
) {
    val context = LocalContext.current
    var hasContactsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCallPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { map ->
        hasContactsPerm = map[Manifest.permission.READ_CONTACTS] ?: hasContactsPerm
        hasCallPerm = map[Manifest.permission.CALL_PHONE] ?: hasCallPerm
    }

    var contactQuery by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ContactEntry>>(emptyList()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        if (!hasContactsPerm || !hasCallPerm) {
            Card(
                colors = CardDefaults.cardColors(containerColor = NebulaSurfaceElevated),
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "संपर्क खोजने और सीधे कॉल लगाने के लिए Contacts व Phone अनुमति दें।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Button(
                        onClick = {
                            permLauncher.launch(
                                arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Text("अनुमति दें")
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = contactQuery,
                onValueChange = {
                    contactQuery = it
                    results = if (hasContactsPerm && it.isNotBlank()) onSearchContacts(it) else emptyList()
                },
                placeholder = { Text("नाम लिखें (जैसे: समीर)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PlasmaCyan,
                    unfocusedBorderColor = CosmicBorder,
                    focusedContainerColor = NebulaSurface,
                    unfocusedContainerColor = NebulaSurface
                ),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = {
                if (hasContactsPerm) {
                    results = onSearchContacts(contactQuery)
                }
            }) {
                Text("Search")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(results) { contact ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                    border = BorderStroke(1.dp, CosmicBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(contact.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                contact.phoneNumber,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PlasmaCyan
                            )
                        }
                        IconButton(onClick = { onCallContact(contact.phoneNumber) }) {
                            Icon(Icons.Rounded.Call, contentDescription = "Call ${contact.name}", tint = MintOnline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemindersSection(
    reminders: List<ReminderEntity>,
    onAddReminder: (String, Int) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var minutesText by remember { mutableStateOf("10") }
    val formatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("रिमाइंडर विषय") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PlasmaCyan,
                    unfocusedBorderColor = CosmicBorder,
                    focusedContainerColor = NebulaSurface,
                    unfocusedContainerColor = NebulaSurface
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("reminder_title_input")
            )
            OutlinedTextField(
                value = minutesText,
                onValueChange = { minutesText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Min") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PlasmaCyan,
                    unfocusedBorderColor = CosmicBorder,
                    focusedContainerColor = NebulaSurface,
                    unfocusedContainerColor = NebulaSurface
                ),
                modifier = Modifier.width(76.dp)
            )
        }

        Button(
            onClick = {
                val mins = minutesText.toIntOrNull()?.coerceAtLeast(1) ?: 10
                if (title.isNotBlank()) {
                    onAddReminder(title, mins)
                    title = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_reminder_button")
        ) {
            Icon(Icons.Rounded.AlarmAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("रिमाइंडर सेट करें")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(reminders, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                    border = BorderStroke(1.dp, CosmicBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleReminder(item) }) {
                            Icon(
                                imageVector = if (item.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Toggle reminder",
                                tint = if (item.isCompleted) MintOnline else PlasmaCyan
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "${item.kind} • ${formatter.format(Date(item.triggerAtMillis))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteReminder(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
