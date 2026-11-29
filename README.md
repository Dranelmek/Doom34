<p align="center">
  <img src="app/src/main/ic_launcher-playstore.png" width="128" alt="Doom34 icon" />
</p>

<h1 align="center">Doom34</h1>

<p align="center">A fast, smooth, oldschool-styled Android client for the <a href="https://api.rule34.xxx/">rule34.xxx API</a>.</p>

> **18+ only.** Doom34 is an unofficial third-party client and isn't affiliated with rule34.xxx.
> It shows content from the site's public API. It doesn't host anything and has no ads or paywall, as the API terms require.
> <br>
> Let's add DOOMSCROLLING to Rule 34

---

## Features

The app has an Instagram-style bottom bar with four icon tabs. You can also **swipe left and right** to switch tabs; in
landscape the bar becomes a side rail. **Back** from any tab returns to an empty Search page. On that page, back shows
"Tap again to exit", and a second back closes the app.

| Tab | Icon | Purpose |
|---|---|---|
| **Search** | 🔍 magnifying glass | Tag search, like the website |
| **Feed** | ⭐ star | Feed generated from your activity |
| **Random** | 🎲 dice | Browse a random existing tag |
| **Settings** | ⚙️ cogwheel | Everything configurable |

### 🔍 Search mode
- When you open the tab it shows a **classic search box**: a small field with a *Search* button, like the site's front page. You type space-separated tags just like on the website, and meta-tags and `-exclusions` work.
- Once you've searched, the results appear in a **grid**:
  - **Top row:** a search field holding the current tags, a **Go** button, and a compact page selector that looks like `<| 1 |>`. Its arrows grey out when there's no previous or next page.
  - **Grid:** N columns, set in Settings (default **2**). It scrolls to the end of the page.
  - **Bottom:** a website-style **full page selector**: `<< < 1 [2] [3] … > >> [page] Go`.
- Tapping a thumbnail opens **scroll mode**.

### 📜 Scroll mode (the main viewer)
- The tapped image is centred and **fit to the screen width**. Tall images scroll vertically.
- At the **bottom** of an image, swiping up again moves to the **next** post in the collection you came from (the search results, feed or random tag). At the **top**, swiping down moves to the **previous** post.
- Past the end of a page, the next page of the same query loads, so browsing doesn't stop.
- **Infinite scroll** (Settings → Scroll mode): images flow into each other as one continuous strip, with a thin border between them.
- **Show tags** (Settings → Scroll mode, only when infinite scroll is off): the post's tags are listed below the image. Tap one to search it.

### ✋ Long-press menu
Long-press any post in a grid or in scroll mode (or tap **⋮** in scroll mode, which also works on videos):
- **Favorite:** saves the post to **Feed → Favorites**.
- **Show taglist:** tap a tag to search it.
- **Search artist:** opens a search for the post's artist.
- **Copy image:** copies the image to the clipboard, to paste into other apps.
- **Download:** saves the original to `Pictures/Doom34`.
- **View in browser:** opens the post on rule34.xxx.

Long-press a **tag** (below the image in scroll mode, in the taglist, or at the top of the Feed) for **Favorite tag** and **Block tag**.
In scroll mode (not infinite), **tapping the black area** around a post goes back to the grid.
- Video posts play inline.

### ⭐ Feed mode
- There's no search bar. The app keeps a small JSON file (`doom34_data.json`) holding:
  - your **search history** (the tags you searched)
  - **tag weights**, a simple count of the tags shared by posts you open
- Each refresh builds a new **weighted random query of 1–3 tags**. Queries stay short on purpose, because rule34 combines tags with AND, and longer queries get narrow or empty quickly.
- **Override tags** (Settings → Feed): if you set any (for example `sfw`, `frieren`, `neko`), **90%** of feed queries are built from them. If the list is empty, the feed uses the learned data.
- The feed has the same grid and both page selectors as Search.

### 🎲 Random mode
- There's no search bar. The app searches for a **random existing tag** and shows it above the grid.
- A **☆ star** next to the tag adds it to your **favorites**, which are saved in the same JSON file.
- A **"from favorites"** toggle picks the random tag from your favorites instead.
- It has the same grid and both page selectors.

### ⚙️ Settings
- **Appearance:** dark mode, and grid columns (1–4).
- **Backup:** export your favorites, tags, search history and learned feed tags to a JSON file, and import (merge) them
  back, for example on a new phone. Your API key isn't included.
- **Privacy → Lock app:** requires your phone's screen lock (PIN, pattern, password, or fingerprint/face) to open Doom34 or come back to it,
  and hides the app's content in the recent apps screen.
- **Scroll mode:** infinite scroll on or off.
- **Blocked tags:** posts with these tags never appear anywhere, and Feed and Random never pick them.
- **Ethical gooning:** a second, switchable blocklist. It starts with AI-generated art and dubious subjects (minors,
  non-consent, gore, animals), and you can edit it. Long-press any tag and choose **Mark as not ethical** to add it.
- **Feed:** override tags, and resetting the learned tags.
- **Random:** manage favorites.
- **API access:** your rule34.xxx `user_id` and `api_key`. The API asks clients to send these. You can get them from your account's *Options* page on the site.

### 🎨 Look and feel
"Oldschool but functional": the site's green palette (main **`#AAE5A4`**, off **`#93C393`**), nearly square corners, 1-px borders, monospace labels, and link-blue page boxes. Dark mode uses a deep green-grey background with the main green as the accent.

---

## Tech stack

| Concern | Choice |
|---|---|
| Language / UI | Kotlin 2.1, Jetpack Compose, Material 3 |
| Architecture | MVVM: one ViewModel per screen, StateFlow UI state, repositories |
| DI | Hilt |
| Navigation | Navigation Compose (type-safe `@Serializable` routes) |
| Network | Retrofit + OkHttp (50 MB HTTP cache). The API is read as **XML** with `XmlPullParser`, because XML includes the total result count needed for pagination |
| Images | Coil 3 (memory cache, 512 MB disk cache, GIF and animated support), sharing the OkHttp client |
| Video | Media3 ExoPlayer *(planned)* |
| Settings | Jetpack DataStore (Preferences) |
| User data | `filesDir/doom34_data.json` via kotlinx.serialization, written atomically |
| Build | Gradle 8.11 (Kotlin DSL + version catalog), AGP 8.7, minSdk 26, targetSdk 35 |
| CI | GitHub Actions: build, unit tests, lint, and the debug APK as an artifact |

## Building

You need Android Studio (Ladybug or newer), or the Android SDK with JDK 17+.

```bash
git clone https://github.com/Dranelmek/Doom34.git
cd Doom34
./gradlew assembleDebug          # APK → app/build/outputs/apk/debug/
./gradlew testDebugUnitTest      # unit tests
./gradlew installDebug           # install on a connected device or emulator
```

Every push to `main` builds a debug APK, which you can download from the **Actions** tab.

## Roadmap

- [x] Project scaffold, theme, app icon, 4-tab navigation
- [x] API layer (posts, tags, autocomplete) and credentials interceptor
- [x] Shared grid and both page selectors
- [x] Search tab (classic box → grid + paging)
- [x] Settings (appearance, scroll, feed overrides, favorites, API credentials)
- [x] User-data JSON and feed query generator (unit tested)
- [x] Clear API errors with hints (missing or rejected key, network), pasting the credentials line in Settings
- [x] Scroll mode: pager with edge-swipe to the next/previous post, infinite-scroll mode, loading across pages
- [x] Scroll mode: inline video playback, immersive full screen, preloading the next images
- [x] Feed tab (weighted 1–3 tag queries, pull to refresh, auto-retry for empty mixes)
- [x] Random tab (random tag, favorites star, from-favorites toggle)
- [x] Blocked tags (Settings), applied everywhere. Pull to re-roll on Random
- [x] Long-press post menu (favorite, taglist, search artist, copy, download, view in browser), Feed → Favorites
- [x] Tags below images in scroll mode ("Show tags" setting)
- [x] Tag long-press menu (favorite or block tag), tap outside the media to leave scroll mode
- [x] App lock with the device's screen lock
- [x] v1.1: Backup export/import, landscape support (side rail, wider grid, 16:9 video fills the screen), header banner on Search
- [ ] Scroll mode: pinch-to-zoom
- [ ] Tag autocomplete in search
- [ ] Return to the grid at the page you scrolled to

## License

[MIT](LICENSE)
