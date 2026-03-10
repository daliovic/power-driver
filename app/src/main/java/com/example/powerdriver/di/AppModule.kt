package com.example.powerdriver.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.example.powerdriver.data.database.CarProfileDao
import com.example.powerdriver.data.database.PowerDriverDatabase
import com.example.powerdriver.data.database.TripDao
import com.example.powerdriver.data.preferences.UserPreferencesDataStore
import com.example.powerdriver.data.repository.ObdRepositoryImpl
import com.example.powerdriver.data.repository.ProfileRepositoryImpl
import com.example.powerdriver.data.repository.SettingsRepositoryImpl
import com.example.powerdriver.data.repository.TripRepositoryImpl
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.ProfileRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import com.example.powerdriver.domain.repository.TripRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "power_driver_prefs")

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return context.dataStore
    }

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PowerDriverDatabase {
        return Room.databaseBuilder(
            context,
            PowerDriverDatabase::class.java,
            "power_driver_db",
        )
            .addMigrations(
                PowerDriverDatabase.MIGRATION_1_2,
                PowerDriverDatabase.MIGRATION_2_3,
                PowerDriverDatabase.MIGRATION_3_4,
            )
            .build()
    }

    @Provides
    fun provideTripDao(database: PowerDriverDatabase): TripDao {
        return database.tripDao()
    }

    @Provides
    fun provideCarProfileDao(database: PowerDriverDatabase): CarProfileDao {
        return database.carProfileDao()
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindObdRepository(impl: ObdRepositoryImpl): ObdRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindTripRepository(impl: TripRepositoryImpl): TripRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository
}
