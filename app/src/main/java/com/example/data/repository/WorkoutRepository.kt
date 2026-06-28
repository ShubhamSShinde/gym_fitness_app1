package com.example.data.repository

import com.example.data.db.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

class WorkoutRepository(
    private val presetDao: WorkoutPresetDao,
    private val logDao: WorkoutLogDao,
    private val measurementDao: BodyMeasurementDao,
    private val profileDao: UserProfileDao
) {
    val workoutPresets: Flow<List<WorkoutPreset>> = presetDao.getAllPresetsFlow()
    val workoutLogs: Flow<List<WorkoutLog>> = logDao.getAllLogsFlow()
    val bodyMeasurements: Flow<List<BodyMeasurement>> = measurementDao.getAllMeasurementsFlow()
    val userProfile: Flow<UserProfile?> = profileDao.getProfileFlow()

    suspend fun getPresetById(id: String): WorkoutPreset? = presetDao.getPresetById(id)

    suspend fun insertLog(log: WorkoutLog) = logDao.insertLog(log)

    suspend fun insertMeasurement(measurement: BodyMeasurement) = measurementDao.insertMeasurement(measurement)

    suspend fun updateProfile(profile: UserProfile) = profileDao.updateProfile(profile)

    suspend fun getProfile(): UserProfile? = profileDao.getProfile()

    suspend fun clearHistory() {
        logDao.clearLogs()
        measurementDao.clearMeasurements()
    }
}
