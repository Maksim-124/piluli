package ru.piluli.app.data

import android.content.Context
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
import ru.piluli.app.domain.ThemeMode
import ru.piluli.app.domain.UserSettings

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val onboardingCompleted = booleanPreferencesKey("onboarding_completed")
        val startEpochDay = longPreferencesKey("start_epoch_day")
        val reminderHour = intPreferencesKey("reminder_hour")
        val reminderMinute = intPreferencesKey("reminder_minute")
        val repeatsEnabled = booleanPreferencesKey("repeats_enabled")
        val theme = stringPreferencesKey("theme")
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
                theme = preferences[Keys.theme]
                    ?.let { runCatching { AppTheme.valueOf(it) }.getOrNull() }
                    ?: AppTheme.SAGE,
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

    suspend fun setTheme(theme: AppTheme) {
        dataStore.edit { preferences ->
            preferences[Keys.theme] = theme.name
        }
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
}
