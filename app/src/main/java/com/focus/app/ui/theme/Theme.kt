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
import com.focus.app.util.YaldaHelper
import com.focus.app.util.YaldaPhase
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

// 3. Morning (صبح) 08:00 - 11:59 — Fresh Aqua Splash & Persian Turquoise daylight
private val MorningScheme = lightColorScheme(
    primary = Color(0xFF0A9396),       // Persian Turquoise
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB4F3F6), // Aqua Splash mist
    onPrimaryContainer = Color(0xFF032D31),
    secondary = Color(0xFF1CC5D4),     // Aqua Splash
    onSecondary = Color(0xFF03262B),
    secondaryContainer = Color(0xFFD5F9FB),
    onSecondaryContainer = Color(0xFF053137),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFECF9FA),
    onBackground = Color(0xFF062C30),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF062C30),
    surfaceVariant = Color(0xFFD7F2F4),
    onSurfaceVariant = Color(0xFF39666A),
    outline = Color(0xFF83CDD2),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

// 4. Noon (ظهر) 12:00 - 14:59 — Crisp sunlit Aqua Splash sky
private val NoonScheme = lightColorScheme(
    primary = Color(0xFF009FB2),       // Deep Aqua Splash
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA7F1F8),
    onPrimaryContainer = Color(0xFF032C33),
    secondary = Color(0xFF0A9396),     // Persian Turquoise
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF6),
    onSecondaryContainer = Color(0xFF032B2E),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFEDF9FC),
    onBackground = Color(0xFF062B37),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF062B37),
    surfaceVariant = Color(0xFFD6EEF5),
    onSurfaceVariant = Color(0xFF37606F),
    outline = Color(0xFF82C7DA),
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

// 8. Night (شب) 20:30 - 23:59 — Signature Aqua Splash & Persian Turquoise Glass
private val NightScheme = darkColorScheme(
    primary = Color(0xFF2CE3EC),       // Aqua Splash (Color of the Year)
    onPrimary = Color(0xFF022026),
    primaryContainer = Color(0xFF0C424B),
    onPrimaryContainer = Color(0xFFBFF8FB),
    secondary = Color(0xFF18B9B3),     // Persian Turquoise
    onSecondary = Color(0xFF032325),
    secondaryContainer = Color(0xFF0F383F),
    onSecondaryContainer = Color(0xFFCCFBF7),
    tertiary = Color(0xFFF5B041),
    onTertiary = Color(0xFF2B1900),
    background = Color(0xFF041116),
    onBackground = Color(0xFFE9FCFD),
    surface = Color(0xFF0B1F26),
    onSurface = Color(0xFFE9FCFD),
    surfaceVariant = Color(0xFF122F38),
    onSurfaceVariant = Color(0xFF90C2C9),
    outline = Color(0xFF1F4E5A),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2D060E)
)

// 9. Midnight (نیمه‌شب) 00:00 - 03:59 — Ultra-deep OLED Lapis-Turquoise glass
private val MidnightScheme = darkColorScheme(
    primary = Color(0xFF34E5EC),       // Soft Aqua Splash glow
    onPrimary = Color(0xFF021E22),
    primaryContainer = Color(0xFF0A2E35),
    onPrimaryContainer = Color(0xFFAEF6FA),
    secondary = Color(0xFF14B3AD),     // Persian Turquoise
    onSecondary = Color(0xFF021E20),
    secondaryContainer = Color(0xFF0C2730),
    onSecondaryContainer = Color(0xFFBCEFF2),
    tertiary = Color(0xFFF5B041),
    onTertiary = Color(0xFF2B1900),
    background = Color(0xFF02070A),
    onBackground = Color(0xFFE1F9FA),
    surface = Color(0xFF071217),
    onSurface = Color(0xFFE1F9FA),
    surfaceVariant = Color(0xFF0D2028),
    onSurfaceVariant = Color(0xFF81B0B7),
    outline = Color(0xFF173842),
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

// Special Yalda Night Theme (Active 2026-12-21 21:00 -> 2026-12-22 06:00 Iran Time)
// Deep velvet pomegranate canvas with ruby crimson, watermelon emerald & candlelight gold
private val YaldaScheme = darkColorScheme(
    primary = Color(0xFFF04862),       // Luminous pomegranate ruby
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF4A1220),
    onPrimaryContainer = Color(0xFFFFD6DF),
    secondary = Color(0xFF22B889),     // Crisp emerald leaf
    onSecondary = Color(0xFF032319),
    secondaryContainer = Color(0xFF0F3528),
    onSecondaryContainer = Color(0xFFC2F5E4),
    tertiary = Color(0xFFF5C451),      // Warm Yalda candlelight gold
    onTertiary = Color(0xFF2E2000),
    background = Color(0xFF14070B),    // Deep pomegranate velvet night
    onBackground = Color(0xFFFFF2F4),
    surface = Color(0xFF210C13),
    onSurface = Color(0xFFFFF2F4),
    surfaceVariant = Color(0xFF33141E),
    onSurfaceVariant = Color(0xFFD6A8B3),
    outline = Color(0xFF5A2434),
    error = Color(0xFFFF6B81),
    onError = Color(0xFF2D050D)
)

val YaldaThemeSpec = ThemeSpec(
    mode = AppThemeMode.NIGHT,
    colorScheme = YaldaScheme,
    isDark = true,
    icon = Icons.Rounded.NightsStay,
    timeRange = "21:00 - 06:00",
    enName = "Yalda Night",
    faName = "شب یلدا"
)

@Composable
fun FocusTheme(
    themeMode: AppThemeMode = AppThemeMode.AUTO,
    isPersian: Boolean = true,
    content: @Composable () -> Unit
) {
    var effectiveMode by remember(themeMode) {
        mutableStateOf(resolveEffectiveThemeMode(themeMode))
    }
    var yaldaActive by remember {
        mutableStateOf(YaldaHelper.currentPhase() == YaldaPhase.ACTIVE)
    }

    LaunchedEffect(themeMode) {
        effectiveMode = resolveEffectiveThemeMode(themeMode)
        yaldaActive = YaldaHelper.currentPhase() == YaldaPhase.ACTIVE
        while (true) {
            delay(15_000L)
            if (themeMode == AppThemeMode.AUTO) {
                effectiveMode = resolveEffectiveThemeMode(AppThemeMode.AUTO)
            }
            yaldaActive = YaldaHelper.currentPhase() == YaldaPhase.ACTIVE
        }
    }

    val spec = if (yaldaActive) YaldaThemeSpec else themeSpecFor(effectiveMode)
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
