package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Filters raw text to a valid decimal amount string while preserving user-typed digits
 * and preventing multiple decimal points or misplaced minus signs.
 */
fun sanitizeAmountInput(raw: String, allowNegative: Boolean = false): String {
    val sb = StringBuilder(raw.length)
    var hasDot = false
    for (i in raw.indices) {
        val ch = raw[i]
        when {
            ch.isDigit() || ch == ',' -> sb.append(ch)
            ch == '.' && !hasDot -> {
                hasDot = true
                sb.append(ch)
            }
            ch == '-' && allowNegative && sb.isEmpty() -> sb.append(ch)
        }
    }
    return sb.toString()
}

/**
 * Shared high-contrast monetary input field used across Add/Edit Income, Add/Edit Expense,
 * Onboarding, Opening Capital dialog, and Monthly Budget dialog.
 *
 * Uses Material 3 OutlinedTextField with:
 * - Explicit high-contrast colors on every state (focused/unfocused/error/cursor/container)
 * - leadingIcon for the currency symbol instead of prefix, keeping full width for typed digits
 * - Reliable system SansSerif digits with generous lineHeight and VisualTransformation.None
 */
@Composable
fun AmountInputField(
    value: String,
    onValueChange: (String) -> Unit,
    currencySymbol: String,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "0.00",
    errorMessage: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    allowNegative: Boolean = false,
    fontSize: TextUnit = 20.sp,
    minHeight: Dp = 60.dp,
    testTag: String = "amount_input_field"
) {
    // Guarantee full opacity on text and cursor regardless of theme/surface alpha.
    val visibleTextColor = textColor.copy(alpha = 1f)
    val visibleAccentColor = accentColor.copy(alpha = 1f)
    val containerColor = MaterialTheme.colorScheme.surface
    val errorColor = MaterialTheme.colorScheme.error

    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(sanitizeAmountInput(raw, allowNegative = allowNegative))
        },
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
            .testTag(testTag),
        label = {
            Text(
                text = label,
                color = if (errorMessage != null) errorColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Box(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = currencySymbol.trim(),
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSize,
                        lineHeight = (fontSize.value + 8f).sp,
                        color = if (errorMessage != null) errorColor else visibleAccentColor
                    )
                )
            }
        },
        placeholder = {
            Text(
                text = placeholder,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    fontSize = fontSize,
                    lineHeight = (fontSize.value + 8f).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                )
            )
        },
        textStyle = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize,
            lineHeight = (fontSize.value + 8f).sp,
            color = visibleTextColor
        ),
        singleLine = true,
        isError = errorMessage != null,
        supportingText = errorMessage?.let { msg ->
            { Text(text = msg, color = errorColor) }
        },
        visualTransformation = VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = visibleTextColor,
            unfocusedTextColor = visibleTextColor,
            disabledTextColor = visibleTextColor.copy(alpha = 0.6f),
            errorTextColor = visibleTextColor,
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            disabledContainerColor = containerColor,
            errorContainerColor = containerColor,
            cursorColor = visibleAccentColor,
            errorCursorColor = errorColor,
            focusedBorderColor = visibleAccentColor,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            errorBorderColor = errorColor,
            focusedLabelColor = visibleAccentColor,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            errorLabelColor = errorColor,
            focusedLeadingIconColor = visibleAccentColor,
            unfocusedLeadingIconColor = visibleAccentColor,
            errorLeadingIconColor = errorColor,
            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        )
    )
}
