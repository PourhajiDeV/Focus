package com.focus.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.focus.app.ui.theme.LocalStrings
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val GlitchCyan = Color(0xFF00F0FF)
private val GlitchCrimson = Color(0xFFFF1744)
private val GlitchVoid = Color(0xFF05070B)
private val GlitchGlyphs = charArrayOf('█', '▓', '▒', '░', '#', '@', '$', '%', '&', '?', '!', '_', '0', '1', '/')

private fun scrambleGlitchString(seed: Int, length: Int): String {
    val rng = Random(seed)
    return buildString(length) {
        repeat(length) {
            append(GlitchGlyphs[rng.nextInt(GlitchGlyphs.size)])
        }
    }
}

/**
 * Full-screen spooky glitch lock overlay with corrupted scanlines, flickering terminal artifacts,
 * and an animated glitch placeholder that reveals zero hints about the secret passphrase.
 */
@Composable
fun GlitchSecretUnlockOverlay(
    onTryUnlock: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    var secretInput by remember { mutableStateOf("") }
    var secretError by remember { mutableStateOf(false) }
    var glitchTick by remember { mutableIntStateOf(0) }
    val shakeAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(85L)
            glitchTick++
        }
    }

    LaunchedEffect(secretError, glitchTick) {
        if (secretError) {
            shakeAnim.snapTo(0f)
            for (offset in listOf(-18f, 18f, -12f, 12f, -6f, 0f)) {
                shakeAnim.animateTo(offset, animationSpec = tween(35))
            }
        }
    }

    val placeholderGlitch = remember(glitchTick) {
        scrambleGlitchString(seed = glitchTick * 37 + 13, length = 9)
    }
    val topTagline = remember(glitchTick) {
        when (glitchTick % 5) {
            0 -> "SYS // CORRUPT_0x${scrambleGlitchString(glitchTick, 4)}"
            1 -> "ERR_403 // TRACE_ACTIVE"
            2 -> "MEM_FAULT // ${scrambleGlitchString(glitchTick + 9, 6)}"
            3 -> "ACCESS // RESTRICTED"
            else -> "${scrambleGlitchString(glitchTick + 3, 5)} // LOCK"
        }
    }
    val bottomTagline = remember(glitchTick) {
        "SEC_LAYER [ ${scrambleGlitchString(glitchTick * 17, 10)} ] // BACK TO EXIT"
    }

    val submitAttempt = {
        if (onTryUnlock(secretInput)) {
            secretError = false
        } else {
            secretError = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(GlitchVoid.copy(alpha = 0.96f))
        ) {
            // Animated scanlines, slice tears, and RGB chromatic glitch bars everywhere outside input
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rng = Random(glitchTick * 7919)
                val w = size.width
                val h = size.height

                // Horizontal CRT scanlines
                val lineStep = 6.dp.toPx()
                var y = 0f
                while (y < h) {
                    drawRect(
                        color = Color.Black.copy(alpha = 0.28f),
                        topLeft = Offset(0f, y),
                        size = Size(w, 2.dp.toPx())
                    )
                    y += lineStep
                }

                // Random glitch tear slices
                val tearCount = if (secretError) 24 else 16
                repeat(tearCount) { idx ->
                    val ty = rng.nextFloat() * h
                    val th = (2f + rng.nextFloat() * 14f).dp.toPx()
                    val tx = (rng.nextFloat() - 0.5f) * w * 0.4f
                    val tw = w * (0.25f + rng.nextFloat() * 0.65f)
                    val color = when {
                        secretError && idx % 2 == 0 -> GlitchCrimson.copy(alpha = 0.32f)
                        idx % 3 == 0 -> GlitchCyan.copy(alpha = 0.22f)
                        idx % 3 == 1 -> GlitchCrimson.copy(alpha = 0.20f)
                        else -> Color(0xFF102027).copy(alpha = 0.72f)
                    }
                    drawRect(
                        color = color,
                        topLeft = Offset(tx.coerceAtLeast(0f), ty),
                        size = Size(tw, th)
                    )
                }

                // Vertical flicker beam
                if (glitchTick % 4 == 0) {
                    val vx = rng.nextFloat() * w
                    drawRect(
                        color = GlitchCyan.copy(alpha = 0.14f),
                        topLeft = Offset(vx, 0f),
                        size = Size(3.dp.toPx(), h)
                    )
                }
            }

            // Flickering corrupted terminal warnings at top and bottom edges
            val jitterX = remember(glitchTick) {
                if (glitchTick % 3 == 0) ((glitchTick * 11) % 9) - 4 else 0
            }
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 56.dp, start = 20.dp, end = 20.dp)
                    .offset { IntOffset(jitterX * 3, 0) },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = topTagline,
                    color = GlitchCrimson.copy(alpha = 0.9f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "0x${scrambleGlitchString(glitchTick + 1, 8)} :: 0x${scrambleGlitchString(glitchTick + 2, 8)}",
                    color = GlitchCyan.copy(alpha = 0.65f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }

            Text(
                text = bottomTagline,
                color = GlitchCyan.copy(alpha = 0.7f),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 44.dp, start = 16.dp, end = 16.dp)
                    .offset { IntOffset(-jitterX * 2, 0) }
            )

            // Centered terminal prompt card (stable enough to type, spooky glitch aesthetics)
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .offset { IntOffset(shakeAnim.value.roundToInt(), 0) },
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF0A1016).copy(alpha = 0.94f),
                border = BorderStroke(
                    width = 1.4.dp,
                    color = if (secretError || glitchTick % 7 == 0) GlitchCrimson else GlitchCyan.copy(alpha = 0.78f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (secretError) Icons.Rounded.WarningAmber else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (secretError || glitchTick % 6 == 0) GlitchCrimson else GlitchCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.secretUnlockTitle,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = secretInput,
                            onValueChange = {
                                secretInput = it
                                secretError = false
                            },
                            placeholder = {
                                Text(
                                    text = placeholderGlitch,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (glitchTick % 2 == 0) {
                                        GlitchCyan.copy(alpha = 0.6f)
                                    } else {
                                        GlitchCrimson.copy(alpha = 0.6f)
                                    }
                                )
                            },
                            isError = secretError,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                color = Color.White
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitAttempt() }),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GlitchCyan,
                                unfocusedBorderColor = GlitchCyan.copy(alpha = 0.45f),
                                errorBorderColor = GlitchCrimson,
                                cursorColor = GlitchCyan,
                                focusedContainerColor = Color(0xFF060B10),
                                unfocusedContainerColor = Color(0xFF060B10)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (secretError) {
                        Text(
                            text = strings.secretUnlockError,
                            color = GlitchCrimson,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White.copy(alpha = 0.85f)
                            )
                        ) {
                            Text(strings.cancel)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = submitAttempt,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GlitchCyan,
                                contentColor = Color(0xFF041014)
                            )
                        ) {
                            Text(
                                text = strings.secretUnlockConfirm,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class HeartParticle(
    val xFraction: Float,
    val startDelaySec: Float,
    val fallDurationSec: Float,
    val sizeDp: Float,
    val swayAmplitudeDp: Float,
    val swayFreq: Float,
    val phaseOffset: Float,
    val baseRotationDeg: Float,
    val rotationSpeedDeg: Float,
    val color: Color
)

/**
 * Full-screen touch-transparent rain of vector hearts played when the secret code is unlocked.
 */
@Composable
fun HeartRainOverlay(
    onFinished: () -> Unit
) {
    val density = LocalDensity.current
    val particles = remember {
        val rng = Random(14050426)
        val palette = listOf(
            Color(0xFFFF4D6D),
            Color(0xFFFF758F),
            Color(0xFFFB7185),
            Color(0xFFF43F5E),
            Color(0xFFFDA4AF),
            Color(0xFF2DD4BF),
            Color(0xFF38BDF8)
        )
        List(58) { index ->
            HeartParticle(
                xFraction = rng.nextFloat().coerceIn(0.04f, 0.96f),
                startDelaySec = (index / 58f) * 2.2f + rng.nextFloat() * 0.35f,
                fallDurationSec = 2.4f + rng.nextFloat() * 1.4f,
                sizeDp = 16f + rng.nextFloat() * 22f,
                swayAmplitudeDp = 12f + rng.nextFloat() * 26f,
                swayFreq = 1.6f + rng.nextFloat() * 2.0f,
                phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
                baseRotationDeg = (rng.nextFloat() - 0.5f) * 24f,
                rotationSpeedDeg = (rng.nextFloat() - 0.5f) * 40f,
                color = palette[rng.nextInt(palette.size)]
            )
        }
    }

    val totalDurationSec = 5.2f
    var elapsedSec by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNanos = withFrameMillis { it * 1_000_000L }
        var lastSec = 0f
        while (lastSec < totalDurationSec) {
            withFrameMillis { nowMs ->
                val sec = ((nowMs * 1_000_000L) - startNanos) / 1_000_000_000f
                lastSec = sec.coerceAtLeast(0f)
                elapsedSec = lastSec
            }
        }
        onFinished()
    }

    val heartPath = remember {
        // Normalized heart centered around (0, 0) in [-1, 1] space
        Path().apply {
            moveTo(0f, 0.35f)
            cubicTo(-0.55f, -0.15f, -1.0f, -0.55f, -0.60f, -0.90f)
            cubicTo(-0.28f, -1.16f, 0f, -0.82f, 0f, -0.52f)
            cubicTo(0f, -0.82f, 0.28f, -1.16f, 0.60f, -0.90f)
            cubicTo(1.0f, -0.55f, 0.55f, -0.15f, 0f, 0.35f)
            close()
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val tNow = elapsedSec

        particles.forEach { p ->
            val localT = tNow - p.startDelaySec
            if (localT < 0f || localT > p.fallDurationSec) return@forEach

            val progress = (localT / p.fallDurationSec).coerceIn(0f, 1f)
            val halfSizePx = with(density) { (p.sizeDp / 2f).dp.toPx() }
            val swayPx = with(density) { p.swayAmplitudeDp.dp.toPx() } *
                sin(localT * p.swayFreq + p.phaseOffset)

            val cx = p.xFraction * w + swayPx
            val cy = -halfSizePx * 2f + progress * (h + halfSizePx * 5f)
            val angle = p.baseRotationDeg + sin(localT * 2.2f + p.phaseOffset) * 14f +
                p.rotationSpeedDeg * progress

            val alpha = when {
                progress < 0.12f -> progress / 0.12f
                progress > 0.80f -> (1f - progress) / 0.20f
                else -> 1f
            }.coerceIn(0f, 1f) * 0.92f

            withTransform({
                translate(left = cx, top = cy)
                rotate(degrees = angle, pivot = Offset.Zero)
                scale(scaleX = halfSizePx, scaleY = halfSizePx, pivot = Offset.Zero)
            }) {
                drawPath(
                    path = heartPath,
                    color = p.color.copy(alpha = alpha)
                )
            }
        }
    }
}
