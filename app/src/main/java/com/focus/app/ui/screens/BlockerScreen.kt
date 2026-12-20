package com.focus.app.ui.screens

import android.app.TimePickerDialog
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.focus.app.ui.theme.ParallaxSectionHeader
import com.focus.app.ui.theme.glassFillColor
import com.focus.app.ui.theme.glassSpecularBorder
import com.focus.app.ui.theme.realGlassBlur
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focus.app.data.AppBlockRule
import com.focus.app.service.HideGuideOverlayService
import com.focus.app.ui.FocusViewModel
import com.focus.app.ui.theme.LocalStrings
import com.focus.app.util.AllowedAppsHelper
import com.focus.app.util.AppBlockHelper
import com.focus.app.util.HideAppGuideHelper
import com.focus.app.util.LaunchableAppInfo
import com.focus.app.util.PhoneBrand
import com.focus.app.util.rememberAppIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private enum class PendingStrictAction {
    DISABLE, EDIT, DELETE
}

private enum class BlockerFilter {
    ALL, BLOCKED, ALLOWED
}

@Composable
fun BlockerScreen(
    viewModel: FocusViewModel,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isPersian = strings.isPersian
    val rules by viewModel.blockRules.collectAsState()
    val permissions by viewModel.permissionStatus.collectAsState()

    var showEditor by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<AppBlockRule?>(null) }
    var showHideGuide by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(BlockerFilter.ALL) }

    var strictTargetRule by remember { mutableStateOf<AppBlockRule?>(null) }
    var strictTargetAction by remember { mutableStateOf<PendingStrictAction?>(null) }

    val nowMillis = System.currentTimeMillis()
    val blockedNowCount = rules.count { AppBlockHelper.isCurrentlyBlocked(it, nowMillis) }
    val activeRulesCount = rules.count { it.isEnabled }
    val todayAttemptsTotal = rules.sumOf { AppBlockHelper.getTodayAttempts(it, nowMillis) }
    val permissionsReady = permissions.usageAccess && permissions.overlayPermission
    val detectedBrand = remember { PhoneBrand.detectCurrent() }

    val filteredRules = remember(rules, activeFilter, nowMillis) {
        when (activeFilter) {
            BlockerFilter.ALL -> rules
            BlockerFilter.BLOCKED -> rules.filter { AppBlockHelper.isCurrentlyBlocked(it, nowMillis) }
            BlockerFilter.ALLOWED -> rules.filter { !AppBlockHelper.isCurrentlyBlocked(it, nowMillis) }
        }
    }

    val listState = rememberLazyListState()

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingRule = null
                    showEditor = true
                },
                modifier = Modifier.padding(bottom = 86.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (isPersian) "افزودن محدودیت" else "Add rule",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 114.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                ParallaxSectionHeader(
                    title = if (isPersian) "محدودیت هفتگی برنامه‌ها" else "Weekly App Blocker",
                    subtitle = if (isPersian) {
                        "هر بازی یا اپی که می‌خوای فقط روزهای مشخص باز باشه — حتی خارج از تایم تمرکز."
                    } else {
                        "Keep games & distracting apps locked to chosen days and hours — even outside focus sessions."
                    },
                    scrollOffsetProvider = {
                        if (listState.firstVisibleItemIndex > 0) 240f
                        else listState.firstVisibleItemScrollOffset.toFloat()
                    }
                )
            }

            if (!permissionsReady) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPersian) "دسترسی قفل لازم است" else "Lock permissions required",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = if (isPersian) {
                                        "برای بستن خودکار برنامه‌ها، Usage و نمایش روی برنامه‌ها رو روشن کن."
                                    } else {
                                        "Enable Usage Access and Display Over Other Apps to enforce blocks."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                )
                            }
                            Button(
                                onClick = onOpenSettings,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(strings.setup, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Hero Status Banner
            item {
                val primary = MaterialTheme.colorScheme.primary
                val secondary = MaterialTheme.colorScheme.secondary
                val errorColor = MaterialTheme.colorScheme.error
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .realGlassBlur(shape = RoundedCornerShape(26.dp), blurRadius = 28.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = Color.Transparent,
                    border = glassSpecularBorder(accent = primary, width = 1.05.dp, emphasis = 1.25f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        primary.copy(alpha = 0.14f),
                                        MaterialTheme.colorScheme.surface,
                                        secondary.copy(alpha = 0.08f)
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .background(
                                            if (blockedNowCount > 0) errorColor.copy(alpha = 0.16f)
                                            else primary.copy(alpha = 0.16f),
                                            RoundedCornerShape(14.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (blockedNowCount > 0) Icons.Rounded.Shield else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (blockedNowCount > 0) errorColor else primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            blockedNowCount > 0 && isPersian ->
                                                "سپر فعال • $blockedNowCount برنامه الان قفله"
                                            blockedNowCount > 0 ->
                                                "Shield Active • $blockedNowCount blocked now"
                                            activeRulesCount > 0 && isPersian ->
                                                "همه برنامه‌های مجاز الان بازن"
                                            activeRulesCount > 0 ->
                                                "All scheduled apps currently allowed"
                                            isPersian -> "آماده ساخت اولین محدودیت"
                                            else -> "Ready to add your first rule"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isPersian) {
                                            "پایش سبک و هوشمند در پس‌زمینه"
                                        } else {
                                            "Lightweight offline guard running in background"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HeroStatPill(
                                    modifier = Modifier.weight(1f),
                                    value = blockedNowCount.toString(),
                                    label = if (isPersian) "الان قفله" else "Blocked",
                                    accent = if (blockedNowCount > 0) errorColor else primary
                                )
                                HeroStatPill(
                                    modifier = Modifier.weight(1f),
                                    value = activeRulesCount.toString(),
                                    label = if (isPersian) "قانون فعال" else "Active",
                                    accent = primary
                                )
                                HeroStatPill(
                                    modifier = Modifier.weight(1f),
                                    value = todayAttemptsTotal.toString(),
                                    label = if (isPersian) "مهار امروز" else "Resisted",
                                    accent = secondary
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Icon-Hide Guide Banner (launches step-by-step wizard + live floating Settings coach)
            item {
                val primary = MaterialTheme.colorScheme.primary
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .realGlassBlur(shape = RoundedCornerShape(22.dp), blurRadius = 24.dp)
                        .clickable { showHideGuide = true },
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = glassSpecularBorder(accent = primary, width = 0.95.dp, emphasis = 1.15f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(primary.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isPersian) "راهنمای زنده مخفی‌کردن آیکون" else "Live Icon-Hide Guide",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = primary.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = if (isPersian) detectedBrand.faName else detectedBrand.enName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = if (isPersian) {
                                    "قدم‌به‌قدم روی تنظیمات گوشیت کمکت می‌کنه آیکون گیم‌ها رو غیب کنی"
                                } else {
                                    "Walks you step-by-step right over Settings to hide icons from your launcher"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Filter Pills (when 2+ rules exist)
            if (rules.size >= 2) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filters = listOf(
                            BlockerFilter.ALL to (if (isPersian) "همه (${rules.size})" else "All (${rules.size})"),
                            BlockerFilter.BLOCKED to (if (isPersian) "الان قفله ($blockedNowCount)" else "Blocked ($blockedNowCount)"),
                            BlockerFilter.ALLOWED to (if (isPersian) "آزاد" else "Allowed")
                        )
                        filters.forEach { (filter, label) ->
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            if (rules.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .realGlassBlur(shape = RoundedCornerShape(26.dp), blurRadius = 26.dp),
                        shape = RoundedCornerShape(26.dp),
                        color = Color.Transparent,
                        border = glassSpecularBorder()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 34.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Text(
                                text = if (isPersian) "هنوز محدودیتی ثبت نکردی" else "No blocked apps yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isPersian) {
                                    "دکمه + پایین رو بزن، گیم یا اپ مزاحم رو انتخاب کن و بگو فقط مثلاً جمعه‌ها باز بشه."
                                } else {
                                    "Tap + below to pick a game or app and allow it only on chosen days like Fridays."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredRules, key = { it.id }) { rule ->
                    BlockRuleCard(
                        rule = rule,
                        isPersian = isPersian,
                        onToggle = { enabled ->
                            val currentlyBlocked = AppBlockHelper.isCurrentlyBlocked(rule)
                            if (!enabled && rule.strictMode && currentlyBlocked) {
                                strictTargetRule = rule
                                strictTargetAction = PendingStrictAction.DISABLE
                            } else {
                                viewModel.setBlockRuleEnabled(rule.id, enabled)
                            }
                        },
                        onEdit = {
                            val currentlyBlocked = AppBlockHelper.isCurrentlyBlocked(rule)
                            if (rule.strictMode && currentlyBlocked) {
                                strictTargetRule = rule
                                strictTargetAction = PendingStrictAction.EDIT
                            } else {
                                editingRule = rule
                                showEditor = true
                            }
                        },
                        onDelete = {
                            val currentlyBlocked = AppBlockHelper.isCurrentlyBlocked(rule)
                            if (rule.strictMode && currentlyBlocked) {
                                strictTargetRule = rule
                                strictTargetAction = PendingStrictAction.DELETE
                            } else {
                                viewModel.deleteBlockRule(rule.id)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showHideGuide) {
        HideAppGuideDialog(
            initialBrand = detectedBrand,
            isPersian = isPersian,
            canDrawOverlays = Settings.canDrawOverlays(context),
            onLaunchLiveGuide = { brand ->
                showHideGuide = false
                HideGuideOverlayService.startLiveGuide(context, brand, isPersian)
            },
            onOpenSettingsOnly = { brand ->
                showHideGuide = false
                HideAppGuideHelper.openBestSettingsScreen(context, brand)
            },
            onOpenOverlayPermission = {
                showHideGuide = false
                onOpenSettings()
            },
            onDismiss = { showHideGuide = false }
        )
    }

    if (showEditor) {
        AddEditBlockRuleDialog(
            initialRule = editingRule,
            existingPackages = rules.map { it.packageName }.toSet(),
            isPersian = isPersian,
            onSave = { savedRule ->
                viewModel.saveBlockRule(savedRule)
                showEditor = false
                editingRule = null
            },
            onDismiss = {
                showEditor = false
                editingRule = null
            }
        )
    }

    val targetRule = strictTargetRule
    val targetAction = strictTargetAction
    if (targetRule != null && targetAction != null) {
        StrictHoldConfirmDialog(
            appName = targetRule.appName,
            isPersian = isPersian,
            onConfirmed = {
                when (targetAction) {
                    PendingStrictAction.DISABLE -> viewModel.setBlockRuleEnabled(targetRule.id, false)
                    PendingStrictAction.EDIT -> {
                        editingRule = targetRule
                        showEditor = true
                    }
                    PendingStrictAction.DELETE -> viewModel.deleteBlockRule(targetRule.id)
                }
                strictTargetRule = null
                strictTargetAction = null
            },
            onDismiss = {
                strictTargetRule = null
                strictTargetAction = null
            }
        )
    }
}

@Composable
private fun HeroStatPill(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    accent: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun AppIconAvatar(
    packageName: String,
    size: Dp = 44.dp,
    badgeColor: Color? = null,
    badgeIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val iconBitmap = rememberAppIcon(packageName)

    Box(modifier = Modifier.size(size)) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(size * 0.28f),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(size * 0.52f)
                    )
                }
            }
        }

        if (badgeColor != null && badgeIcon != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp)
                    .size(18.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(2.dp)
                    .background(badgeColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

@Composable
private fun BlockRuleCard(
    rule: AppBlockRule,
    isPersian: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isBlockedNow = AppBlockHelper.isCurrentlyBlocked(rule)
    val nextUnlock = AppBlockHelper.getNextUnlockText(rule, isPersian)
    val todayAttempts = AppBlockHelper.getTodayAttempts(rule)

    val statusColor = when {
        !rule.isEnabled -> MaterialTheme.colorScheme.outline
        isBlockedNow -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val statusText = when {
        !rule.isEnabled -> if (isPersian) "متوقف" else "Paused"
        isBlockedNow -> if (isPersian) "الان قفله" else "Blocked"
        else -> if (isPersian) "الان آزاده" else "Allowed"
    }

    val dayChips = if (isPersian) {
        listOf("ش" to 5, "ی" to 6, "د" to 0, "س" to 1, "چ" to 2, "پ" to 3, "ج" to 4)
    } else {
        listOf("M" to 0, "T" to 1, "W" to 2, "T" to 3, "F" to 4, "S" to 5, "S" to 6)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .realGlassBlur(shape = RoundedCornerShape(24.dp), blurRadius = 26.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = glassSpecularBorder(
            accent = if (rule.isEnabled) statusColor else null,
            width = 1.dp,
            emphasis = if (rule.isEnabled) 1.15f else 0.75f
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppIconAvatar(
                    packageName = rule.packageName,
                    size = 48.dp,
                    badgeColor = if (rule.isEnabled) statusColor else null,
                    badgeIcon = when {
                        !rule.isEnabled -> null
                        isBlockedNow -> Icons.Rounded.Lock
                        else -> Icons.Rounded.Check
                    }
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = rule.appName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (rule.strictMode) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = if (isPersian) "سخت" else "Strict",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusColor.copy(alpha = 0.13f)
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = nextUnlock,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            // Visual 7-day allowed schedule strip + optional time window badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                dayChips.forEach { (label, bit) ->
                    val isDayAllowed = (rule.allowedDaysMask and (1 shl bit)) != 0
                    val chipBg = when {
                        !rule.isEnabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        isDayAllowed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        else -> MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                    }
                    val chipFg = when {
                        !rule.isEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        isDayAllowed -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .background(chipBg, RoundedCornerShape(8.dp))
                            .border(
                                width = if (isDayAllowed && rule.isEnabled) 1.dp else 0.dp,
                                color = if (isDayAllowed && rule.isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isDayAllowed) FontWeight.Bold else FontWeight.Medium,
                            color = chipFg,
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (rule.useTimeWindow && rule.allowedDaysMask != 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%02d:%02d – %02d:%02d",
                                    rule.allowedStartHour,
                                    rule.allowedStartMinute,
                                    rule.allowedEndHour,
                                    rule.allowedEndMinute
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = if (isPersian) {
                            "مهار وسوسه — امروز: $todayAttempts • کل: ${rule.blockedAttemptsTotal}"
                        } else {
                            "Resisted — Today: $todayAttempts • Total: ${rule.blockedAttemptsTotal}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (todayAttempts > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onEdit)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onDelete)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HideAppGuideDialog(
    initialBrand: PhoneBrand,
    isPersian: Boolean,
    canDrawOverlays: Boolean,
    onLaunchLiveGuide: (PhoneBrand) -> Unit,
    onOpenSettingsOnly: (PhoneBrand) -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedBrand by remember { mutableStateOf(initialBrand) }
    var checkedSteps by remember(selectedBrand) { mutableStateOf(emptySet<Int>()) }
    val steps = remember(selectedBrand) { HideAppGuideHelper.getSteps(selectedBrand) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = if (isPersian) "آموزش مخفی کردن آیکون" else "How to Hide App Icons",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isPersian) {
                        "اندروید اجازه نمی‌ده اپ‌های عادی بدون روت آیکون بقیه برنامه‌ها رو غیب کنن. با راهنمای زنده زیر، قدم‌به‌قدم روی تنظیمات گوشی خودت آیکون گیم‌ها رو مخفی کن:"
                    } else {
                        "Android restricts non-root apps from hiding other icons automatically. Use the live guide below to follow along right over your Settings:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Brand selector pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PhoneBrand.entries.forEach { brand ->
                        FilterChip(
                            selected = selectedBrand == brand,
                            onClick = { selectedBrand = brand },
                            label = {
                                Text(
                                    text = if (isPersian) brand.faName else brand.enName,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                // Step cards with interactive checkmarks
                steps.forEachIndexed { index, step ->
                    val done = checkedSteps.contains(index)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (done) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (done) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                checkedSteps = if (done) checkedSteps - index else checkedSteps + index
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(
                                        if (done) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (done) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                } else {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (isPersian) step.titleFa else step.titleEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isPersian) step.detailFa else step.detailEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Primary Live Floating Guide button
                if (canDrawOverlays) {
                    Button(
                        onClick = { onLaunchLiveGuide(selectedBrand) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isPersian) "شروع راهنمای زنده روی تنظیمات" else "Start Live Guide Over Settings",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                } else {
                    Button(
                        onClick = onOpenOverlayPermission,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(
                            text = if (isPersian) "فعال‌سازی نمایش روی برنامه‌ها" else "Enable Overlay Permission",
                            maxLines = 1
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onOpenSettingsOnly(selectedBrand) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPersian) "فقط باز کردن تنظیمات گوشی" else "Just Open Settings",
                        maxLines = 1
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isPersian) "بستن" else "Close")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddEditBlockRuleDialog(
    initialRule: AppBlockRule?,
    existingPackages: Set<String>,
    isPersian: Boolean,
    onSave: (AppBlockRule) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val allApps = remember { AllowedAppsHelper.getLaunchableApps(context) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedApp by remember {
        mutableStateOf(
            initialRule?.let { LaunchableAppInfo(it.packageName, it.appName) }
        )
    }
    var allowedMask by remember {
        mutableIntStateOf(initialRule?.allowedDaysMask ?: AppBlockHelper.MASK_FRIDAY_ONLY)
    }
    var useTimeWindow by remember { mutableStateOf(initialRule?.useTimeWindow ?: false) }
    var startHour by remember { mutableIntStateOf(initialRule?.allowedStartHour ?: 14) }
    var startMinute by remember { mutableIntStateOf(initialRule?.allowedStartMinute ?: 0) }
    var endHour by remember { mutableIntStateOf(initialRule?.allowedEndHour ?: 20) }
    var endMinute by remember { mutableIntStateOf(initialRule?.allowedEndMinute ?: 0) }
    var strictMode by remember { mutableStateOf(initialRule?.strictMode ?: true) }

    val filteredApps = remember(allApps, searchQuery, existingPackages) {
        val base = if (searchQuery.isBlank()) allApps
        else allApps.filter {
            it.appName.contains(searchQuery.trim(), ignoreCase = true) ||
                it.packageName.contains(searchQuery.trim(), ignoreCase = true)
        }
        // Keep unblocked apps first so adding new games/apps is super snappy
        base.sortedBy { if (existingPackages.contains(it.packageName)) 1 else 0 }
    }

    val dayOrder = if (isPersian) {
        listOf("ش" to 5, "ی" to 6, "د" to 0, "س" to 1, "چ" to 2, "پ" to 3, "ج" to 4)
    } else {
        listOf("Mo" to 0, "Tu" to 1, "We" to 2, "Th" to 3, "Fr" to 4, "Sa" to 5, "Su" to 6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (initialRule == null) Icons.Rounded.Add else Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = if (initialRule == null) {
                        if (isPersian) "محدود کردن برنامه" else "Block an App"
                    } else {
                        if (isPersian) "ویرایش محدودیت" else "Edit Rule"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 490.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (initialRule == null) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(if (isPersian) "جستجوی بازی یا برنامه..." else "Search app or game...")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                    ) {
                        if (filteredApps.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.noMatchingApps,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredApps, key = { it.packageName }) { app ->
                                    val isSelected = selectedApp?.packageName == app.packageName
                                    val alreadyAdded = existingPackages.contains(app.packageName)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 0.7.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedApp = app }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            AppIconAvatar(
                                                packageName = app.packageName,
                                                size = 40.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = app.appName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = app.packageName.substringAfterLast('.'),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            } else if (alreadyAdded) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                                ) {
                                                    Text(
                                                        text = if (isPersian) "ثبت‌شده" else "Added",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppIconAvatar(packageName = initialRule.packageName, size = 44.dp)
                            Column {
                                Text(
                                    text = initialRule.appName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = initialRule.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (isPersian) "کدوم روزها اجازه داری بازش کنی؟" else "Which days is it allowed?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = allowedMask == AppBlockHelper.MASK_FRIDAY_ONLY,
                        onClick = { allowedMask = AppBlockHelper.MASK_FRIDAY_ONLY },
                        label = { Text(if (isPersian) "فقط جمعه" else "Fridays") }
                    )
                    FilterChip(
                        selected = allowedMask == AppBlockHelper.MASK_WEEKEND_IRAN,
                        onClick = { allowedMask = AppBlockHelper.MASK_WEEKEND_IRAN },
                        label = { Text(if (isPersian) "پنج‌شنبه و جمعه" else "Thu & Fri") }
                    )
                    FilterChip(
                        selected = allowedMask == AppBlockHelper.MASK_ALWAYS_BLOCKED,
                        onClick = { allowedMask = AppBlockHelper.MASK_ALWAYS_BLOCKED },
                        label = { Text(if (isPersian) "همیشه قفل" else "Always block") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    dayOrder.forEach { (label, bit) ->
                        val active = (allowedMask and (1 shl bit)) != 0
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    allowedMask = allowedMask xor (1 shl bit)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                if (allowedMask != 0) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isPersian) "بازه ساعتی مجاز" else "Allowed time window",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isPersian) "مثلاً فقط ۱۴:۰۰ تا ۲۰:۰۰" else "e.g., 14:00 to 20:00",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = useTimeWindow,
                                    onCheckedChange = { useTimeWindow = it }
                                )
                            }

                            if (useTimeWindow) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            TimePickerDialog(
                                                context,
                                                { _, h, m ->
                                                    startHour = h
                                                    startMinute = m
                                                },
                                                startHour,
                                                startMinute,
                                                true
                                            ).show()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = (if (isPersian) "از " else "From ") +
                                                String.format(Locale.US, "%02d:%02d", startHour, startMinute),
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            TimePickerDialog(
                                                context,
                                                { _, h, m ->
                                                    endHour = h
                                                    endMinute = m
                                                },
                                                endHour,
                                                endMinute,
                                                true
                                            ).show()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = (if (isPersian) "تا " else "To ") +
                                                String.format(Locale.US, "%02d:%02d", endHour, endMinute),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPersian) "قفل ضدوسوسه (سخت‌گیرانه)" else "Strict anti-impulse lock",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isPersian) {
                                    "برای تغییر یا حذف حین مسدودی ۵ ثانیه نگه دار"
                                } else {
                                    "Hold 5s to edit, pause, or delete while blocked"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = strictMode,
                            onCheckedChange = { strictMode = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedApp != null,
                shape = RoundedCornerShape(12.dp),
                onClick = {
                    val chosen = selectedApp ?: return@Button
                    val saved = (initialRule ?: AppBlockRule(
                        packageName = chosen.packageName,
                        appName = chosen.appName
                    )).copy(
                        packageName = chosen.packageName,
                        appName = chosen.appName,
                        allowedDaysMask = allowedMask,
                        useTimeWindow = useTimeWindow && allowedMask != 0,
                        allowedStartHour = startHour,
                        allowedStartMinute = startMinute,
                        allowedEndHour = endHour,
                        allowedEndMinute = endMinute,
                        strictMode = strictMode,
                        isEnabled = initialRule?.isEnabled ?: true
                    )
                    onSave(saved)
                }
            ) {
                Text(strings.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
private fun StrictHoldConfirmDialog(
    appName: String,
    isPersian: Boolean,
    onConfirmed: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(if (isPersian) "قفل ضدوسوسه فعاله" else "Strict Lock Active")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isPersian) {
                        "برنامه «$appName» الان مسدوده. اگه واقعاً مطمئنی می‌خوای تغییرش بدی، دکمه پایین رو ۵ ثانیه نگه دار."
                    } else {
                        "\"$appName\" is currently blocked. Hold the button below for 5 seconds to proceed."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LinearProgressIndicator(
                    progress = { holdProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = MaterialTheme.colorScheme.error,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isHolding) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isHolding = true
                                    val job = scope.launch {
                                        val steps = 50
                                        for (i in 1..steps) {
                                            delay(100L)
                                            holdProgress = i / steps.toFloat()
                                        }
                                        onConfirmed()
                                    }
                                    tryAwaitRelease()
                                    job.cancel()
                                    isHolding = false
                                    if (holdProgress < 1f) holdProgress = 0f
                                }
                            )
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isPersian) "۵ ثانیه نگه دار" else "Hold 5s to confirm",
                            color = if (isHolding) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
