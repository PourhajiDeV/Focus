package com.focus.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

val TurquoiseGlow = Color(0xFF14E0D4)
val TurquoiseSoft = Color(0xFF5EEAD4)
val TurquoiseDeep = Color(0xFF0D9488)
val AmberStatus = Color(0xFFF59E0B)
val CoralAlert = Color(0xFFFB7185)

private val DarkTurquoiseScheme = darkColorScheme(
    primary = Color(0xFF14E0D4),
    onPrimary = Color(0xFF032023),
    primaryContainer = Color(0xFF0F444B),
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF04272A),
    secondaryContainer = Color(0xFF13393F),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF2B1900),
    background = Color(0xFF061316),
    onBackground = Color(0xFFECFEFF),
    surface = Color(0xFF0B1F24),
    onSurface = Color(0xFFECFEFF),
    surfaceVariant = Color(0xFF133037),
    onSurfaceVariant = Color(0xFF8EBEC4),
    outline = Color(0xFF23535C),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2D060E)
)

private val LightTurquoiseScheme = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF99F6E4),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF063834),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF0FDFA),
    onBackground = Color(0xFF042F2E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF042F2E),
    surfaceVariant = Color(0xFFD8F7F2),
    onSurfaceVariant = Color(0xFF3A6763),
    outline = Color(0xFF81CFC6),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

private val FocusTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 54.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun FocusTheme(
    darkTheme: Boolean = true,
    isPersian: Boolean = true,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) DarkTurquoiseScheme else LightTurquoiseScheme
    val strings = if (isPersian) PersianStrings else EnglishStrings
    val direction = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLayoutDirection provides direction
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = FocusTypography,
            content = content
        )
    }
}
