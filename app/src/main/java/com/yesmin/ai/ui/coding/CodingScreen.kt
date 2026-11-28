package com.yesmin.ai.ui.coding

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yesmin.ai.core.coding.CodeHighlighter
import com.yesmin.ai.core.coding.CodeLanguage
import com.yesmin.ai.core.coding.CodeVisualTransformation
import com.yesmin.ai.core.coding.CodingMode

@Composable
fun CodingScreen(
    onBack: () -> Unit,
    viewModel: CodingViewModel = viewModel()
) {
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val input by viewModel.input.collectAsStateWithLifecycle()
    val output by viewModel.output.collectAsStateWithLifecycle()
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val projectName by viewModel.projectName.collectAsStateWithLifecycle()
    val filePath by viewModel.filePath.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val files by viewModel.files.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var confirmDelete by remember { mutableStateOf<String?>(null) }

    confirmDelete?.let { name ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Project hatayein?") },
            text = { Text("\"$name\" ki saari files delete ho jayengi. Ye wapas nahi hoga.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteProject(name)
                    confirmDelete = null
                }) {
                    Text("Haan, hatao")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) {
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
                text = "Coding",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        SectionTitle("Kaam chunein")
        ChoiceGrid(
            items = CodingMode.entries,
            selected = mode,
            label = { it.label },
            onSelect = viewModel::setMode,
            perRow = 2
        )

        SectionTitle("Language")
        ChoiceGrid(
            items = CodeLanguage.entries,
            selected = language,
            label = { it.label },
            onSelect = viewModel::setLanguage,
            perRow = 4
        )

        OutlinedTextField(
            value = input,
            onValueChange = viewModel::setInput,
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            placeholder = { Text(placeholderFor(mode)) }
        )

        Button(
            onClick = viewModel::run,
            enabled = !busy && input.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (busy) "Ruko..." else "Jawab lein")
        }

        if (status.isNotBlank()) {
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (output.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = output,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        blocks.forEach { block ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = CodeHighlighter.highlight(block.code, block.language),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copyToClipboard(context, block.code) }) {
                            Text("Copy")
                        }
                        Button(onClick = { viewModel.openBlockInEditor(block) }) {
                            Text("Editor mein kholo")
                        }
                    }
                }
            }
        }

        SectionTitle("Editor")
        val transformation = remember(language) { CodeVisualTransformation(language.id) }
        BasicTextField(
            value = editor,
            onValueChange = viewModel::setEditor,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 180.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                .padding(12.dp),
            textStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                color = Color(0xFFE5E7EB)
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            visualTransformation = transformation
        )

        OutlinedTextField(
            value = projectName,
            onValueChange = viewModel::setProjectName,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Project naam") },
            singleLine = true
        )
        OutlinedTextField(
            value = filePath,
            onValueChange = viewModel::setFilePath,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("File path (jaise src/Main.kt)") },
            singleLine = true
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::saveEditor) {
                Text("File save karein")
            }
            if (mode == CodingMode.PROJECT && blocks.isNotEmpty()) {
                OutlinedButton(onClick = viewModel::saveProjectFiles) {
                    Text("Sabhi files save karein")
                }
            }
        }

        SectionTitle("Saved projects")
        if (projects.isEmpty()) {
            Text(
                text = "Abhi koi project save nahi hua.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
        }
        projects.forEach { name ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { viewModel.selectProject(name) }) {
                    Text(name)
                }
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = { confirmDelete = name }) {
                    Text("Hatao")
                }
            }
        }

        if (files.isNotEmpty()) {
            Text(
                text = "'$projectName' ki files (tap karke editor mein kholein):",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            files.forEach { path ->
                OutlinedButton(
                    onClick = { viewModel.openFile(projectName, path) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(path)
                }
            }
        }

        Text(
            text = "Ye code kabhi automatically nahi chalta. YESMIN sirf likhti aur save karti hai.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun <T> ChoiceGrid(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    perRow: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(perRow).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { item ->
                    val itemModifier = Modifier.weight(1f)
                    if (item == selected) {
                        Button(onClick = { onSelect(item) }, modifier = itemModifier) {
                            Text(label(item), maxLines = 1)
                        }
                    } else {
                        OutlinedButton(onClick = { onSelect(item) }, modifier = itemModifier) {
                            Text(label(item), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

private fun placeholderFor(mode: CodingMode): String = when (mode) {
    CodingMode.GENERATE -> "Kya code chahiye? Jaise: login screen banao"
    CodingMode.EXPLAIN -> "Code yahan paste karein"
    CodingMode.DEBUG -> "Error message aur code dono paste karein"
    CodingMode.TERMINAL -> "Command likhein, jaise: git status"
    CodingMode.GITHUB -> "Kya karna hai? Jaise: naya branch kaise banayein"
    CodingMode.PROJECT -> "Project ka kaam batayein, jaise: Android to-do app ka structure"
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("YESMIN code", text))
    Toast.makeText(context, "Copy ho gaya", Toast.LENGTH_SHORT).show()
}
