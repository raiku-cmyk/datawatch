package dev.nischal.datawatch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nischal.datawatch.core.Fmt
import dev.nischal.datawatch.core.Validity
import dev.nischal.datawatch.data.Snapshot
import dev.nischal.datawatch.ui.theme.Amber
import dev.nischal.datawatch.ui.theme.Border
import dev.nischal.datawatch.ui.theme.Mint
import dev.nischal.datawatch.ui.theme.Red
import dev.nischal.datawatch.ui.theme.TextHi
import dev.nischal.datawatch.ui.theme.TextLow
import dev.nischal.datawatch.ui.theme.TextMid
import dev.nischal.datawatch.ui.theme.Violet
import dev.nischal.datawatch.ui.theme.VioletDeep

fun planTitle(validity: Validity, totalDays: Int): String = when (validity) {
    Validity.DAILY -> "Daily plan"
    Validity.MONTHLY -> "Monthly plan"
    Validity.CUSTOM -> "$totalDays-day plan"
}

@Composable
fun HomeScreen(snap: Snapshot, validity: Validity, onTab: (Int) -> Unit, onRefresh: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Violet, VioletDeep))),
                contentAlignment = Alignment.Center
            ) {
                Text("NK", color = Color(0xFF140A2B), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Welcome back", color = TextMid, fontSize = 12.sp)
                Text("Nischal", color = TextHi, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF15151F))
                    .border(1.dp, Border, CircleShape)
                    .clickable { onTab(3) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Notifications, contentDescription = "Alerts", tint = TextMid, modifier = Modifier.size(20.dp))
                if (snap.alerts.isNotEmpty()) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 11.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Violet)
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))

        val barFrom = if (snap.usedPct >= 1f) Red else if (snap.usedPct >= 0.8f) Amber else Violet
        val barTo = if (snap.usedPct >= 1f) Amber else if (snap.usedPct >= 0.8f) Red else Mint

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                Modifier.weight(1f), "USED THIS PERIOD", Fmt.bytes(snap.usedPeriod),
                "${Fmt.pct(snap.usedPct)} of ${Fmt.bytes(snap.limit)}", barFrom, snap.fraction, barTo
            )
            StatCard(
                Modifier.weight(1f), "REMAINING", Fmt.bytes(snap.remaining),
                "${snap.daysLeft} days left", Mint, 1f - snap.fraction, Mint
            )
        }
        Spacer(Modifier.height(12.dp))

        // ---------- Plan card ----------
        GlassCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Label("PLAN")
                    Spacer(Modifier.height(3.dp))
                    Text(planTitle(validity, snap.totalDays), color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Chip(if (snap.demo) "DEMO" else "LIVE", if (snap.demo) Amber else Mint)
            }
            Spacer(Modifier.height(14.dp))
            ProgressLine(snap.fraction, height = 10.dp, from = barFrom, to = barTo)
            Spacer(Modifier.height(10.dp))
            Row {
                Text("${Fmt.bytes(snap.usedPeriod)} used", color = TextMid, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text("${Fmt.bytes(snap.limit)} limit", color = TextMid, fontSize = 12.sp)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniPill("Day ${snap.dayIndex} of ${snap.totalDays}")
                MiniPill("Resets ${Fmt.date(snap.periodEnd)}")
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---------- 7 day area chart ----------
        GlassCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Label("DAILY USAGE")
                    Spacer(Modifier.height(3.dp))
                    Text("Last 7 days", color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Chip("${Fmt.bytes(snap.used7d)} total", Violet)
            }
            Spacer(Modifier.height(14.dp))
            val last7 = snap.history.takeLast(7)
            AreaChart(values = last7.map { it.bytes.toFloat() }, height = 124.dp)
            Spacer(Modifier.height(8.dp))
            AxisLabels(last7.map { Fmt.weekday(it.date) })
        }
        Spacer(Modifier.height(12.dp))

        // ---------- Today / days left / budget ----------
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiniStatCard(Modifier.weight(1f), "TODAY", Fmt.bytes(snap.usedToday), Violet)
            MiniStatCard(Modifier.weight(1f), "DAYS LEFT", "${snap.daysLeft}", Mint)
            MiniStatCard(Modifier.weight(1f), "PER DAY", Fmt.bytes(snap.budgetPerDay), Amber)
        }
        Spacer(Modifier.height(20.dp))

        // ---------- Top apps ----------
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("TOP APPS · THIS PERIOD", color = TextMid)
            Spacer(Modifier.weight(1f))
            Text(
                "View all",
                color = Violet,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onTab(1) }.padding(4.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        if (snap.appsPeriod.isEmpty()) {
            EmptyNote("No app usage recorded for this period yet.")
        } else {
            val top = snap.appsPeriod.take(3)
            val max = top.first().bytes.coerceAtLeast(1L)
            GlassCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                top.forEach { AppRow(it, max) }
            }
        }
        Spacer(Modifier.height(18.dp))

        Text(
            "Updated ${Fmt.time(snap.updatedAt)} · Tap to refresh",
            color = TextLow,
            fontSize = 12.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onRefresh() }
                .padding(vertical = 6.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun StatCard(
    modifier: Modifier,
    label: String,
    value: String,
    sub: String,
    accent: androidx.compose.ui.graphics.Color,
    progress: Float,
    progressTo: androidx.compose.ui.graphics.Color
) {
    GlassCard(modifier, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(label)
            Spacer(Modifier.weight(1f))
            Dot(accent, 6.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(value, color = TextHi, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(sub, color = TextMid, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        ProgressLine(progress, height = 4.dp, from = accent, to = progressTo)
    }
}

@Composable
private fun MiniPill(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF1A1A26))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, color = TextMid, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MiniStatCard(modifier: Modifier, label: String, value: String, accent: androidx.compose.ui.graphics.Color) {
    GlassCard(modifier, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot(accent, 5.dp)
            Spacer(Modifier.width(6.dp))
            Label(label, color = TextLow)
        }
        Spacer(Modifier.height(8.dp))
        Text(value, color = TextHi, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
