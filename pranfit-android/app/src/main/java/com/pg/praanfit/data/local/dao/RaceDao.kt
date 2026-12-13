package com.pg.praanfit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.pg.praanfit.data.local.entity.RaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RaceDao {

    @Insert
    suspend fun insert(race: RaceEntity): Long

    @Update
    suspend fun update(race: RaceEntity)

    @Query("SELECT * FROM races ORDER BY startTime DESC")
    fun getAllRaces(): Flow<List<RaceEntity>>

    @Query("SELECT * FROM races WHERE id = :id")
    suspend fun getRaceById(id: Long): RaceEntity?

    @Query("SELECT * FROM races WHERE endTime IS NULL")
    suspend fun getUnfinished(): List<RaceEntity>

    @Query("DELETE FROM races WHERE id = :id")
    suspend fun deleteById(id: Long)
}
