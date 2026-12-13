package com.pg.pranfit.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.pg.pranfit.data.local.dao.LocationDao
import com.pg.pranfit.data.local.dao.RaceDao
import com.pg.pranfit.data.local.entity.LocationEntity
import com.pg.pranfit.data.local.entity.RaceEntity

@Database(
    entities = [RaceEntity::class, LocationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PraanFitDatabase : RoomDatabase() {
    abstract fun raceDao(): RaceDao
    abstract fun locationDao(): LocationDao
}
