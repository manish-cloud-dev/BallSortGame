package com.ballsort.core.domain.repository

import kotlinx.coroutines.flow.Flow

data class UserPreferences(
    val highestUnlockedLevel: Int = 1,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val useDynamicColor: Boolean = true
)

interface GamePreferencesRepository {
    val userPreferences: Flow<UserPreferences>
    suspend fun unlockLevel(level: Int)
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setUseDynamicColor(enabled: Boolean)
}

