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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Focus v2.0.2 Performance-Tuned Design System
 * - Single hardware Haze blur pass on the floating bottom navigation bar (zero per-card blur overhead).
 * - Clean, ultra-calm Aqua Splash & Persian Turquoise ambient gradient backdrop (no rings or hard shapes).
 * - Crisp frosted translucent card styling with delicate hairline specular rims.
 */
@Composable
fun glassFillColor(alphaOverride: Float? = null): Color {
    val spec = LocalResolvedThemeSpec.current
    val cs = MaterialTheme.colorScheme
    return if (spec.isDark) {
        val base = alphaOverride ?: 0.72f
        cs.surface.copy(alpha = base)
    } else {
        val base = alphaOverride ?: 0.84f
        Color.White.copy(alpha = base)
    }
}

@Composable
fun glassNestedFillColor(): Color {
    val spec = LocalResolvedThemeSpec.current
    return if (spec.isDark) {
        Color.White.copy(alpha = 0.07f)
    } else {
        Color.White.copy(alpha = 0.65f)
    }
}

@Composable
fun glassSpecularBorder(
    accent: Color? = null,
    width: Dp = 0.8.dp,
    emphasis: Float = 1f
): BorderStroke {
    val spec = LocalResolvedThemeSpec.current
    val cs = MaterialTheme.colorScheme
    val topStart = if (spec.isDark) {
        Color.White.copy(alpha = (0.18f * emphasis).coerceAtMost(0.40f))
    } else {
        Color.White.copy(alpha = (0.95f * emphasis).coerceAtMost(1f))
    }
    val mid = if (spec.isDark) {
        (accent ?: cs.outline).copy(alpha = 0.14f)
    } else {
        (accent ?: cs.primary).copy(alpha = 0.09f)
    }
    val bottomEnd = (accent ?: cs.primary).copy(
        alpha = (if (spec.isDark) 0.18f else 0.14f) * emphasis
    )

    return BorderStroke(
        width = width,
        brush = Brush.linearGradient(
            colors = listOf(topStart, mid, bottomEnd)
        )
    )
}

/**
 * Lightweight card glass styling (zero redundant GPU blur passes on scrolling cards).
 * Only the floating navigation bar passes [hazeStateOverride] for real Telegram-style backdrop blur.
 */
@Composable
fun Modifier.realGlassBlur(
    shape: Shape,
    blurRadius: Dp = 18.dp,
    tintAlpha: Float? = null,
    noiseFactor: Float = 0f,
    hazeStateOverride: HazeState? = null
): Modifier {
    val spec = LocalResolvedThemeSpec.current
    return if (hazeStateOverride != null) {
        val tintColor = if (spec.isDark) {
            Color(0xFF091B22).copy(alpha = tintAlpha ?: 0.56f)
        } else {
            Color.White.copy(alpha = tintAlpha ?: 0.68f)
        }
        this
            .clip(shape)
            .hazeEffect(
                state = hazeStateOverride,
                style = HazeStyle(
                    backgroundColor = if (spec.isDark) Color(0xFF061015) else Color(0xFFF3F8F9),
                    tint = HazeTint(tintColor),
                    blurRadius = blurRadius,
                    noiseFactor = noiseFactor,
                    fallbackTint = HazeTint(
                        if (spec.isDark) Color(0xFF0A1D24).copy(alpha = 0.88f)
                        else Color.White.copy(alpha = 0.90f)
                    )
                )
            )
    } else {
        this
            .clip(shape)
            .background(glassFillColor(tintAlpha))
    }
}

/**
 * Clean, serene, Apple-minimalist backdrop: velvety base with two ultra-wide diffused ambient washes
 * tuned to the active time-of-day theme. Zero harsh rings, zero visual clutter, zero GPU lag.
 */
@Composable
fun AmbientGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val spec = LocalResolvedThemeSpec.current
    val cs = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (spec.isDark) {
                // Smooth velvety top-to-bottom base
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            cs.background,
                            cs.surface.copy(alpha = 0.55f),
                            cs.background
                        )
                    )
                )
                // Soft top Aqua Splash atmospheric wash
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            cs.primary.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.82f, h * 0.04f),
                        radius = w * 1.1f
                    ),
                    center = Offset(w * 0.82f, h * 0.04f),
                    radius = w * 1.1f
                )
                // Calm lower Persian Turquoise atmospheric wash
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            cs.secondary.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.15f, h * 0.92f),
                        radius = w * 1.0f
                    ),
                    center = Offset(w * 0.15f, h * 0.92f),
                    radius = w * 1.0f
                )
            } else {
                // Crisp airy daylight pearl gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF0F9FA),
                            Color(0xFFF8FCFD),
                            Color(0xFFEBF6F7)
                        )
                    )
                )
                // Soft Aqua Splash morning mist
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            cs.primary.copy(alpha = 0.13f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.88f, h * 0.06f),
                        radius = w * 1.05f
                    ),
                    center = Offset(w * 0.88f, h * 0.06f),
                    radius = w * 1.05f
                )
                // Delicate lower turquoise tint
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            cs.secondary.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.12f, h * 0.94f),
                        radius = w * 0.95f
                    ),
                    center = Offset(w * 0.12f, h * 0.94f),
                    radius = w * 0.95f
                )
            }
        }

        content()
    }
}

/**
 * Clean translucent minimalist card with delicate specular hairline rim.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accent: Color? = null,
    fillAlpha: Float? = null,
    borderWidth: Dp = 0.8.dp,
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
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassCardScale"
    )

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
        color = glassFillColor(fillAlpha),
        border = rim,
        shadowElevation = if (spec.isDark) 0.dp else 3.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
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
        targetValue = if (enabled && isPressed) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pillBtnScale"
    )

    val bgBrush = if (isPrimary) {
        Brush.horizontalGradient(
            colors = listOf(
                accent.copy(alpha = if (enabled) 1f else 0.45f),
                MaterialTheme.colorScheme.secondary.copy(alpha = if (enabled) 0.94f else 0.4f)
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
                listOf(Color.White.copy(alpha = if (spec.isDark) 0.36f else 0.72f), Color.Transparent)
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
        shadowElevation = if (isPrimary && enabled && !spec.isDark) 4.dp else 0.dp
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
 * Scroll-linked parallax header title block (pure graphicsLayer transform, zero recomposition).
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
                translationY = -scroll * 0.16f
                alpha = (1f - (scroll / 220f) * 0.40f).coerceIn(0.6f, 1f)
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
