# CLAUDE.md: Doom34 agent guide

Doom34 is an Android client (Kotlin + Jetpack Compose) for the rule34.xxx API. The product spec is in
**README.md → Features**. `Megaprompt.txt` is the owner's original brief. Read both before changing behaviour.
UI references are in `references/`.

## Build and verify
```bash
./gradlew assembleDebug testDebugUnitTest lintDebug   # same as CI (.github/workflows/android.yml)
```
- You need the Android SDK and JDK 17+. If there's no SDK locally, push and rely on GitHub Actions (`gh run watch`).
- Unit tests are in `app/src/test`. Keep pure logic (such as `FeedQueryGenerator`) free of Android APIs so it stays testable on the JVM.

## Architecture
MVVM + repositories + Hilt. Data flows API/file → Repository → ViewModel (`StateFlow<UiState>`) → Composable.
Composables hold no business logic. They render state and call ViewModel functions.

```
app/src/main/java/com/doom34/app/
├─ Doom34App.kt            @HiltAndroidApp; app-wide Coil ImageLoader (shares OkHttp)
├─ MainActivity.kt         applies Doom34Theme(darkMode) → Doom34NavHost
├─ data/
│  ├─ api/   Rule34Api (Retrofit, returns ResponseBody), XmlParsers (XmlPullParser),
│  │         AuthInterceptor + CredentialsHolder (appends user_id/api_key to api.rule34.xxx only)
│  ├─ model/ Post, Tag, PageResult (0-based page, totalPages, hasNext/hasPrevious)
│  ├─ repo/  PostRepository.search(tags, page), TagRepository (autocomplete, randomTag),
│  │         SettingsRepository (DataStore → AppSettings), UserDataRepository (JSON file → UserData)
│  └─ feed/  FeedQueryGenerator: pure, weighted 1–3 tag query, overrides used 90% of the time
├─ di/       NetworkModule (OkHttp, Retrofit), DataModule (Json, @ApplicationScope CoroutineScope)
└─ ui/
   ├─ theme/       Color.kt (brand palette), Type.kt (monospace labels), Theme.kt (light/dark, 2dp shapes)
   ├─ navigation/  Routes.kt (@Serializable routes + TopLevelTab enum), Doom34NavHost.kt (Scaffold + bottom bar)
   ├─ components/  PostGrid, MiniPageSelector "<| 1 |>", FullPageSelector, ClassicSearchBox, TopSearchBar, PlaceholderScreen
   ├─ browse/      BrowseSession + BrowseSessionStore (grid → scroll-mode hand-off), GridUiState
   ├─ search/      SearchScreen + SearchViewModel   ← the reference implementation for a grid tab
   ├─ feed/        FeedScreen (placeholder, see TODO)
   ├─ random/      RandomScreen (placeholder, see TODO)
   ├─ scroll/      ScrollModeScreen + ScrollModeViewModel (partial, see TODO)
   └─ settings/    SettingsScreen + SettingsViewModel (complete)
```

### Key flows
- **Grid tab → scroll mode:** the tab's ViewModel calls `BrowseSessionStore.put(BrowseSession(source, query, page, posts, startIndex))`,
  then navigates to `ScrollRoute(source)`. `ScrollModeViewModel` reads the session back. Posts are never passed through nav args.
- **Learning:** `UserDataRepository.recordSearch(tags)` runs on submit. `recordPostOpened(tags)` runs when a post is shown in scroll mode.
  Weights decay ×0.99 on every write, are capped at 500 tags, and skip metadata tags (`IGNORED_TAGS`).
- **Credentials:** `SettingsRepository` keeps `CredentialsHolder` in sync, and `AuthInterceptor` reads it on every request.

## rule34.xxx API notes
- Posts: `https://api.rule34.xxx/index.php?page=dapi&s=post&q=index&tags=…&pid=<0-based page>&limit=42`
  - Use **XML** (no `json=1`). The root `<posts count="N" offset="…">` gives the total for pagination, and JSON has no count.
  - `<post>` attributes include `id preview_url sample_url file_url width height tags score rating`. `sample_url` may be blank.
  - `limit` has a hard maximum of 1000. Page size 42 matches the website.
- Tags: `…&s=tag&q=index&pid=…&limit=100` → `<tag id name count type ambiguous/>`.
  The default ordering and total size aren't documented. `TagRepository.TAG_PAGES` is a guess and needs verifying.
- Autocomplete: `https://api.rule34.xxx/autocomplete.php?q=<prefix>` → JSON `[{label, value}]`. It's unofficial.
- Auth: the `user_id` and `api_key` query parameters are required. Terms: one key per user, no ads or paywalls.
- Videos: `file_url` ends in `.mp4` or `.webm` (`Post.isVideo`).

## User-data JSON (`filesDir/doom34_data.json`)
```json
{ "version": 1,
  "searchHistory": [{ "tags": ["frieren"], "timestamp": 1764400000000 }],
  "tagWeights": { "frieren": 4.7, "elf": 1.9 },
  "overrideTags": ["sfw", "frieren", "neko"],
  "favoriteTags": ["neko"] }
```
Change it only through `UserDataRepository`, which uses a mutex and an atomic write. For a breaking change, bump `version` and migrate on load.

## Conventions
- UI state: an immutable data class exposed as `StateFlow` from the ViewModel. Shared grid state is `GridUiState`.
- New grid tabs (Feed and Random) should copy `SearchViewModel` and `SearchScreen`: TopBar/header + `MiniPageSelector`, `PostGrid` with
  `FullPageSelector` as the footer, and `BrowseSession` before opening scroll mode.
- Page numbers are **0-based internally** and shown as `page + 1`.
- **Errors:** the API sends errors with HTTP 200 as XML (`<error>Missing authentication…</error>`). `XmlParsers` turns these into
  `Rule34ApiException`. ViewModels map any failure with `LoadError.from(e, hasCredentials)` and render it with
  `ErrorPanel` (hint + Retry / Open Settings). Always rethrow `CancellationException` (don't use `runCatching` around loads).
- The look is oldschool: use theme colours and shapes (`MaterialTheme.colorScheme.*`) and never hard-code colours outside `ui/theme`
  (except the black scroll-mode background). Labels and controls use the monospace typography styles.
- Add dependencies only through `gradle/libs.versions.toml`.
- Launcher icons are generated from `references/App_icon.png` (rounded square, round, and full-bleed adaptive foreground on `#AAE5A4`).
  If the source art changes, regenerate every `mipmap-*` density and `app/src/main/ic_launcher-playstore.png`.

## Status / next steps (keep this updated)
Done: scaffold, theme, icon, navigation, API layer, Search tab, Settings, user-data JSON, feed generator with tests.
Next, in priority order. Each has a `TODO(...)` in the named file:
1. `TODO(scroll)` in ScrollModeScreen.kt and ScrollModeViewModel.kt:
   - VerticalPager, where over-scrolling at an image edge goes to the next or previous post (NestedScrollConnection)
   - LazyColumn when `infiniteScroll` is on
   - loading the next or previous page across ends
   - ExoPlayer for videos, and zoom
2. `TODO(feed)` in FeedScreen.kt
3. `TODO(random)` in RandomScreen.kt
4. Autocomplete dropdown in `ClassicSearchBox` and `TopSearchBar`
5. Image preloading (Coil `enqueue` for the next N `displayUrl`s)
