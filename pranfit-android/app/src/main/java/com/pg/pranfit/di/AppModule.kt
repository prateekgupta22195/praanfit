package com.pg.pranfit.di

import android.content.Context
import androidx.room.Room
import com.pg.pranfit.data.local.PranfitDatabase
import com.pg.pranfit.data.local.dao.LocationDao
import com.pg.pranfit.data.local.dao.RaceDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PranfitDatabase =
        Room.databaseBuilder(context, PranfitDatabase::class.java, "pranfit_db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideRaceDao(db: PranfitDatabase): RaceDao = db.raceDao()

    @Provides
    fun provideLocationDao(db: PranfitDatabase): LocationDao = db.locationDao()
}
