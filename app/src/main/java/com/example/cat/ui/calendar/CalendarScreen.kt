package com.example.cat.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.cat.domain.model.DayStatus
import com.example.cat.domain.model.DailyRecord
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(viewModel: CalendarViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()

    // ✅ Перезагружаем данные при каждом открытии экрана
    LaunchedEffect(Unit) {
        viewModel.loadMonth(state.currentMonth)
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Календарь") }) }) { padding ->
        // ✅ Оборачиваем в verticalScroll, чтобы легенда не обрезалась
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp)
                .verticalScroll(rememberScrollState()) // ✅ Добавлено
        ) {
            MonthNavigation(
                currentMonth = state.currentMonth,
                onPreviousClick = { viewModel.goToPreviousMonth() },
                onNextClick = { viewModel.goToNextMonth() }
            )
            Spacer(modifier = Modifier.height(16.dp))
            WeekDaysHeader()
            Spacer(modifier = Modifier.height(8.dp))

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                CalendarGrid(month = state.currentMonth, records = state.records)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Legend()

            val recordsList = state.records.values
            val daysWithData = recordsList.count { it.steps != null }
            val daysGoalMet = recordsList.count { it.status == com.example.cat.domain.model.DayStatus.GOAL_MET }
            val avgSteps = if (daysWithData > 0) {
                recordsList.filter { it.steps != null }.map { it.steps!! }.average().toInt()
            } else 0

            Spacer(modifier = Modifier.height(24.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "📊 Сводка за месяц",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatItem("Дней с данными", daysWithData.toString())
                        StatItem("Цель выполнена", daysGoalMet.toString())
                        StatItem("Среднее шагов", avgSteps.toString())
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp)) // ✅ Отступ после легенды
        }
    }
}

@Composable
fun MonthNavigation(currentMonth: YearMonth, onPreviousClick: () -> Unit, onNextClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPreviousClick) { Icon(Icons.Default.ChevronLeft, "Предыдущий месяц") }
        Text(text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("ru"))), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        IconButton(onClick = onNextClick) { Icon(Icons.Default.ChevronRight, "Следующий месяц") }
    }
}

@Composable
fun WeekDaysHeader() {
    Row(modifier = Modifier.fillMaxWidth()) {
        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { day ->
            Text(text = day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun CalendarGrid(month: YearMonth, records: Map<LocalDate, DailyRecord>) {
    val firstDay = month.atDay(1)
    val lastDay = month.atEndOfMonth()
    val emptyDaysBefore = firstDay.dayOfWeek.value - 1

    val calendarDays = mutableListOf<LocalDate?>()
    repeat(emptyDaysBefore) { calendarDays.add(null) }
    for (day in 1..lastDay.dayOfMonth) calendarDays.add(month.atDay(day))

    // ✅ Уменьшил высоту сетки, чтобы легенда точно влезала
    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        modifier = Modifier.height(280.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        userScrollEnabled = false // ✅ Отключаем внутренний скролл, чтобы не конфликтовал с внешним
    ) {
        items(calendarDays) { date ->
            if (date != null) {
                DayCell(date = date, record = records[date], isToday = date == LocalDate.now())
            } else {
                Box(modifier = Modifier.aspectRatio(1f))
            }
        }
    }
}

@Composable
fun DayCell(date: LocalDate, record: DailyRecord?, isToday: Boolean) {
    val bgColor = when (record?.status) {
        DayStatus.GOAL_MET -> Color(0xFF4CAF50).copy(alpha = 0.25f)   // ✅ Зелёный
        DayStatus.IN_PROGRESS -> Color(0xFF2196F3).copy(alpha = 0.25f) // ✅ Синий
        DayStatus.MISSED -> Color(0xFFB00020).copy(alpha = 0.25f)      // Красный (ошибка)
        else -> Color.Transparent
    }
    val textColor = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier.aspectRatio(1f).background(bgColor, RoundedCornerShape(4.dp))
            .then(if (isToday) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)) else Modifier)
            .padding(0.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = date.dayOfMonth.toString(), fontSize = 14.sp, fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal, color = textColor)
            if (record?.steps != null) {
                Text(text = "${record.steps}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun Legend() {
    Column {
        Text(text = "Легенда:", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
        LegendItem(Color(0xFF4CAF50).copy(alpha = 0.25f), "Цель выполнена")
        LegendItem(Color(0xFF2196F3).copy(alpha = 0.25f), "В процессе")
        LegendItem(Color(0xFFB00020).copy(alpha = 0.25f), "Цель не выполнена")
        LegendItem(Color.Transparent, "Нет данных", hasBorder = true)
    }
}

@Composable
fun LegendItem(color: Color, text: String, hasBorder: Boolean = false) {
    Row(modifier = Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(16.dp).background(color, RoundedCornerShape(4.dp))
            .then(if (hasBorder) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp)) else Modifier))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, fontSize = 12.sp)
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}