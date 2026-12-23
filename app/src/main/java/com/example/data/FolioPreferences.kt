package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.folioDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "folio_preferences"
)

data class FolioPrefsState(
  val username: String = "",
  val themeMode: ThemeMode = ThemeMode.LIGHT,
  val darkSurfaceTone: DarkSurfaceTone = DarkSurfaceTone.SOFT_NAVY,
  val breakColorArgb: Long = FolioColorDefaults.DEFAULT_BREAK_LAVENDER,
  val hasSeenMascotIntro: Boolean = false,
  val lastMissedPromptEpochDay: Long = -1L,
  val activeSectionId: Long = -1L
)

class FolioPreferences(private val context: Context) {

  private object Keys {
    val USERNAME = stringPreferencesKey("username")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DARK_TONE = stringPreferencesKey("dark_surface_tone")
    val BREAK_COLOR = longPreferencesKey("break_color_argb")
    val SEEN_INTRO = booleanPreferencesKey("has_seen_mascot_intro")
    val LAST_MISSED_PROMPT = longPreferencesKey("last_missed_prompt_epoch_day")
    val ACTIVE_SECTION_ID = longPreferencesKey("active_section_id")
  }

  val prefsFlow: Flow<FolioPrefsState> = context.folioDataStore.data.map { p ->
    FolioPrefsState(
      username = p[Keys.USERNAME] ?: "",
      themeMode = runCatching {
        ThemeMode.valueOf(p[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name)
      }.getOrDefault(ThemeMode.LIGHT),
      darkSurfaceTone = runCatching {
        DarkSurfaceTone.valueOf(p[Keys.DARK_TONE] ?: DarkSurfaceTone.SOFT_NAVY.name)
      }.getOrDefault(DarkSurfaceTone.SOFT_NAVY),
      breakColorArgb = p[Keys.BREAK_COLOR] ?: FolioColorDefaults.DEFAULT_BREAK_LAVENDER,
      hasSeenMascotIntro = p[Keys.SEEN_INTRO] ?: false,
      lastMissedPromptEpochDay = p[Keys.LAST_MISSED_PROMPT] ?: -1L,
      activeSectionId = p[Keys.ACTIVE_SECTION_ID] ?: -1L
    )
  }

  suspend fun getSnapshot(): FolioPrefsState = prefsFlow.first()

  suspend fun setUsername(name: String) {
    context.folioDataStore.edit { it[Keys.USERNAME] = name.trim() }
  }

  suspend fun completeOnboarding(username: String) {
    context.folioDataStore.edit {
      it[Keys.USERNAME] = username.trim()
      it[Keys.SEEN_INTRO] = true
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.folioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setDarkSurfaceTone(tone: DarkSurfaceTone) {
    context.folioDataStore.edit { it[Keys.DARK_TONE] = tone.name }
  }

  suspend fun setBreakColor(colorArgb: Long) {
    context.folioDataStore.edit { it[Keys.BREAK_COLOR] = colorArgb }
  }

  suspend fun setLastMissedPromptDay(epochDay: Long) {
    context.folioDataStore.edit { it[Keys.LAST_MISSED_PROMPT] = epochDay }
  }

  suspend fun setActiveSectionId(sectionId: Long) {
    context.folioDataStore.edit { it[Keys.ACTIVE_SECTION_ID] = sectionId }
  }

  suspend fun restorePrefs(
    username: String,
    themeMode: ThemeMode,
    darkSurfaceTone: DarkSurfaceTone,
    breakColorArgb: Long
  ) {
    context.folioDataStore.edit {
      it[Keys.USERNAME] = username.trim()
      it[Keys.THEME_MODE] = themeMode.name
      it[Keys.DARK_TONE] = darkSurfaceTone.name
      it[Keys.BREAK_COLOR] = breakColorArgb
      it[Keys.SEEN_INTRO] = true
    }
  }
}
