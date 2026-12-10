package com.ballsort.core.data.di

import com.ballsort.core.data.repository.DataStoreGamePreferencesRepository
import com.ballsort.core.domain.repository.GamePreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindGamePreferencesRepository(
        impl: DataStoreGamePreferencesRepository
    ): GamePreferencesRepository
}
