package com.example.proyectonexustrade.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

object ThemeManager {
    var isDarkMode by mutableStateOf(true)
}

// Esquema oscuro original intacto
private val DarkColorScheme = darkColorScheme(
    primary = NexusGreen,
    onPrimary = Color(0xFF0D0E12),
    primaryContainer = Color(0xFF202329),
    onPrimaryContainer = NexusGreen,
    secondary = NexusBlue,
    onSecondary = Color.White,
    background = Color(0xFF0D0E12),      // Fondo ultra oscuro
    onBackground = Color(0xFFFAFAFA),   // Texto principal blanco
    surface = Color(0xFF16181D),        // Tarjetas oscuras
    onSurface = Color(0xFFFAFAFA),      // Texto blanco en tarjetas
    surfaceVariant = Color(0xFF202329), // Inputs y chips oscuros
    onSurfaceVariant = Color(0xFFA1A1AA), // Texto secundario gris claro
    outline = Color(0xFF333842),        // Bordes oscuros
    error = NexusRed,
    onError = Color.White
)

// Esquema claro adaptado profesional (Fondo gris suave, tarjetas blancas limpias, letras oscuras)
private val LightColorScheme = lightColorScheme(
    primary = NexusGreenDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2E8F0),
    onPrimaryContainer = NexusGreenDark,
    secondary = NexusBlue,
    onSecondary = Color.White,
    background = Color(0xFFF3F4F6),      // Fondo gris muy claro y limpio
    onBackground = Color(0xFF111827),   // Texto principal oscuro
    surface = Color(0xFFFFFFFF),       // Tarjetas blancas limpias
    onSurface = Color(0xFF111827),      // Texto principal sobre tarjetas (oscuro)
    surfaceVariant = Color(0xFFE5E7EB), // Chips / inputs claros
    onSurfaceVariant = Color(0xFF4B5563), // Texto secundario gris oscuro
    outline = Color(0xFFD1D5DB),        // Bordes sutiles y definidos
    error = NexusRed,
    onError = Color.White
)

@Composable
fun ProyectoNexusTradeTheme(
    darkTheme: Boolean = ThemeManager.isDarkMode,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
