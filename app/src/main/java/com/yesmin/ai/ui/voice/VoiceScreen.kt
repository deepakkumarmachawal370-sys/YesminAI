package com.yesmin.ai.ui.voice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yesmin.ai.ui.components.AiOrb

@Composable
fun VoiceScreen(
    onBack: () -> Unit,
    viewModel: VoiceViewModel = viewModel()
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var hasMic by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasMic = granted }

    val onMicTap: () -> Unit = {
        if (!hasMic) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            when (ui.state) {
                VoiceState.LISTENING -> viewModel.stopListening()
                VoiceState.SPEAKING -> viewModel.startListening()
                else -> viewModel.startListening()
            }
        }
    }

    val active = ui.state == VoiceState.LISTENING || ui.state == VoiceState.SPEAKING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0E27), Color(0xFF1A1040))))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back") }
            Text(
                text = "Voice",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        AiOrb(orbSize = 200.dp, active = active)

        Text(
            text = when (ui.state) {
                VoiceState.IDLE -> "Mic dabayein aur bolein"
                VoiceState.LISTENING -> "Sun rahi hoon..."
                VoiceState.THINKING -> "Soch rahi hoon..."
                VoiceState.SPEAKING -> "Bol rahi hoon..."
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        if (ui.state == VoiceState.LISTENING && ui.partial.isNotBlank()) {
            TextCard(text = ui.partial, label = "Aap bol rahe hain")
        }
        if (ui.lastUser.isNotBlank()) {
            TextCard(text = ui.lastUser, label = "Aapne kaha")
        }
        if (ui.lastReply.isNotBlank()) {
            TextCard(text = ui.lastReply, label = "YESMIN ne kaha")
        }
        if (ui.status.isNotBlank()) {
            Text(
                text = ui.status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }

        Button(
            onClick = onMicTap,
            enabled = ui.state != VoiceState.THINKING,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                when (ui.state) {
                    VoiceState.LISTENING -> "Rokein"
                    VoiceState.SPEAKING -> "Rokein aur phir bolein"
                    else -> if (hasMic) "Bolein" else "Mic permission do"
                }
            )
        }

        if (ui.state == VoiceState.SPEAKING) {
            OutlinedButton(onClick = { viewModel.interruptSpeaking() }, modifier = Modifier.fillMaxWidth()) {
                Text("Bolna band karein")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Continuous mode",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Switch(
                checked = ui.continuous,
                onCheckedChange = { viewModel.setContinuous(it) }
            )
        }

        VoiceSettingsCard(
            ui = ui,
            onRateChanged = { viewModel.setRate(it) },
            onPitchChanged = { viewModel.setPitch(it) },
            onLanguage = { viewModel.setLanguage(it) },
            onVoice = { viewModel.setVoice(it) }
        )
    }
}

@Composable
private fun TextCard(text: String, label: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun VoiceSettingsCard(
    ui: VoiceUiState,
    onRateChanged: (Float) -> Unit,
    onPitchChanged: (Float) -> Unit,
    onLanguage: (String) -> Unit,
    onVoice: (String?) -> Unit
) {
    var rate by remember(ui.speechRate) { mutableStateOf(ui.speechRate) }
    var pitch by remember(ui.pitch) { mutableStateOf(ui.pitch) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Voice settings",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text("Bolne ki speed: ${"%.1f".format(rate)}", color = MaterialTheme.colorScheme.onSurface)
            Slider(
                value = rate,
                onValueChange = { rate = it },
                onValueChangeFinished = { onRateChanged(rate) },
                valueRange = 0.5f..2.0f
            )

            Text("Awaaz ki pitch: ${"%.1f".format(pitch)}", color = MaterialTheme.colorScheme.onSurface)
            Slider(
                value = pitch,
                onValueChange = { pitch = it },
                onValueChangeFinished = { onPitchChanged(pitch) },
                valueRange = 0.5f..2.0f
            )

            Text("Bhasha", color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguageButton("Hindi", "hi-IN", ui.languageTag, onLanguage)
                LanguageButton("English", "en-IN", ui.languageTag, onLanguage)
            }

            Text("Awaaz (phone ke TTS engine par nirbhar)", color = MaterialTheme.colorScheme.onSurface)
            if (ui.voices.isEmpty()) {
                Text(
                    text = "Is bhasha ki koi offline awaaz nahi mili. Phone ki Text-to-speech settings mein awaaz download karein.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                )
            } else {
                ui.voices.forEach { name ->
                    val selected = name == ui.voiceName
                    if (selected) {
                        Button(onClick = { onVoice(name) }) { Text(name) }
                    } else {
                        OutlinedButton(onClick = { onVoice(name) }) { Text(name) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageButton(
    label: String,
    tag: String,
    selectedTag: String,
    onSelect: (String) -> Unit
) {
    if (tag == selectedTag) {
        Button(onClick = { onSelect(tag) }) { Text(label) }
    } else {
        OutlinedButton(onClick = { onSelect(tag) }) { Text(label) }
    }
}
