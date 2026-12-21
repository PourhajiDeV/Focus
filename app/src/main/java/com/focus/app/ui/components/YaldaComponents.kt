package com.focus.app.ui.components

import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.focus.app.R
import com.focus.app.ui.theme.LocalStrings
import com.focus.app.util.YaldaHelper
import com.focus.app.util.YaldaPhase
import kotlinx.coroutines.delay

private val YaldaRuby = Color(0xFFF04862)
private val YaldaGold = Color(0xFFF5C451)
private val YaldaEmerald = Color(0xFF22B889)
private val YaldaVelvet = Color(0xFF19080D)
private val YaldaCardSurface = Color(0xFF260D15)

/**
 * Compact header banner placed at the top of TimerScreen.
 * - Before Dec 21 21:00 IRST: live second-by-second countdown to Yalda.
 * - Between Dec 21 21:00 and Dec 22 06:00 IRST: Yalda greeting banner (+ Gift button ONLY in special edition).
 * - After Dec 22 06:00 IRST: hidden completely.
 */
@Composable
fun YaldaTopBanner(
    specialUnlocked: Boolean,
    onOpenSpecialPopup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            if (YaldaHelper.currentPhase(nowMillis) == YaldaPhase.ENDED) break
            delay(1_000L)
        }
    }

    val phase = YaldaHelper.currentPhase(nowMillis)
    if (phase == YaldaPhase.ENDED) return

    val countdownText = remember(nowMillis, strings.isPersian) {
        YaldaHelper.formatCountdown(nowMillis, strings.isPersian)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (phase == YaldaPhase.ACTIVE && specialUnlocked) {
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenSpecialPopup() }
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(18.dp),
        color = YaldaVelvet.copy(alpha = 0.84f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    YaldaRuby.copy(alpha = 0.72f),
                    YaldaGold.copy(alpha = 0.55f),
                    YaldaEmerald.copy(alpha = 0.50f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            YaldaRuby.copy(alpha = 0.16f),
                            Color.Transparent,
                            YaldaGold.copy(alpha = 0.10f)
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(YaldaRuby.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (phase == YaldaPhase.ACTIVE) Icons.Rounded.AutoAwesome else Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = YaldaGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = if (phase == YaldaPhase.ACTIVE) {
                        if (strings.isPersian) "شب یلدا مبارک" else "Happy Yalda Night"
                    } else {
                        if (strings.isPersian) "تا شب یلدا" else "Until Yalda"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFF2F4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (phase == YaldaPhase.COUNTDOWN) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = CircleShape,
                        color = YaldaRuby.copy(alpha = 0.24f),
                        border = BorderStroke(0.8.dp, YaldaGold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = countdownText,
                            color = YaldaGold,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else if (specialUnlocked) {
                Surface(
                    shape = CircleShape,
                    color = YaldaRuby,
                    modifier = Modifier.clip(CircleShape)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (strings.isPersian) "هدیه یلدا" else "Gift",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Special Yalda Night voice-over & gift selector popup shown ONLY when the secret special edition is unlocked.
 */
@Composable
fun YaldaSpecialPopup(
    selectedGiftChoice: Int,
    onSelectGiftChoice: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(254_720) }
    var savedNotice by remember { mutableStateOf(false) }
    var lockedNotice by remember { mutableStateOf(false) }
    var mustChooseNotice by remember { mutableStateOf(false) }
    val hasChosenGift = selectedGiftChoice == 1 || selectedGiftChoice == 2

    val mediaPlayer = remember {
        runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                val afd = context.resources.openRawResourceFd(R.raw.yalda_voice)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                prepare()
            }
        }.getOrNull()
    }

    LaunchedEffect(mediaPlayer) {
        if (mediaPlayer != null) {
            durationMs = mediaPlayer.duration.coerceAtLeast(1)
            mediaPlayer.setOnCompletionListener {
                isPlaying = false
                currentPosMs = 0
                runCatching { mediaPlayer.seekTo(0) }
            }
        }
    }

    LaunchedEffect(isPlaying, mediaPlayer) {
        while (isPlaying && mediaPlayer != null) {
            currentPosMs = runCatching { mediaPlayer.currentPosition }.getOrDefault(currentPosMs)
            delay(250L)
        }
    }

    LaunchedEffect(lockedNotice) {
        if (lockedNotice) {
            delay(1800L)
            lockedNotice = false
        }
    }

    LaunchedEffect(mustChooseNotice) {
        if (mustChooseNotice) {
            delay(2000L)
            mustChooseNotice = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                if (mediaPlayer?.isPlaying == true) mediaPlayer.stop()
                mediaPlayer?.release()
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "yaldaHeartPulse")
    val heartScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartScale"
    )

    val option1Label = "ناهار یا شام تو ی کافه یا رستوران خوب (اولین فرصت)"
    val option2Label = "اشتراک خوشتیپ (آنی)"
    val option3Label = "کلی ماچ (اجباری)"

    Dialog(
        onDismissRequest = {
            if (hasChosenGift) onDismiss() else mustChooseNotice = true
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = hasChosenGift,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = YaldaVelvet.copy(alpha = 0.97f),
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        YaldaGold.copy(alpha = 0.72f),
                        YaldaRuby.copy(alpha = 0.55f),
                        YaldaEmerald.copy(alpha = 0.40f)
                    )
                )
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                YaldaRuby.copy(alpha = 0.22f),
                                Color.Transparent,
                                YaldaEmerald.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header emblem
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .scale(heartScale)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(YaldaRuby.copy(alpha = 0.42f), Color.Transparent)
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .background(YaldaRuby.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = YaldaRuby,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Exact requested Yalda message
                Text(
                    text = "یلدات مبارک ماه قشنگم که تمام زندگیم رو نورانی و زیبا کردی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFF4F6),
                    textAlign = TextAlign.Center,
                    lineHeight = 26.sp
                )

                // Voice Note Audio Player Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = YaldaCardSurface,
                    border = BorderStroke(1.dp, YaldaGold.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = mediaPlayer != null) {
                                        val mp = mediaPlayer ?: return@clickable
                                        if (isPlaying) {
                                            runCatching { mp.pause() }
                                            isPlaying = false
                                        } else {
                                            runCatching { mp.start() }
                                            isPlaying = true
                                        }
                                    },
                                shape = CircleShape,
                                color = YaldaRuby
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = YaldaGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "ویس ویژه شب یلدا",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFF2F4)
                                    )
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${YaldaHelper.formatAudioTime(currentPosMs)} / ${YaldaHelper.formatAudioTime(durationMs)}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFFD9B2BC)
                                    )
                                }
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Slider(
                                value = currentPosMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                                onValueChange = { nextPos ->
                                    currentPosMs = nextPos.toInt()
                                },
                                onValueChangeFinished = {
                                    runCatching { mediaPlayer?.seekTo(currentPosMs) }
                                },
                                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = YaldaGold,
                                    activeTrackColor = YaldaRuby,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }

                // Gift selection header
                Text(
                    text = "بین گزینه ۱ و ۲ یکی رو انتخاب کن (سومی که اجباریه):",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFE7BDC7),
                    textAlign = TextAlign.Center
                )

                // Option 1 (Selectable)
                YaldaGiftOptionButton(
                    numberLabel = "1",
                    title = option1Label,
                    icon = Icons.Rounded.Restaurant,
                    isSelected = selectedGiftChoice == 1,
                    isLocked = false,
                    onClick = {
                        onSelectGiftChoice(1)
                        mustChooseNotice = false
                        savedNotice = true
                    }
                )

                // Option 2 (Selectable)
                YaldaGiftOptionButton(
                    numberLabel = "2",
                    title = option2Label,
                    icon = Icons.Rounded.Checkroom,
                    isSelected = selectedGiftChoice == 2,
                    isLocked = false,
                    onClick = {
                        onSelectGiftChoice(2)
                        mustChooseNotice = false
                        savedNotice = true
                    }
                )

                // Option 3 (Always pre-selected & locked!)
                YaldaGiftOptionButton(
                    numberLabel = "3",
                    title = option3Label,
                    icon = Icons.Rounded.Favorite,
                    isSelected = true,
                    isLocked = true,
                    onClick = { lockedNotice = true }
                )

                if (mustChooseNotice && !hasChosenGift) {
                    Text(
                        text = "اول بین گزینه ۱ و ۲ یکی رو انتخاب کن تا صفحه بسته بشه!",
                        style = MaterialTheme.typography.labelSmall,
                        color = YaldaGold,
                        textAlign = TextAlign.Center
                    )
                } else if (lockedNotice) {
                    Text(
                        text = "این یکی دیگه از قبل رزرو شده و اصلاً قابل لغو نیست!",
                        style = MaterialTheme.typography.labelSmall,
                        color = YaldaGold,
                        textAlign = TextAlign.Center
                    )
                } else if (savedNotice) {
                    Text(
                        text = "انتخابت ثبت شد!",
                        style = MaterialTheme.typography.labelSmall,
                        color = YaldaEmerald,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Action Buttons
                Button(
                    onClick = {
                        if (!hasChosenGift) {
                            mustChooseNotice = true
                            return@Button
                        }
                        val picked = if (selectedGiftChoice == 2) option2Label else option1Label
                        val shareText = "انتخاب من برای شب یلدا:\n- $picked\n- $option3Label"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "ارسال انتخاب یلدا"))
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasChosenGift) YaldaRuby else YaldaRuby.copy(alpha = 0.45f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ارسال انتخابم",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (hasChosenGift) onDismiss() else mustChooseNotice = true
                    },
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (hasChosenGift) Color.White.copy(alpha = 0.28f)
                        else Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    if (!hasChosenGift) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color(0xFFD9A6B2),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (hasChosenGift) "بستن" else "اول هدیه رو انتخاب کن",
                        color = if (hasChosenGift) Color(0xFFFFE4EA) else Color(0xFFD9A6B2)
                    )
                }
            }
        }
    }
}

@Composable
private fun YaldaGiftOptionButton(
    numberLabel: String,
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    val accent = when {
        isLocked -> YaldaRuby
        isSelected -> YaldaEmerald
        else -> Color.White.copy(alpha = 0.35f)
    }

    val bg = when {
        isLocked -> YaldaRuby.copy(alpha = 0.22f)
        isSelected -> YaldaEmerald.copy(alpha = 0.18f)
        else -> YaldaCardSurface
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(
            width = if (isSelected) 1.3.dp else 0.9.dp,
            color = accent.copy(alpha = if (isSelected) 0.85f else 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(accent.copy(alpha = 0.24f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) accent else Color(0xFFD6B0B9),
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$numberLabel. $title",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = Color(0xFFFFF2F4)
                )
            }

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(
                        if (isSelected) accent else Color.White.copy(alpha = 0.08f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else Color.Transparent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
