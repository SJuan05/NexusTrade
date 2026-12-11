package com.example.proyectonexustrade.ui.screens

import android.util.Patterns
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.data.PortfolioRepository
import com.example.proyectonexustrade.ui.components.InputValidator
import com.example.proyectonexustrade.ui.components.nexusTextFieldColors
import com.example.proyectonexustrade.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private enum class PaymentMethod(val title: String, val subtitle: String, val icon: ImageVector) {
    CARD("Tarjeta Bancaria", "Visa / Mastercard • Instantáneo", Icons.Default.CreditCard),
    BANK("Transferencia Bancaria", "SEPA / IBAN • Sin comisiones", Icons.Default.AccountBalance),
    PAYPAL("PayPal", "Cartera digital vinculada", Icons.Default.AccountBalanceWallet)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FundsScreen(initialIsDeposit: Boolean = true, onBack: () -> Unit) {
    var isDepositMode by remember { mutableStateOf(initialIsDeposit) }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CARD) }
    var amountInput by remember { mutableStateOf("") }
    var methodDetailInput by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var operationSuccess by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val cashBalance = PortfolioRepository.cashBalance
    val accentColor = if (isDepositMode) NexusGreen else NexusBlue

    fun validateMethod(value: String): String? = when (selectedMethod) {
        PaymentMethod.CARD -> if (value.length != 16) "Introduce los 16 dígitos de tu tarjeta bancaria." else null
        PaymentMethod.BANK -> if (value.length < 16 || !value[0].isLetter() || !value[1].isLetter()) "Introduce un IBAN válido." else null
        PaymentMethod.PAYPAL -> if (!Patterns.EMAIL_ADDRESS.matcher(value).matches()) "Introduce un correo de PayPal válido." else null
    }

    Scaffold(
        containerColor = NexusBackground,
        topBar = {
            TopAppBar(
                title = { Text(if (isDepositMode) "Ingresar Fondos" else "Retirar Fondos", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") } },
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
            Row(modifier = Modifier.fillMaxWidth().background(NexusSurfaceVariant, RoundedCornerShape(14.dp)).padding(4.dp)) {
                FundsTabButton("DEPOSITAR", isDepositMode, NexusGreen, NexusBackground, Modifier.weight(1f)) { isDepositMode = true; errorMessage = "" }
                FundsTabButton("RETIRAR", !isDepositMode, NexusBlue, Color.White, Modifier.weight(1f)) { isDepositMode = false; errorMessage = "" }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                colors = CardDefaults.cardColors(containerColor = NexusSurface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SALDO DISPONIBLE", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("$${String.format(Locale.getDefault(), "%,.2f", cashBalance)}", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = NexusTextPrimary)
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = accentColor.copy(alpha = 0.15f)) {
                        Text("USD", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = accentColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                colors = CardDefaults.cardColors(containerColor = NexusSurface)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(if (isDepositMode) "¿Cuánto deseas ingresar?" else "¿Cuánto deseas retirar?", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NexusTextPrimary)

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = InputValidator.sanitizeUsd(it); errorMessage = "" },
                        label = { Text("Importe en USD") },
                        placeholder = { Text("0.00") },
                        leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = nexusTextFieldColors(accentColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val presets = if (isDepositMode) listOf("100", "500", "1000", "5000") else listOf("50", "100", "500", "MAX")
                        presets.forEach { preset ->
                            Surface(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable {
                                    amountInput = if (preset == "MAX") String.format(Locale.US, "%.2f", cashBalance) else preset
                                    errorMessage = ""
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                                color = NexusBackground
                            ) {
                                Text(
                                    text = if (preset == "MAX") "MAX" else "$$preset",
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                        }
                    }
                }
            }

            Text(if (isDepositMode) "MÉTODO DE INGRESO" else "MÉTODO DE RETIRADA", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PaymentMethod.entries.forEach { method ->
                    val isSelected = selectedMethod == method
                    Card(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                            selectedMethod = method; methodDetailInput = ""; errorMessage = ""
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) accentColor else NexusOutline.copy(alpha = 0.7f)),
                        colors = CardDefaults.cardColors(containerColor = if (isSelected) accentColor.copy(alpha = 0.08f) else NexusSurface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape)
                                    .background(if (isSelected) accentColor.copy(alpha = 0.18f) else NexusBackground),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(method.icon, contentDescription = null, tint = if (isSelected) accentColor else NexusTextSecondary, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(method.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NexusTextPrimary)
                                Text(method.subtitle, fontSize = 12.sp, color = NexusTextSecondary)
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedMethod = method; methodDetailInput = ""; errorMessage = "" },
                                colors = RadioButtonDefaults.colors(selectedColor = accentColor)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = methodDetailInput,
                onValueChange = { raw ->
                    methodDetailInput = when (selectedMethod) {
                        PaymentMethod.CARD -> raw.filter { it.isDigit() }.take(16)
                        PaymentMethod.BANK -> raw.uppercase().filter { it.isLetterOrDigit() }.take(34)
                        PaymentMethod.PAYPAL -> raw.replace(" ", "").take(80)
                    }
                    errorMessage = ""
                },
                label = {
                    Text(
                        when (selectedMethod) {
                            PaymentMethod.CARD -> "Número de Tarjeta (16 dígitos)"
                            PaymentMethod.BANK -> "IBAN de la cuenta bancaria"
                            PaymentMethod.PAYPAL -> "Correo electrónico de PayPal"
                        }
                    )
                },
                supportingText = {
                    Text(
                        when (selectedMethod) {
                            PaymentMethod.CARD -> "${methodDetailInput.length}/16 dígitos"
                            PaymentMethod.BANK -> "${methodDetailInput.length}/34 caracteres"
                            PaymentMethod.PAYPAL -> "Formato: nombre@dominio.com"
                        },
                        fontSize = 11.sp,
                        color = NexusTextSecondary
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = when (selectedMethod) {
                    PaymentMethod.CARD -> KeyboardOptions(keyboardType = KeyboardType.Number)
                    PaymentMethod.BANK -> KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
                    PaymentMethod.PAYPAL -> KeyboardOptions(keyboardType = KeyboardType.Email)
                },
                shape = RoundedCornerShape(12.dp),
                colors = nexusTextFieldColors(accentColor)
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = NexusGreen, modifier = Modifier.size(14.dp))
                Text("Transacción cifrada y sincronizada con tu cuenta NexusTrade.", fontSize = 11.sp, color = NexusTextSecondary)
            }

            if (errorMessage.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(10.dp), color = NexusRed.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                    Text(errorMessage, color = NexusRed, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(10.dp))
                }
            }

            Button(
                onClick = {
                    val amount = amountInput.toDoubleOrNull() ?: 0.0
                    val detailError = validateMethod(methodDetailInput)
                    when {
                        amount < 1.0 -> errorMessage = "El importe mínimo por operación es de $1.00 USD."
                        detailError != null -> errorMessage = detailError
                        !isDepositMode && amount > cashBalance -> errorMessage = "No tienes suficiente saldo disponible."
                        else -> {
                            isProcessing = true
                            coroutineScope.launch {
                                val ok = if (isDepositMode) PortfolioRepository.deposit(amount) else PortfolioRepository.withdraw(amount)
                                isProcessing = false
                                if (ok) {
                                    operationSuccess = true
                                    delay(1400)
                                    onBack()
                                } else {
                                    errorMessage = "No se pudo completar la operación."
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = if (isDepositMode) NexusBackground else Color.White)
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = if (isDepositMode) NexusBackground else Color.White)
                } else {
                    Text(
                        text = if (isDepositMode) "Confirmar Ingreso" else "Confirmar Retirada",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }

    if (operationSuccess) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexusGreen, modifier = Modifier.size(60.dp))
                    Text(if (isDepositMode) "¡Ingreso Completado!" else "¡Retirada Procesada!", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = NexusGreen)
                    Text(
                        text = "Tu saldo actualizado de $${String.format(Locale.getDefault(), "%,.2f", PortfolioRepository.cashBalance)} ya está disponible.",
                        textAlign = TextAlign.Center,
                        color = NexusTextSecondary
                    )
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun FundsTabButton(text: String, selected: Boolean, activeColor: Color, activeTextColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) activeColor else Color.Transparent,
            contentColor = if (selected) activeTextColor else NexusTextSecondary
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp)
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}