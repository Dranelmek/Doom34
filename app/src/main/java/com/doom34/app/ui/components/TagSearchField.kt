package com.doom34.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.doom34.app.data.model.TagSuggestion
import com.doom34.app.ui.LocalAppLocked
import java.util.Locale

/**
 * The search text field with tag autocomplete. Suggestions for the word being typed appear in a dropdown under the field.
 * It's an "editable" exposed dropdown, so the field keeps focus and the keyboard stays open while you pick.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    suggestions: List<TagSuggestion>,
    onSuggestion: (TagSuggestion) -> Unit,
    onDismissSuggestions: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    imeAction: ImeAction = ImeAction.Search,
    textStyle: TextStyle = LocalTextStyle.current,
) {
    // The dropdown is its own popup window, so hide it under the app-lock screen.
    val expanded = suggestions.isNotEmpty() && !LocalAppLocked.current
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { open -> if (!open) onDismissSuggestions() },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = textStyle,
            placeholder = placeholder?.let { text -> { Text(text) } },
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }, onGo = { onSubmit() }),
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = onDismissSuggestions) {
            suggestions.forEach { suggestion ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                suggestion.tag,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            suggestion.count?.let {
                                Text(
                                    compactCount(it),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    },
                    onClick = { onSuggestion(suggestion) },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/** 950 → "950", 12_345 → "12.3k", 2_100_000 → "2.1M". */
internal fun compactCount(n: Int): String = when {
    n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1_000_000f)
    n >= 1_000 -> String.format(Locale.US, "%.1fk", n / 1_000f)
    else -> n.toString()
}
