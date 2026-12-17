package dev.nischal.datawatch.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nischal.datawatch.core.Fmt
import dev.nischal.datawatch.data.Prefs
import dev.nischal.datawatch.data.Snapshot
import dev.nischal.datawatch.ui.theme.Amber
import dev.nischal.datawatch.ui.theme.Mint
import dev.nischal.datawatch.ui.theme.TextHi
import dev.nischal.datawatch.ui.theme.TextLow
import dev.nischal.datawatch.ui.theme.TextMid
import dev.nischal.datawatch.ui.theme.Violet
import dev.nischal.datawatch.ui.theme.VioletDeep

@Composable
fun SettingsScreen(
    snap: Snapshot,
    prefs: Prefs,
    onEditPlan: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onToggleDemo: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onResetAlerts: () -> Unit
) {
    val ctx = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Label("PROFILE & SETTINGS", color = Violet)
        Spacer(Modifier.height(4.dp))
        Text("Settings", color = TextHi, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        // Profile
        GlassCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Violet, VioletDeep))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("NK", color = Color(0xFF140A2B), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Nischal", color = TextHi, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${Fmt.bytes(snap.limit)} · ${planTitle(prefs.validity, snap.totalDays)} · resets ${Fmt.date(snap.periodEnd)}",
                        color = TextMid, fontSize = 12.sp
                    )
                }
                Chip(if (snap.demo) "DEMO" else "LIVE", if (snap.demo) Amber else Mint)
            }
        }
        Spacer(Modifier.height(12.dp))

        // Plan
        GlassCard(Modifier.fillMaxWidth()) {
            Label("PLAN")
            Spacer(Modifier.height(8.dp))
            InfoRow("Data limit", Fmt.bytes(snap.limit))
            InfoRow("Validity", planTitle(prefs.validity, snap.totalDays))
            InfoRow("Started", Fmt.dateYear(if (snap.demo) snap.periodStart else prefs.plan.startDate))
            InfoRow("Current period", "${Fmt.date(snap.periodStart)} – ${Fmt.date(snap.periodEnd.minusDays(1))}")
            Spacer(Modifier.height(8.dp))
            ActionRow("Edit plan", "Change limit, start date or validity", onEditPlan)
        }
        Spacer(Modifier.height(12.dp))

        // Preferences
        GlassCard(Modifier.fillMaxWidth()) {
            Label("PREFERENCES")
            Spacer(Modifier.height(12.dp))
            SwitchRow(
                "Ongoing notification",
                "Silent summary — fallback when the Quick Settings tile hides subtitles",
                prefs.persistentNotification, onToggleNotifications
            )
            Spacer(Modifier.height(12.dp))
            SwitchRow("Data alerts", "At 50%, 80% and 100% of the limit", prefs.alertsEnabled, onToggleAlerts)
            Spacer(Modifier.height(12.dp))
            SwitchRow("Demo data", "Synthetic numbers for previewing on this device", prefs.demoMode, onToggleDemo)
        }
        Spacer(Modifier.height(12.dp))

        // Data
        GlassCard(Modifier.fillMaxWidth()) {
            Label("DATA")
            Spacer(Modifier.height(4.dp))
            ActionRow("Refresh now", "Re-read NetworkStats · last ${Fmt.time(snap.updatedAt)}", onRefresh)
            ActionRow("Reset alert history", "Clears the alert log; thresholds re-arm next period", onResetAlerts)
        }
        Spacer(Modifier.height(12.dp))

        // Diagnostics
        GlassCard(Modifier.fillMaxWidth()) {
            Label("DIAGNOSTICS · COMPARE WITH ANDROID")
            Spacer(Modifier.height(8.dp))
            InfoRow("Device total (period)", Fmt.bytes(snap.usedPeriod))
            InfoRow("Sum of apps", Fmt.bytes((snap.usedPeriod - snap.otherPeriod).coerceAtLeast(0L)))
            InfoRow("Unattributed", Fmt.bytes(snap.otherPeriod))
            InfoRow("Usage Access", if (snap.access) "Granted" else "Not granted")
            InfoRow("Source", if (snap.demo) "Demo data" else snap.source, small = true)
            InfoRow("Last updated", Fmt.dateTime(snap.updatedAt))
            Spacer(Modifier.height(8.dp))
            ActionRow("Open Android data usage", "Settings → SIM → App data usage", onClick = { openDataUsage(ctx) })
            if (snap.note != null) {
                Spacer(Modifier.height(6.dp))
                Text(snap.note, color = TextLow, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
        Spacer(Modifier.height(12.dp))

        // About
        GlassCard(Modifier.fillMaxWidth()) {
            Label("ABOUT")
            Spacer(Modifier.height(8.dp))
            Text("DataWatch 1.2", color = TextHi, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text(
                "No INTERNET permission · no accounts, ads or analytics · everything stays on this device.",
                color = TextLow, fontSize = 11.sp, lineHeight = 15.sp
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String, small: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextMid, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(
            value, color = TextHi, fontSize = if (small) 10.sp else 12.sp, fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End, maxLines = 2
        )
    }
}

@Composable
private fun ActionRow(title: String, sub: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onClick() }.padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextHi, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (sub != null) {
                Spacer(Modifier.height(2.dp))
                Text(sub, color = TextLow, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text("›", color = Violet, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

private fun openDataUsage(ctx: Context) {
    val intents = listOf(
        Intent(Settings.ACTION_DATA_USAGE_SETTINGS),
        Intent(Settings.ACTION_WIRELESS_SETTINGS)
    )
    for (i in intents) {
        try {
            ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Throwable) {
        }
    }
}
