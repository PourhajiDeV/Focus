package com.focus.app.ui.theme

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/**
 * Shared Haze backdrop state pointing at the vivid ambient mesh layer so every card
 * can apply real-time Gaussian blur + subtle frosted noise grain (Telegram / iOS style).
 */
val LocalBgHazeState = compositionLocalOf<HazeState?> { null }

object GlassPalette {
    val AquaSplash = Color(0xFF2CE3EC)
    val AquaSplashSoft = Color(0xFF7CF0F5)
    val AquaSplashDeep = Color(0xFF009FB2)

    val PersianTurquoise = Color(0xFF10A8A3)
    val PersianTurquoiseLight = Color(0xFF3CD1C9)
    val PersianTurquoiseDeep = Color(0xFF086D73)

    val LapisGlow = Color(0xFF1769AA)
    val MintGlow = Color(0xFF3EE6C8)
}

@Composable
fun glassFillColor(alphaOverride: Float? = null): Color {
    val spec = LocalResolvedThemeSpec.current
    return if (spec.isDark) {
        val base = alphaOverride ?: 0.34f
        Color(0xFF0B222A).copy(alpha = base)
    } else {
        val base = alphaOverride ?: 0.46f
        Color.White.copy(alpha = base)
    }
}

@Composable
fun glassNestedFillColor(): Color {
    val spec = LocalResolvedThemeSpec.current
    return if (spec.isDark) {
        Color.White.copy(alpha = 0.09f)
    } else {
        Color.White.copy(alpha = 0.56f)
    }
}

@Composable
fun glassSpecularBorder(
    accent: Color? = null,
    width: Dp = 1.dp,
    emphasis: Float = 1f
): BorderStroke {
    val spec = LocalResolvedThemeSpec.current
    val cs = MaterialTheme.colorScheme
    val topStart = if (spec.isDark) {
        Color.White.copy(alpha = (0.42f * emphasis).coerceAtMost(0.75f))
    } else {
        Color.White.copy(alpha = (0.95f * emphasis).coerceAtMost(1f))
    }
    val upperAccent = (accent ?: cs.primary).copy(alpha = (if (spec.isDark) 0.28f else 0.24f) * emphasis)
    val mid = if (spec.isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color.White.copy(alpha = 0.32f)
    }
    val bottomEnd = (accent ?: cs.secondary).copy(alpha = (if (spec.isDark) 0.30f else 0.26f) * emphasis)

    return BorderStroke(
        width = width,
        brush = Brush.linearGradient(
            colors = listOf(topStart, upperAccent, mid, bottomEnd)
        )
    )
}

/**
 * Applies true real-time Gaussian backdrop blur + frosted grain noise + directional tint
 * (Telegram / iOS 26 Liquid Glass look) whenever a parent HazeSource is present.
 */
@Composable
fun Modifier.realGlassBlur(
    shape: Shape,
    blurRadius: Dp = 26.dp,
    tintAlpha: Float? = null,
    noiseFactor: Float = 0.045f,
    hazeStateOverride: HazeState? = null
): Modifier {
    val spec = LocalResolvedThemeSpec.current
    val hazeState = hazeStateOverride ?: LocalBgHazeState.current
    val tintColor = if (spec.isDark) {
        Color(0xFF0A2028).copy(alpha = tintAlpha ?: 0.42f)
    } else {
        Color.White.copy(alpha = tintAlpha ?: 0.56f)
    }

    return if (hazeState != null) {
        this
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = if (spec.isDark) Color(0xFF051318) else Color(0xFFECF9FA),
                    tint = HazeTint(tintColor),
                    blurRadius = blurRadius,
                    noiseFactor = noiseFactor,
                    fallbackTint = HazeTint(
                        if (spec.isDark) Color(0xFF0B222A).copy(alpha = 0.78f)
                        else Color.White.copy(alpha = 0.80f)
                    )
                )
            )
    } else {
        this.clip(shape).background(tintColor)
    }
}

/**
 * Vivid, layered Aqua Splash + Persian Turquoise ambient canvas marked as a Haze source.
 * Real refraction shapes (crisp orbs + soft rings) give frosted glass cards genuine depth & glow.
 */
@Composable
fun AmbientGlassBackdrop(
    modifier: Modifier = Modifier,
    parallaxOffsetProvider: () -> Float = { 0f },
    content: @Composable BoxScope.() -> Unit
) {
    val spec = LocalResolvedThemeSpec.current
    val cs = MaterialTheme.colorScheme
    val bgHazeState = remember { HazeState() }

    val primaryOrb = cs.primary
    val secondaryOrb = cs.secondary
    val tertiaryOrb = if (spec.isDark) GlassPalette.LapisGlow else GlassPalette.AquaSplashSoft
    val mintOrb = GlassPalette.MintGlow

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        // Layer 0: Vivid chromatic mesh marked as hazeSource for real frosted blur cards
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = bgHazeState)
        ) {
            val w = size.width
            val h = size.height
            val shift = (parallaxOffsetProvider() * 0.14f).coerceIn(-160f, 160f)

            val mainAlpha = if (spec.isDark) 0.44f else 0.36f
            val secAlpha = if (spec.isDark) 0.34f else 0.30f
            val thirdAlpha = if (spec.isDark) 0.38f else 0.34f
            val ringAlpha = if (spec.isDark) 0.22f else 0.24f

            // Subtle diagonal base sheen
            drawRect(
                brush = Brush.linearGradient(
                    colors = if (spec.isDark) {
                        listOf(
                            Color(0xFF061A22),
                            Color(0xFF041016),
                            Color(0xFF07222B)
                        )
                    } else {
                        listOf(
                            Color(0xFFE0F8FA),
                            Color(0xFFF1FCFD),
                            Color(0xFFD6F3F6)
                        )
                    }
                )
            )

            // Vivid top-right Aqua Splash luminous sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryOrb.copy(alpha = mainAlpha), primaryOrb.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.10f - shift * 0.8f),
                    radius = w * 0.68f
                ),
                center = Offset(w * 0.85f, h * 0.10f - shift * 0.8f),
                radius = w * 0.68f
            )

            // Crisp smaller Aqua highlight orb for striking refraction through blurred cards
            drawCircle(
                color = primaryOrb.copy(alpha = if (spec.isDark) 0.28f else 0.26f),
                center = Offset(w * 0.18f, h * 0.19f + shift * 0.3f),
                radius = w * 0.19f
            )

            // Mid-left Persian Turquoise depth pool
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryOrb.copy(alpha = secAlpha), secondaryOrb.copy(alpha = 0.06f), Color.Transparent),
                    center = Offset(w * 0.10f, h * 0.45f + shift * 0.55f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.10f, h * 0.45f + shift * 0.55f),
                radius = w * 0.72f
            )

            // Mid-right mint refraction ribbon orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(mintOrb.copy(alpha = if (spec.isDark) 0.22f else 0.24f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.58f - shift * 0.4f),
                    radius = w * 0.46f
                ),
                center = Offset(w * 0.88f, h * 0.58f - shift * 0.4f),
                radius = w * 0.46f
            )

            // Delicate luminous geometric ring behind mid cards (looks extraordinary through real blur!)
            drawCircle(
                color = primaryOrb.copy(alpha = ringAlpha),
                center = Offset(w * 0.52f, h * 0.36f - shift * 0.25f),
                radius = w * 0.42f,
                style = Stroke(width = 16.dp.toPx())
            )

            // Lower Lapis / Soft Aqua glow behind the floating Telegram-style tab bar
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tertiaryOrb.copy(alpha = thirdAlpha), Color.Transparent),
                    center = Offset(w * 0.62f, h * 0.90f - shift * 0.35f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.62f, h * 0.90f - shift * 0.35f),
                radius = w * 0.72f
            )
        }

        CompositionLocalProvider(LocalBgHazeState provides bgHazeState) {
            content()
        }
    }
}

/**
 * Signature Telegram / iPhone Liquid Glass card with real backdrop blur, micro-grain noise,
 * directional specular rim, and subtle top gloss sheen.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    accent: Color? = null,
    blurRadius: Dp = 26.dp,
    fillAlpha: Float? = null,
    borderWidth: Dp = 1.dp,
    borderEmphasis: Float = 1f,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val spec = LocalResolvedThemeSpec.current
    val rim = glassSpecularBorder(accent = accent, width = borderWidth, emphasis = borderEmphasis)
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassCardScale"
    )

    val topSheenColor = if (spec.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f)
    val bottomTintColor = (accent ?: MaterialTheme.colorScheme.primary).copy(alpha = if (spec.isDark) 0.08f else 0.06f)

    val cardModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .realGlassBlur(
            shape = shape,
            blurRadius = blurRadius,
            tintAlpha = fillAlpha
        )
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onClick()
                }
            } else {
                Modifier
            }
        )

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = Color.Transparent,
        border = rim,
        shadowElevation = if (spec.isDark) 0.dp else 6.dp
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(topSheenColor, Color.Transparent, bottomTintColor)
                )
            )
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Tactile iOS-style capsule rounded pill button with spring press feedback and subtle haptic tick.
 */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isPrimary: Boolean = true,
    accent: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 50.dp
) {
    val spec = LocalResolvedThemeSpec.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pillBtnScale"
    )

    val bgBrush = if (isPrimary) {
        Brush.horizontalGradient(
            colors = listOf(
                accent.copy(alpha = if (enabled) 1f else 0.45f),
                MaterialTheme.colorScheme.secondary.copy(alpha = if (enabled) 0.92f else 0.4f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                glassNestedFillColor(),
                glassNestedFillColor()
            )
        )
    }

    val fgColor = if (isPrimary) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val border = if (isPrimary) {
        BorderStroke(
            0.9.dp,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = if (spec.isDark) 0.48f else 0.85f), Color.Transparent)
            )
        )
    } else {
        glassSpecularBorder(accent = accent, width = 0.9.dp)
    }

    Surface(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (!isPrimary) {
                    Modifier.realGlassBlur(shape = CircleShape, blurRadius = 20.dp)
                } else {
                    Modifier.clip(CircleShape)
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            },
        shape = CircleShape,
        color = Color.Transparent,
        border = border,
        shadowElevation = if (isPrimary && enabled && !spec.isDark) 6.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Scroll-linked parallax header title block for minimalist student-friendly screens.
 */
@Composable
fun ParallaxSectionHeader(
    title: String,
    subtitle: String,
    scrollOffsetProvider: () -> Float,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val scroll = scrollOffsetProvider().coerceIn(0f, 240f)
                translationY = -scroll * 0.18f
                alpha = (1f - (scroll / 220f) * 0.45f).coerceIn(0.55f, 1f)
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}
