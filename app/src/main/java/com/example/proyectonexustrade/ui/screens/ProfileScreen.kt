package com.example.proyectonexustrade.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.data.SupabaseRepository
import com.example.proyectonexustrade.data.UserProfile
import com.example.proyectonexustrade.ui.components.InputValidator
import com.example.proyectonexustrade.ui.components.nexusTextFieldColors
import com.example.proyectonexustrade.ui.theme.*
import kotlinx.coroutines.delay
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

    var biometricEnabled by remember { mutableStateOf(true) }
    var showTwoFactorScreen by remember { mutableStateOf(false) }
    var twoFactorEnabled by remember { mutableStateOf(true) }
    var twoFactorMethod by remember { mutableStateOf("App Autenticadora") }

    LaunchedEffect(userEmail) {
        isLoading = true
        val p = SupabaseRepository.fetchProfileByEmail(userEmail)
        profile = p
        fullNameInput = p?.fullName.orEmpty()
        phoneInput = p?.phone.orEmpty()
        dobInput = p?.dob.orEmpty()
        if (p?.fullName.isNullOrBlank()) isEditingKYC = true
        isLoading = false
    }

    if (showTwoFactorScreen) {
        TwoFactorSecurityView(
            isEnabled = twoFactorEnabled,
            selectedMethod = twoFactorMethod,
            onToggleEnabled = { twoFactorEnabled = it },
            onSelectMethod = { twoFactorMethod = it },
            onBack = { showTwoFactorScreen = false }
        )
        return
    }

    Scaffold(
        containerColor = NexusBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(NexusGreen, NexusBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = NexusBackground, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Perfil", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("Ajustes & Verificación KYC", fontSize = 12.sp, color = NexusGreen)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NexusBackground, titleContentColor = NexusTextPrimary)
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
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                colors = CardDefaults.cardColors(containerColor = NexusSurface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val initials = profile?.fullName?.takeIf { it.isNotBlank() }?.take(2)?.uppercase()
                        ?: userEmail.take(2).uppercase()

                    Box(
                        modifier = Modifier.size(60.dp).clip(CircleShape).background(NexusBlue.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = initials, color = NexusBlue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Usuario Nexus",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = NexusTextPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(text = userEmail, fontSize = 13.sp, color = NexusTextSecondary)
                        if (!profile?.phone.isNullOrBlank()) {
                            Text(text = profile!!.phone, fontSize = 12.sp, color = NexusTextSecondary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(8.dp), color = NexusGreen.copy(alpha = 0.14f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = NexusGreen, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (isEditingKYC) "Verificación Pendiente" else "Cuenta Verificada (KYC)",
                                    color = NexusGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    IconButton(onClick = { isEditingKYC = !isEditingKYC; kycErrorMessage = "" }) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = NexusBlue)
                    }
                }
            }

            if (isEditingKYC) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = NexusSurface)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Verificación de Identidad (KYC)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NexusBlue)

                        OutlinedTextField(
                            value = fullNameInput,
                            onValueChange = { fullNameInput = InputValidator.sanitizeName(it); kycErrorMessage = "" },
                            label = { Text("Nombre Completo") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(12.dp),
                            colors = nexusTextFieldColors(NexusBlue)
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = InputValidator.sanitizePhone(it); kycErrorMessage = "" },
                            label = { Text("Teléfono") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            colors = nexusTextFieldColors(NexusBlue)
                        )
                        OutlinedTextField(
                            value = dobInput,
                            onValueChange = { dobInput = InputValidator.formatDob(it); kycErrorMessage = "" },
                            label = { Text("Fecha de Nacimiento (DD/MM/AAAA)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = nexusTextFieldColors(NexusBlue)
                        )

                        if (kycErrorMessage.isNotEmpty()) {
                            Text(text = kycErrorMessage, color = NexusRed, fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                val cleanName = fullNameInput.trim()
                                when {
                                    cleanName.length < 3 -> kycErrorMessage = "Introduce tu nombre completo (mínimo 3 letras)."
                                    phoneInput.count { it.isDigit() } < 9 -> kycErrorMessage = "Introduce un teléfono válido (9 a 15 dígitos)."
                                    !InputValidator.isValidDob(dobInput) -> kycErrorMessage = "Fecha inválida (DD/MM/AAAA) o menor de edad."
                                    else -> {
                                        coroutineScope.launch {
                                            isLoading = true
                                            val result = SupabaseRepository.updateProfile(userEmail, cleanName, phoneInput, dobInput)
                                            if (result.isSuccess) {
                                                profile = SupabaseRepository.fetchProfileByEmail(userEmail)
                                                isEditingKYC = false
                                                kycErrorMessage = ""
                                            } else {
                                                kycErrorMessage = result.exceptionOrNull()?.message ?: "Error al actualizar perfil"
                                            }
                                            isLoading = false
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NexusBlue, contentColor = Color.White)
                        ) {
                            Text("Guardar Datos y Verificar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Text("AJUSTES DE SEGURIDAD", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = NexusSurface)
                ) {
                    Column {
                        SettingsRow(
                            icon = Icons.Default.Fingerprint,
                            title = "Desbloqueo Biométrico",
                            subtitle = if (biometricEnabled) "Face ID o huella dactilar activos" else "Desactivado",
                            isToggle = true,
                            checked = biometricEnabled,
                            onCheckedChange = { biometricEnabled = it }
                        )
                        HorizontalDivider(color = NexusOutline.copy(alpha = 0.45f))
                        SettingsRow(
                            icon = Icons.Default.Security,
                            title = "Seguridad 2FA",
                            subtitle = if (twoFactorEnabled) "Activado ($twoFactorMethod)" else "Desactivado • Pulsa para configurar",
                            onClick = { showTwoFactorScreen = true }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("APARIENCIA", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = NexusSurface)
                ) {
                    Column {
                        val isDark = ThemeManager.isDarkMode
                        SettingsRow(
                            icon = Icons.Default.DarkMode,
                            title = "Modo Oscuro",
                            subtitle = if (isDark) "Tema oscuro activo" else "Modo claro activo",
                            isToggle = true,
                            checked = isDark,
                            onCheckedChange = { ThemeManager.isDarkMode = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NexusRed.copy(alpha = 0.14f), contentColor = NexusRed),
                    shape = RoundedCornerShape(14.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cerrar Sesión", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isToggle: Boolean = false,
    checked: Boolean = false,
    onCheckedChange: (Boolean) -> Unit = {},
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else if (isToggle) Modifier.clickable { onCheckedChange(!checked) }
                else Modifier
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(NexusBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = NexusBlue, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = NexusTextPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = NexusTextSecondary, fontSize = 12.sp)
        }
        if (isToggle) {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = NexusGreen,
                    uncheckedThumbColor = NexusTextSecondary,
                    uncheckedTrackColor = NexusBackground
                )
            )
        } else {
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = NexusTextSecondary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TwoFactorSecurityView(
    isEnabled: Boolean,
    selectedMethod: String,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectMethod: (String) -> Unit,
    onBack: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    var copiedKey by remember { mutableStateOf(false) }
    var backupCodes by remember {
        mutableStateOf(listOf("4910-8821", "7364-1092", "8529-4410", "3198-6604"))
    }
    val setupKey = "NXTR-8492-K9LP-2026"

    Scaffold(
        containerColor = NexusBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Autenticación en Dos Pasos", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Protección de cuenta y retiradas", fontSize = 12.sp, color = NexusGreen)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NexusBackground, titleContentColor = NexusTextPrimary)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, if (isEnabled) NexusGreen.copy(alpha = 0.5f) else NexusOutline.copy(alpha = 0.7f)),
                colors = CardDefaults.cardColors(containerColor = NexusSurface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background((if (isEnabled) NexusGreen else NexusTextSecondary).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isEnabled) Icons.Default.VerifiedUser else Icons.Default.GppMaybe,
                            contentDescription = null,
                            tint = if (isEnabled) NexusGreen else NexusTextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnabled) "Protección 2FA Activa" else "Protección 2FA Desactivada",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = NexusTextPrimary
                        )
                        Text(
                            text = "Solicita verificación adicional en accesos y retiradas.",
                            fontSize = 12.sp,
                            color = NexusTextSecondary
                        )
                    }
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NexusGreen,
                            uncheckedThumbColor = NexusTextSecondary,
                            uncheckedTrackColor = NexusBackground
                        )
                    )
                }
            }

            if (isEnabled) {
                Text("MÉTODO DE VERIFICACIÓN", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)

                TwoFactorOptionCard(
                    icon = Icons.Default.PhonelinkLock,
                    title = "App Autenticadora",
                    subtitle = "Google Authenticator o Authy",
                    tag = "Recomendado",
                    selected = selectedMethod == "App Autenticadora",
                    onClick = { onSelectMethod("App Autenticadora") }
                )

                TwoFactorOptionCard(
                    icon = Icons.Default.Key,
                    title = "Códigos de Respaldo",
                    subtitle = "Claves personales de un solo uso",
                    selected = selectedMethod == "Códigos de Respaldo",
                    onClick = { onSelectMethod("Códigos de Respaldo") }
                )

                if (selectedMethod == "App Autenticadora") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                        colors = CardDefaults.cardColors(containerColor = NexusSurface)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Clave de vinculación", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NexusTextPrimary)
                            Text(
                                text = "Copia esta clave en tu app autenticadora para generar códigos temporales de 6 dígitos.",
                                fontSize = 12.sp,
                                color = NexusTextSecondary
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = NexusBackground,
                                border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = setupKey,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = NexusBlue
                                    )
                                    TextButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(setupKey))
                                            copiedKey = true
                                            coroutineScope.launch {
                                                delay(1800)
                                                copiedKey = false
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (copiedKey) Icons.Default.Check else Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            tint = if (copiedKey) NexusGreen else NexusBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (copiedKey) "Copiada" else "Copiar",
                                            color = if (copiedKey) NexusGreen else NexusBlue,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                        colors = CardDefaults.cardColors(containerColor = NexusSurface)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Tus Códigos de Respaldo", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NexusTextPrimary)
                                    Text("Guárdalos en un lugar seguro", fontSize = 12.sp, color = NexusTextSecondary)
                                }
                                TextButton(
                                    onClick = {
                                        backupCodes = List(4) {
                                            "${(1000..9999).random()}-${(1000..9999).random()}"
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = NexusBlue, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Regenerar", color = NexusBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                backupCodes.take(2).forEach { code ->
                                    BackupCodeChip(code, Modifier.weight(1f))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                backupCodes.drop(2).forEach { code ->
                                    BackupCodeChip(code, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TwoFactorOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) NexusBlue else NexusOutline.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = if (selected) NexusBlue.copy(alpha = 0.08f) else NexusSurface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(NexusBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (selected) NexusBlue else NexusTextSecondary, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NexusTextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, fontSize = 12.sp, color = NexusTextSecondary)
                if (tag != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(6.dp), color = NexusGreen.copy(alpha = 0.15f)) {
                        Text(
                            text = tag,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = NexusGreen
                        )
                    }
                }
            }
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = NexusBlue)
            )
        }
    }
}

@Composable
private fun BackupCodeChip(code: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = NexusBackground,
        border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f))
    ) {
        Text(
            text = code,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            color = NexusTextPrimary
        )
    }
}