package com.example

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.data.db.AppDatabase
import com.example.data.model.WorkoutPreset
import com.example.data.repository.WorkoutRepository
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.WorkoutViewModel
import com.example.ui.viewmodel.WorkoutViewModelFactory
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var tts: TextToSpeech? = null
    private lateinit var viewModel: WorkoutViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize Room Database & Repository
        val database = AppDatabase.getDatabase(applicationContext, lifecycleScope)
        val repository = WorkoutRepository(
            database.workoutPresetDao(),
            database.workoutLogDao(),
            database.bodyMeasurementDao(),
            database.userProfileDao()
        )

        // 2. Initialize ViewModel with Factory
        val factory = WorkoutViewModelFactory(application, repository)
        viewModel = ViewModelProvider(this, factory)[WorkoutViewModel::class.java]

        // 3. Setup Android Native TextToSpeech Engine
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }

        setContent {
            // Collect theme configurations reactively from local user profile state!
            val userProfile by viewModel.userProfile.collectAsState()
            
            MyApplicationTheme(darkTheme = true) {
                val isLoggedIn by viewModel.isLoggedIn.collectAsState()
                val currentAuthScreen by viewModel.currentAuthScreen.collectAsState()
                val activePreset by viewModel.activePreset.collectAsState()

                // State to handle the selected workout detail page
                var selectedPresetDetail by remember { mutableStateOf<WorkoutPreset?>(null) }

                // Collect voice cues and speak out loud
                LaunchedEffect(Unit) {
                    viewModel.ttsQueue.collect { textToSpeak ->
                        tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "WorkoutTTS")
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = Pair(isLoggedIn, currentAuthScreen),
                            transitionSpec = {
                                fadeIn() togetherWith fadeOut()
                            },
                            label = "screen_navigation"
                        ) { (logged, screen) ->
                            if (!logged) {
                                // Guest & Auth/Onboarding Flows
                                when (screen) {
                                    "welcome" -> WelcomeScreen(viewModel)
                                    "login" -> LoginScreen(viewModel)
                                    "register" -> RegisterScreen(viewModel)
                                    "forgot" -> ForgotPasswordScreen(viewModel)
                                    "onboarding" -> OnboardingScreen(viewModel)
                                    else -> WelcomeScreen(viewModel)
                                }
                            } else {
                                // Active user session flows
                                if (activePreset != null) {
                                    WorkoutActiveScreen(
                                        viewModel = viewModel,
                                        onCloseSession = { viewModel.stopWorkout() }
                                    )
                                } else if (selectedPresetDetail != null) {
                                    WorkoutDetailScreen(
                                        preset = selectedPresetDetail!!,
                                        onBack = { selectedPresetDetail = null },
                                        onStartWorkout = {
                                            viewModel.startWorkout(selectedPresetDetail!!)
                                            selectedPresetDetail = null
                                        }
                                    )
                                } else {
                                    MainHubScreen(
                                        viewModel = viewModel,
                                        onWorkoutSelected = { selectedPresetDetail = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.stop()
        tts?.shutdown()
    }
}
