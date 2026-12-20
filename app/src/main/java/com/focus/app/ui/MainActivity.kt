package com.focus.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.focus.app.ui.components.HeartRainOverlay
import com.focus.app.ui.components.UpdateStatusDialog
import com.focus.app.ui.screens.AlarmsScreen
import com.focus.app.ui.screens.BlockerScreen
import com.focus.app.ui.screens.HistoryScreen
import com.focus.app.ui.screens.SettingsScreen
import com.focus.app.ui.screens.TimerScreen
import com.focus.app.ui.theme.FocusTheme
import com.focus.app.ui.theme.LocalStrings
import com.focus.app.util.PermissionsHelper

private data class NavDestination(
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {

    private val viewModel: FocusViewModel by viewModels()
    private val pendingTab = androidx.compose.runtime.mutableIntStateOf(-1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingTab.intValue = intent?.getIntExtra(EXTRA_OPEN_TAB, -1) ?: -1

        setContent {
            val prefs by viewModel.preferences.collectAsState()
            val activeSession by viewModel.activeSession.collectAsState()
            val context = LocalContext.current

            val notifLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                viewModel.refreshPermissions()
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !PermissionsHelper.hasNotificationPermission(context)
                ) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                viewModel.syncBlockerService()
                viewModel.maybeAutoCheckUpdatesOnLaunch()
            }

            LaunchedEffect(activeSession.isActive) {
                if (activeSession.isActive && activeSession.remainingSeconds > 0L) {
                    val lockIntent = Intent(context, FocusLockActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    context.startActivity(lockIntent)
                }
            }

            FocusTheme(
                themeMode = prefs.themeMode,
                isPersian = prefs.isPersian
            ) {
                MainShell(
                    viewModel = viewModel,
                    pendingOpenTab = pendingTab.intValue,
                    onConsumePendingTab = { pendingTab.intValue = -1 },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val tab = intent.getIntExtra(EXTRA_OPEN_TAB, -1)
        if (tab in 0..4) {
            pendingTab.intValue = tab
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
        viewModel.syncBlockerService()
        if (viewModel.activeSession.value.isActive &&
            viewModel.activeSession.value.remainingSeconds > 0L
        ) {
            val lockIntent = Intent(this, FocusLockActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(lockIntent)
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

@Composable
private fun MainShell(
    viewModel: FocusViewModel,
    pendingOpenTab: Int,
    onConsumePendingTab: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val strings = LocalStrings.current
    val destinations = listOf(
        NavDestination(strings.navFocus, Icons.Rounded.CenterFocusStrong),
        NavDestination(strings.navBlocker, Icons.Rounded.Block),
        NavDestination(strings.navAlarms, Icons.Rounded.Alarm),
        NavDestination(strings.navHistory, Icons.Rounded.History),
        NavDestination(strings.navSettings, Icons.Rounded.Tune)
    )

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(pendingOpenTab) {
        if (pendingOpenTab in 0..4) {
            selectedTab = pendingOpenTab
            onConsumePendingTab()
        }
    }
    val updateState by viewModel.updateState.collectAsState()
    val showHeartRain by viewModel.showHeartRain.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                destinations.forEachIndexed { index, dest ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = dest.label
                            )
                        },
                        label = {
                            Text(
                                text = dest.label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> TimerScreen(
                    viewModel = viewModel,
                    onOpenSettings = { selectedTab = 4 }
                )
                1 -> BlockerScreen(
                    viewModel = viewModel,
                    onOpenSettings = { selectedTab = 4 }
                )
                2 -> AlarmsScreen(viewModel = viewModel)
                3 -> HistoryScreen(viewModel = viewModel)
                4 -> SettingsScreen(
                    viewModel = viewModel,
                    onRequestNotificationPermission = onRequestNotificationPermission
                )
            }
        }
    }

    if (showHeartRain) {
        HeartRainOverlay(
            onFinished = { viewModel.dismissHeartRain() }
        )
    }
}

    UpdateStatusDialog(
        state = updateState,
        onDirectUpdate = { release -> viewModel.downloadAndInstallDirect(release) },
        onCancelDownload = { viewModel.cancelDownload() },
        onOpenDownloadedFolder = { viewModel.openDownloadedApkFolder() },
        onBrowserUpdate = { release -> viewModel.openReleaseDownload(release) },
        onDismiss = { viewModel.dismissUpdateDialog() }
    )
}
