package com.yesmin.ai.ui.calls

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
import androidx.core.content.ContextCompat

private data class CallPermission(val permission: String, val reason: String)

private val callPermissions = listOf(
    CallPermission(Manifest.permission.READ_PHONE_STATE, "Call aane ka pata lagane ke liye."),
    CallPermission(Manifest.permission.ANSWER_PHONE_CALLS, "Call uthane aur cut karne ke liye."),
    CallPermission(Manifest.permission.READ_CALL_LOG, "Caller ka number dikhane ke liye (Android 9 aur uske baad)."),
    CallPermission(Manifest.permission.READ_CONTACTS, "Caller ka naam contacts se dikhane ke liye.")
)

@Composable
fun CallScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    var granted by remember {
        mutableStateOf(callPermissions.associate { it.permission to isGranted(it.permission) })
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        granted = callPermissions.associate { it.permission to isGranted(it.permission) }
    }

    val missing = callPermissions.map { it.permission }.filter { granted[it] != true }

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
                text = "Calls",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        InfoCard(
            title = "Kya kaam karega",
            body = "Call aane par YESMIN notification dikhayegi, jisme caller ka naam ya number hoga. " +
                "Notification ke 'Uthao' aur 'Cut karo' buttons se call control kar sakte hain."
        )

        InfoCard(
            title = "Kya abhi nahi hoga",
            body = "Call mein YESMIN ki awaaz caller tak nahi jaayegi. Android normal apps ko ye allow nahi karta. " +
                "Call recording nahi hogi. Auto-answer is phase mein nahi hai, kyunki ye galat call uthakar " +
                "aapko uljhan mein daal sakta hai."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Permissions",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                callPermissions.forEach { item ->
                    val isOn = granted[item.permission] == true
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.permission.substringAfterLast('.'),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = item.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                        )
                        Text(
                            text = if (isOn) "Allowed" else "Abhi allowed nahi",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (missing.isNotEmpty()) {
                    Button(
                        onClick = { launcher.launch(missing.toTypedArray()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Calls ki permissions do")
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )
        }
    }
}
