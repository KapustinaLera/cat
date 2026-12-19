package com.example.cat

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.example.cat.data.service.StepCounterService
import com.example.cat.domain.repository.SettingsRepository
import com.example.cat.ui.calendar.CalendarScreen
import com.example.cat.ui.home.HomeScreen
import com.example.cat.ui.onboarding.OnboardingScreen
import com.example.cat.ui.settings.SettingsScreen
import com.example.cat.ui.theme.CatTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.layout.padding
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ✅ Запускаем сервис только если разрешение уже есть
        if (hasActivityRecognitionPermission()) {
            startStepCounterService()
        }

        setContent {
            CatTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(settingsRepository)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // ✅ Запускаем сервис каждый раз, когда приложение на переднем плане
        if (hasActivityRecognitionPermission()) {
            startStepCounterService()
        }
    }

    private fun hasActivityRecognitionPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            "android.permission.ACTIVITY_RECOGNITION"
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun startStepCounterService() {
        val intent = Intent(this, StepCounterService::class.java)
        startForegroundService(intent)
    }
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val _isOnboardingDone = MutableStateFlow(false)
    val isOnboardingDone: StateFlow<Boolean> = _isOnboardingDone.asStateFlow()

    init {
        viewModelScope.launch {
            _isOnboardingDone.value = settingsRepository.isOnboardingCompleted()
        }
    }
}

@Composable
fun AppNavigation(settingsRepository: SettingsRepository) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute == "home" ||
            currentRoute == "calendar" ||
            currentRoute == "settings"

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    val items = listOf(
                        Triple("home", "Главная", Icons.Default.Home),
                        Triple("calendar", "Календарь", Icons.Default.CalendarMonth),
                        Triple("settings", "Настройки", Icons.Default.Settings)
                    )
                    items.forEach { (route, title, icon) ->
                        NavigationBarItem(
                            icon = { Icon(icon, contentDescription = title) },
                            label = { Text(title) },
                            selected = currentRoute == route,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "check_onboarding",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("check_onboarding") {
                LaunchedEffect(Unit) {
                    val isDone = settingsRepository.isOnboardingCompleted()
                    if (isDone) {
                        navController.navigate("home") {
                            popUpTo("check_onboarding") { inclusive = true }
                        }
                    } else {
                        navController.navigate("onboarding") {
                            popUpTo("check_onboarding") { inclusive = true }
                        }
                    }
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            composable("onboarding") {
                OnboardingScreen(
                    onStart = {
                        navController.navigate("home") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                    }
                )
            }

            composable("home") { HomeScreen() }
            composable("calendar") { CalendarScreen() }
            composable("settings") { SettingsScreen() }
        }
    }
}