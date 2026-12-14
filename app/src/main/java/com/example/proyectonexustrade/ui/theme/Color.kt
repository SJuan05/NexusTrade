package com.example.proyectonexustrade.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta eToro/Fintech - Acentos
val NexusGreen = Color(0xFF00E676)
val NexusGreenDark = Color(0xFF00A859)
val NexusRed = Color(0xFFFF3B30)
val NexusBlue = Color(0xFF3B82F6)

// Colores base dinámicos que se adaptan automáticamente a Modo Claro o Modo Oscuro
val NexusBackground: Color
    @Composable get() = MaterialTheme.colorScheme.background

val NexusSurface: Color
    @Composable get() = MaterialTheme.colorScheme.surface

val NexusSurfaceVariant: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

val NexusOutline: Color
    @Composable get() = MaterialTheme.colorScheme.outline

val NexusTextPrimary: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface

val NexusTextSecondary: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
