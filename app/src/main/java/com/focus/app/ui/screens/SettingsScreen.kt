package com.focus.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.focus.app.ui.FocusViewModel
import com.focus.app.ui.components.AnimatedHeartBadge
import com.focus.app.ui.theme.LocalStrings
import com.focus.app.util.PermissionsHelper

@Composable
fun SettingsScreen(
    viewModel: FocusViewModel,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val prefs by viewModel.preferences.collectAsState()
    val perms by viewModel.permissionStatus.collectAsState()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AnimatedHeartBadge()
            }

        // Appearance & Defaults
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = strings.appearanceSection,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))

                SettingsSwitchRow(
                    icon = Icons.Rounded.Language,
                    title = strings.persianLanguageTitle,
                    subtitle = strings.persianLanguageSubtitle,
                    checked = prefs.isPersian,
                    onCheckedChange = { viewModel.setPersianLanguage(it) }
                )
                SettingsSwitchRow(
                    icon = if (prefs.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    title = strings.darkThemeTitle,
                    subtitle = strings.darkThemeSubtitle,
                    checked = prefs.darkTheme,
                    onCheckedChange = { viewModel.setDarkTheme(it) }
                )
                SettingsSwitchRow(
                    icon = Icons.Rounded.Alarm,
                    title = strings.defaultSoundTitle,
                    subtitle = strings.defaultSoundSubtitle,
                    checked = prefs.defaultSoundEnabled,
                    onCheckedChange = { viewModel.setDefaultSound(it) }
                )
                SettingsSwitchRow(
                    icon = Icons.Rounded.NotificationsOff,
                    title = strings.defaultDndTitle,
                    subtitle = strings.defaultDndSubtitle,
                    checked = prefs.defaultDndEnabled,
                    onCheckedChange = { viewModel.setDefaultDnd(it) }
                )
            }
        }

        // Required & Huawei Permissions
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = strings.permissionsSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.permissionsSectionSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                PermissionRow(
                    icon = Icons.Rounded.QueryStats,
                    title = strings.permUsageTitle,
                    subtitle = strings.permUsageSubtitle,
                    granted = perms.usageAccess,
                    allowLabel = strings.allow,
                    onEnable = { PermissionsHelper.openUsageAccessSettings(context) }
                )
                PermissionRow(
                    icon = Icons.Rounded.Layers,
                    title = strings.permOverlayTitle,
                    subtitle = strings.permOverlaySubtitle,
                    granted = perms.overlayPermission,
                    allowLabel = strings.allow,
                    onEnable = { PermissionsHelper.openOverlaySettings(context) }
                )
                PermissionRow(
                    icon = Icons.Rounded.Alarm,
                    title = strings.permExactAlarmTitle,
                    subtitle = strings.permExactAlarmSubtitle,
                    granted = perms.exactAlarms,
                    allowLabel = strings.allow,
                    onEnable = { PermissionsHelper.openExactAlarmSettings(context) }
                )
                PermissionRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = strings.permNotificationsTitle,
                    subtitle = strings.permNotificationsSubtitle,
                    granted = perms.notifications,
                    allowLabel = strings.allow,
                    onEnable = onRequestNotificationPermission
                )
                PermissionRow(
                    icon = Icons.Rounded.NotificationsOff,
                    title = strings.permDndTitle,
                    subtitle = strings.permDndSubtitle,
                    granted = perms.dndAccess,
                    allowLabel = strings.allow,
                    onEnable = { PermissionsHelper.openDndAccessSettings(context) }
                )
                PermissionRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = strings.permBatteryTitle,
                    subtitle = if (PermissionsHelper.isHuaweiOrHonorDevice()) {
                        strings.permBatteryHuaweiSubtitle
                    } else {
                        strings.permBatteryDefaultSubtitle
                    },
                    granted = perms.batteryOptimizationIgnored,
                    allowLabel = strings.allow,
                    onEnable = {
                        if (PermissionsHelper.isHuaweiOrHonorDevice()) {
                            PermissionsHelper.openHuaweiAppLaunchSettings(context)
                        } else {
                            PermissionsHelper.openBatteryOptimizationSettings(context)
                        }
                    }
                )
            }
        }

        // Offline Privacy Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = strings.offlinePrivacyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = strings.offlinePrivacyDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    allowLabel: String,
    onEnable: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (granted) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        } else {
            FilledTonalButton(
                onClick = onEnable,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = allowLabel,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
