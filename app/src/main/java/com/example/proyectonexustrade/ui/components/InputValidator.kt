package com.example.proyectonexustrade.ui.components

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.proyectonexustrade.ui.theme.*
import java.util.Locale

object InputValidator {

    fun sanitizeDecimal(raw: String, maxDecimals: Int, maxIntDigits: Int = 7): String {
        val normalized = raw.replace(',', '.')
        var dotSeen = false
        var decimals = 0
        return buildString {
            for (ch in normalized) {
                if (ch.isDigit()) {
                    if (dotSeen) {
                        if (decimals < maxDecimals) {
                            append(ch)
                            decimals++
                        }
                    } else if (length < maxIntDigits) {
                        append(ch)
                    }
                } else if (ch == '.' && !dotSeen) {
                    dotSeen = true
                    if (isEmpty()) append('0')
                    append(ch)
                }
            }
        }
    }

    fun sanitizeUsd(raw: String): String {
        val clean = sanitizeDecimal(raw, maxDecimals = 2, maxIntDigits = 7)
        val parsed = clean.toDoubleOrNull()
        return if (parsed != null && parsed > 1_000_000.0) "1000000" else clean
    }

    fun formatUnits(units: Double): String {
        return String.format(Locale.US, "%.6f", units).trimEnd('0').trimEnd('.')
    }

    fun sanitizeName(raw: String): String =
        raw.filter { it.isLetter() || it == ' ' }.take(60)

    fun sanitizePhone(raw: String): String =
        raw.filterIndexed { idx, c -> c.isDigit() || (c == '+' && idx == 0) }.take(15)

    fun formatDob(raw: String): String {
        val digits = raw.filter { it.isDigit() }.take(8)
        return buildString {
            digits.forEachIndexed { index, c ->
                if (index == 2 || index == 4) append('/')
                append(c)
            }
        }
    }

    fun isValidDob(dateStr: String): Boolean {
        val parts = dateStr.split("/")
        if (parts.size != 3) return false
        val day = parts[0].toIntOrNull() ?: return false
        val month = parts[1].toIntOrNull() ?: return false
        val year = parts[2].toIntOrNull() ?: return false
        return day in 1..31 && month in 1..12 && year in 1920..2008
    }
}

@Composable
fun nexusTextFieldColors(focusColor: Color = NexusGreen): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = focusColor,
        unfocusedBorderColor = NexusOutline,
        focusedContainerColor = NexusBackground,
        unfocusedContainerColor = NexusBackground
    )