package com.stepassist.app.data.repository

import com.stepassist.app.data.db.GpsPointDao
import com.stepassist.app.data.db.GpsPointEntity
import com.stepassist.app.data.db.SensorSampleDao
import com.stepassist.app.data.db.SensorSampleEntity
import com.stepassist.app.data.db.WalkDao
import com.stepassist.app.data.db.WalkEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class WalkRepository(
    private val walkDao: WalkDao,
    private val gpsPointDao: GpsPointDao,
    private val sensorSampleDao: SensorSampleDao
) {

    fun getAllWalks(): Flow<List<WalkEntity>> = walkDao.getAllWalksFlow()

    fun getTodayWalks(startOfDayMillis: Long): Flow<List<WalkEntity>> =
        walkDao.getTodayWalksFlow(startOfDayMillis)

    fun searchWalks(query: String): Flow<List<WalkEntity>> =
        walkDao.searchWalksFlow(query)

    suspend fun getWalkById(walkId: Long): WalkEntity? = withContext(Dispatchers.IO) {
        walkDao.getWalkById(walkId)
    }

    suspend fun getGpsPointsForWalk(walkId: Long): List<GpsPointEntity> = withContext(Dispatchers.IO) {
        gpsPointDao.getPointsForWalk(walkId)
    }

    suspend fun getSensorSamplesForWalk(walkId: Long): List<SensorSampleEntity> = withContext(Dispatchers.IO) {
        sensorSampleDao.getSamplesForWalk(walkId)
    }

    suspend fun saveCompletedWalk(
        walk: WalkEntity,
        gpsPoints: List<GpsPointEntity>,
        sensorSamples: List<SensorSampleEntity>
    ): Long = withContext(Dispatchers.IO) {
        val walkId = walkDao.insertWalk(walk)

        if (gpsPoints.isNotEmpty()) {
            val updatedPoints = gpsPoints.map { it.copy(walkId = walkId) }
            gpsPointDao.insertGpsPoints(updatedPoints)
        }

        if (sensorSamples.isNotEmpty()) {
            val updatedSamples = sensorSamples.map { it.copy(walkId = walkId) }
            sensorSampleDao.insertSensorSamples(updatedSamples)
        }

        walkId
    }

    suspend fun renameWalk(walkId: Long, newName: String) = withContext(Dispatchers.IO) {
        walkDao.renameWalk(walkId, newName)
    }

    suspend fun deleteWalk(walkId: Long) = withContext(Dispatchers.IO) {
        walkDao.deleteWalkById(walkId)
    }
}
