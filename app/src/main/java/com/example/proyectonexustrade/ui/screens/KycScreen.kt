package com.example.proyectonexustrade.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.data.SupabaseRepository
import com.example.proyectonexustrade.ui.components.InputValidator
import com.example.proyectonexustrade.ui.components.nexusTextFieldColors
import com.example.proyectonexustrade.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun KycScreen(email: String, onKycComplete: () -> Unit) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NexusBackground)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(NexusBlue, NexusGreen))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = NexusBackground, modifier = Modifier.size(30.dp))
            }

            Text("Verificación KYC", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = NexusTextPrimary)
            Text(
                text = "Completa tus datos personales para habilitar las operaciones y retiradas.",
                style = MaterialTheme.typography.bodyMedium,
                color = NexusTextSecondary,
                textAlign = TextAlign.Center
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                colors = CardDefaults.cardColors(containerColor = NexusSurface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = InputValidator.sanitizeName(it); errorMessage = "" },
                        label = { Text("Nombre Completo") },
                        placeholder = { Text("Ej: Laura Gómez") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = NexusTextSecondary, modifier = Modifier.size(20.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(12.dp),
                        colors = nexusTextFieldColors(NexusBlue)
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = InputValidator.sanitizePhone(it); errorMessage = "" },
                        label = { Text("Teléfono de Contacto") },
                        placeholder = { Text("Ej: +34612345678") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = NexusTextSecondary, modifier = Modifier.size(20.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        colors = nexusTextFieldColors(NexusBlue)
                    )

                    OutlinedTextField(
                        value = dob,
                        onValueChange = { dob = InputValidator.formatDob(it); errorMessage = "" },
                        label = { Text("Fecha de Nacimiento (DD/MM/AAAA)") },
                        placeholder = { Text("15/06/1998") },
                        leadingIcon = { Icon(Icons.Default.Cake, contentDescription = null, tint = NexusTextSecondary, modifier = Modifier.size(20.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = nexusTextFieldColors(NexusBlue)
                    )
                }
            }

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
            }

            Button(
                onClick = {
                    val cleanName = fullName.trim()
                    when {
                        cleanName.length < 3 ->
                            errorMessage = "Introduce tu nombre completo (mínimo 3 letras)."
                        phone.count { it.isDigit() } < 9 ->
                            errorMessage = "Introduce un número de teléfono válido (9 a 15 dígitos)."
                        !InputValidator.isValidDob(dob) ->
                            errorMessage = "Introduce una fecha válida (DD/MM/AAAA) y debes ser mayor de 18 años."
                        else -> {
                            isLoading = true
                            errorMessage = ""
                            coroutineScope.launch {
                                val result = SupabaseRepository.updateProfile(email, cleanName, phone, dob)
                                isLoading = false
                                if (result.isSuccess) onKycComplete()
                                else errorMessage = result.exceptionOrNull()?.message ?: "Fallo al guardar en Supabase."
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NexusBlue, contentColor = Color.White),
                enabled = !isLoading
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White)
                else Text("Guardar y Continuar", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}