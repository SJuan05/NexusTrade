package com.example.proyectonexustrade.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.data.SupabaseRepository
import com.example.proyectonexustrade.data.UserProfile
import com.example.proyectonexustrade.ui.theme.NexusBackground
import com.example.proyectonexustrade.ui.theme.NexusBlue
import com.example.proyectonexustrade.ui.theme.NexusGreen
import com.example.proyectonexustrade.ui.theme.NexusRed
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(userEmail: String, onLogout: () -> Unit) {
    val coroutineScope = rememberCoroutineScope()

    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isEditingKYC by remember { mutableStateOf(false) }
    var kycErrorMessage by remember { mutableStateOf("") }

    var fullNameInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var dobInput by remember { mutableStateOf("") }

    LaunchedEffect(userEmail) {
        isLoading = true
        val p = SupabaseRepository.fetchProfileByEmail(userEmail)
        profile = p
        fullNameInput = p?.fullName.orEmpty()
        phoneInput = p?.phone.orEmpty()
        dobInput = p?.dob.orEmpty()

        if (p?.fullName.isNullOrBlank()) {
            isEditingKYC = true
        }
        isLoading = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(NexusGreen, NexusBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = NexusBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text("Perfil", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("Ajustes & Verificación KYC", fontSize = 12.sp, color = NexusGreen)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NexusBlue)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val initials = profile?.fullName?.takeIf { it.isNotBlank() }?.take(2)?.uppercase()
                        ?: userEmail.take(2).uppercase()

                    Box(
                        modifier = Modifier.size(70.dp).clip(CircleShape).background(NexusBlue.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = initials, color = NexusBlue, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Usuario Nexus",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = userEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!profile?.phone.isNullOrBlank()) {
                            Text(text = profile!!.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = NexusGreen, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isEditingKYC) "Verificación Pendiente" else "Cuenta Verificada (KYC)",
                                color = NexusGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(onClick = { isEditingKYC = !isEditingKYC }) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = NexusBlue)
                    }
                }
            }

            if (isEditingKYC) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Verificación de Identidad (KYC)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NexusBlue)

                        OutlinedTextField(
                            value = fullNameInput,
                            onValueChange = { fullNameInput = it },
                            label = { Text("Nombre Completo") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text("Teléfono") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = dobInput,
                            onValueChange = { dobInput = it },
                            label = { Text("Fecha de Nacimiento (DD/MM/AAAA)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (kycErrorMessage.isNotEmpty()) {
                            Text(text = kycErrorMessage, color = NexusRed, style = MaterialTheme.typography.bodySmall)
                        }

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    isLoading = true
                                    val result = SupabaseRepository.updateProfile(userEmail, fullNameInput, phoneInput, dobInput)
                                    if (result.isSuccess) {
                                        profile = SupabaseRepository.fetchProfileByEmail(userEmail)
                                        isEditingKYC = false
                                        kycErrorMessage = ""
                                    } else {
                                        kycErrorMessage = result.exceptionOrNull()?.message ?: "Error al actualizar perfil"
                                    }
                                    isLoading = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NexusBlue)
                        ) {
                            Text("Guardar Datos y Verificar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Text("AJUSTES DE SEGURIDAD", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        SettingsRow(icon = Icons.Default.Fingerprint, title = "Desbloqueo Biométrico", subtitle = "Face ID o huella dactilar", isToggle = true)
                        HorizontalDivider(color = MaterialTheme.colorScheme.background)
                        SettingsRow(icon = Icons.Default.Security, title = "Seguridad 2FA", subtitle = "Activado (Google Authenticator)")
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth().height(56.dp).padding(bottom = 16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NexusRed.copy(alpha = 0.1f), contentColor = NexusRed),
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text("Cerrar Sesión", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, subtitle: String, isToggle: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = NexusBlue, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        if (isToggle) {
            Switch(
                checked = true,
                onCheckedChange = { },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NexusGreen)
            )
        } else {
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}