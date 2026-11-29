package com.doom34.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/**
 * Website-style page selector shown below the grid: `<< < 1 [2] [3] … > >> [page] Go`.
 * The current page is bold with no box, and the other pages are boxed links (see references/Page_selector_below_grid.png).
 * [page] is 0-based and [onPageSelected] receives a 0-based page.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullPageSelector(
    page: Int,
    totalPages: Int,
    onPageSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    window: Int = 9,
) {
    if (totalPages <= 1) return
    val start = (page - window / 2).coerceIn(0, (totalPages - window).coerceAtLeast(0))
    val end = (start + window).coerceAtMost(totalPages)

    FlowRow(
        modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (page > 0) {
            PageBox("<<") { onPageSelected(0) }
            PageBox("<") { onPageSelected(page - 1) }
        }
        for (p in start until end) {
            if (p == page) {
                Box(Modifier.height(30.dp).widthIn(min = 22.dp), contentAlignment = Alignment.Center) {
                    Text("${p + 1}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            } else {
                PageBox("${p + 1}") { onPageSelected(p) }
            }
        }
        if (page + 1 < totalPages) {
            PageBox(">") { onPageSelected(page + 1) }
            PageBox(">>") { onPageSelected(totalPages - 1) }
        }
        JumpToPage(totalPages = totalPages, onPageSelected = onPageSelected)
    }
}

@Composable
private fun PageBox(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(30.dp)
            .widthIn(min = 30.dp)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun JumpToPage(totalPages: Int, onPageSelected: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    val go = {
        text.toIntOrNull()?.let { onPageSelected((it - 1).coerceIn(0, totalPages - 1)) }
        text = ""
    }
    BasicTextField(
        value = text,
        onValueChange = { new -> text = new.filter(Char::isDigit).take(6) },
        singleLine = true,
        textStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { go() }),
        decorationBox = { inner ->
            Box(
                Modifier
                    .border(1.dp, MaterialTheme.colorScheme.outline)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            ) {
                if (text.isEmpty()) {
                    Text("page", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.outline)
                }
                inner()
            }
        },
        modifier = Modifier.width(64.dp),
    )
    OutlinedButton(onClick = go, modifier = Modifier.height(32.dp)) { Text("Go") }
}
