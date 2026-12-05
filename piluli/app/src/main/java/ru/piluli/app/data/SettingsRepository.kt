package ru.piluli.app.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.piluli.app.domain.AppTheme
import ru.piluli.app.domain.CalendarAnimation
import ru.piluli.app.domain.CustomTheme
import ru.piluli.app.domain.ThemeColors
import org.json.JSONArray
import org.json.JSONObject
import ru.piluli.app.domain.ThemeMode
import ru.piluli.app.domain.UserSettings

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dataStore = appContext.settingsDataStore

    private object Keys {
        val onboardingCompleted = booleanPreferencesKey("onboarding_completed")
        val startEpochDay = longPreferencesKey("start_epoch_day")
        val reminderHour = intPreferencesKey("reminder_hour")
        val reminderMinute = intPreferencesKey("reminder_minute")
        val repeatsEnabled = booleanPreferencesKey("repeats_enabled")
        val theme = stringPreferencesKey("theme")
        val activeThemeId = stringPreferencesKey("active_theme_id")
        val customThemes = stringPreferencesKey("custom_themes")
        val customPalette = stringPreferencesKey("custom_palette")
        val themeMode = stringPreferencesKey("theme_mode")
        val calendarAnimation = stringPreferencesKey("calendar_animation")
        val coursesMigrated = booleanPreferencesKey("courses_migrated_v1")
    }

    val settings: Flow<UserSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences ->
            UserSettings(
                onboardingCompleted = preferences[Keys.onboardingCompleted] ?: false,
                startEpochDay = preferences[Keys.startEpochDay]
                    ?: LocalDate.now().toEpochDay(),
                reminderHour = preferences[Keys.reminderHour] ?: 21,
                reminderMinute = preferences[Keys.reminderMinute] ?: 0,
                repeatsEnabled = preferences[Keys.repeatsEnabled] ?: true,
                activeThemeId = preferences[Keys.activeThemeId]
                    ?: preferences[Keys.theme]
                    ?: AppTheme.SAGE.name,
                customThemes = decodeCustomThemes(preferences[Keys.customThemes]),
                customPalette = decodeColorPalette(preferences[Keys.customPalette]),
                themeMode = preferences[Keys.themeMode]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                calendarAnimation = preferences[Keys.calendarAnimation]
                    ?.let { runCatching { CalendarAnimation.valueOf(it) }.getOrNull() }
                    ?: CalendarAnimation.AUTO,
            )
        }
        .distinctUntilChanged()

    suspend fun current(): UserSettings = settings.first()

    suspend fun completeOnboarding(
        startEpochDay: Long,
        reminderHour: Int,
        reminderMinute: Int,
    ) {
        dataStore.edit { preferences ->
            preferences[Keys.startEpochDay] = startEpochDay
            preferences[Keys.reminderHour] = reminderHour
            preferences[Keys.reminderMinute] = reminderMinute
            preferences[Keys.onboardingCompleted] = true
        }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.reminderHour] = hour
            preferences[Keys.reminderMinute] = minute
        }
    }

    suspend fun setRepeatsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.repeatsEnabled] = enabled
        }
    }

    suspend fun setStartDate(epochDay: Long) {
        dataStore.edit { preferences ->
            preferences[Keys.startEpochDay] = epochDay
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.onboardingCompleted] = completed
        }
    }

    suspend fun setActiveTheme(themeId: String) {
        dataStore.edit { preferences ->
            preferences[Keys.activeThemeId] = themeId
            if (AppTheme.entries.any { it.name == themeId }) {
                preferences[Keys.theme] = themeId
            }
        }
    }

    suspend fun addPaletteColor(color: String) {
        val normalized = color.uppercase()
        if (!normalized.matches(Regex("#[0-9A-F]{6}"))) return
        dataStore.edit { preferences ->
            val current = decodeColorPalette(preferences[Keys.customPalette])
            val updated = (listOf(normalized) + current.filterNot {
                it.equals(normalized, ignoreCase = true)
            }).take(16)
            preferences[Keys.customPalette] = JSONArray(updated).toString()
        }
    }

    suspend fun saveCustomTheme(theme: CustomTheme) {
        val previous = dataStore.data.first()[Keys.customThemes]
            .let(::decodeCustomThemes)
            .firstOrNull { it.id == theme.id }
        dataStore.edit { preferences ->
            val themes = decodeCustomThemes(preferences[Keys.customThemes]).toMutableList()
            val index = themes.indexOfFirst { it.id == theme.id }
            if (index >= 0) themes[index] = theme else themes.add(theme)
            preferences[Keys.customThemes] = encodeCustomThemes(themes)
            preferences[Keys.activeThemeId] = theme.id
        }
        val oldImage = previous?.backgroundImage
        if (oldImage != null && oldImage != theme.backgroundImage) {
            ThemeBackgroundStore.delete(appContext, oldImage)
        }
    }

    suspend fun importThemeBackground(themeId: String, uri: Uri): String =
        ThemeBackgroundStore.import(appContext, themeId, uri)

    suspend fun resetPreset(theme: AppTheme) {
        val presetId = "preset_${theme.name}"
        val previousImage = dataStore.data.first()[Keys.customThemes]
            .let(::decodeCustomThemes)
            .firstOrNull { it.id == presetId }
            ?.backgroundImage
        dataStore.edit { preferences ->
            val themes = decodeCustomThemes(preferences[Keys.customThemes])
                .filterNot { it.id == presetId }
            preferences[Keys.customThemes] = encodeCustomThemes(themes)
            if (preferences[Keys.activeThemeId] == presetId) {
                preferences[Keys.activeThemeId] = theme.name
            }
        }
        ThemeBackgroundStore.delete(appContext, previousImage)
    }

    suspend fun deleteCustomTheme(themeId: String) {
        val previousImage = dataStore.data.first()[Keys.customThemes]
            .let(::decodeCustomThemes)
            .firstOrNull { it.id == themeId }
            ?.backgroundImage
        dataStore.edit { preferences ->
            val themes = decodeCustomThemes(preferences[Keys.customThemes])
                .filterNot { it.id == themeId }
            preferences[Keys.customThemes] = encodeCustomThemes(themes)
            if (preferences[Keys.activeThemeId] == themeId) {
                preferences[Keys.activeThemeId] = AppTheme.SAGE.name
            }
        }
        ThemeBackgroundStore.delete(appContext, previousImage)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[Keys.themeMode] = mode.name
        }
    }

    suspend fun setCalendarAnimation(mode: CalendarAnimation) {
        dataStore.edit { preferences ->
            preferences[Keys.calendarAnimation] = mode.name
        }
    }

    suspend fun isCoursesMigrated(): Boolean =
        dataStore.data.first()[Keys.coursesMigrated] ?: false

    suspend fun markCoursesMigrated() {
        dataStore.edit { preferences ->
            preferences[Keys.coursesMigrated] = true
        }
    }

    private fun decodeColorPalette(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val value = array.optString(index)
                    if (value.matches(Regex("#[0-9a-fA-F]{6}"))) {
                        add(value.uppercase())
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeCustomThemes(themes: List<CustomTheme>): String {
        val array = JSONArray()
        themes.forEach { theme ->
            array.put(
                JSONObject()
                    .put("id", theme.id)
                    .put("name", theme.name)
                    .put("photoBackground", theme.photoBackground)
                    .put("cardAlpha", theme.cardAlpha.toDouble())
                    .put("light", encodeColors(theme.light))
                    .put("dark", encodeColors(theme.dark))
                    .apply {
                        theme.backgroundImage?.let { put("backgroundImage", it) }
                    },
            )
        }
        return array.toString()
    }

    private fun decodeCustomThemes(raw: String?): List<CustomTheme> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val photoBackground = item.optBoolean("photoBackground", false)
                    add(
                        CustomTheme(
                            id = item.getString("id"),
                            name = item.getString("name"),
                            photoBackground = photoBackground,
                            backgroundImage = item.optString("backgroundImage")
                                .takeIf { it.isNotBlank() },
                            cardAlpha = item.optDouble(
                                "cardAlpha",
                                if (photoBackground) 0.84 else 1.0,
                            ).toFloat().coerceIn(0.4f, 1f),
                            light = decodeColors(item.getJSONObject("light")),
                            dark = decodeColors(item.getJSONObject("dark")),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeColors(colors: ThemeColors): JSONObject = JSONObject()
        .put("background", colors.background)
        .put("surface", colors.surface)
        .put("primary", colors.primary)
        .put("secondary", colors.secondary)
        .put("tertiary", colors.tertiary)
        .put("text", colors.text)
        .put("outline", colors.outline)

    private fun decodeColors(json: JSONObject): ThemeColors = ThemeColors(
        background = json.getString("background"),
        surface = json.getString("surface"),
        primary = json.getString("primary"),
        secondary = json.getString("secondary"),
        tertiary = json.getString("tertiary"),
        text = json.getString("text"),
        outline = json.getString("outline"),
    )

}
