package com.example.cat.ui.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cat.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    var goalText by mutableStateOf("6000")
    var error by mutableStateOf<String?>(null)

    fun startApp(onSuccess: () -> Unit) {
        val goal = goalText.toIntOrNull()
        if (goal == null || goal < 1000 || goal > 100000) {
            error = "Цель должна быть от 1000 до 100 000"
            return
        }
        viewModelScope.launch {
            settingsRepository.saveDailyGoalSteps(goal)
            settingsRepository.setOnboardingCompleted(true)
            onSuccess()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onStart: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "🐾 Привет!",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Я твой виртуальный котик. Я буду радоваться, когда ты выполняешь цель по шагам, и грустить, если ты мало двигаешься.\n\nДавай установим твою первую дневную цель:",
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )
        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = viewModel.goalText,
            onValueChange = {
                viewModel.goalText = it
                viewModel.error = null
            },
            label = { Text("Цель шагов в день") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            isError = viewModel.error != null,
            supportingText = {
                if (viewModel.error != null) {
                    Text(text = viewModel.error ?: "", color = MaterialTheme.colorScheme.error)
                }
            }
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = { viewModel.startApp(onStart) },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("Начать путь к здоровью!", fontSize = 18.sp)
        }
    }
}