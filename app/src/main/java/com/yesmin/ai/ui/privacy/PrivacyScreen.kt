package com.yesmin.ai.ui.privacy

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val context = LocalContext.current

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
                text = "Privacy aur permissions",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        PrivacyCard(
            title = "Data kahan rehta hai",
            lines = listOf(
                "Chats, yaadein, notes aur todo sirf is phone par save hote hain.",
                "Gemini API key Android Keystore se encrypt hoti hai. Screen par ya logs mein nahi dikhti.",
                "Jab aap Gemini se baat karte hain, to aapka message aur saved yaadein Google ke Gemini API ko bheji jaati hain. Google ki privacy policy wahan lagu hoti hai.",
                "Mausam ke liye sirf city ka naam bheja jaata hai (Open-Meteo, bina API key ke).",
                "Is app mein koi analytics ya ads SDK nahi hai."
            )
        )

        PrivacyCard(
            title = "Permissions aur kyun",
            lines = listOf(
                "Microphone: aapki awaaz sunne ke liye (voice).",
                "Notifications: reminders aur call alerts dikhane ke liye.",
                "Accessibility: sirf aapke command par tap, scroll, aur screen padhne ke liye. Ye aap Settings mein on ya off karte hain.",
                "Notification access: sirf play, pause, next, previous ke liye. YESMIN notifications nahi padhti.",
                "Phone state, answer calls, call log, contacts: incoming call pehchanne, uthane ya cut karne, aur caller ka naam dikhane ke liye.",
                "Internet: Gemini aur mausam ke liye."
            )
        )

        PrivacyCard(
            title = "Safety rules",
            lines = listOf(
                "Send, pay, delete, call jaise sensitive taps se pehle confirmation poochha jaata hai.",
                "Password fields na padhe jaate hain, na unme text likha jaata hai.",
                "Code kabhi automatically nahi chalta. Coding workspace sirf likhta aur save karta hai.",
                "Calls record nahi hoti. Koi chhupa recording nahi hota.",
                "Phone ke saath kisi bhi cheez ko aap Settings se band kar sakte hain."
            )
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Settings kholein",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedButton(
                    onClick = { openAction(context, Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Accessibility settings") }
                OutlinedButton(
                    onClick = { openAction(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Notification access") }
                Button(
                    onClick = { openAppDetails(context) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("App ki permissions") }
            }
        }
    }
}

@Composable
private fun PrivacyCard(title: String, lines: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            lines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                )
            }
        }
    }
}

private fun openAction(context: Context, action: String) {
    context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun openAppDetails(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
