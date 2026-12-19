package com.example.cat.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// ✅ Цвета для светлой темы (зелёный под глазки котика)
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2E7D32),           // Основной зелёный
    onPrimary = Color.White,               // Текст на зелёном
    primaryContainer = Color(0xFFA5D6A7),  // Светло-зелёный фон
    secondary = Color(0xFF4CAF50),         // Вторичный зелёный
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC8E6C9),
    tertiary = Color(0xFF81C784),
    background = Color(0xFFF5F5F5),        // Светло-серый фон
    onBackground = Color(0xFF212121),      // Тёмный текст
    surface = Color.White,                 // Белый для карточек
    onSurface = Color(0xFF212121),
    surfaceVariant = Color(0xFFE8F5E9),    // Зеленоватый оттенок для альтернативных поверхностей
    onSurfaceVariant = Color(0xFF424242),
    error = Color(0xFFB00020),             // Красный для ошибок
    onError = Color.White
)

// ✅ Цвета для тёмной темы
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF66BB6A),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF1B5E20),
    secondary = Color(0xFF81C784),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF2E7D32),
    tertiary = Color(0xFFA5D6A7),
    background = Color(0xFF121212),        // Тёмный фон
    onBackground = Color(0xFFE0E0E0),      // Светлый текст
    surface = Color(0xFF1E1E1E),           // Тёмные карточки
    onSurface = Color(0xFFE0E0E0),
    surfaceVariant = Color(0xFF2E7D32),
    onSurfaceVariant = Color(0xFFBDBDBD),
    error = Color(0xFFCF6679),
    onError = Color.Black
)

// ✅ Главная функция темы — вызывается в MainActivity
@Composable
fun CatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),  // Автоматически определяет тему телефона
    dynamicColor: Boolean = false,                 // Dynamic Color для Android 12+
    content: @Composable () -> Unit               // Контент внутри темы
) {
    val colorScheme = when {
        // Dynamic Color (Android 12+) — берёт цвета из обоев телефона
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        // Обычные цвета для Android 11 и ниже
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}