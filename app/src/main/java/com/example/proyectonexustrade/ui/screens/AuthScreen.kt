package com.example.proyectonexustrade.ui.screens

import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.data.SupabaseRepository
import com.example.proyectonexustrade.ui.components.nexusTextFieldColors
import com.example.proyectonexustrade.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(onLoginSuccess: (String, Boolean) -> Unit) {
    var isLoginMode by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NexusBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(NexusGreen, NexusBlue))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ShowChart, contentDescription = null, tint = NexusBackground, modifier = Modifier.size(32.dp))
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = if (isLoginMode) "Bienvenido a NexusTrade" else "Crea tu cuenta",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = NexusTextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Gestiona tu portafolio e invierte en tiempo real.",
                style = MaterialTheme.typography.bodyMedium,
                color = NexusTextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(26.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NexusSurfaceVariant, RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                AuthTabButton("Iniciar Sesión", isLoginMode, Modifier.weight(1f)) { isLoginMode = true; errorMessage = "" }
                AuthTabButton("Crear Cuenta", !isLoginMode, Modifier.weight(1f)) { isLoginMode = false; errorMessage = "" }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                colors = CardDefaults.cardColors(containerColor = NexusSurface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("CORREO ELECTRÓNICO", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { if (it.length <= 100) { email = it.replace(" ", ""); errorMessage = "" } },
                        placeholder = { Text("ejemplo@correo.com", color = NexusTextSecondary) },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = NexusTextSecondary, modifier = Modifier.size(20.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        colors = nexusTextFieldColors(NexusGreen)
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("CONTRASEÑA", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)
                        Text("${password.length}/64", fontSize = 11.sp, color = NexusTextSecondary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { if (it.length <= 64) { password = it.replace(" ", ""); errorMessage = "" } },
                        placeholder = { Text("Mínimo 6 caracteres", color = NexusTextSecondary) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = NexusTextSecondary, modifier = Modifier.size(20.dp)) },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(12.dp),
                        colors = nexusTextFieldColors(NexusGreen)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (errorMessage.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NexusRed.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = NexusRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            Button(
                onClick = {
                    val cleanEmail = email.trim()
                    when {
                        !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() ->
                            errorMessage = "Introduce un correo electrónico válido."
                        password.length < 6 ->
                            errorMessage = "La contraseña debe tener al menos 6 caracteres."
                        else -> {
                            isLoading = true
                            errorMessage = ""
                            coroutineScope.launch {
                                val result = if (isLoginMode) {
                                    SupabaseRepository.signIn(cleanEmail, password)
                                } else {
                                    SupabaseRepository.signUp(cleanEmail, password)
                                }
                                isLoading = false
                                if (result.isSuccess) {
                                    onLoginSuccess(cleanEmail, !isLoginMode)
                                } else {
                                    errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Fallo de autenticación"
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NexusGreen, contentColor = NexusBackground),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = NexusBackground)
                } else {
                    Text(
                        text = if (isLoginMode) "Entrar a tu Portafolio" else "Crear Cuenta",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthTabButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) NexusSurface else Color.Transparent,
            contentColor = if (selected) NexusTextPrimary else NexusTextSecondary
        ),
        shape = RoundedCornerShape(10.dp),
        elevation = ButtonDefaults.buttonElevation(if (selected) 2.dp else 0.dp)
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}