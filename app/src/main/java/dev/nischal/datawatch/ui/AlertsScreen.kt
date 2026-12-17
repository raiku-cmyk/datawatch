package dev.nischal.datawatch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nischal.datawatch.core.Fmt
import dev.nischal.datawatch.data.AlertEvent
import dev.nischal.datawatch.data.Prefs
import dev.nischal.datawatch.data.Snapshot
import dev.nischal.datawatch.ui.theme.Amber
import dev.nischal.datawatch.ui.theme.Border
import dev.nischal.datawatch.ui.theme.Mint
import dev.nischal.datawatch.ui.theme.Red
import dev.nischal.datawatch.ui.theme.TextHi
import dev.nischal.datawatch.ui.theme.TextLow
import dev.nischal.datawatch.ui.theme.TextMid
import dev.nischal.datawatch.ui.theme.Violet

@Composable
fun AlertsScreen(
    snap: Snapshot,
    prefs: Prefs,
    onToggleAlerts: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onResetAlerts: () -> Unit
) {
    val pct = snap.usedPct * 100f
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Label("ALERT THRESHOLDS", color = Violet)
        Spacer(Modifier.height(4.dp))
        Text("Alerts", color = TextHi, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text("Know before you run out", color = TextMid, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))

        GlassCard(Modifier.fillMaxWidth()) {
            Label("USED THIS PERIOD")
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(Fmt.bytes(snap.usedPeriod), color = TextHi, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("  of ${Fmt.bytes(snap.limit)}", color = TextMid, fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp))
            }
            Spacer(Modifier.height(16.dp))
            ThresholdRow(50, pct >= 50f, "Halfway through your plan", Mint)
            Spacer(Modifier.height(12.dp))
            ThresholdRow(80, pct >= 80f, "Getting close to the limit", Amber)
            Spacer(Modifier.height(12.dp))
            ThresholdRow(100, pct >= 100f, "Plan limit used up", Red)
        }
        Spacer(Modifier.height(12.dp))

        GlassCard(Modifier.fillMaxWidth()) {
            SwitchRow("Alerts", "Notify me at 50%, 80% and 100%", prefs.alertsEnabled, onToggleAlerts)
            Spacer(Modifier.height(14.dp))
            SwitchRow(
                "Ongoing notification",
                "Silent summary — a fallback for phones whose Quick Settings hides tile subtitles",
                prefs.persistentNotification, onToggleNotifications
            )
        }
        Spacer(Modifier.height(18.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("RECENT ALERTS")
            Spacer(Modifier.weight(1f))
            if (snap.alerts.isNotEmpty()) {
                Text(
                    "Clear", color = Violet, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onResetAlerts() }.padding(4.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (snap.alerts.isEmpty()) {
            EmptyNote("No alerts yet. You'll be notified once this period crosses 50%, 80% and 100%.")
        } else {
            GlassCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                snap.alerts.take(8).forEachIndexed { i, e ->
                    if (i > 0) Spacer(Modifier.height(12.dp))
                    AlertRow(e)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ThresholdRow(level: Int, reached: Boolean, text: String, color: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text("$level%", color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text, color = TextHi, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(
                if (reached) "Threshold crossed this period" else "Not reached yet",
                color = TextLow, fontSize = 11.sp
            )
        }
        Chip(if (reached) "Crossed" else "Pending", if (reached) color else TextLow)
    }
}

@Composable
fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextHi, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(sub, color = TextLow, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF140A2B),
                checkedTrackColor = Violet,
                uncheckedThumbColor = TextMid,
                uncheckedTrackColor = Color(0xFF22222F),
                uncheckedBorderColor = Border
            )
        )
    }
}

@Composable
private fun AlertRow(e: AlertEvent) {
    val color = when {
        e.level >= 100 -> Red
        e.level >= 80 -> Amber
        else -> Mint
    }
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                when {
                    e.level >= 100 -> "Limit reached"
                    e.level >= 80 -> "80% used"
                    else -> "50% used"
                },
                color = TextHi, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(e.message, color = TextMid, fontSize = 12.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(3.dp))
            Text(Fmt.dateTime(e.time), color = TextLow, fontSize = 10.sp)
        }
    }
}
