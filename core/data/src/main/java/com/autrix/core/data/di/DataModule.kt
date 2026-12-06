package com.autrix.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.autrix.core.data.db.AutrixDatabase
import com.autrix.core.data.db.DestinationDao
import com.autrix.core.data.db.VehicleDao
import com.autrix.core.data.prefs.DataStoreUserPreferencesRepository
import com.autrix.core.data.prefs.UserPreferencesRepository
import com.autrix.core.data.repo.DestinationRepository
import com.autrix.core.data.repo.RoomDestinationRepository
import com.autrix.core.data.repo.RoomVehicleRepository
import com.autrix.core.data.repo.VehicleRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(produceFile = { context.preferencesDataStoreFile("autrix_preferences") })

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AutrixDatabase =
        Room.databaseBuilder(context, AutrixDatabase::class.java, "autrix.db").build()

    @Provides
    fun provideVehicleDao(db: AutrixDatabase): VehicleDao = db.vehicleDao()

    @Provides
    fun provideDestinationDao(db: AutrixDatabase): DestinationDao = db.destinationDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun bindPreferences(impl: DataStoreUserPreferencesRepository): UserPreferencesRepository
    @Binds abstract fun bindVehicles(impl: RoomVehicleRepository): VehicleRepository
    @Binds abstract fun bindDestinations(impl: RoomDestinationRepository): DestinationRepository
}
