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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Focus v2.0 Liquid Glass Design System
 * Inspired by iOS Liquid Glass: directional specular rims, translucent layered tinting,
 * GPU-friendly ambient Aqua Splash & Persian Turquoise mesh lighting, and calm tactile physics.
 */
object GlassPalette {
    val AquaSplash = Color(0xFF2CE3EC)
    val AquaSplashSoft = Color(0xFF7CF0F5)
    val AquaSplashDeep = Color(0xFF009FB2)

    val PersianTurquoise = Color(0xFF10A8A3)
    val PersianTurquoiseLight = Color(0xFF3CD1C9)
    val PersianTurquoiseDeep = Color(0xFF086D73)

    val LapisGlow = Color(0xFF1E5D8A)
}

@Composable
fun glassFillColor(alphaOverride: Float? = null): Color {
    val spec = LocalResolvedThemeSpec.current
    val cs = MaterialTheme.colorScheme
    return if (spec.isDark) {
        val base = alphaOverride ?: 0.56f
        cs.surface.copy(alpha = base)
    } else {
        val base = alphaOverride ?: 0.68f
        Color.White.copy(alpha = base)
    }
}

@Composable
fun glassNestedFillColor(): Color {
    val spec = LocalResolvedThemeSpec.current
    return if (spec.isDark) {
        Color.White.copy(alpha = 0.07f)
    } else {
        Color.White.copy(alpha = 0.52f)
    }
}

@Composable
fun glassSpecularBorder(
    accent: Color? = null,
    width: Dp = 0.9.dp,
    emphasis: Float = 1f
): BorderStroke {
    val spec = LocalResolvedThemeSpec.current
    val cs = MaterialTheme.colorScheme
    val topColor = if (spec.isDark) {
        (accent ?: Color.White).copy(alpha = (0.36f * emphasis).coerceAtMost(0.75f))
    } else {
        Color.White.copy(alpha = (0.92f * emphasis).coerceAtMost(1f))
    }
    val midColor = if (spec.isDark) {
        (accent ?: cs.primary).copy(alpha = (0.09f * emphasis).coerceAtMost(0.35f))
    } else {
        (accent ?: cs.primary).copy(alpha = (0.14f * emphasis).coerceAtMost(0.35f))
    }
    val bottomColor = if (spec.isDark) {
        (accent ?: cs.secondary).copy(alpha = (0.18f * emphasis).coerceAtMost(0.45f))
    } else {
        (accent ?: cs.primary).copy(alpha = (0.20f * emphasis).coerceAtMost(0.42f))
    }
    return BorderStroke(
        width = width,
        brush = Brush.linearGradient(
            colors = listOf(topColor, midColor, bottomColor)
        )
    )
}

/**
 * Lightweight ambient Aqua Splash + Persian Turquoise radial mesh backdrop.
 * Optional [parallaxOffsetPx] shifts glow orbs smoothly inside the draw lambda (zero recomposition).
 */
@Composable
fun AmbientGlassBackdrop(
    modifier: Modifier = Modifier,
    parallaxOffsetProvider: () -> Float = { 0f },
    content: @Composable BoxScope.() -> Unit
) {
    val spec = LocalResolvedThemeSpec.current
    val cs = MaterialTheme.colorScheme

    val primaryOrb = cs.primary
    val secondaryOrb = cs.secondary
    val tertiaryOrb = if (spec.isDark) GlassPalette.LapisGlow else GlassPalette.AquaSplashSoft

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shift = (parallaxOffsetProvider() * 0.14f).coerceIn(-160f, 160f)

            val orbAlphaMain = if (spec.isDark) 0.22f else 0.20f
            val orbAlphaSec = if (spec.isDark) 0.16f else 0.16f
            val orbAlphaThird = if (spec.isDark) 0.15f else 0.18f

            // Top-right Aqua Splash luminous pool
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryOrb.copy(alpha = orbAlphaMain), Color.Transparent),
                    center = Offset(w * 0.86f, h * 0.12f - shift * 0.8f),
                    radius = w * 0.82f
                ),
                center = Offset(w * 0.86f, h * 0.12f - shift * 0.8f),
                radius = w * 0.82f
            )

            // Mid-left Persian Turquoise depth pool
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryOrb.copy(alpha = orbAlphaSec), Color.Transparent),
                    center = Offset(w * 0.12f, h * 0.44f + shift * 0.55f),
                    radius = w * 0.78f
                ),
                center = Offset(w * 0.12f, h * 0.44f + shift * 0.55f),
                radius = w * 0.78f
            )

            // Lower Lapis / Soft Aqua glow behind the floating tab bar
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tertiaryOrb.copy(alpha = orbAlphaThird), Color.Transparent),
                    center = Offset(w * 0.65f, h * 0.88f - shift * 0.4f),
                    radius = w * 0.76f
                ),
                center = Offset(w * 0.65f, h * 0.88f - shift * 0.4f),
                radius = w * 0.76f
            )
        }

        content()
    }
}

/**
 * Signature iPhone Liquid Glass card with directional specular rim, subtle top sheen,
 * and adaptive frosted translucency.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    accent: Color? = null,
    fillAlpha: Float? = null,
    borderWidth: Dp = 0.95.dp,
    borderEmphasis: Float = 1f,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val spec = LocalResolvedThemeSpec.current
    val fill = glassFillColor(fillAlpha)
    val rim = glassSpecularBorder(accent = accent, width = borderWidth, emphasis = borderEmphasis)
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassCardScale"
    )

    val topSheenColor = if (spec.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.58f)
    val bottomTintColor = (accent ?: MaterialTheme.colorScheme.primary).copy(alpha = if (spec.isDark) 0.05f else 0.04f)

    val cardModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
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
        color = fill,
        border = rim,
        shadowElevation = if (spec.isDark) 0.dp else 4.dp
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
            0.8.dp,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = if (spec.isDark) 0.4f else 0.7f), Color.Transparent)
            )
        )
    } else {
        glassSpecularBorder(accent = accent, width = 0.85.dp)
    }

    Surface(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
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
        shadowElevation = if (isPrimary && enabled && !spec.isDark) 5.dp else 0.dp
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
