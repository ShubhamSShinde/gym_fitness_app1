package com.example.data.db

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Dao
interface WorkoutPresetDao {
    @Query("SELECT * FROM workout_presets")
    fun getAllPresetsFlow(): Flow<List<WorkoutPreset>>

    @Query("SELECT * FROM workout_presets WHERE id = :id")
    suspend fun getPresetById(id: String): WorkoutPreset?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<WorkoutPreset>)
}

@Dao
interface WorkoutLogDao {
    @Query("SELECT * FROM workout_logs ORDER BY timestamp DESC")
    fun getAllLogsFlow(): Flow<List<WorkoutLog>>

    @Query("SELECT * FROM workout_logs WHERE timestamp >= :sinceTimestamp")
    fun getLogsSinceFlow(sinceTimestamp: Long): Flow<List<WorkoutLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WorkoutLog)

    @Query("DELETE FROM workout_logs")
    suspend fun clearLogs()
}

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY timestamp DESC")
    fun getAllMeasurementsFlow(): Flow<List<BodyMeasurement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: BodyMeasurement)

    @Query("DELETE FROM body_measurements")
    suspend fun clearMeasurements()
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE userId = 'local_user' LIMIT 1")
    fun getProfileFlow(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE userId = 'local_user' LIMIT 1")
    suspend fun getProfile(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateProfile(profile: UserProfile)
}

@Database(
    entities = [WorkoutPreset::class, WorkoutLog::class, BodyMeasurement::class, UserProfile::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workoutPresetDao(): WorkoutPresetDao
    abstract fun workoutLogDao(): WorkoutLogDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "apex_fit_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateInitialData(database)
                }
            }
        }

        private suspend fun populateInitialData(database: AppDatabase) {
            // Initial Profile
            database.userProfileDao().updateProfile(
                UserProfile(
                    userId = "local_user",
                    name = "Athlete",
                    email = "athlete@apexfit.com",
                    weightLossGoal = false,
                    muscleGainGoal = true,
                    fatLossGoal = false,
                    dailyWorkoutMinutesGoal = 30,
                    weeklyWorkoutCountGoal = 4,
                    themeDarkMode = true,
                    useMetricUnits = true
                )
            )

            // Initial Workouts Presets
            val initialPresets = listOf(
                WorkoutPreset(
                    id = "strength_upper_body",
                    name = "Upper Body Hypertrophy",
                    category = "Upper Body",
                    description = "Focus on building lean muscle mass in your chest, back, shoulders, and arms using controlled movements.",
                    difficulty = "Intermediate",
                    estimatedCalories = 280,
                    durationMinutes = 20,
                    equipmentNeeded = "Dumbbells",
                    exercises = listOf(
                        Exercise("Dumbbell Bench Press", "3 sets of 12 reps", 0, "Lie flat on bench, press weights upwards smoothly."),
                        Exercise("Bent-Over Dumbbell Row", "3 sets of 10 reps", 0, "Hinge at hips, pull weights towards ribs."),
                        Exercise("Seated Shoulder Press", "3 sets of 12 reps", 0, "Press dumbbells overhead from shoulders."),
                        Exercise("Bicep Curls", "3 sets of 15 reps", 0, "Curl dumbbells upwards, squeeze bicep at peak."),
                        Exercise("Tricep Overhead Extension", "3 sets of 12 reps", 0, "Lower weight behind head, extend upwards.")
                    )
                ),
                WorkoutPreset(
                    id = "hiit_burnout",
                    name = "HIIT Metabolic Blast",
                    category = "HIIT",
                    description = "High-intensity cardio circuits designed to spike your heart rate and maximize calorie burn in minimum time.",
                    difficulty = "Advanced",
                    estimatedCalories = 350,
                    durationMinutes = 15,
                    equipmentNeeded = "None (Bodyweight)",
                    exercises = listOf(
                        Exercise("Jumping Jacks", "45 seconds", 45, "Jump with feet wide and clap hands overhead."),
                        Exercise("Rest Active Stretch", "15 seconds", 15, "Slowly step side to side to lower heart rate."),
                        Exercise("Burpees", "45 seconds", 45, "Drop to push-up, jump back up with explosive power."),
                        Exercise("Rest Active Stretch", "15 seconds", 15, "Breathe deep and walk slowly."),
                        Exercise("Mountain Climbers", "45 seconds", 45, "Drive knees rapidly to chest in plank position."),
                        Exercise("Rest Active Stretch", "15 seconds", 15, "Deep breath and recover."),
                        Exercise("High Knees", "45 seconds", 45, "Run in place bringing knees to hip height.")
                    )
                ),
                WorkoutPreset(
                    id = "cardio_endurance",
                    name = "Aerobic Cardio Burn",
                    category = "Cardio",
                    description = "Endurance focused dynamic aerobic session to improve cardiovascular health and stamina.",
                    difficulty = "Beginner",
                    estimatedCalories = 220,
                    durationMinutes = 15,
                    equipmentNeeded = "None",
                    exercises = listOf(
                        Exercise("Light Jog in Place", "3 minutes", 180, "Warm up with a gentle, bouncing jog."),
                        Exercise("Shadow Boxing", "3 minutes", 180, "Punch and move as if sparring, engage core."),
                        Exercise("Butt Kicks", "3 minutes", 180, "Run in place kicking heels to glutes."),
                        Exercise("Lateral Shuffles", "3 minutes", 180, "Shuffle side to side rapidly, touching ground.")
                    )
                ),
                WorkoutPreset(
                    id = "yoga_vinyasa",
                    name = "Zen Vinyasa Flow",
                    category = "Yoga",
                    description = "Restore peace and flexibility. Connect your breath with graceful fluid transitions.",
                    difficulty = "Beginner",
                    estimatedCalories = 110,
                    durationMinutes = 15,
                    equipmentNeeded = "Yoga Mat",
                    exercises = listOf(
                        Exercise("Child's Pose", "2 minutes", 120, "Rest hips on heels, chest to floor, stretch arms forward."),
                        Exercise("Cat-Cow Stretch", "3 minutes", 180, "Arch and round back in sync with breathing."),
                        Exercise("Downward Facing Dog", "3 minutes", 180, "Push hips up and back, forming an inverted V."),
                        Exercise("Warrior I Pose", "3 minutes", 180, "Step forward, lunge, lift hands to sky."),
                        Exercise("Savasana", "4 minutes", 240, "Lie completely flat, breathing deep, relaxing entire body.")
                    )
                ),
                WorkoutPreset(
                    id = "core_crusher",
                    name = "Iron Core Crusher",
                    category = "Core",
                    description = "Sculpt and strengthen your abdominal walls, obliques, and lower back stability.",
                    difficulty = "Intermediate",
                    estimatedCalories = 160,
                    durationMinutes = 12,
                    equipmentNeeded = "None",
                    exercises = listOf(
                        Exercise("Plank Hold", "60 seconds", 60, "Keep body in straight line on forearms and toes."),
                        Exercise("Bicycle Crunches", "45 seconds", 45, "Touch elbow to opposite knee alternately in crunch."),
                        Exercise("Russian Twists", "45 seconds", 45, "Sit up slightly, rotate torso side to side."),
                        Exercise("Leg Raises", "45 seconds", 45, "Lie flat, raise legs together to 90 degrees, lower slowly.")
                    )
                ),
                WorkoutPreset(
                    id = "stretching_recovery",
                    name = "Full Body Flex",
                    category = "Stretching",
                    description = "Post-workout recovery stretching routine to reduce muscle tightness and speed up muscle tissue repair.",
                    difficulty = "Beginner",
                    estimatedCalories = 60,
                    durationMinutes = 10,
                    equipmentNeeded = "None",
                    exercises = listOf(
                        Exercise("Hamstring Stretch", "2 minutes", 120, "Reach for toes with legs straight, breathing slowly."),
                        Exercise("Chest Opener Stretch", "2 minutes", 120, "Interlace fingers behind back, expand ribs."),
                        Exercise("Quad Stretch", "3 minutes", 180, "Stand on one leg, pull other heel to glute."),
                        Exercise("Spinal Twist Stretch", "3 minutes", 180, "Lie down, twist knees side to side slowly.")
                    )
                ),
                WorkoutPreset(
                    id = "strength_lower_body",
                    name = "Lower Body Power",
                    category = "Lower Body",
                    description = "Build raw strength and mass in your quads, hamstrings, glutes, and calves.",
                    difficulty = "Intermediate",
                    estimatedCalories = 290,
                    durationMinutes = 20,
                    equipmentNeeded = "Dumbbells",
                    exercises = listOf(
                        Exercise("Dumbbell Goblet Squat", "3 sets of 12 reps", 0, "Hold dumbbell close to chest, squat deep."),
                        Exercise("Dumbbell Romanian Deadlift", "3 sets of 10 reps", 0, "Hinge at hips, keep back flat, feel hamstring stretch."),
                        Exercise("Walking Lunges", "3 sets of 12 reps per leg", 0, "Step forward, lower rear knee almost to floor."),
                        Exercise("Calf Raises", "3 sets of 20 reps", 0, "Rise high on balls of your feet, squeeze calves.")
                    )
                ),
                WorkoutPreset(
                    id = "full_body_conditioning",
                    name = "Ultimate Full Body Blast",
                    category = "Full Body",
                    description = "Combine upper, lower, and core movements in a metabolic conditioning session that burns fat and builds stamina.",
                    difficulty = "Advanced",
                    estimatedCalories = 320,
                    durationMinutes = 25,
                    equipmentNeeded = "Dumbbells",
                    exercises = listOf(
                        Exercise("Dumbbell Thrusters", "3 sets of 12 reps", 0, "Squat deep and press dumbbells overhead as you stand."),
                        Exercise("Renegade Rows", "3 sets of 10 reps", 0, "Do push-up on dumbbells, row weight on each side in plank."),
                        Exercise("Goblet Squat to Press", "3 sets of 12 reps", 0, "Squat and press dumbbell up from collarbone."),
                        Exercise("Woodchoppers", "3 sets of 15 reps", 0, "Pivot and swing dumbbell diagonally across body.")
                    )
                )
            )
            database.workoutPresetDao().insertAll(initialPresets)

            // Inject some mock historical logs so the charts look filled and amazing instantly!
            val someLogs = listOf(
                WorkoutLog(workoutId = "hiit_burnout", workoutName = "HIIT Metabolic Blast", category = "HIIT", durationSeconds = 900, caloriesBurned = 350, timestamp = System.currentTimeMillis() - 86400000 * 4),
                WorkoutLog(workoutId = "strength_upper_body", workoutName = "Upper Body Hypertrophy", category = "Upper Body", durationSeconds = 1200, caloriesBurned = 280, timestamp = System.currentTimeMillis() - 86400000 * 3),
                WorkoutLog(workoutId = "yoga_vinyasa", workoutName = "Zen Vinyasa Flow", category = "Yoga", durationSeconds = 900, caloriesBurned = 110, timestamp = System.currentTimeMillis() - 86400000 * 2),
                WorkoutLog(workoutId = "core_crusher", workoutName = "Iron Core Crusher", category = "Core", durationSeconds = 720, caloriesBurned = 160, timestamp = System.currentTimeMillis() - 86400000 * 1)
            )
            for (log in someLogs) {
                database.workoutLogDao().insertLog(log)
            }

            // Inject some mock weight data for a stunning BMI / Weight chart
            val initialWeight = 78.5f
            val measurementLogs = listOf(
                BodyMeasurement(timestamp = System.currentTimeMillis() - 86400000 * 10, weightKg = initialWeight + 1.2f, heightCm = 178f, bodyFatPercentage = 16.5f, chestCm = 98f, waistCm = 84f, armsCm = 36f, legsCm = 56f),
                BodyMeasurement(timestamp = System.currentTimeMillis() - 86400000 * 7, weightKg = initialWeight + 0.8f, heightCm = 178f, bodyFatPercentage = 16.3f, chestCm = 98f, waistCm = 83f, armsCm = 36.2f, legsCm = 56f),
                BodyMeasurement(timestamp = System.currentTimeMillis() - 86400000 * 3, weightKg = initialWeight + 0.4f, heightCm = 178f, bodyFatPercentage = 16.0f, chestCm = 98.5f, waistCm = 82f, armsCm = 36.5f, legsCm = 56.5f),
                BodyMeasurement(timestamp = System.currentTimeMillis(), weightKg = initialWeight, heightCm = 178f, bodyFatPercentage = 15.8f, chestCm = 99f, waistCm = 81f, armsCm = 36.8f, legsCm = 57f)
            )
            for (measurement in measurementLogs) {
                database.bodyMeasurementDao().insertMeasurement(measurement)
            }
        }
    }
}
