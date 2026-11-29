package com.doom34.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.doom34.app.R
import com.doom34.app.data.model.TagSuggestion
import com.doom34.app.ui.isLandscape

/** Tag autocomplete wiring shared by both search bars (state lives in SearchViewModel). */
data class SuggestionCallbacks(
    val suggestions: List<TagSuggestion>,
    val onPick: (TagSuggestion) -> Unit,
    val onDismiss: () -> Unit,
)

/**
 * The Search tab's landing view, like the website's front page (references/r34_searchbar.png): the header banner, the
 * title and subtitle, then a small field with tag autocomplete and a "Search" button underneath. It's centered, and
 * scrolls when it doesn't fit (landscape, or with the keyboard open).
 */
@Composable
fun ClassicSearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    suggestions: SuggestionCallbacks,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.header_banner),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .heightIn(max = if (isLandscape()) 130.dp else 240.dp)
                    .fillMaxWidth()
                    .aspectRatio(HEADER_ASPECT),
            )
            Spacer(Modifier.height(8.dp))
            Text("Doom34", style = MaterialTheme.typography.titleLarge)
            Text(
                "Let's bring doomscrolling to Rule34",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            TagSearchField(
                query = query,
                onQueryChange = onQueryChange,
                suggestions = suggestions.suggestions,
                onSuggestion = suggestions.onPick,
                onDismissSuggestions = suggestions.onDismiss,
                onSubmit = onSearch,
                placeholder = "tags, separated by spaces",
                imeAction = ImeAction.Search,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onSearch) { Text("Search") }
            Spacer(Modifier.height(16.dp))
            footer()
        }
    }
}

/** references/headerru.png is 700 × 386. */
private const val HEADER_ASPECT = 700f / 386f

/** Shown under the classic search box while no API key is saved. */
@Composable
fun CredentialsHint(onOpenSettings: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "No API key set. rule34.xxx needs your user_id and api_key before searches work.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onOpenSettings) { Text("Settings → API access") }
    }
}

/** The row above the grid: the query field (with tag autocomplete), a Go button, and then [trailing] (the MiniPageSelector). */
@Composable
fun TopSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onGo: () -> Unit,
    suggestions: SuggestionCallbacks,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TagSearchField(
            query = query,
            onQueryChange = onQueryChange,
            suggestions = suggestions.suggestions,
            onSuggestion = suggestions.onPick,
            onDismissSuggestions = suggestions.onDismiss,
            onSubmit = onGo,
            imeAction = ImeAction.Go,
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = onGo) { Text("Go") }
        trailing()
    }
}
