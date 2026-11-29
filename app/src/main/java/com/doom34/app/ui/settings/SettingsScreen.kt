package com.doom34.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.time.LocalDate
import androidx.compose.ui.platform.LocalContext
import com.doom34.app.data.repo.AppSettings
import com.doom34.app.lock.DeviceAuth
import com.doom34.app.data.repo.SettingsRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle(AppSettings())
    val userData by viewModel.userData.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge)

        Section("Appearance")
        SwitchRow("Dark mode", settings.darkMode, viewModel::setDarkMode)
        Text("Grid columns", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 6.dp))
        val options = (SettingsRepository.MIN_COLUMNS..SettingsRepository.MAX_COLUMNS).toList()
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, n ->
                SegmentedButton(
                    selected = settings.gridColumns == n,
                    onClick = { viewModel.setGridColumns(n) },
                    shape = SegmentedButtonDefaults.itemShape(i, options.size),
                ) { Text("$n") }
            }
        }

        Section("Scroll mode")
        SwitchRow("Infinite scroll", settings.infiniteScroll, viewModel::setInfiniteScroll)
        Hint("Images flow into each other with a thin border, instead of snapping one at a time.")
        SwitchRow(
            "Show tags",
            checked = settings.showTagsInScroll && !settings.infiniteScroll,
            onChange = viewModel::setShowTagsInScroll,
            enabled = !settings.infiniteScroll,
        )
        Hint(
            if (settings.infiniteScroll) "Only available when infinite scroll is off."
            else "Lists each post's tags below the image. Tap a tag to search it.",
        )

        Section("Privacy")
        val context = LocalContext.current
        SwitchRow("Lock app", settings.appLock, onChange = { on ->
            if (on && !DeviceAuth.isAvailable(context)) {
                Toast.makeText(
                    context,
                    "Set a screen lock (PIN, pattern or password) in Android settings first",
                    Toast.LENGTH_LONG,
                ).show()
            } else {
                viewModel.setAppLock(on)
            }
        })
        Hint(
            "Asks for your screen lock (PIN, pattern, password, or fingerprint/face) whenever Doom34 is opened " +
                "or comes back from the background. It also hides the app's content in the recent apps screen.",
        )

        Section("Backup")
        Hint(
            "Export saves your favorite posts, favorite, override and blocked tags, search history and learned feed tags " +
                "to a file. Your API key and settings aren't included. Import merges a backup into what's already here " +
                "and never deletes anything.",
        )
        val backupMessage by viewModel.backupMessage.collectAsStateWithLifecycle()
        val exportLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri -> if (uri != null) viewModel.exportTo(uri) }
        val importLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri -> if (uri != null) viewModel.importFrom(uri) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { exportLauncher.launch("doom34_backup_${LocalDate.now()}.json") }) { Text("Export") }
            // JSON files often show up as octet-stream or plain text in file pickers, so accept anything.
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) { Text("Import") }
        }
        backupMessage?.let {
            Text(
                it.text,
                style = MaterialTheme.typography.bodySmall,
                color = if (it.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        Section("Blocked tags")
        Hint(
            "Posts with any of these tags never show up in Search, Feed, Random or scroll mode, and Feed and Random won't pick them. " +
                "Tap a tag to unblock it. This applies from the next page you load.",
        )
        TagChips(userData.blockedTags, onRemove = viewModel::removeBlockedTag)
        AddTagField(onAdd = viewModel::addBlockedTag, placeholder = "block tag")

        Section("Ethical gooning")
        SwitchRow("Ethical gooning", userData.ethicalMode, viewModel::setEthicalMode)
        Hint(
            "A second blocklist that you can switch on and off, separate from the one above. It starts with AI-generated art " +
                "and dubious subjects (minors, non-consent, gore, animals). Long-press any tag and choose " +
                "\"Mark as not ethical\" to add it.",
        )
        if (userData.ethicalMode) {
            Hint("Tap a tag to remove it from the list. This applies from the next page you load.")
            TagChips(userData.ethicalTags, onRemove = viewModel::removeEthicalTag)
            AddTagField(onAdd = viewModel::addEthicalTag, placeholder = "add tag")
            TextButton(onClick = viewModel::resetEthicalTags) { Text("Reset to the default list") }
        }

        Section("Feed")
        Hint("Override tags are used for the feed 90% of the time. Leave the list empty to use what the app learned from your activity.")
        TagChips(userData.overrideTags, onRemove = viewModel::removeOverrideTag)
        AddTagField(onAdd = viewModel::addOverrideTag)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = viewModel::clearLearnedData) {
            Text("Reset learned tags (${userData.tagWeights.size})")
        }

        Section("Random")
        Hint("Favorite tags. Add them with the star on the Random tab.")
        if (userData.favoriteTags.isEmpty()) Hint("No favorites yet.")
        TagChips(userData.favoriteTags, onRemove = viewModel::removeFavorite)

        Section("API access")
        Hint(
            "rule34.xxx only answers searches that include your user_id and api_key. To get them, log in on the site and open " +
                "My Account → Options (rule34.xxx/index.php?page=account&s=options). There, find the API access credentials. " +
                "You can paste the whole \"&api_key=…&user_id=…\" line into either field below.",
        )
        val hasCredentials = settings.userId.isNotBlank() && settings.apiKey.isNotBlank()
        Text(
            if (hasCredentials) "Status: key saved" else "Status: incomplete, so searches won't work",
            style = MaterialTheme.typography.labelMedium,
            color = if (hasCredentials) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 4.dp),
        )
        // Shows what's actually stored without revealing the key: the user_id, and the key's length and last 4 characters.
        Text(
            "Stored user_id: ${settings.userId.ifBlank { "(none)" }}\n" +
                "Stored api_key: " + if (settings.apiKey.isBlank()) "(none)" else
                "…${settings.apiKey.takeLast(4)} (${settings.apiKey.length} chars)",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        val message by viewModel.credentialsMessage.collectAsStateWithLifecycle()
        CredentialsForm(settings.userId, settings.apiKey, message, viewModel::saveCredentials)
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(20.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline)
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 4.dp))
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagChips(tags: List<String>, onRemove: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tags.forEach { tag ->
            InputChip(
                selected = false,
                onClick = { onRemove(tag) },
                label = { Text(tag) },
                trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Remove $tag") },
            )
        }
    }
}

@Composable
private fun AddTagField(onAdd: (String) -> Unit, placeholder: String = "add tag") {
    var text by remember { mutableStateOf("") }
    val submit = {
        onAdd(text)
        text = ""
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            placeholder = { Text(placeholder) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = submit) { Text("Add") }
    }
}

@Composable
private fun CredentialsForm(
    userId: String,
    apiKey: String,
    message: SettingsViewModel.StatusMessage?,
    onSave: (String, String) -> Unit,
) {
    var id by remember(userId) { mutableStateOf(userId) }
    var key by remember(apiKey) { mutableStateOf(apiKey) }
    var showKey by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = id,
        onValueChange = { id = it },
        label = { Text("user_id") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
        value = key,
        onValueChange = { key = it },
        label = { Text("api_key") },
        singleLine = true,
        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { showKey = !showKey }) {
                Icon(
                    if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (showKey) "Hide api_key" else "Show api_key",
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(6.dp))
    OutlinedButton(onClick = { onSave(id, key) }) { Text("Save") }
    if (message != null) {
        Text(
            message.text,
            style = MaterialTheme.typography.bodySmall,
            color = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
