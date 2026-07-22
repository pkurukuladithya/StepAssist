package com.stepassist.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WalkDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalk(walk: WalkEntity): Long

    @Update
    suspend fun updateWalk(walk: WalkEntity)

    @Query("DELETE FROM walks WHERE id = :walkId")
    suspend fun deleteWalkById(walkId: Long)

    @Query("SELECT * FROM walks WHERE id = :walkId")
    suspend fun getWalkById(walkId: Long): WalkEntity?

    @Query("SELECT * FROM walks ORDER BY startTimeMillis DESC")
    fun getAllWalksFlow(): Flow<List<WalkEntity>>

    @Query("SELECT * FROM walks WHERE startTimeMillis >= :startOfDayMillis ORDER BY startTimeMillis DESC")
    fun getTodayWalksFlow(startOfDayMillis: Long): Flow<List<WalkEntity>>

    @Query("SELECT * FROM walks WHERE name LIKE '%' || :query || '%' OR destination LIKE '%' || :query || '%' ORDER BY startTimeMillis DESC")
    fun searchWalksFlow(query: String): Flow<List<WalkEntity>>

    @Query("UPDATE walks SET name = :newName WHERE id = :walkId")
    suspend fun renameWalk(walkId: Long, newName: String)
}

@Dao
interface GpsPointDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGpsPoints(points: List<GpsPointEntity>)

    @Query("SELECT * FROM gps_points WHERE walkId = :walkId ORDER BY timestampMillis ASC")
    suspend fun getPointsForWalk(walkId: Long): List<GpsPointEntity>

    @Query("SELECT * FROM gps_points WHERE walkId = :walkId ORDER BY timestampMillis ASC")
    fun getPointsForWalkFlow(walkId: Long): Flow<List<GpsPointEntity>>
}

@Dao
interface SensorSampleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSensorSamples(samples: List<SensorSampleEntity>)

    @Query("SELECT * FROM sensor_samples WHERE walkId = :walkId ORDER BY timestampMillis ASC")
    suspend fun getSamplesForWalk(walkId: Long): List<SensorSampleEntity>
}
