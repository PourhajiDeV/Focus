package com.focus.app.ui.screens

import android.app.TimePickerDialog
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.focus.app.data.AppBlockRule
import com.focus.app.ui.FocusViewModel
import com.focus.app.ui.theme.LocalStrings
import com.focus.app.util.AllowedAppsHelper
import com.focus.app.util.AppBlockHelper
import com.focus.app.util.LaunchableAppInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private enum class PendingStrictAction {
    DISABLE, EDIT, DELETE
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
    var showLauncherHint by remember { mutableStateOf(false) }

    var strictTargetRule by remember { mutableStateOf<AppBlockRule?>(null) }
    var strictTargetAction by remember { mutableStateOf<PendingStrictAction?>(null) }

    val nowMillis = System.currentTimeMillis()
    val blockedNowCount = rules.count { AppBlockHelper.isCurrentlyBlocked(it, nowMillis) }
    val todayAttemptsTotal = rules.sumOf { AppBlockHelper.getTodayAttempts(it, nowMillis) }
    val permissionsReady = permissions.usageAccess && permissions.overlayPermission

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingRule = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (isPersian) "افزودن محدودیت" else "Add rule"
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isPersian) "محدودیت هفتگی برنامه‌ها" else "Weekly App Blocker",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isPersian) {
                            "هر بازی یا اپی که می‌خوای فقط روزهای مشخص (مثل جمعه‌ها) باز باشه — حتی خارج از تایم تمرکز."
                        } else {
                            "Restrict games or distracting apps to specific days & hours — even outside focus sessions."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!permissionsReady) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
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
                                        "برای بستن خودکار برنامه‌ها، دسترسی Usage و نمایش روی برنامه‌ها رو فعال کن."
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

            // Summary KPI Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BlockerStatItem(
                            icon = Icons.Rounded.Block,
                            value = blockedNowCount.toString(),
                            label = if (isPersian) "الان قفله" else "Blocked now",
                            tint = if (blockedNowCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(34.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        )
                        BlockerStatItem(
                            icon = Icons.Rounded.Shield,
                            value = rules.count { it.isEnabled }.toString(),
                            label = if (isPersian) "قانون فعال" else "Active rules",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(34.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        )
                        BlockerStatItem(
                            icon = Icons.Rounded.CheckCircle,
                            value = todayAttemptsTotal.toString(),
                            label = if (isPersian) "مهار امروز" else "Resisted today",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Transparent Android limitation note about hiding app icons from launcher
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showLauncherHint = !showLauncherHint }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isPersian) {
                                    "می‌خوای آیکون بازی از منو هم مخفی بشه؟"
                                } else {
                                    "Want blocked icons hidden from launcher?"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (showLauncherHint) {
                            Text(
                                text = if (isPersian) {
                                    "اندروید به برنامه‌های عادی (بدون روت) اجازه مخفی کردن آیکون بقیه اپ‌ها رو نمی‌ده؛ اما Focus به محض لمس اپ مسدودشده فوراً می‌بنددش.\nاگر می‌خوای آیکونش هم جلوی چشمت نباشه، از بخش «برنامه‌های مخفی / App Lock» در تنظیمات گوشی (آنر، شیائومی یا سامسونگ) مخفیش کن."
                                } else {
                                    "Android does not allow regular non-root apps to hide other apps' icons, so Focus immediately blocks entry whenever launched.\nTo also hide icons visually, use your phone's built-in Hidden Apps / App Lock setting (Honor, Xiaomi, Samsung)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        })
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isPersian) "باز کردن تنظیمات گوشی" else "Open Phone Settings",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            if (rules.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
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
                                    modifier = Modifier.size(32.dp)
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
                items(rules, key = { it.id }) { rule ->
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
private fun BlockerStatItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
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
    val summary = AppBlockHelper.formatAllowedDaysSummary(rule, isPersian)
    val nextUnlock = AppBlockHelper.getNextUnlockText(rule, isPersian)
    val todayAttempts = AppBlockHelper.getTodayAttempts(rule)

    val statusColor = when {
        !rule.isEnabled -> MaterialTheme.colorScheme.outline
        isBlockedNow -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val statusText = when {
        !rule.isEnabled -> if (isPersian) "متوقف" else "Paused"
        isBlockedNow -> if (isPersian) "الان قفله" else "Blocked now"
        else -> if (isPersian) "الان آزاده" else "Allowed now"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = statusColor.copy(alpha = if (rule.isEnabled) 0.35f else 0.18f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(statusColor.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isBlockedNow) Icons.Rounded.Block else Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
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
                            overflow = TextOverflow.Ellipsis
                        )
                        if (rule.strictMode) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (rule.isEnabled && isBlockedNow) {
                        Text(
                            text = nextUnlock,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (todayAttempts > 0 || rule.blockedAttemptsTotal > 0) {
                Text(
                    text = if (isPersian) {
                        "تلاش باز کردن — امروز: $todayAttempts • کل: ${rule.blockedAttemptsTotal}"
                    } else {
                        "Blocked launches — Today: $todayAttempts • Total: ${rule.blockedAttemptsTotal}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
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

    val filteredApps = remember(allApps, searchQuery) {
        if (searchQuery.isBlank()) allApps
        else allApps.filter { it.appName.contains(searchQuery.trim(), ignoreCase = true) }
    }

    val dayOrder = if (isPersian) {
        listOf("ش" to 5, "ی" to 6, "د" to 0, "س" to 1, "چ" to 2, "پ" to 3, "ج" to 4)
    } else {
        listOf("Mo" to 0, "Tu" to 1, "We" to 2, "Th" to 3, "Fr" to 4, "Sa" to 5, "Su" to 6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initialRule == null) {
                    if (isPersian) "محدود کردن برنامه" else "Block an App"
                } else {
                    if (isPersian) "ویرایش محدودیت" else "Edit Rule"
                }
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
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                val isSelected = selectedApp?.packageName == app.packageName
                                val alreadyAdded = existingPackages.contains(app.packageName)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                        )
                                        .clickable { selectedApp = app }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else if (alreadyAdded) {
                                        Text(
                                            text = if (isPersian) "ثبت‌شده" else "Added",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = initialRule.appName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text(
                    text = if (isPersian) "کدوم روزها اجازه داری بازش کنی؟" else "Which days is it allowed?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPersian) "بازه ساعتی مجاز" else "Allowed time window",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (isPersian) "مثلاً فقط ۱۴:۰۰ تا ۲۰:۰۰" else "e.g., only 14:00 to 20:00",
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
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(String.format(Locale.US, "%02d:%02d", startHour, startMinute))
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
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(String.format(Locale.US, "%02d:%02d", endHour, endMinute))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPersian) "قفل ضدوسوسه (سخت‌گیرانه)" else "Strict anti-impulse lock",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isPersian) {
                                "حین مسدود بودن، برای تغییر یا حذف باید ۵ ثانیه نگه داری"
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
        },
        confirmButton = {
            Button(
                enabled = selectedApp != null,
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
                Text(strings.save)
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
