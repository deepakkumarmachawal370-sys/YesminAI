package com.yesmin.ai.ui.permissions

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

private data class PermissionItem(
    val title: String,
    val reason: String,
    val permission: String?,
    val laterPhase: String? = null
)

@Composable
fun PermissionScreen(onContinue: () -> Unit) {
    val context = LocalContext.current

    val items = remember {
        buildList {
            add(
                PermissionItem(
                    title = "Microphone",
                    reason = "Aapki awaaz sunne ke liye. Iske bina voice features kaam nahi karenge.",
                    permission = Manifest.permission.RECORD_AUDIO
                )
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(
                    PermissionItem(
                        title = "Notifications",
                        reason = "Reminders aur alerts dikhane ke liye.",
                        permission = Manifest.permission.POST_NOTIFICATIONS
                    )
                )
            }
            add(
                PermissionItem(
                    title = "Accessibility",
                    reason = "Apps kholne aur screen control ke liye. Ye aap Settings mein khud on karenge.",
                    permission = null,
                    laterPhase = "Phase 5"
                )
            )
            add(
                PermissionItem(
                    title = "Calling",
                    reason = "Calls handle karne ke liye.",
                    permission = null,
                    laterPhase = "Phase 7"
                )
            )
        }
    }

    fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    var grantedMap by remember {
        mutableStateOf(items.mapNotNull { it.permission }.associateWith { isGranted(it) })
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        grantedMap = grantedMap.keys.associateWith { isGranted(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Permissions",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Sirf wahi maangi jayengi jiski zarurat hai. Aap kisi bhi permission ko mana kar sakte hain.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        items.forEach { item ->
            val granted = item.permission?.let { grantedMap[it] } ?: false
            PermissionCard(
                item = item,
                granted = granted,
                onRequest = {
                    item.permission?.let { p -> launcher.launch(arrayOf(p)) }
                }
            )
        }

        Text(
            text = "Mic allow na karne par bhi aap aage ja sakte hain, lekin voice features baad mein Settings se allow karne padenge.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )

        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
            Text("Aage badhein")
        }
    }
}

@Composable
private fun PermissionCard(
    item: PermissionItem,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
            )
            val status = when {
                item.permission == null -> "${item.laterPhase} mein aayega"
                granted -> "Allowed"
                else -> "Abhi allowed nahi"
            }
            Text(
                text = status,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (item.permission != null && !granted) {
                Button(onClick = onRequest) {
                    Text("Permission do")
                }
            }
        }
    }
}
