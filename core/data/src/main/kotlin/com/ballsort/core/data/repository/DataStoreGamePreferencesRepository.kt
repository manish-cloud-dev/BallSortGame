package com.ballsort.core.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ballsort.core.domain.repository.GamePreferencesRepository
import com.ballsort.core.domain.repository.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.gamePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ball_sort_preferences"
)

@Singleton
class DataStoreGamePreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : GamePreferencesRepository {

    private object Keys {
        val HIGHEST_UNLOCKED_LEVEL = intPreferencesKey("highest_unlocked_level")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
    }

    override val userPreferences: Flow<UserPreferences> = context.gamePreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                highestUnlockedLevel = (prefs[Keys.HIGHEST_UNLOCKED_LEVEL] ?: 1).coerceAtLeast(1),
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true
            )
        }

    override suspend fun unlockLevel(level: Int) {
        context.gamePreferencesDataStore.edit { prefs ->
            val current = prefs[Keys.HIGHEST_UNLOCKED_LEVEL] ?: 1
            if (level > current) {
                prefs[Keys.HIGHEST_UNLOCKED_LEVEL] = level
            }
        }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        context.gamePreferencesDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        context.gamePreferencesDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    override suspend fun setUseDynamicColor(enabled: Boolean) {
        context.gamePreferencesDataStore.edit { prefs ->
            prefs[Keys.USE_DYNAMIC_COLOR] = enabled
        }
    }
}
