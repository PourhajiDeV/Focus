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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.focus.app.R

val TurquoiseGlow = Color(0xFF14E0D4)
val TurquoiseSoft = Color(0xFF5EEAD4)
val TurquoiseDeep = Color(0xFF0D9488)
val AmberStatus = Color(0xFFF59E0B)
val CoralAlert = Color(0xFFFB7185)

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

private val DarkTurquoiseScheme = darkColorScheme(
    primary = Color(0xFF14E0D4),
    onPrimary = Color(0xFF032023),
    primaryContainer = Color(0xFF0E3D44),
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF04272A),
    secondaryContainer = Color(0xFF12353B),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF2B1900),
    background = Color(0xFF051114),
    onBackground = Color(0xFFECFEFF),
    surface = Color(0xFF0A1D22),
    onSurface = Color(0xFFECFEFF),
    surfaceVariant = Color(0xFF112C33),
    onSurfaceVariant = Color(0xFF8FBEC4),
    outline = Color(0xFF1E4952),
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

private fun buildFocusTypography(isPersian: Boolean): Typography {
    val family = if (isPersian) VazirmatnFontFamily else FontFamily.SansSerif
    val spacing = if (isPersian) 0.sp else (-0.2).sp
    return Typography(
        displayLarge = TextStyle(
            fontFamily = family,
            fontSize = 48.sp,
            lineHeight = 54.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (isPersian) 0.sp else (-1).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = spacing
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontSize = 19.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Normal
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium
        )
    )
}

@Composable
fun FocusTheme(
    darkTheme: Boolean = true,
    isPersian: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) DarkTurquoiseScheme else LightTurquoiseScheme
    val strings = if (isPersian) PersianStrings else EnglishStrings
    val direction = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = buildFocusTypography(isPersian)

    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLayoutDirection provides direction
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content
        )
    }
}
