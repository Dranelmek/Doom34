# R8 rules for release builds. Libraries (Retrofit, OkHttp, kotlinx.serialization, Hilt, Coil, Media3) ship their own
# consumer rules. The rules below are for things reached by reflection or by name.

# Type-safe navigation routes are serialized @Serializable objects/classes, and ScrollRoute takes an enum argument.
-keep class com.doom34.app.ui.navigation.** { *; }
-keep enum com.doom34.app.ui.browse.BrowseSource { *; }

# Stored in the user-data JSON (doom34_data.json). Keep field names stable, so existing files keep decoding.
-keep class com.doom34.app.data.model.** { *; }
-keep class com.doom34.app.data.repo.UserData { *; }
-keep class com.doom34.app.data.repo.SearchEntry { *; }
