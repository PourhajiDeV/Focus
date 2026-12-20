package com.focus.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focus.app.ui.theme.LocalResolvedThemeSpec
import com.focus.app.ui.theme.glassSpecularBorder
import com.focus.app.ui.theme.realGlassBlur
import dev.chrisbanes.haze.HazeState

data class GlassNavDestination(
    val label: String,
    val icon: ImageVector
)

/**
 * Floating iOS-style Liquid Glass capsule tab bar with a calm spring-animated active pill.
 * Uses pure Compose layout offsets so it renders smoothly in both RTL and LTR at 60/120fps.
 */
@Composable
fun FloatingGlassNavBar(
    destinations: List<GlassNavDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val spec = LocalResolvedThemeSpec.current
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current

    val topSheen = if (spec.isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .realGlassBlur(
                    shape = CircleShape,
                    blurRadius = 30.dp,
                    tintAlpha = if (spec.isDark) 0.48f else 0.56f,
                    noiseFactor = 0.05f,
                    hazeStateOverride = hazeState
                ),
            shape = CircleShape,
            color = Color.Transparent,
            border = glassSpecularBorder(width = 1.05.dp, emphasis = 1.25f),
            shadowElevation = if (spec.isDark) 12.dp else 14.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(topSheen, Color.Transparent)
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val count = destinations.size.coerceAtLeast(1)
                val slotWidth = maxWidth / count
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "navPillOffset"
                )

                // Sliding active Liquid Glass capsule behind the selected tab
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = if (spec.isDark) {
                                    listOf(
                                        cs.primary.copy(alpha = 0.28f),
                                        cs.secondary.copy(alpha = 0.18f)
                                    )
                                } else {
                                    listOf(
                                        cs.primary.copy(alpha = 0.20f),
                                        cs.secondary.copy(alpha = 0.14f)
                                    )
                                }
                            )
                        )
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = 0.8.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (spec.isDark) 0.34f else 0.9f),
                                    cs.primary.copy(alpha = 0.20f)
                                )
                            )
                        )
                    ) {}
                }

                // Tab icons and concise single-word labels
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    destinations.forEachIndexed { index, dest ->
                        val isSelected = index == selectedIndex
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.82f),
                            animationSpec = tween(180),
                            label = "navTint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 0.96f,
                            animationSpec = spring(
                                dampingRatio = 0.8f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "navIconScale"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!isSelected) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSelect(index)
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = dest.label,
                                tint = tint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Text(
                                text = dest.label,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
