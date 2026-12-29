package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
 * Shared cross-OEM monetary input field used across Add/Edit Income, Add/Edit Expense,
 * Onboarding, Opening Capital dialog, and Monthly Budget dialog.
 *
 * Built directly on [BasicTextField] instead of Material 3 [androidx.compose.material3.OutlinedTextField]
 * to avoid Samsung One UI rendering/clipping issues with `outlineCutout` (ClipOp.Difference),
 * animated floating-label overlays, and `leadingIcon` minimum-size subcomposition wrappers.
 *
 * Guarantees visible rendering of:
 * - Static high-contrast label above the field
 * - Opaque rounded container with explicit stroke border
 * - Currency symbol inside the same decoration box (tapping anywhere focuses input)
 * - Placeholder when empty, entered digits with explicit opaque text color, and opaque cursor
 * - Validation error message below the field when present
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
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    testTag: String = "amount_input_field"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val hasError = errorMessage != null
    val visibleTextColor = textColor.copy(alpha = 1f)
    val visibleAccentColor = accentColor.copy(alpha = 1f)
    val errorColor = MaterialTheme.colorScheme.error.copy(alpha = 1f)
    val neutralLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 1f)
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    val containerColor = if (isFocused) {
        MaterialTheme.colorScheme.surface.copy(alpha = 1f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 1f)
    }
    val borderColor = when {
        hasError -> errorColor
        isFocused -> visibleAccentColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val labelColor = when {
        hasError -> errorColor
        isFocused -> visibleAccentColor
        else -> neutralLabelColor
    }
    val symbolColor = if (hasError) errorColor else visibleAccentColor
    val borderWidth = if (isFocused || hasError) 2.dp else 1.5.dp
    val fieldShape = RoundedCornerShape(14.dp)
    val symbol = currencySymbol.trim()
    val lineHeight = (fontSize.value + 8f).sp

    val inputTextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = fontSize,
        lineHeight = lineHeight,
        color = visibleTextColor
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTag}_container")
    ) {
        Text(
            text = label,
            modifier = Modifier
                .padding(start = 2.dp, bottom = 6.dp)
                .testTag("${testTag}_label"),
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = labelColor
            )
        )

        BasicTextField(
            value = value,
            onValueChange = { raw ->
                onValueChange(sanitizeAmountInput(raw, allowNegative = allowNegative))
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
                .semantics {
                    contentDescription = "$label in $symbol"
                },
            enabled = true,
            singleLine = true,
            textStyle = inputTextStyle,
            cursorBrush = SolidColor(if (hasError) errorColor else visibleAccentColor),
            visualTransformation = VisualTransformation.None,
            interactionSource = interactionSource,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = imeAction
            ),
            keyboardActions = if (onImeAction != null) {
                KeyboardActions(
                    onDone = { onImeAction() },
                    onNext = { onImeAction() }
                )
            } else {
                KeyboardActions.Default
            },
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minHeight)
                        .background(color = containerColor, shape = fieldShape)
                        .border(width = borderWidth, color = borderColor, shape = fieldShape)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = symbol,
                        modifier = Modifier.testTag("${testTag}_currency"),
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = fontSize,
                            lineHeight = lineHeight,
                            color = symbolColor
                        )
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 28.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                modifier = Modifier.testTag("${testTag}_placeholder"),
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = fontSize,
                                    lineHeight = lineHeight,
                                    color = placeholderColor
                                )
                            )
                        }
                        innerTextField()
                    }
                }
            }
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorMessage,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .testTag("${testTag}_error"),
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = errorColor
                )
            )
        }
    }
}
