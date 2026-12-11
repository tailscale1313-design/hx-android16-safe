package com.hx.safe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HxScreen() }
    }

    @androidx.compose.runtime.Composable
    private fun HxScreen() {
        var target by remember { mutableStateOf("") }
        var intent by remember { mutableStateOf("") }
        var authorized by remember { mutableStateOf(false) }
        var running by remember { mutableStateOf(false) }
        var assessment by remember { mutableStateOf<Assessment?>(null) }
        var release by remember { mutableStateOf<ReleaseInfo?>(null) }
        var releaseMessage by remember { mutableStateOf("Release feed not configured") }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("HX Safe", style = MaterialTheme.typography.headlineMedium)
                Text("Local Android 16 security assessment", style = MaterialTheme.typography.bodyMedium)
                Text(if (authorized) "POSTURE: AUTHORIZED SAFE PROBES" else "POSTURE: PASSIVE ONLY", color = MaterialTheme.colorScheme.primary)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(release?.let { "Published release ${it.version}: ${it.apkUrl}" } ?: releaseMessage, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = {
                        lifecycleScope.launch {
                            ReleaseClient.check().onSuccess { info -> release = info; releaseMessage = if (info == null) "Release feed not configured" else "No newer release reported" }
                                .onFailure { releaseMessage = "Release check failed: ${it.message ?: "unknown error"}" }
                        }
                    }) { Text("Check release") }
                }
                OutlinedTextField(target, { target = it }, Modifier.fillMaxWidth(), label = { Text("Target") }, placeholder = { Text("https://example.test") }, singleLine = true)
                OutlinedTextField(intent, { intent = it }, Modifier.fillMaxWidth(), label = { Text("Intent (optional)") }, placeholder = { Text("check web exposure") }, minLines = 2)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(authorized, { authorized = it })
                    Text("I am authorized to perform bounded, non-destructive checks", Modifier.padding(top = 12.dp))
                }
                Button(enabled = target.isNotBlank() && !running, onClick = {
                    running = true; assessment = null
                    lifecycleScope.launch { assessment = HxEngine.assess(target.trim(), intent.trim(), authorized); running = false }
                }, modifier = Modifier.fillMaxWidth()) { Text(if (running) "Checking…" else "Run safe assessment") }
                assessment?.let { result ->
                    Text("${result.kind} · ${result.posture}", style = MaterialTheme.typography.titleMedium)
                    if (result.findings.isEmpty()) Text("No bounded findings returned.")
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(result.findings) { finding ->
                            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                                Text("${finding.severity.uppercase()} · score ${finding.score}", color = MaterialTheme.colorScheme.primary)
                                Text(finding.title, style = MaterialTheme.typography.titleMedium)
                                Text(finding.detail)
                                Spacer(Modifier.height(4.dp))
                                Text("Remediation: ${finding.remediation}", style = MaterialTheme.typography.bodySmall)
                            } }
                        }
                        items(result.errors) { error -> Text("Error: $error", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}
