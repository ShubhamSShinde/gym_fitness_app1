package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BodyMeasurement
import com.example.data.model.WorkoutPreset
import com.example.ui.theme.*
import com.example.ui.viewmodel.WorkoutViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@Composable
fun MainHubScreen(
    viewModel: WorkoutViewModel,
    onWorkoutSelected: (WorkoutPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf("dashboard") } // dashboard, explore, progress, profile

    Scaffold(
        modifier = modifier.fillMaxSize().frostedBackground(),
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == "dashboard",
                    onClick = { selectedTab = "dashboard" },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("Dashboard") },
                    modifier = Modifier.testTag("nav_dashboard")
                )
                NavigationBarItem(
                    selected = selectedTab == "explore",
                    onClick = { selectedTab = "explore" },
                    icon = { Icon(Icons.Default.FitnessCenter, contentDescription = "Explore") },
                    label = { Text("Explore") },
                    modifier = Modifier.testTag("nav_explore")
                )
                NavigationBarItem(
                    selected = selectedTab == "progress",
                    onClick = { selectedTab = "progress" },
                    icon = { Icon(Icons.Default.Analytics, contentDescription = "Progress") },
                    label = { Text("Progress") },
                    modifier = Modifier.testTag("nav_progress")
                )
                NavigationBarItem(
                    selected = selectedTab == "profile",
                    onClick = { selectedTab = "profile" },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profile") },
                    modifier = Modifier.testTag("nav_profile")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                "dashboard" -> DashboardView(viewModel, onWorkoutSelected)
                "explore" -> ExploreView(viewModel, onWorkoutSelected)
                "progress" -> ProgressView(viewModel)
                "profile" -> ProfileView(viewModel)
            }
        }
    }
}

@Composable
fun DashboardView(
    viewModel: WorkoutViewModel,
    onWorkoutSelected: (WorkoutPreset) -> Unit
) {
    val profile by viewModel.userProfile.collectAsState()
    val logs by viewModel.workoutLogs.collectAsState()
    val presets by viewModel.workoutPresets.collectAsState()

    // Calculations for Today's Stats
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val todayLogs = logs.filter { it.timestamp >= todayStart }
    val todayCalories = todayLogs.sumOf { it.caloriesBurned }
    val todayDurationMin = todayLogs.sumOf { it.durationSeconds } / 60

    // Streak tracker calculation (simplistic consecutive active days)
    val streakCount = remember(logs) {
        if (logs.isEmpty()) return@remember 0
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        val activeDates = logs.map { sdf.format(Date(it.timestamp)) }.distinct().sortedDescending()
        var currentStreak = 0
        var checkCalendar = Calendar.getInstance()
        
        // Check if there was activity today or yesterday to continue streak
        val todayStr = sdf.format(checkCalendar.time)
        checkCalendar.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayStr = sdf.format(checkCalendar.time)
        
        if (activeDates.contains(todayStr) || activeDates.contains(yesterdayStr)) {
            checkCalendar = Calendar.getInstance()
            for (i in 0 until activeDates.size) {
                val expectedStr = sdf.format(checkCalendar.time)
                if (activeDates.contains(expectedStr)) {
                    currentStreak++
                    checkCalendar.add(Calendar.DAY_OF_YEAR, -1)
                } else {
                    break
                }
            }
        }
        currentStreak
    }

    // Weekly progress (Logs over last 7 days)
    val sevenDaysAgo = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000
    val lastSevenDaysLogs = logs.filter { it.timestamp >= sevenDaysAgo }
    val totalCaloriesBurnedWeek = lastSevenDaysLogs.sumOf { it.caloriesBurned }
    val totalDurationWeek = lastSevenDaysLogs.sumOf { it.durationSeconds } / 60

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hello, ${profile.name}",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Let's push boundaries today!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        // Today's Activity Rings Card
        item {
            val calTarget = 400f // general active energy target
            val minTarget = profile.dailyWorkoutMinutesGoal.toFloat()
            val calProg = if (calTarget > 0) todayCalories.toFloat() / calTarget else 0f
            val minProg = if (minTarget > 0) todayDurationMin.toFloat() / minTarget else 0f
            val streakProg = if (profile.weeklyWorkoutCountGoal > 0) streakCount.toFloat() / profile.weeklyWorkoutCountGoal else 0f

            GlassyCard(
                backgroundColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TODAY'S ACTIVITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        ActivityProgressRow(
                            label = "Move",
                            value = "$todayCalories / ${calTarget.toInt()} kcal",
                            color = RingRed
                        )

                        ActivityProgressRow(
                            label = "Exercise",
                            value = "$todayDurationMin / ${minTarget.toInt()} min",
                            color = SportVolt
                        )

                        ActivityProgressRow(
                            label = "Streak",
                            value = "$streakCount days active",
                            color = ActiveTeal
                        )
                    }

                    DashboardTripleRings(
                        caloriesProgress = calProg,
                        durationProgress = minProg,
                        streakProgress = streakProg,
                        modifier = Modifier.padding(start = 16.dp)
                    )
                }
            }
        }

        // Stats Quick Overviews
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCompactBox(
                    label = "Total Time",
                    value = "${totalDurationWeek}m",
                    sub = "This week",
                    icon = Icons.Default.Timer,
                    color = SportVolt,
                    modifier = Modifier.weight(1f)
                )
                StatCompactBox(
                    label = "Total Active",
                    value = "${totalCaloriesBurnedWeek}k",
                    sub = "Calories burned",
                    icon = Icons.Default.LocalFireDepartment,
                    color = RingRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Today's Routine suggestion
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Recommendation",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Default.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Display recommendation cards
        item {
            val recommendation = presets.firstOrNull { it.id == "hiit_burnout" } ?: presets.firstOrNull()
            if (recommendation != null) {
                WorkoutLargeCard(preset = recommendation, onClick = { onWorkoutSelected(recommendation) })
            }
        }

        // Recent Activities Log list
        item {
            Text(
                text = "Recent Activities",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (logs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No workouts logged yet.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        } else {
            items(logs.take(5)) { log ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (log.category.lowercase()) {
                                    "strength", "upper body", "lower body", "full body" -> Icons.Default.FitnessCenter
                                    "hiit" -> Icons.Default.Bolt
                                    "yoga" -> Icons.Default.Spa
                                    else -> Icons.Default.DirectionsRun
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = log.workoutName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(log.timestamp)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${log.caloriesBurned} kcal",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = RingRed
                        )
                        Text(
                            text = "${log.durationSeconds / 60}m ${log.durationSeconds % 60}s",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ActivityProgressRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun StatCompactBox(
    label: String,
    value: String,
    sub: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
fun WorkoutLargeCard(
    preset: WorkoutPreset,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.linearGradient(
                        colors = when (preset.category.lowercase()) {
                            "hiit" -> listOf(Color(0xFFFF416C), Color(0xFFFF4B2B))
                            "strength", "upper body", "lower body" -> listOf(Color(0xFF1F1C2C), Color(0xFF928DAB))
                            "yoga" -> listOf(Color(0xFF11998e), Color(0xFF38ef7d))
                            else -> listOf(Color(0xFF00c6ff), Color(0xFF0072ff))
                        }
                    )
                )
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = preset.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = preset.difficulty,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = preset.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "${preset.durationMinutes}m", style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "${preset.estimatedCalories} kcal", style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Hardware, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = preset.equipmentNeeded, style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1)
                    }
                }
            }
        }
    }
}

// --- Explore View ---
@Composable
fun ExploreView(
    viewModel: WorkoutViewModel,
    onWorkoutSelected: (WorkoutPreset) -> Unit
) {
    val query by viewModel.searchQuery.collectAsState()
    val filteredPresets by viewModel.filteredPresets.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedDifficulty by viewModel.selectedDifficulty.collectAsState()

    val categories = listOf("All", "Strength", "Cardio", "Yoga", "HIIT", "Stretching", "Full Body", "Upper Body", "Lower Body", "Core")
    val difficulties = listOf("All", "Beginner", "Intermediate", "Advanced")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Workout Library",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.updateSearchQuery(it) },
            placeholder = { Text("Search by name, muscles, equipment...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                        Icon(Icons.Default.Close, contentDescription = null)
                    }
                }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_search_input"),
            shape = RoundedCornerShape(16.dp),
            singleLine = true
        )

        // Categories Pills
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "CATEGORIES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { cat ->
                    val isSelected = cat == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.5f
                                )
                            )
                            .clickable { viewModel.updateSelectedCategory(cat) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Difficulties Pills
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "DIFFICULTY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(difficulties) { diff ->
                    val isSelected = diff == selectedDifficulty
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.5f
                                )
                            )
                            .clickable { viewModel.updateSelectedDifficulty(diff) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = diff,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Filtered List
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (filteredPresets.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.SentimentDissatisfied,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No workouts matches filters.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            } else {
                items(filteredPresets) { preset ->
                    WorkoutLargeCard(preset = preset, onClick = { onWorkoutSelected(preset) })
                }
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// --- Progress / Analytics View ---
@Composable
fun ProgressView(
    viewModel: WorkoutViewModel
) {
    val logs by viewModel.workoutLogs.collectAsState()
    val measurements by viewModel.bodyMeasurements.collectAsState()
    val profile by viewModel.userProfile.collectAsState()

    var showAddWeightDialog by remember { mutableStateOf(false) }

    // Prepare chart points
    val weightPoints = remember(measurements) {
        measurements.map { it.weightKg }.reversed()
    }
    val weightLabels = remember(measurements) {
        val sdf = SimpleDateFormat("M/d", Locale.getDefault())
        measurements.map { sdf.format(Date(it.timestamp)) }.reversed()
    }

    val calBurnedList = remember(logs) {
        val lastSevenLogs = logs.take(7).reversed()
        lastSevenLogs.map { it.caloriesBurned.toFloat() }
    }
    val calLabels = remember(logs) {
        val sdf = SimpleDateFormat("E", Locale.getDefault())
        logs.take(7).reversed().map { sdf.format(Date(it.timestamp)) }
    }

    var weightInput by remember { mutableStateOf("") }
    var fatInput by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("") }
    var chestInput by remember { mutableStateOf("") }
    var waistInput by remember { mutableStateOf("") }
    var armsInput by remember { mutableStateOf("") }
    var legsInput by remember { mutableStateOf("") }

    if (showAddWeightDialog) {
        AlertDialog(
            onDismissRequest = { showAddWeightDialog = false },
            title = { Text("Log Body Measurements", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = { Text("Weight (kg)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = heightInput,
                        onValueChange = { heightInput = it },
                        label = { Text("Height (cm)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fatInput,
                        onValueChange = { fatInput = it },
                        label = { Text("Body Fat %") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = chestInput,
                        onValueChange = { chestInput = it },
                        label = { Text("Chest Circ. (cm)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = waistInput,
                        onValueChange = { waistInput = it },
                        label = { Text("Waist Circ. (cm)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = armsInput,
                        onValueChange = { armsInput = it },
                        label = { Text("Arms Circ. (cm)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = legsInput,
                        onValueChange = { legsInput = it },
                        label = { Text("Legs Circ. (cm)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val w = weightInput.toFloatOrNull() ?: 70f
                        val h = heightInput.toFloatOrNull() ?: 175f
                        val f = fatInput.toFloatOrNull() ?: 15f
                        val c = chestInput.toFloatOrNull() ?: 0f
                        val wa = waistInput.toFloatOrNull() ?: 0f
                        val a = armsInput.toFloatOrNull() ?: 0f
                        val l = legsInput.toFloatOrNull() ?: 0f

                        viewModel.logMeasurement(w, h, f, c, wa, a, l)
                        showAddWeightDialog = false
                    }
                ) {
                    Text("SAVE LOG")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddWeightDialog = false }) {
                    Text("CANCEL")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Analytics",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Track your fitness performance over time",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
                IconButton(
                    onClick = {
                        // Pre-populate if possible
                        val latest = measurements.firstOrNull()
                        weightInput = latest?.weightKg?.toString() ?: ""
                        heightInput = latest?.heightCm?.toString() ?: "178"
                        fatInput = latest?.bodyFatPercentage?.toString() ?: ""
                        chestInput = latest?.chestCm?.toString() ?: ""
                        waistInput = latest?.waistCm?.toString() ?: ""
                        armsInput = latest?.armsCm?.toString() ?: ""
                        legsInput = latest?.legsCm?.toString() ?: ""
                        showAddWeightDialog = true
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("log_measurement_button")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Log", tint = Color.Black)
                }
            }
        }

        // Calories Burned (Recent workouts)
        item {
            GlassyCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "RECOGNIZED CALORIE BURN",
                    style = MaterialTheme.typography.labelSmall,
                    color = RingRed,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                if (calBurnedList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Log completed workouts to populate calorie chart.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    CustomBarChart(
                        values = calBurnedList,
                        labels = calLabels,
                        barColor = RingRed
                    )
                }
            }
        }

        // Weight Bezier Curve Chart
        item {
            GlassyCard(modifier = Modifier.fillMaxWidth()) {
                val latest = measurements.firstOrNull()
                val weightLabelText = if (profile.useMetricUnits) "kg" else "lbs"
                val latestWeightVal = latest?.weightKg ?: 0f
                val displayedWeight = if (profile.useMetricUnits) latestWeightVal else (latestWeightVal * 2.20462f).roundToInt().toFloat()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WEIGHT PROGRESSION",
                        style = MaterialTheme.typography.labelSmall,
                        color = SportVolt,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "${displayedWeight} $weightLabelText",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                if (weightPoints.size < 2) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Log measurements at least twice to populate curves.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    val pointsToDraw = if (profile.useMetricUnits) weightPoints else weightPoints.map { it * 2.20462f }
                    CustomLineChart(
                        points = pointsToDraw,
                        labels = weightLabels,
                        lineColor = SportVolt
                    )
                }
            }
        }

        // BMI Calculator & body metrics
        item {
            val latest = measurements.firstOrNull()
            if (latest != null) {
                val bmi = latest.bmi
                val status = when {
                    bmi < 18.5f -> "Underweight"
                    bmi < 25f -> "Healthy Weight"
                    bmi < 30f -> "Overweight"
                    else -> "Obese"
                }
                val statColor = when {
                    bmi < 18.5f -> ActiveTeal
                    bmi < 25f -> RingGreen
                    bmi < 30f -> SportVolt
                    else -> RingRed
                }

                GlassyCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "BODY MEASUREMENTS & BMI",
                        style = MaterialTheme.typography.labelSmall,
                        color = ActiveTeal,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "BMI Calculator",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Based on height of ${latest.heightCm.roundToInt()} cm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = String.format("%.1f", bmi),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Black,
                                color = statColor
                            )
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelSmall,
                                color = statColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Core tape measurements
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricSmallItem(label = "Fat %", value = "${latest.bodyFatPercentage}%", modifier = Modifier.weight(1f))
                        MetricSmallItem(label = "Chest", value = "${latest.chestCm} cm", modifier = Modifier.weight(1f))
                        MetricSmallItem(label = "Waist", value = "${latest.waistCm} cm", modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricSmallItem(label = "Arms", value = "${latest.armsCm} cm", modifier = Modifier.weight(1f))
                        MetricSmallItem(label = "Legs", value = "${latest.legsCm} cm", modifier = Modifier.weight(1f))
                        MetricSmallItem(label = "Height", value = "${latest.heightCm} cm", modifier = Modifier.weight(1f))
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.Accessibility, contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "No measurements logged.", fontWeight = FontWeight.Bold)
                        Text(text = "Tap the '+' icon above to calculate BMI.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Personal Records
        item {
            Text(
                text = "Personal Records",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            val maxBurn = logs.maxByOrNull { it.caloriesBurned }
            val maxDur = logs.maxByOrNull { it.durationSeconds }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RecordRow(
                    title = "Max Calories Burned",
                    value = if (maxBurn != null) "${maxBurn.caloriesBurned} kcal" else "N/A",
                    subtitle = maxBurn?.workoutName ?: "No workout logged yet",
                    icon = Icons.Default.LocalFireDepartment,
                    color = RingRed
                )
                RecordRow(
                    title = "Longest Training Time",
                    value = if (maxDur != null) "${maxDur.durationSeconds / 60} min" else "N/A",
                    subtitle = maxDur?.workoutName ?: "No workout logged yet",
                    icon = Icons.Default.Timer,
                    color = SportVolt
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun MetricSmallItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Black)
    }
}

@Composable
fun RecordRow(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            }
        }
        Text(text = value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Black, color = color)
    }
}

// --- Profile / Settings View ---
@Composable
fun ProfileView(
    viewModel: WorkoutViewModel
) {
    val profile by viewModel.userProfile.collectAsState()
    var showEditProfileDialog by remember { mutableStateOf(false) }

    var editName by remember { mutableStateOf("") }
    var editEmail by remember { mutableStateOf("") }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profile Details", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Athlete Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text("Email Address") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(editName, editEmail)
                        showEditProfileDialog = false
                    }
                ) {
                    Text("SAVE CHANGES")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("CANCEL")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Preferences",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Avatar Header Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(SportVolt, ActiveTeal)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.name.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black,
                            color = Color.Black
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = profile.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }

                    IconButton(
                        onClick = {
                            editName = profile.name
                            editEmail = profile.email
                            showEditProfileDialog = true
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit Profile")
                    }
                }
            }
        }

        // Core Goals Card
        item {
            GlassyCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "MY ATHLETIC TARGETS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                GoalRowDisplay(title = "Daily Training Time", target = "${profile.dailyWorkoutMinutesGoal} mins")
                Divider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                GoalRowDisplay(title = "Weekly Workouts count", target = "${profile.weeklyWorkoutCountGoal} days")
                Divider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                GoalRowDisplay(
                    title = "Target Focus",
                    target = listOfNotNull(
                        if (profile.weightLossGoal) "Weight Loss" else null,
                        if (profile.muscleGainGoal) "Muscle Gain" else null,
                        if (profile.fatLossGoal) "Fat Loss" else null
                    ).joinToString(", ").ifEmpty { "General Health" }
                )
            }
        }

        // Settings / Preferences List
        item {
            Text(
                text = "System Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(8.dp)
            ) {
                // Dark Mode Switch
                PreferenceSwitchRow(
                    title = "Dark Theme",
                    subtitle = "Toggle pitch obsidian visual layout",
                    checked = profile.themeDarkMode,
                    onCheckedChange = { viewModel.updateDarkMode(it) },
                    icon = Icons.Default.DarkMode
                )

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                // Unit metric/imperial toggle
                PreferenceSwitchRow(
                    title = "Use Metric System",
                    subtitle = "Measure goals in kg/cm instead of lbs/inches",
                    checked = profile.useMetricUnits,
                    onCheckedChange = { viewModel.updateUnits(it) },
                    icon = Icons.Default.Balance
                )

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                // Languages preference
                PreferenceActionRow(
                    title = "App Language",
                    subtitle = "English (US)",
                    icon = Icons.Default.Language,
                    onClick = {}
                )

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                // Privacy Settings link
                PreferenceActionRow(
                    title = "Privacy & Data Access",
                    subtitle = "Manage security configurations",
                    icon = Icons.Default.Security,
                    onClick = {}
                )
            }
        }

        // Danger Zone
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Danger Zone", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    Text(
                        text = "Once you erase your fitness logs and historical body weight statistics, there is no way back.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { viewModel.resetHistory() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ERASE HISTORY", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }

                        Button(
                            onClick = { viewModel.logout() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("logout_button")
                        ) {
                            Text("LOG OUT", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun GoalRowDisplay(title: String, target: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
        Text(text = target, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
fun PreferenceActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            }
        }
        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
    }
}
