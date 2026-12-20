package com.efturbo.optimizer.core.storage

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.efturbo.optimizer.core.profiles.ProfileId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ef_turbo_prefs")

data class UserSettings(
    val selectedProfile: ProfileId = ProfileId.COMPETITIVE,
    val autoOverlay: Boolean = true,
    val enableDnd: Boolean = true,
    val enableAnimScale: Boolean = true,
    val enableRootGovernor: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val PROFILE = stringPreferencesKey("selected_profile")
        val AUTO_OVERLAY = booleanPreferencesKey("auto_overlay")
        val ENABLE_DND = booleanPreferencesKey("enable_dnd")
        val ENABLE_ANIM_SCALE = booleanPreferencesKey("enable_anim_scale")
        val ENABLE_ROOT_GOV = booleanPreferencesKey("enable_root_gov")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            selectedProfile = ProfileId.fromKey(prefs[Keys.PROFILE] ?: ProfileId.COMPETITIVE.key),
            autoOverlay = prefs[Keys.AUTO_OVERLAY] ?: true,
            enableDnd = prefs[Keys.ENABLE_DND] ?: true,
            enableAnimScale = prefs[Keys.ENABLE_ANIM_SCALE] ?: true,
            enableRootGovernor = prefs[Keys.ENABLE_ROOT_GOV] ?: false
        )
    }

    suspend fun setProfile(profileId: ProfileId) {
        context.dataStore.edit { it[Keys.PROFILE] = profileId.key }
    }

    suspend fun setAutoOverlay(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_OVERLAY] = enabled }
    }

    suspend fun setEnableDnd(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENABLE_DND] = enabled }
    }

    suspend fun setEnableAnimScale(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENABLE_ANIM_SCALE] = enabled }
    }

    suspend fun setEnableRootGovernor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENABLE_ROOT_GOV] = enabled }
    }
}
