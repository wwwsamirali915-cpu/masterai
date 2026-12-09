package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.MemoryEntryEntity
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.VoidBackground

@Composable
fun MemoryScreen(
    memories: List<MemoryEntryEntity>,
    onAddMemory: (String, String, String) -> Unit,
    onUpdateMemory: (MemoryEntryEntity) -> Unit,
    onDeleteMemory: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var labelInput by remember { mutableStateOf("") }
    var contentInput by remember { mutableStateOf("") }
    var editingEntry by remember { mutableStateOf<MemoryEntryEntity?>(null) }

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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "User-Controlled Memory",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Text(
                text = "यहाँ सेव की गई हर जानकारी पूरी तरह आपके नियंत्रण में है — आप इसे देख, बदल या हटा सकते हैं।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = labelInput,
                onValueChange = { labelInput = it },
                label = { Text("शीर्षक (जैसे: पसंदीदा भाषा / शहर)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PlasmaCyan,
                    unfocusedBorderColor = CosmicBorder,
                    focusedContainerColor = NebulaSurface,
                    unfocusedContainerColor = NebulaSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_label_input")
            )

            OutlinedTextField(
                value = contentInput,
                onValueChange = { contentInput = it },
                label = { Text("जानकारी (जैसे: मुझे छोटे जवाब पसंद हैं)") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PlasmaCyan,
                    unfocusedBorderColor = CosmicBorder,
                    focusedContainerColor = NebulaSurface,
                    unfocusedContainerColor = NebulaSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_content_input")
            )

            Button(
                onClick = {
                    if (labelInput.isNotBlank() && contentInput.isNotBlank()) {
                        onAddMemory(labelInput, contentInput, "Preference")
                        labelInput = ""
                        contentInput = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_memory_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("मेमोरी में सेव करें")
            }

            if (memories.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                    border = BorderStroke(1.dp, CosmicBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = PlasmaCyan)
                        Text(
                            text = "अभी कोई लोकल मेमोरी सेव नहीं है।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(memories, key = { it.id }) { entry ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                            border = BorderStroke(1.dp, CosmicBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.label, style = MaterialTheme.typography.titleMedium, color = PlasmaCyan)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(entry.content, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                }
                                IconButton(onClick = { editingEntry = entry }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit memory", tint = PlasmaCyan)
                                }
                                IconButton(onClick = { onDeleteMemory(entry.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete memory", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingEntry?.let { current ->
        var editLabel by remember(current.id) { mutableStateOf(current.label) }
        var editContent by remember(current.id) { mutableStateOf(current.content) }
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            title = { Text("मेमोरी संपादित करें") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = editLabel, onValueChange = { editLabel = it }, label = { Text("शीर्षक") })
                    OutlinedTextField(value = editContent, onValueChange = { editContent = it }, label = { Text("जानकारी") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateMemory(current.copy(label = editLabel, content = editContent))
                    editingEntry = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { editingEntry = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
