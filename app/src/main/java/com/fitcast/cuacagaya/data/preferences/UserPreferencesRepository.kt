package com.fitcast.cuacagaya.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fitcast.cuacagaya.data.local.entity.OwnerIds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.fitCastDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "fitcast_user_preferences"
)

data class UserPreferences(
    val activeOwnerId: String = OwnerIds.GUEST,
    val loggedInUid: String? = null,
    val onboardingCompleted: Boolean = false,
    val authPromptSeen: Boolean = false,
    val appTourCompleted: Boolean = false,
    val studioHintSeen: Boolean = false,
    val laundryHintSeen: Boolean = false,
    val morningBriefingEnabled: Boolean = false,
    val morningBriefingHour: Int = 6,
    val morningBriefingMinute: Int = 0,
    val lastCityName: String? = null
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_OWNER_ID = stringPreferencesKey("active_owner_id")
        val LOGGED_IN_UID = stringPreferencesKey("logged_in_uid")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val AUTH_PROMPT_SEEN = booleanPreferencesKey("auth_prompt_seen")
        val APP_TOUR_COMPLETED = booleanPreferencesKey("app_tour_completed")
        val STUDIO_HINT_SEEN = booleanPreferencesKey("studio_hint_seen")
        val LAUNDRY_HINT_SEEN = booleanPreferencesKey("laundry_hint_seen")
        val MORNING_BRIEFING_ENABLED = booleanPreferencesKey("morning_briefing_enabled")
        val MORNING_BRIEFING_HOUR = intPreferencesKey("morning_briefing_hour")
        val MORNING_BRIEFING_MINUTE = intPreferencesKey("morning_briefing_minute")
        val LAST_CITY_NAME = stringPreferencesKey("last_city_name")
    }

    val preferences: Flow<UserPreferences> = context.fitCastDataStore.data.map { prefs ->
        UserPreferences(
            activeOwnerId = prefs[Keys.ACTIVE_OWNER_ID] ?: OwnerIds.GUEST,
            loggedInUid = prefs[Keys.LOGGED_IN_UID],
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            authPromptSeen = prefs[Keys.AUTH_PROMPT_SEEN] ?: false,
            appTourCompleted = prefs[Keys.APP_TOUR_COMPLETED] ?: false,
            studioHintSeen = prefs[Keys.STUDIO_HINT_SEEN] ?: false,
            laundryHintSeen = prefs[Keys.LAUNDRY_HINT_SEEN] ?: false,
            morningBriefingEnabled = prefs[Keys.MORNING_BRIEFING_ENABLED] ?: false,
            morningBriefingHour = prefs[Keys.MORNING_BRIEFING_HOUR] ?: 6,
            morningBriefingMinute = prefs[Keys.MORNING_BRIEFING_MINUTE] ?: 0,
            lastCityName = prefs[Keys.LAST_CITY_NAME]
        )
    }

    val activeOwnerId: Flow<String> = preferences.map { it.activeOwnerId }

    suspend fun setActiveOwnerId(ownerId: String) {
        context.fitCastDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_OWNER_ID] = ownerId.ifBlank { OwnerIds.GUEST }
        }
    }

    suspend fun setLoggedInUid(uid: String?) {
        context.fitCastDataStore.edit { prefs ->
            if (uid.isNullOrBlank()) {
                prefs.remove(Keys.LOGGED_IN_UID)
            } else {
                prefs[Keys.LOGGED_IN_UID] = uid
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.fitCastDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setAppTourCompleted(completed: Boolean) {
        context.fitCastDataStore.edit { prefs ->
            prefs[Keys.APP_TOUR_COMPLETED] = completed
        }
    }

    suspend fun setAuthPromptSeen(seen: Boolean) {
        context.fitCastDataStore.edit { prefs ->
            prefs[Keys.AUTH_PROMPT_SEEN] = seen
        }
    }

    suspend fun setStudioHintSeen(seen: Boolean) {
        context.fitCastDataStore.edit { prefs ->
            prefs[Keys.STUDIO_HINT_SEEN] = seen
        }
    }

    suspend fun setLaundryHintSeen(seen: Boolean) {
        context.fitCastDataStore.edit { prefs ->
            prefs[Keys.LAUNDRY_HINT_SEEN] = seen
        }
    }

    suspend fun setMorningBriefing(enabled: Boolean, hour: Int = 6, minute: Int = 0) {
        context.fitCastDataStore.edit { prefs ->
            prefs[Keys.MORNING_BRIEFING_ENABLED] = enabled
            prefs[Keys.MORNING_BRIEFING_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.MORNING_BRIEFING_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setLastCityName(cityName: String?) {
        context.fitCastDataStore.edit { prefs ->
            if (cityName.isNullOrBlank()) {
                prefs.remove(Keys.LAST_CITY_NAME)
            } else {
                prefs[Keys.LAST_CITY_NAME] = cityName.trim()
            }
        }
    }

    suspend fun resetGuides() {
        context.fitCastDataStore.edit { prefs ->
            prefs[Keys.APP_TOUR_COMPLETED] = false
            prefs[Keys.STUDIO_HINT_SEEN] = false
            prefs[Keys.LAUNDRY_HINT_SEEN] = false
        }
    }
}
