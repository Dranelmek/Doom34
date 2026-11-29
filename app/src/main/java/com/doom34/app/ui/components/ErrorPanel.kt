package com.doom34.app.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.doom34.app.ui.browse.LoadError

/** Error box for grid tabs: a title, a hint on how to fix it, and Retry / Open Settings buttons. */
@Composable
fun ErrorPanel(
    error: LoadError,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (title, hint) = error.text()
    Column(
        modifier = modifier
            .padding(16.dp)
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.error)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
        Text(hint, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (error.needsSettings) {
                Button(onClick = onOpenSettings) { Text("Open Settings") }
                OutlinedButton(onClick = onRetry) { Text("Retry") }
            } else {
                Button(onClick = onRetry) { Text("Retry") }
            }
        }
    }
}

private fun LoadError.text(): Pair<String, String> = when (this) {
    LoadError.NoCredentials -> "API key required" to
        "rule34.xxx only answers searches that include your user_id and api_key. " +
        "Get them from your account's Options page (rule34.xxx/index.php?page=account&s=options), " +
        "then paste them in Settings → API access."
    LoadError.CredentialsRejected -> "API key not accepted" to
        "rule34.xxx rejected the saved user_id/api_key. Check them for typos in Settings → API access, " +
        "or generate a new key on your account's Options page."
    LoadError.Network -> "Can't reach rule34.xxx" to
        "Check your internet connection. If the site is blocked on your network, the app can't reach it either."
    is LoadError.Server -> "rule34.xxx returned an error" to
        "$message\n\nThe site may be overloaded. Try again in a moment."
}
