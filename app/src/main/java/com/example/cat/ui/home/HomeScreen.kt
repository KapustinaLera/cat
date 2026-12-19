package com.example.cat.ui.home

import android.Manifest
import android.content.Intent
import android.os.Build                                    // ✅ ДОБАВИТЬ
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat                 // ✅ ДОБАВИТЬ
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.cat.R
import com.example.cat.data.service.StepCounterService
import com.example.cat.domain.model.CatMood
import com.example.cat.ui.theme.ImageLoaderFactory
@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val syncError by viewModel.syncError.collectAsState()
    val hasPermission by viewModel.hasPermission.collectAsState()

    // ✅ ВЫНОСИЛИ context СЮДА — в composable-контекст
    val context = LocalContext.current

    // ✅ Launcher для разрешения на уведомления
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // Запускаем сервис с уведомлениями
            val intent = Intent(context, StepCounterService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    // ✅ Launcher для разрешения на физическую активность
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.checkPermission()
        if (granted) {
            // Сначала запускаем сервис
            val intent = Intent(context, StepCounterService::class.java)
            ContextCompat.startForegroundService(context, intent)

            // ✅ Потом запрашиваем разрешение на уведомления (Android 13+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }

            viewModel.syncData()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    // ✅ При первом запуске экрана — если разрешение уже есть, запускаем сервис
    LaunchedEffect(Unit) {
        if (hasPermission) {
            val intent = Intent(context, StepCounterService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (syncError != null) {
                Text(
                    text = "Ошибка: $syncError",
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }

            Text(
                text = state.phrase,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            CatImage(mood = state.mood)

            Spacer(modifier = Modifier.height(24.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(160.dp)
            ) {
                CircularProgressIndicator(
                    progress = { (state.steps.toFloat() / state.goal).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 12.dp,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.steps}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "из ${state.goal}",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    if (hasPermission) {
                        viewModel.syncData()
                    } else {
                        permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Синхронизировать шаги")
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Debug: смена настроения котика",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(onClick = { viewModel.simulateCatState(CatMood.HAPPY) }) {
                    Text("😺")
                }
                Button(onClick = { viewModel.simulateCatState(CatMood.NEUTRAL) }) {
                    Text("🐱")
                }
                Button(onClick = { viewModel.simulateCatState(CatMood.SAD) }) {
                    Text("😿")
                }
                Button(onClick = { viewModel.seedDemoData() }) {
                    Text("Заполнить демо")
                }
            }
        }
    }
}

@Composable
fun getCatGifResource(mood: CatMood): Int {
    return when (mood) {
        CatMood.HAPPY -> R.drawable.cat_happy
        CatMood.SAD -> R.drawable.cat_sad
        CatMood.NEUTRAL -> R.drawable.cat_neutral
    }
}

@Composable
fun CatImage(mood: CatMood) {
    val context = LocalContext.current
    val gifResId = getCatGifResource(mood)

    val imageLoader = remember {
        ImageLoaderFactory.create(context)
    }

    val imageRequest = remember(gifResId) {
        ImageRequest.Builder(context)
            .data(gifResId)
            .crossfade(true)
            .build()
    }

    AsyncImage(
        model = imageRequest,
        contentDescription = "Котик: ${mood.name}",
        modifier = Modifier
            .size(250.dp)
            .background(Color.Transparent),
        imageLoader = imageLoader
    )
}