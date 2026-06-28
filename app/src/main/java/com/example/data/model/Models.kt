package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Entity(tableName = "workout_presets")
data class WorkoutPreset(
    @PrimaryKey val id: String,
    val name: String,
    val category: String, // "Strength", "Cardio", "Yoga", "HIIT", "Stretching", "Full Body", "Upper Body", "Lower Body", "Core"
    val description: String,
    val difficulty: String, // "Beginner", "Intermediate", "Advanced"
    val estimatedCalories: Int,
    val durationMinutes: Int,
    val equipmentNeeded: String,
    val exercises: List<Exercise>,
    val imageUrl: String = ""
)

data class Exercise(
    val name: String,
    val reps: String = "", // e.g. "12 reps" or "45s"
    val durationSeconds: Int = 0, // if timed
    val instruction: String = ""
)

@Entity(tableName = "workout_logs")
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val workoutId: String,
    val workoutName: String,
    val category: String,
    val durationSeconds: Int,
    val caloriesBurned: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "body_measurements")
data class BodyMeasurement(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val weightKg: Float,
    val heightCm: Float,
    val bodyFatPercentage: Float = 0f,
    val chestCm: Float = 0f,
    val waistCm: Float = 0f,
    val armsCm: Float = 0f,
    val legsCm: Float = 0f
) {
    val bmi: Float
        get() = if (heightCm > 0) weightKg / ((heightCm / 100f) * (heightCm / 100f)) else 0f
}

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val userId: String = "local_user",
    val name: String = "Athlete",
    val email: String = "user@example.com",
    val weightLossGoal: Boolean = false,
    val muscleGainGoal: Boolean = true,
    val fatLossGoal: Boolean = false,
    val dailyWorkoutMinutesGoal: Int = 30,
    val weeklyWorkoutCountGoal: Int = 4,
    val themeDarkMode: Boolean = true,
    val useMetricUnits: Boolean = true // true: kg/cm, false: lbs/inches
)

// Converters for Moshi serialization in Room database
class Converters {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val exerciseListType = Types.newParameterizedType(List::class.java, Exercise::class.java)
    private val adapter = moshi.adapter<List<Exercise>>(exerciseListType)

    @TypeConverter
    fun fromExerciseList(value: List<Exercise>?): String {
        return adapter.toJson(value ?: emptyList())
    }

    @TypeConverter
    fun toExerciseList(value: String?): List<Exercise> {
        if (value.isNullOrEmpty()) return emptyList()
        return adapter.fromJson(value) ?: emptyList()
    }
}
