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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.data.PortfolioRepository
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
fun FundsScreen(
    initialIsDeposit: Boolean = true,
    onBack: () -> Unit
) {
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

    fun sanitizeDecimal(raw: String): String {
        val normalized = raw.replace(',', '.')
        var dotSeen = false
        return buildString {
            for (ch in normalized) {
                if (ch.isDigit()) {
                    append(ch)
                } else if (ch == '.' && !dotSeen) {
                    dotSeen = true
                    append(ch)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isDepositMode) "Ingresar Fondos" else "Retirar Fondos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Selector Depositar / Retirar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NexusSurfaceVariant, RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                FundsTabButton(
                    text = "DEPOSITAR",
                    selected = isDepositMode,
                    activeColor = NexusGreen,
                    activeTextColor = NexusBackground,
                    modifier = Modifier.weight(1f),
                    onClick = { isDepositMode = true; errorMessage = "" }
                )
                FundsTabButton(
                    text = "RETIRAR",
                    selected = !isDepositMode,
                    activeColor = NexusBlue,
                    activeTextColor = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = { isDepositMode = false; errorMessage = "" }
                )
            }

            // 2. Tarjeta de Saldo Actual Disponible
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NexusOutline),
                colors = CardDefaults.cardColors(containerColor = NexusSurface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SALDO DISPONIBLE EN CUENTA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$${String.format(Locale.getDefault(), "%,.2f", cashBalance)}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "USD",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // 3. Importe a ingresar o retirar
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, NexusOutline),
                colors = CardDefaults.cardColors(containerColor = NexusSurface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (isDepositMode) "¿Cuánto deseas ingresar?" else "¿Cuánto deseas retirar?",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = {
                            amountInput = sanitizeDecimal(it)
                            errorMessage = ""
                        },
                        label = { Text("Importe en USD ($)") },
                        placeholder = { Text("0.00") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = NexusOutline,
                            focusedContainerColor = NexusBackground,
                            unfocusedContainerColor = NexusBackground
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = if (isDepositMode) listOf("100", "500", "1000", "5000") else listOf("50", "100", "500", "MAX")
                        presets.forEach { preset ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        amountInput = if (preset == "MAX") {
                                            String.format(Locale.US, "%.2f", cashBalance)
                                        } else {
                                            preset
                                        }
                                        errorMessage = ""
                                    },
                                color = NexusSurfaceVariant
                            ) {
                                Text(
                                    text = if (preset == "MAX") "MAX" else "$$preset",
                                    modifier = Modifier.padding(vertical = 10.dp),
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

            // 4. Selección de Método de Pago / Retirada
            Text(
                text = if (isDepositMode) "Método de Ingreso" else "Método de Retirada",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PaymentMethod.entries.forEach { method ->
                    val isSelected = selectedMethod == method
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                selectedMethod = method
                                methodDetailInput = ""
                                errorMessage = ""
                            },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accentColor else NexusOutline
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) accentColor.copy(alpha = 0.08f) else NexusSurface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) accentColor.copy(alpha = 0.2f) else NexusSurfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = method.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(method.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(method.subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    selectedMethod = method
                                    methodDetailInput = ""
                                    errorMessage = ""
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = accentColor)
                            )
                        }
                    }
                }
            }

            // Campo dinámico según el método elegido
            OutlinedTextField(
                value = methodDetailInput,
                onValueChange = {
                    methodDetailInput = it
                    errorMessage = ""
                },
                label = {
                    Text(
                        when (selectedMethod) {
                            PaymentMethod.CARD -> "Últimos 4 dígitos o Nº Tarjeta"
                            PaymentMethod.BANK -> "IBAN de la cuenta bancaria"
                            PaymentMethod.PAYPAL -> "Correo electrónico de PayPal"
                        }
                    )
                },
                placeholder = {
                    Text(
                        when (selectedMethod) {
                            PaymentMethod.CARD -> "Ej: 4532 •••• •••• 8890"
                            PaymentMethod.BANK -> "Ej: ES91 2100 0418 4502 0005 1332"
                            PaymentMethod.PAYPAL -> "Ej: usuario@paypal.com"
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = NexusOutline,
                    focusedContainerColor = NexusSurface,
                    unfocusedContainerColor = NexusSurface
                )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = NexusGreen, modifier = Modifier.size(14.dp))
                Text(
                    text = "Transacción cifrada y sincronizada con tu cuenta NexusTrade.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = NexusRed,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 5. Botón Confirmar Operación
            Button(
                onClick = {
                    val amount = amountInput.toDoubleOrNull() ?: 0.0
                    when {
                        amount <= 0 -> {
                            errorMessage = "Introduce un importe válido mayor a $0.00."
                        }
                        methodDetailInput.isBlank() -> {
                            errorMessage = "Completa los datos del método seleccionado."
                        }
                        !isDepositMode && amount > cashBalance -> {
                            errorMessage = "No tienes suficiente saldo disponible para retirar esa cantidad."
                        }
                        else -> {
                            isProcessing = true
                            coroutineScope.launch {
                                val ok = if (isDepositMode) {
                                    PortfolioRepository.deposit(amount)
                                } else {
                                    PortfolioRepository.withdraw(amount)
                                }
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = if (isDepositMode) NexusBackground else Color.White
                )
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = if (isDepositMode) NexusBackground else Color.White
                    )
                } else {
                    Text(
                        text = if (isDepositMode) "Confirmar Ingreso con ${selectedMethod.title}" else "Confirmar Retirada a ${selectedMethod.title}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }

    if (operationSuccess) {
        AlertDialog(
            onDismissRequest = { },
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexusGreen, modifier = Modifier.size(64.dp))
                    Text(
                        text = if (isDepositMode) "¡Ingreso Completado!" else "¡Retirada Procesada!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = NexusGreen
                    )
                    Text(
                        text = "Tu saldo actualizado de $${String.format(Locale.getDefault(), "%,.2f", PortfolioRepository.cashBalance)} ya está guardado en tu cuenta.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = { }
        )
    }
}

@Composable
private fun FundsTabButton(
    text: String,
    selected: Boolean,
    activeColor: Color,
    activeTextColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) activeColor else Color.Transparent,
            contentColor = if (selected) activeTextColor else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp)
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}