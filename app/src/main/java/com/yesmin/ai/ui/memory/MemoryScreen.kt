package com.yesmin.ai.ui.memory

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yesmin.ai.core.data.Item

@Composable
fun MemoryScreen(
    onBack: () -> Unit,
    onOpenConversation: () -> Unit,
    onOpenPrivacy: () -> Unit = {},
    viewModel: MemoryViewModel = viewModel()
) {
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val todos by viewModel.todos.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Sab kuch hata dein?") },
            text = { Text("Chats, yaadein, notes aur todo sab delete ho jayenge. Ye wapas nahi hoga.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAll()
                    confirmClear = false
                }) {
                    Text("Haan, sab hatao")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Nahi")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0E27), Color(0xFF1A1040))))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back") }
            Text(
                text = "Yaadein & history",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Text(
            text = "Ye sab data sirf is phone par save hai. Aap yahan sab kuch dekh ya hata sakte hain.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
        )

        SectionCard("Chats mein search") {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::search,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Jaise: Python") },
                singleLine = true
            )
            if (query.isNotBlank() && results.isEmpty()) {
                Text("Koi match nahi mila.", style = MaterialTheme.typography.bodySmall)
            }
            results.forEach { conv ->
                OutlinedButton(
                    onClick = {
                        viewModel.openConversation(conv.id)
                        onOpenConversation()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(conv.title.ifBlank { "Bina title wali chat" })
                }
            }
        }

        SectionCard("Chats (${conversations.size})") {
            if (conversations.isEmpty()) {
                Text("Abhi koi chat nahi hai.", style = MaterialTheme.typography.bodySmall)
            }
            conversations.forEach { conv ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            viewModel.openConversation(conv.id)
                            onOpenConversation()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(conv.title.ifBlank { "Bina title wali chat" }, maxLines = 1)
                    }
                    TextButton(onClick = { viewModel.deleteConversation(conv.id) }) {
                        Text("Hatao")
                    }
                }
            }
        }

        SectionCard("Yaadein (${memories.size})") {
            if (memories.isEmpty()) {
                Text(
                    "Abhi koi yaad nahi hai. Chat mein likhein: yaad rakho: ...",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            memories.forEach { item ->
                ItemRow(item) { viewModel.deleteMemory(item.id) }
            }
        }

        SectionCard("Notes (${notes.size})") {
            if (notes.isEmpty()) {
                Text("Abhi koi note nahi hai.", style = MaterialTheme.typography.bodySmall)
            }
            notes.forEach { item ->
                ItemRow(item) { viewModel.deleteNote(item.id) }
            }
        }

        SectionCard("Todo (${todos.size})") {
            if (todos.isEmpty()) {
                Text("Abhi koi todo nahi hai.", style = MaterialTheme.typography.bodySmall)
            }
            todos.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { viewModel.toggleTodo(item) }) {
                        Text(if (item.done) "[x]" else "[ ]")
                    }
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.deleteTodo(item.id) }) {
                        Text("Hatao")
                    }
                }
            }
        }

        OutlinedButton(onClick = onOpenPrivacy, modifier = Modifier.fillMaxWidth()) {
            Text("Privacy aur permissions")
        }

        SectionCard("Export aur reset") {
            Text(
                text = "Export mein saari chats aur yaadein hongi. Sirf bharosemand app ko share karein.",
                style = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = { shareExport(context, viewModel.exportText()) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Data export karein (share)")
            }
            OutlinedButton(
                onClick = { confirmClear = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sab kuch hata dein")
            }
        }

        if (status.isNotBlank()) {
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
private fun ItemRow(item: Item, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = item.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onDelete) {
            Text("Hatao")
        }
    }
}

private fun shareExport(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(
        Intent.createChooser(intent, "YESMIN data export").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
