package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.*
import com.example.data.repository.WorkoutRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class WorkoutViewModel(
    application: Application,
    private val repository: WorkoutRepository
) : AndroidViewModel(application) {

    // --- Authentication & Onboarding State ---
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _currentAuthScreen = MutableStateFlow("welcome") // welcome, login, register, forgot, onboarding, main
    val currentAuthScreen: StateFlow<String> = _currentAuthScreen.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // --- Active Workout Session State ---
    private val _activePreset = MutableStateFlow<WorkoutPreset?>(null)
    val activePreset: StateFlow<WorkoutPreset?> = _activePreset.asStateFlow()

    private val _currentExerciseIndex = MutableStateFlow(0)
    val currentExerciseIndex: StateFlow<Int> = _currentExerciseIndex.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _isResting = MutableStateFlow(false)
    val isResting: StateFlow<Boolean> = _isResting.asStateFlow()

    private val _restTimeRemaining = MutableStateFlow(15) // standard 15s rest
    val restTimeRemaining: StateFlow<Int> = _restTimeRemaining.asStateFlow()

    private val _exerciseTimeRemaining = MutableStateFlow(0) // for timed exercises
    val exerciseTimeRemaining: StateFlow<Int> = _exerciseTimeRemaining.asStateFlow()

    private val _workoutTimeElapsedSec = MutableStateFlow(0)
    val workoutTimeElapsedSec: StateFlow<Int> = _workoutTimeElapsedSec.asStateFlow()

    // TTS Voice Cues (String to speak out loud)
    private val _ttsQueue = MutableSharedFlow<String>(extraBufferCapacity = 5)
    val ttsQueue: SharedFlow<String> = _ttsQueue.asSharedFlow()

    private var workoutTimerJob: Job? = null

    // --- Flow-based Database Observations ---
    val workoutPresets: StateFlow<List<WorkoutPreset>> = repository.workoutPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutLogs: StateFlow<List<WorkoutLog>> = repository.workoutLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bodyMeasurements: StateFlow<List<BodyMeasurement>> = repository.bodyMeasurements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userProfile: StateFlow<UserProfile> = repository.userProfile
        .map { it ?: UserProfile() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    // --- Search and Filter State ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedDifficulty = MutableStateFlow("All")
    val selectedDifficulty: StateFlow<String> = _selectedDifficulty.asStateFlow()

    val filteredPresets: StateFlow<List<WorkoutPreset>> = combine(
        workoutPresets,
        _searchQuery,
        _selectedCategory,
        _selectedDifficulty
    ) { presets, query, category, diff ->
        presets.filter { preset ->
            val matchesQuery = query.isEmpty() ||
                    preset.name.contains(query, ignoreCase = true) ||
                    preset.description.contains(query, ignoreCase = true) ||
                    preset.equipmentNeeded.contains(query, ignoreCase = true)
            val matchesCategory = category == "All" || preset.category.equals(category, ignoreCase = true)
            val matchesDiff = diff == "All" || preset.difficulty.equals(diff, ignoreCase = true)
            matchesQuery && matchesCategory && matchesDiff
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Authentication Actions ---
    fun setAuthScreen(screen: String) {
        _authError.value = null
        _currentAuthScreen.value = screen
    }

    fun loginWithEmail(email: String, psw: String) {
        if (email.contains("@") && psw.length >= 6) {
            viewModelScope.launch {
                val profile = repository.getProfile() ?: UserProfile()
                repository.updateProfile(profile.copy(email = email))
                _isLoggedIn.value = true
                _currentAuthScreen.value = "main"
                _authError.value = null
            }
        } else {
            _authError.value = "Please enter a valid email and minimum 6 character password."
        }
    }

    fun loginWithGoogle() {
        viewModelScope.launch {
            val profile = repository.getProfile() ?: UserProfile()
            repository.updateProfile(profile.copy(name = "Google User", email = "googleuser@gmail.com"))
            _isLoggedIn.value = true
            _currentAuthScreen.value = "main"
            _authError.value = null
        }
    }

    fun register(name: String, email: String, psw: String) {
        if (name.isNotEmpty() && email.contains("@") && psw.length >= 6) {
            viewModelScope.launch {
                repository.updateProfile(UserProfile(name = name, email = email))
                _currentAuthScreen.value = "onboarding"
                _authError.value = null
            }
        } else {
            _authError.value = "Invalid register details. Minimum 6 character password."
        }
    }

    fun completeOnboarding(
        weightLoss: Boolean,
        muscleGain: Boolean,
        fatLoss: Boolean,
        dailyMins: Int,
        weeklyCount: Int
    ) {
        viewModelScope.launch {
            val cur = repository.getProfile() ?: UserProfile()
            repository.updateProfile(
                cur.copy(
                    weightLossGoal = weightLoss,
                    muscleGainGoal = muscleGain,
                    fatLossGoal = fatLoss,
                    dailyWorkoutMinutesGoal = dailyMins,
                    weeklyWorkoutCountGoal = weeklyCount
                )
            )
            _isLoggedIn.value = true
            _currentAuthScreen.value = "main"
        }
    }

    fun logout() {
        _isLoggedIn.value = false
        _currentAuthScreen.value = "welcome"
    }

    // --- Search & Settings Actions ---
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun updateSelectedDifficulty(diff: String) {
        _selectedDifficulty.value = diff
    }

    fun updateUnits(useMetric: Boolean) {
        viewModelScope.launch {
            val cur = repository.getProfile() ?: UserProfile()
            repository.updateProfile(cur.copy(useMetricUnits = useMetric))
        }
    }

    fun updateDarkMode(dark: Boolean) {
        viewModelScope.launch {
            val cur = repository.getProfile() ?: UserProfile()
            repository.updateProfile(cur.copy(themeDarkMode = dark))
        }
    }

    fun updateProfile(name: String, email: String) {
        viewModelScope.launch {
            val cur = repository.getProfile() ?: UserProfile()
            repository.updateProfile(cur.copy(name = name, email = email))
        }
    }

    // --- Goal & Measurement Logging Actions ---
    fun logMeasurement(
        weight: Float,
        height: Float,
        bodyFat: Float,
        chest: Float,
        waist: Float,
        arms: Float,
        legs: Float
    ) {
        viewModelScope.launch {
            repository.insertMeasurement(
                BodyMeasurement(
                    weightKg = weight,
                    heightCm = height,
                    bodyFatPercentage = bodyFat,
                    chestCm = chest,
                    waistCm = waist,
                    armsCm = arms,
                    legsCm = legs
                )
            )
        }
    }

    fun resetHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    // --- Workout Session Actions ---
    fun startWorkout(preset: WorkoutPreset) {
        _activePreset.value = preset
        _currentExerciseIndex.value = 0
        _isPaused.value = false
        _isResting.value = false
        _workoutTimeElapsedSec.value = 0

        val firstEx = preset.exercises.firstOrNull()
        if (firstEx != null) {
            _exerciseTimeRemaining.value = firstEx.durationSeconds
            announceText("Starting ${preset.name}. Prepare for ${firstEx.name}.")
        }

        startTimerJob()
    }

    fun pauseWorkout() {
        _isPaused.value = true
        announceText("Workout paused.")
    }

    fun resumeWorkout() {
        _isPaused.value = false
        announceText("Resuming workout.")
    }

    fun stopWorkout() {
        workoutTimerJob?.cancel()
        _activePreset.value = null
    }

    fun nextExercise() {
        val preset = _activePreset.value ?: return
        val nextIdx = _currentExerciseIndex.value + 1
        if (nextIdx < preset.exercises.size) {
            // Trigger Rest Period
            _isResting.value = true
            _restTimeRemaining.value = 15
            _currentExerciseIndex.value = nextIdx
            val nextEx = preset.exercises[nextIdx]
            _exerciseTimeRemaining.value = nextEx.durationSeconds
            announceText("Nice work. Rest for fifteen seconds. Next up: ${nextEx.name}.")
        } else {
            finishWorkout()
        }
    }

    fun prevExercise() {
        val nextIdx = _currentExerciseIndex.value - 1
        if (nextIdx >= 0) {
            _isResting.value = false
            _currentExerciseIndex.value = nextIdx
            val ex = _activePreset.value?.exercises?.get(nextIdx)
            _exerciseTimeRemaining.value = ex?.durationSeconds ?: 0
            announceText("Going back to ${ex?.name}.")
        }
    }

    fun skipRest() {
        if (_isResting.value) {
            _isResting.value = false
            val ex = _activePreset.value?.exercises?.get(_currentExerciseIndex.value)
            announceText("Let's go. Do ${ex?.name}.")
        }
    }

    fun finishWorkout() {
        workoutTimerJob?.cancel()
        val preset = _activePreset.value ?: return

        viewModelScope.launch {
            val durationSecs = _workoutTimeElapsedSec.value
            // Ratio of elapsed time to preset duration * standard calories
            val fraction = if (preset.durationMinutes > 0) {
                (durationSecs / 60f) / preset.durationMinutes
            } else {
                1f
            }
            val calories = (preset.estimatedCalories * fraction).coerceAtLeast(10f).toInt()

            repository.insertLog(
                WorkoutLog(
                    workoutId = preset.id,
                    workoutName = preset.name,
                    category = preset.category,
                    durationSeconds = durationSecs,
                    caloriesBurned = calories
                )
            )

            announceText("Great job. You completed ${preset.name} in ${durationSecs / 60} minutes and burned $calories calories!")
            _activePreset.value = null
        }
    }

    private fun startTimerJob() {
        workoutTimerJob?.cancel()
        workoutTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                if (!_isPaused.value) {
                    _workoutTimeElapsedSec.value += 1

                    if (_isResting.value) {
                        _restTimeRemaining.value -= 1
                        if (_restTimeRemaining.value <= 3 && _restTimeRemaining.value > 0) {
                            announceText("${_restTimeRemaining.value}")
                        }
                        if (_restTimeRemaining.value <= 0) {
                            _isResting.value = false
                            val ex = _activePreset.value?.exercises?.get(_currentExerciseIndex.value)
                            announceText("Begin ${ex?.name}!")
                        }
                    } else {
                        // Check if current exercise is timed
                        val currentEx = _activePreset.value?.exercises?.getOrNull(_currentExerciseIndex.value)
                        if (currentEx != null && currentEx.durationSeconds > 0) {
                            _exerciseTimeRemaining.value -= 1
                            if (_exerciseTimeRemaining.value in 1..3) {
                                announceText("${_exerciseTimeRemaining.value}")
                            }
                            if (_exerciseTimeRemaining.value <= 0) {
                                nextExercise()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun announceText(text: String) {
        viewModelScope.launch {
            _ttsQueue.emit(text)
        }
    }
}

class WorkoutViewModelFactory(
    private val application: Application,
    private val repository: WorkoutRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkoutViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return WorkoutViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
