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

## Releasing
- Signing: `keystore.properties` in the repo root (gitignored, **never commit or print it**) points at the owner's keystore
  `E:/Android/doom34-release.jks` (PKCS12, alias `doom34`, so storePassword == keyPassword). If it's missing, ask the owner.
- Every update **must** be signed with that same key, and must bump `versionCode` (+1) and `versionName` in `app/build.gradle.kts`.
- Check minification first: `./gradlew installR8test` installs the shrunk build as a separate app (`.r8test`) next to the real one.
- `./gradlew assembleRelease` → verify with `apksigner verify --print-certs` → `git tag -a vX.Y.Z` → push the tag →
  `gh release create vX.Y.Z Doom34-X.Y.Z.apk --notes-file …`.
- Build types: `debug` (`com.doom34.app.debug`, "Doom34 (debug)"), `release` (`com.doom34.app`), `r8test`.

## Architecture
MVVM + repositories + Hilt. Data flows API/file → Repository → ViewModel (`StateFlow<UiState>`) → Composable.
Composables hold no business logic. They render state and call ViewModel functions.

```
app/src/main/java/com/doom34/app/
├─ Doom34App.kt            @HiltAndroidApp; app-wide Coil ImageLoader (shares OkHttp)
├─ MainActivity.kt         waits for settings → provides LocalAppSettings → Doom34Theme(darkMode) → Doom34NavHost
├─ data/
│  ├─ api/   Rule34Api (Retrofit, returns ResponseBody), XmlParsers (XmlPullParser),
│  │         AuthInterceptor + CredentialsHolder (appends user_id/api_key to api.rule34.xxx only)
│  ├─ model/ Post, Tag, PageResult (0-based page, totalPages, hasNext/hasPrevious)
│  ├─ repo/  PostRepository.search(tags, page), TagRepository (autocomplete, randomTag, artistTags),
│  │         MediaRepository (copy image to clipboard via FileProvider, DownloadManager → Pictures/Doom34), TagFilter,
│  │         BackupRepository (Settings → Backup: export/import the user-data JSON via SAF), UserDataMerge (pure import merge),
│  │         SettingsRepository (DataStore → AppSettings), UserDataRepository (JSON file → UserData)
│  └─ feed/  FeedQueryGenerator: pure, weighted 1–3 tag query, overrides used 90% of the time
├─ di/       NetworkModule (OkHttp, Retrofit), DataModule (Json, @ApplicationScope CoroutineScope)
├─ lock/     App lock: AppLockManager (locked StateFlow, re-locks on process ON_STOP), DeviceAuth (BiometricPrompt with
│            BIOMETRIC_WEAK | DEVICE_CREDENTIAL), LockScreen (opaque overlay drawn above the NavHost in MainActivity)
└─ ui/
   ├─ LocalAppSettings.kt  CompositionLocals: current AppSettings, and LocalAppLocked
   ├─ Orientation.kt       isLandscape(), gridColumns() (the column setting scaled up in landscape)
   ├─ theme/       Color.kt (brand palette), Type.kt (monospace labels), Theme.kt (light/dark, 2dp shapes)
   ├─ navigation/  Routes.kt (MainRoute, ScrollRoute, TopLevelTab enum = pager page order), Doom34NavHost.kt (Scaffold,
   │               bottom bar / rail, tab PagerState hoisted outside the NavHost), MainTabs.kt (the four tabs as a swipeable
   │               HorizontalPager, back-button rules, "Tap again to exit" TopHint)
   ├─ components/  PagedGridContent (shared grid-tab body) + GridMiniPageSelector, PostGrid (video/GIF badges),
   │               MiniPageSelector "<| 1 |>", FullPageSelector, ClassicSearchBox, TopSearchBar, CredentialsHint, ErrorPanel,
   │               TagWithMenu + TagMenuActions (long-press a tag → Favorite tag / Block tag; get the actions with
   │               `actions.tagMenuActions()` from PostActionsViewModel)
   ├─ browse/      PagedGridViewModel (base for grid tabs), BrowseSession + BrowseSessionStore (grid → scroll mode),
   │               GridUiState, LoadError
   ├─ search/      SearchScreen + SearchViewModel (query from the text field)
   ├─ actions/     PostActionsViewModel + PostActionsSheet: long-press bottom sheet (favorite post, tag list, search artist,
   │               copy image, download, view in browser). Every post-showing screen hosts one and calls `actions.open(post)`
   ├─ feed/        FeedScreen (Feed | Favorites switch), FeedViewModel (FeedQueryGenerator, pull to refresh, retries empty
   │               mixes), FavoritesViewModel (saved posts, paged locally, no API)
   ├─ random/      RandomScreen + RandomViewModel (query = random tag or favorite, ☆ toggle, from-favorites switch)
   ├─ scroll/      ScrollModeScreen (VerticalPager or LazyColumn, immersive, preloading), ScrollModeViewModel
   │               (loads pages in both directions, dedupes by post id, records opened tags), VideoPlayer (Media3)
   └─ settings/    SettingsScreen + SettingsViewModel
```

### Key flows
- **Grid tab → scroll mode:** `PagedGridViewModel.openPost(index)` stores a `BrowseSession(source, query, page, posts, startIndex)`
  in `BrowseSessionStore`, then the screen navigates to `ScrollRoute(source)`. `ScrollModeViewModel` reads the session back.
  Posts are never passed through nav args.
- **Scroll mode edge-swipe:** there's no custom gesture code. Each pager page is a `verticalScroll` box, and Pager's nested
  scrolling moves to the next or previous page once the inner scroll hits its end. In lazy layouts, keys are `post.id`,
  so appended or prepended pages must be deduplicated (duplicate keys crash).
- **Learning:** `UserDataRepository.recordSearch(tags)` runs on submit. `recordPostOpened(tags)` runs when a post is shown in scroll mode.
  Weights decay ×0.99 on every write, are capped at 500 tags, and skip metadata tags (`IGNORED_TAGS`).
- **Credentials:** `SettingsRepository` keeps `CredentialsHolder` in sync, and `AuthInterceptor` reads it on every request.
- **Tabs:** not separate nav destinations. They're pages of one HorizontalPager inside `MainRoute`. Switch with
  `goToTab(tab)`, which slides to a neighbour and jumps further. All tab ViewModels are scoped to the MainRoute entry, so
  screens used in several tabs need distinct `hiltViewModel(key = …)`, as PostActionsViewModel does.
- **Back button (MainTabs):** any tab → Search, reset to the empty landing page (`SearchViewModel.resetToLanding`). On the
  empty landing page → `TopHint` "Tap again to exit", and a second back within 2 s calls `finish()`. Scroll mode is a normal
  nav destination, so back pops it.
- **Rotation / landscape:** MainActivity declares `configChanges` for orientation and size, so rotation **doesn't recreate
  the activity**: videos keep playing, and Compose just recomposes with the new LocalConfiguration. Landscape shows a
  NavigationRail instead of the bottom bar. The NavHost must stay at one fixed position in the tree (Doom34NavHost), or
  rotating would reset screen state. Scroll mode sizes media with the pure `mediaDisplayWidth()` (MediaSizing.kt, unit-tested).
- **App lock:** MainActivity is a `FragmentActivity` (BiometricPrompt needs one), and the window theme is AppCompat (the biometric
  fingerprint dialog on API < 28 needs that). The NavHost stays composed under `LockScreen`, so state survives unlocking.
  Separate windows (ModalBottomSheet, DropdownMenu) and video playback must check `LocalAppLocked` so they don't show or play
  above or behind the lock screen. Do the same in any new popup or dialog.
- **Search from anywhere:** `SearchRequests.request(query)` (a singleton StateFlow), then navigate to the Search tab.
  `SearchViewModel` consumes it. From scroll mode, pop scroll mode first, then `openTab(SEARCH)` (see Doom34NavHost).
- **Artist lookup:** `TagRepository.artistTags` calls `…&json=1&fields=tag_info&id=` and `TagInfoParser` reads it leniently.
  The response format is **not yet verified** against the live API. If it returns null, the sheet falls back to the tag list.
- **Ethical gooning:** a second, switchable blocklist (`UserData.ethicalMode` + `ethicalTags`, which starts with
  `DEFAULT_ETHICAL_TAGS`). **Always filter with `UserData.excludedTags`** (ethical list while on, plus blocked tags), never
  `blockedTags` directly. The tag long-press menu has "Mark as not ethical".
- **Blocked tags:** applied only in `PostRepository.search` via `TagFilter`: up to 15 `-tag` exclusions in the query (the API's
  per-query tag limit isn't documented), plus client-side removal of any post that still has a blocked tag. `FeedQueryGenerator` and
  `RandomViewModel` also skip blocked tags. Callers always pass the user's *original* query, never one with exclusions added.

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
- Tag names are **stored HTML-escaped** on the site (`frieren_beyond_journey&#039;s_end`), and the site also escapes search
  input. Decode **exactly once** (`HtmlEntities.decode`, applied to autocomplete values and to post and tag names in
  XmlParsers), then search with the decoded name. Verified on a device: searching `…journey's_end` returns that tag's posts.
  Double-escaped junk tags (`&amp;#039;`) stay distinct after one decode.

## User-data JSON (`filesDir/doom34_data.json`)
```json
{ "version": 1,
  "searchHistory": [{ "tags": ["frieren"], "timestamp": 1764400000000 }],
  "tagWeights": { "frieren": 4.7, "elf": 1.9 },
  "overrideTags": ["sfw", "frieren", "neko"],
  "favoriteTags": ["neko"],
  "blockedTags": ["gore"],
  "ethicalMode": false,
  "ethicalTags": ["ai_generated", "loli", "…"],
  "favoritePosts": [{ "id": 123, "previewUrl": "…", "sampleUrl": "…", "fileUrl": "…", "width": 1, "height": 1,
                      "tags": ["…"], "score": 0, "rating": "e" }] }
```
Change it only through `UserDataRepository`, which uses a mutex and an atomic write. For a breaking change, bump `version` and migrate on load.

## Conventions
- UI state: an immutable data class exposed as `StateFlow` from the ViewModel. Shared grid state is `GridUiState`.
- A grid tab = a `PagedGridViewModel` subclass (it only decides the query and calls `load(query, page)`) +
  `PagedGridContent(state, …) { header }` with `GridMiniPageSelector` in the header. Don't duplicate the paging, error or session logic.
- Read settings with `LocalAppSettings.current`. Only the Settings screen injects `SettingsViewModel`.
- Page numbers are **0-based internally** and shown as `page + 1`.
- **Errors:** the API sends errors with HTTP 200 as XML (`<error>Missing authentication…</error>`). `XmlParsers` turns these into
  `Rule34ApiException`. ViewModels map any failure with `LoadError.from(e, hasCredentials)` and render it with
  `ErrorPanel` (hint + Retry / Open Settings). Always rethrow `CancellationException` (don't use `runCatching` around loads).
- The look is oldschool: use theme colours and shapes (`MaterialTheme.colorScheme.*`) and never hard-code colours outside `ui/theme`
  (except black and white media overlays: the scroll-mode background, badges on thumbnails). Labels and controls use the monospace typography styles.
- Add dependencies only through `gradle/libs.versions.toml`.
- Launcher icons are generated from `references/App_icon.png` (rounded square, round, and full-bleed adaptive foreground on `#AAE5A4`).
  If the source art changes, regenerate every `mipmap-*` density and `app/src/main/ic_launcher-playstore.png`.

## Status / next steps (keep this updated)
**Tall images:** posts taller than 2:1 (not GIFs) use `TallImage`. It downloads the original file into `LargeImageCache` and
decodes it in strips with BitmapRegionDecoder, because Coil caps bitmaps at 4096 px and GPU textures top out around 16k px,
so a single bitmap would be blurry or blank. Don't route long strips back through AsyncImage.
**v1.2** adds pinch-to-zoom (Zoom.kt: ZoomMath is pure and unit-tested, and it only consumes gestures with 2+ fingers or while
zoomed), tag autocomplete (TagSearchField + SearchViewModel.suggestions, debounced), and returning to the last viewed
post (ScrollModeViewModel.onCleared → BrowseSessionStore.exits → PagedGridViewModel / FavoritesViewModel → GridUiState.focusPostId).
**v1.1** adds Settings → Backup (export/import), landscape support (rail, more grid columns, contained media and video in
scroll mode, no activity recreation on rotate), and the header banner and subtitle on the Search landing page, swiping between tabs, and the back-button behaviour
(back to Search, then "Tap again to exit").
**v1 feature-complete.** Done: all four tabs (Search, Feed + Favorites, Random, Settings), scroll mode (pager and infinite,
cross-page loading, video, immersive, preloading, tags below media), the long-press post menu, blocked tags, API error handling
with hints, credential pasting, and unit tests (feed generator, errors/credentials, tag filter, tag_info parser).

Not yet verified on a device: "Search artist" (the tag_info format), copy and download on Android 8–9, video playback from the CDN (ExoPlayer uses its own HTTP stack,
not the shared OkHttp client), and how good `TagRepository.randomTag()` is (its `TAG_PAGES` value is still a guess).

Next, ideas (nothing committed):
1. When arriving at a tall image from below (swiping back), start at its bottom rather than its top.
2. Zoom for videos (the PlayerView handles its own touches today).
3. Search history or saved searches in the Search tab, built from UserData.searchHistory.