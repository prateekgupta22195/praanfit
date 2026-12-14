package com.pg.praanfit.di

import android.content.Context
import androidx.room.Room
import com.pg.praanfit.data.local.PraanFitDatabase
import com.pg.praanfit.data.local.dao.LocationDao
import com.pg.praanfit.data.local.dao.RaceDao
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
    fun provideDatabase(@ApplicationContext context: Context): PraanFitDatabase =
        Room.databaseBuilder(context, PraanFitDatabase::class.java, "praanfit_db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideRaceDao(db: PraanFitDatabase): RaceDao = db.raceDao()

    @Provides
    fun provideLocationDao(db: PraanFitDatabase): LocationDao = db.locationDao()
}
