package dev.nischal.datawatch.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.nischal.datawatch.AppGraph
import dev.nischal.datawatch.notify.Notifications
import dev.nischal.datawatch.ui.theme.Border
import dev.nischal.datawatch.ui.theme.TextLow
import dev.nischal.datawatch.ui.theme.TextMid
import dev.nischal.datawatch.ui.theme.Violet

@Composable
fun MainShell(onEditPlan: () -> Unit) {
    val ctx = LocalContext.current
    val state by AppGraph.repo.state.collectAsState()
    val prefs by AppGraph.prefs.state.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        AppGraph.prefs.update { it.copy(persistentNotification = granted) }
        AppGraph.repo.refresh()
    }
    val toggleNotifications: (Boolean) -> Unit = { on ->
        if (on && Build.VERSION.SDK_INT >= 33 && !Notifications.canPost(ctx)) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            AppGraph.prefs.update { it.copy(persistentNotification = on) }
            AppGraph.repo.refresh()
        }
    }
    val toggleAlerts: (Boolean) -> Unit = { on ->
        AppGraph.prefs.update { it.copy(alertsEnabled = on) }
        AppGraph.repo.refresh()
    }
    val toggleDemo: (Boolean) -> Unit = { on ->
        AppGraph.prefs.update { it.copy(demoMode = on) }
        AppGraph.repo.refresh()
    }
    val resetAlerts: () -> Unit = {
        AppGraph.history.clearAlerts()
        AppGraph.repo.refresh()
    }

    // Refresh whenever the app comes back to the foreground (debounced by the repo mutex).
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) AppGraph.repo.refresh()
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    // And whenever the plan or a data-source setting changes.
    LaunchedEffect(prefs.limitBytes, prefs.validity, prefs.startEpochDay, prefs.customDays, prefs.demoMode) {
        AppGraph.repo.refresh()
    }

    ScreenBg {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            Box(Modifier.weight(1f)) {
                val snap = state.snapshot
                if (snap == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (state.error != null) "Couldn't read usage:\n${state.error}" else "Reading usage…",
                            color = TextMid, fontSize = 14.sp, textAlign = TextAlign.Center
                        )
                    }
                } else {
                    when (tab) {
                        0 -> HomeScreen(snap, prefs.validity, onTab = { tab = it }, onRefresh = { AppGraph.repo.refresh() })
                        1 -> AppsScreen(snap)
                        2 -> HistoryScreen(snap)
                        3 -> AlertsScreen(snap, prefs, toggleAlerts, toggleNotifications, resetAlerts)
                        else -> SettingsScreen(
                            snap, prefs, onEditPlan, toggleNotifications, toggleAlerts, toggleDemo,
                            onRefresh = { AppGraph.repo.refresh() }, onResetAlerts = resetAlerts
                        )
                    }
                }
            }
            BottomBar(tab) { tab = it }
        }
    }
}

private data class TabItem(val label: String, val icon: ImageVector)

@Composable
private fun BottomBar(tab: Int, onTab: (Int) -> Unit) {
    val items = listOf(
        TabItem("Home", Icons.Filled.Home),
        TabItem("Apps", Icons.Filled.List),
        TabItem("History", Icons.Filled.DateRange),
        TabItem("Alerts", Icons.Filled.Notifications),
        TabItem("Settings", Icons.Filled.Settings)
    )
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0A10))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = Border, thickness = 1.dp)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { i, item ->
                val active = i == tab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onTab(i) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        item.icon, contentDescription = item.label,
                        tint = if (active) Violet else TextLow,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        item.label,
                        color = if (active) Violet else TextLow,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
