package com.doom34.app.ui.random

import androidx.compose.runtime.Composable
import com.doom34.app.ui.components.PlaceholderScreen

/**
 * TODO(random): RandomViewModel that
 *  - picks a tag with TagRepository.randomTag(), or a random entry of UserData.favoriteTags when "from favorites" is on,
 *  - shows the tag above the grid with a star outline / filled star (UserDataRepository.toggleFavorite),
 *  - has a "from favorites" Switch and a re-roll button,
 *  - uses the same grid and both page selectors as Search, and a BrowseSession(source = RANDOM) for scroll mode.
 */
@Composable
fun RandomScreen() {
    PlaceholderScreen(
        title = "Random",
        body = "Browse a random existing tag, or a random favourite. Not built yet.",
    )
}
