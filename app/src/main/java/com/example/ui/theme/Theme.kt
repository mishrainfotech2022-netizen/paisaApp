package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

@Immutable
data class PaisaSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val cardBorder: Color,
    val isDark: Boolean
)

private val LightSemanticColors = PaisaSemanticColors(
    income = IncomeGreenLight,
    incomeContainer = IncomeGreenContainerLight,
    expense = ExpenseRedLight,
    expenseContainer = ExpenseRedContainerLight,
    warning = WarningAmberLight,
    warningContainer = WarningAmberContainerLight,
    heroStart = EmeraldPrimary,
    heroEnd = EmeraldPrimaryDeep,
    cardBorder = Color(0xFFE1EAE5),
    isDark = false
)

private val DarkSemanticColors = PaisaSemanticColors(
    income = IncomeGreenDark,
    incomeContainer = IncomeGreenContainerDark,
    expense = ExpenseRedDark,
    expenseContainer = ExpenseRedContainerDark,
    warning = WarningAmberDark,
    warningContainer = WarningAmberContainerDark,
    heroStart = Color(0xFF0E6841),
    heroEnd = Color(0xFF073422),
    cardBorder = Color(0xFF23352D),
    isDark = true
)

val LocalPaisaColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = ForestSecondary,
    onSecondary = Color.White,
    secondaryContainer = ForestContainer,
    onSecondaryContainer = OnForestContainer,
    tertiary = GoldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = Color(0xFF3E2600),
    background = MintBackground,
    onBackground = StrongInk,
    surface = PureWhiteSurface,
    onSurface = StrongInk,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = SubtleOutline,
    outlineVariant = Color(0xFFE2EBE6),
    error = ExpenseRedLight,
    onError = Color.White,
    errorContainer = ExpenseRedContainerLight,
    onErrorContainer = Color(0xFF6B0F12)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkOnEmeraldContainer,
    secondary = Color(0xFFA7D4BE),
    onSecondary = Color(0xFF103023),
    secondaryContainer = Color(0xFF1D332A),
    onSecondaryContainer = Color(0xFFCDE9DC),
    tertiary = WarningAmberDark,
    onTertiary = Color(0xFF3E2700),
    tertiaryContainer = WarningAmberContainerDark,
    onTertiaryContainer = Color(0xFFFDE0A6),
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkOutline,
    outlineVariant = Color(0xFF203029),
    error = ExpenseRedDark,
    onError = Color(0xFF560A0D),
    errorContainer = ExpenseRedContainerDark,
    onErrorContainer = Color(0xFFFFDAD9)
)

val PaisaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object PaisaTheme {
    val colors: PaisaSemanticColors
        @Composable
        get() = LocalPaisaColors.current
}

@Composable
fun PaisaTrackTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val view = LocalView.current
    if (!view.isInEditMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        SideEffect {
            view.isForceDarkAllowed = false
        }
    }

    CompositionLocalProvider(LocalPaisaColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = PaisaShapes,
            content = content
        )
    }
}
