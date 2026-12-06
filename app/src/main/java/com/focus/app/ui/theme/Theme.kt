package com.focus.app.ui.theme

import android.app.Activity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness5
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.focus.app.R
import com.focus.app.data.AppThemeMode
import kotlinx.coroutines.delay
import java.util.Calendar

data class ThemeSpec(
    val mode: AppThemeMode,
    val colorScheme: ColorScheme,
    val isDark: Boolean,
    val icon: ImageVector,
    val timeRange: String,
    val enName: String,
    val faName: String
)

val LocalResolvedThemeSpec = staticCompositionLocalOf { themeSpecFor(AppThemeMode.NIGHT) }

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

// 1. Dawn (سپیده دم) 04:00 - 05:59 — Cool indigo-slate sky with fresh aqua glow
private val DawnScheme = darkColorScheme(
    primary = Color(0xFF4FD1C5),
    onPrimary = Color(0xFF042429),
    primaryContainer = Color(0xFF19364F),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = Color(0xFFA5B4FC),
    onSecondary = Color(0xFF15193B),
    secondaryContainer = Color(0xFF1D2C4D),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF2B1C00),
    background = Color(0xFF0A1322),
    onBackground = Color(0xFFEDF2FF),
    surface = Color(0xFF111D32),
    onSurface = Color(0xFFEDF2FF),
    surfaceVariant = Color(0xFF192A45),
    onSurfaceVariant = Color(0xFF9EB3D6),
    outline = Color(0xFF2B4269),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2D060E)
)

// 2. Sunrise (طلوع) 06:00 - 07:59 — Soft warm morning rose-cream with vibrant teal
private val SunriseScheme = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFFEA580C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFED7AA),
    onSecondaryContainer = Color(0xFF431407),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFF7F2),
    onBackground = Color(0xFF1E293B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1E293B),
    surfaceVariant = Color(0xFFFCE8DC),
    onSurfaceVariant = Color(0xFF6B534B),
    outline = Color(0xFFE9C4B3),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

// 3. Morning (صبح) 08:00 - 11:59 — Fresh Seafoam Turquoise daylight
private val MorningScheme = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF99F6E4),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFBAE6FD),
    onSecondaryContainer = Color(0xFF082F49),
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

// 4. Noon (ظهر) 12:00 - 14:59 — Crisp sunlit azure & turquoise sky
private val NoonScheme = lightColorScheme(
    primary = Color(0xFF0891B2),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA5F3FC),
    onPrimaryContainer = Color(0xFF083344),
    secondary = Color(0xFF0D9488),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF042F2E),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF2FAFF),
    onBackground = Color(0xFF082F49),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF082F49),
    surfaceVariant = Color(0xFFDAF0FC),
    onSurfaceVariant = Color(0xFF3A6178),
    outline = Color(0xFF8CCAE8),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

// 5. Afternoon (عصر) 15:00 - 17:29 — Warm golden sand & calm teal
private val AfternoonScheme = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBDF5EA),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFFB45309),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFDE68A),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFCF8EE),
    onBackground = Color(0xFF1F2937),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F2937),
    surfaceVariant = Color(0xFFF3E8D0),
    onSurfaceVariant = Color(0xFF665A45),
    outline = Color(0xFFD9C7A3),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

// 6. Sunset (غروب) 17:30 - 18:59 — Deep dusk plum with warm amber & turquoise highlights
private val SunsetScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042326),
    primaryContainer = Color(0xFF4C2245),
    onPrimaryContainer = Color(0xFFFCE7F3),
    secondary = Color(0xFFFB923C),
    onSecondary = Color(0xFF2F1200),
    secondaryContainer = Color(0xFF4A2530),
    onSecondaryContainer = Color(0xFFFFEDD5),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF2B1900),
    background = Color(0xFF180E1B),
    onBackground = Color(0xFFFFF1F2),
    surface = Color(0xFF241528),
    onSurface = Color(0xFFFFF1F2),
    surfaceVariant = Color(0xFF35203A),
    onSurfaceVariant = Color(0xFFD3B4CF),
    outline = Color(0xFF5A3761),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2D060E)
)

// 7. Twilight (گرگ و میش) 19:00 - 20:29 — Deep dusk navy-violet
private val TwilightScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF032030),
    primaryContainer = Color(0xFF1D2B53),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF032325),
    secondaryContainer = Color(0xFF163547),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF2B1900),
    background = Color(0xFF0B1021),
    onBackground = Color(0xFFEFF6FF),
    surface = Color(0xFF131B33),
    onSurface = Color(0xFFEFF6FF),
    surfaceVariant = Color(0xFF1C2747),
    onSurfaceVariant = Color(0xFF9EB1D9),
    outline = Color(0xFF2E3F6B),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2D060E)
)

// 8. Night (شب) 20:30 - 23:59 — Signature Midnight Turquoise
private val NightScheme = darkColorScheme(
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

// 9. Midnight (نیمه‌شب) 00:00 - 03:59 — Ultra-deep OLED black-teal for late-night study
private val MidnightScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF021E20),
    primaryContainer = Color(0xFF0B2B30),
    onPrimaryContainer = Color(0xFF99F6E4),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF021D2B),
    secondaryContainer = Color(0xFF0D2330),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF2B1900),
    background = Color(0xFF020608),
    onBackground = Color(0xFFDFF8F8),
    surface = Color(0xFF060E12),
    onSurface = Color(0xFFDFF8F8),
    surfaceVariant = Color(0xFF0B1A20),
    onSurfaceVariant = Color(0xFF7FA8AE),
    outline = Color(0xFF16333B),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2D060E)
)

val AllDayThemeSpecs: List<ThemeSpec> = listOf(
    ThemeSpec(AppThemeMode.DAWN, DawnScheme, true, Icons.Rounded.WbTwilight, "04:00 - 06:00", "Dawn", "سپیده دم"),
    ThemeSpec(AppThemeMode.SUNRISE, SunriseScheme, false, Icons.Rounded.Flare, "06:00 - 08:00", "Sunrise", "طلوع"),
    ThemeSpec(AppThemeMode.MORNING, MorningScheme, false, Icons.Rounded.LightMode, "08:00 - 12:00", "Morning", "صبح"),
    ThemeSpec(AppThemeMode.NOON, NoonScheme, false, Icons.Rounded.WbSunny, "12:00 - 15:00", "Noon", "ظهر"),
    ThemeSpec(AppThemeMode.AFTERNOON, AfternoonScheme, false, Icons.Rounded.Brightness5, "15:00 - 17:30", "Afternoon", "عصر"),
    ThemeSpec(AppThemeMode.SUNSET, SunsetScheme, true, Icons.Rounded.WbTwilight, "17:30 - 19:00", "Sunset", "غروب"),
    ThemeSpec(AppThemeMode.TWILIGHT, TwilightScheme, true, Icons.Rounded.NightsStay, "19:00 - 20:30", "Twilight", "گرگ و میش"),
    ThemeSpec(AppThemeMode.NIGHT, NightScheme, true, Icons.Rounded.DarkMode, "20:30 - 00:00", "Night", "شب"),
    ThemeSpec(AppThemeMode.MIDNIGHT, MidnightScheme, true, Icons.Rounded.Bedtime, "00:00 - 04:00", "Midnight", "نیمه‌شب")
)

fun resolveEffectiveThemeMode(
    mode: AppThemeMode,
    calendar: Calendar = Calendar.getInstance()
): AppThemeMode {
    if (mode != AppThemeMode.AUTO) return mode
    val minuteOfDay = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    return when {
        minuteOfDay < 4 * 60 -> AppThemeMode.MIDNIGHT
        minuteOfDay < 6 * 60 -> AppThemeMode.DAWN
        minuteOfDay < 8 * 60 -> AppThemeMode.SUNRISE
        minuteOfDay < 12 * 60 -> AppThemeMode.MORNING
        minuteOfDay < 15 * 60 -> AppThemeMode.NOON
        minuteOfDay < 17 * 60 + 30 -> AppThemeMode.AFTERNOON
        minuteOfDay < 19 * 60 -> AppThemeMode.SUNSET
        minuteOfDay < 20 * 60 + 30 -> AppThemeMode.TWILIGHT
        else -> AppThemeMode.NIGHT
    }
}

fun themeSpecFor(mode: AppThemeMode): ThemeSpec {
    val resolved = if (mode == AppThemeMode.AUTO) resolveEffectiveThemeMode(mode) else mode
    return AllDayThemeSpecs.firstOrNull { it.mode == resolved } ?: AllDayThemeSpecs[7]
}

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
    themeMode: AppThemeMode = AppThemeMode.AUTO,
    isPersian: Boolean = true,
    content: @Composable () -> Unit
) {
    var effectiveMode by remember(themeMode) {
        mutableStateOf(resolveEffectiveThemeMode(themeMode))
    }

    LaunchedEffect(themeMode) {
        effectiveMode = resolveEffectiveThemeMode(themeMode)
        if (themeMode == AppThemeMode.AUTO) {
            while (true) {
                delay(30_000L)
                effectiveMode = resolveEffectiveThemeMode(AppThemeMode.AUTO)
            }
        }
    }

    val spec = themeSpecFor(effectiveMode)
    val strings = if (isPersian) PersianStrings else EnglishStrings
    val direction = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = buildFocusTypography(isPersian)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !spec.isDark
            controller.isAppearanceLightNavigationBars = !spec.isDark
        }
    }

    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLayoutDirection provides direction,
        LocalResolvedThemeSpec provides spec
    ) {
        MaterialTheme(
            colorScheme = spec.colorScheme,
            typography = typography,
            content = content
        )
    }
}
