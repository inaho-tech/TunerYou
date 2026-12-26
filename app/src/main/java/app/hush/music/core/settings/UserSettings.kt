package app.hush.music.core.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("hush_settings")

enum class AppFontOption(val storedValue: String, val label: String) {
    Current("current", "標準"),
    Mincho("mincho", "明朝体"),
    Mushin("mushin", "無心フォント");

    companion object {
        fun fromStored(value: String?): AppFontOption = entries.firstOrNull { it.storedValue == value } ?: Current
    }
}

class UserSettings(private val context: Context) {
    val reduceMotion = context.dataStore.data.map { it[REDUCE_MOTION] ?: false }
    val darkTheme = context.dataStore.data.map { it[DARK_THEME] ?: true }
    val lyricsFontScale = context.dataStore.data.map { it[LYRICS_FONT_SCALE] ?: 1f }
    val lyricsOffsetMs = context.dataStore.data.map { it[LYRICS_OFFSET_MS] ?: 0 }
    val appFont = context.dataStore.data.map { AppFontOption.fromStored(it[APP_FONT]) }
    val hideNavigationBar = context.dataStore.data.map { it[HIDE_NAVIGATION_BAR] ?: false }
    val hideStatusBar = context.dataStore.data.map { it[HIDE_STATUS_BAR] ?: false }

    suspend fun setReduceMotion(value: Boolean) = context.dataStore.edit { it[REDUCE_MOTION] = value }
    suspend fun setDarkTheme(value: Boolean) = context.dataStore.edit { it[DARK_THEME] = value }
    suspend fun setLyricsFontScale(value: Float) = context.dataStore.edit {
        it[LYRICS_FONT_SCALE] = value.coerceIn(.82f, 1.28f)
    }
    suspend fun setLyricsOffsetMs(value: Int) = context.dataStore.edit {
        it[LYRICS_OFFSET_MS] = value.coerceIn(-2_000, 2_000)
    }
    suspend fun setAppFont(value: AppFontOption) = context.dataStore.edit { it[APP_FONT] = value.storedValue }
    suspend fun setHideNavigationBar(value: Boolean) = context.dataStore.edit { it[HIDE_NAVIGATION_BAR] = value }
    suspend fun setHideStatusBar(value: Boolean) = context.dataStore.edit { it[HIDE_STATUS_BAR] = value }

    companion object {
        private val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        private val DARK_THEME = booleanPreferencesKey("dark_theme")
        private val LYRICS_FONT_SCALE = floatPreferencesKey("lyrics_font_scale")
        private val LYRICS_OFFSET_MS = intPreferencesKey("lyrics_offset_ms")
        private val APP_FONT = stringPreferencesKey("app_font")
        private val HIDE_NAVIGATION_BAR = booleanPreferencesKey("hide_navigation_bar")
        private val HIDE_STATUS_BAR = booleanPreferencesKey("hide_status_bar")
    }
}
