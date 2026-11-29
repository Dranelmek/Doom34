package com.doom34.app.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import kotlin.math.roundToInt

/** True in landscape. Rotation doesn't recreate the activity (see configChanges in the manifest), so this just recomposes. */
@Composable
fun isLandscape(): Boolean = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

/**
 * Grid columns to use. In portrait, it's the setting. In landscape, it's scaled by the screen's width/height ratio, so
 * thumbnails stay about the same size: 2 columns in portrait become about 4 in landscape.
 */
@Composable
fun gridColumns(): Int {
    val base = LocalAppSettings.current.gridColumns
    val config = LocalConfiguration.current
    if (config.orientation != Configuration.ORIENTATION_LANDSCAPE || config.screenHeightDp <= 0) return base
    return (base * config.screenWidthDp.toFloat() / config.screenHeightDp).roundToInt().coerceIn(base, MAX_COLUMNS)
}

private const val MAX_COLUMNS = 8
