package com.pg.praanfit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.pg.praanfit.data.local.entity.LocationEntity

@Dao
interface LocationDao {

    @Insert
    suspend fun insert(location: LocationEntity)

    @Query("SELECT * FROM locations WHERE raceId = :raceId ORDER BY timestamp ASC")
    suspend fun getLocationsForRace(raceId: Long): List<LocationEntity>

    @Query("SELECT * FROM locations WHERE timestamp > :afterTime ORDER BY timestamp ASC")
    suspend fun getLocationsAfter(afterTime: Long): List<LocationEntity>

    @Query("DELETE FROM locations WHERE raceId = :raceId")
    suspend fun deleteByRaceId(raceId: Long)
}
