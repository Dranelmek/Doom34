package com.doom34.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * A short message in a dark pill at the top of the screen, like TikTok's "Tap again to exit"
 * (references/tap_to_exit.png). Android's own Toast can't do this: on Android 11+ it always shows at the bottom.
 * Shown while [visible], then [onHidden] is called after [durationMillis].
 */
@Composable
fun TopHint(
    text: String,
    visible: Boolean,
    onHidden: () -> Unit,
    modifier: Modifier = Modifier,
    durationMillis: Long = HINT_DURATION_MS,
) {
    LaunchedEffect(visible) {
        if (visible) {
            delay(durationMillis)
            onHidden()
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Text(
            text,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .background(Color(0xE6303030), RoundedCornerShape(percent = 50))
                .padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

/** How long the pill shows. It's also the window for the second back press. */
const val HINT_DURATION_MS = 2000L
