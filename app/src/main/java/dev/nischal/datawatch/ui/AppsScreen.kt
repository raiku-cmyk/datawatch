package dev.nischal.datawatch.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nischal.datawatch.core.Fmt
import dev.nischal.datawatch.data.Snapshot
import dev.nischal.datawatch.ui.theme.ChartPalette
import dev.nischal.datawatch.ui.theme.TextHi
import dev.nischal.datawatch.ui.theme.TextLow
import dev.nischal.datawatch.ui.theme.TextMid
import dev.nischal.datawatch.ui.theme.Violet

@Composable
fun AppsScreen(snap: Snapshot) {
    var filter by rememberSaveable { mutableIntStateOf(2) }
    val list = when (filter) {
        0 -> snap.appsToday
        1 -> snap.apps7d
        else -> snap.appsPeriod
    }
    val total = when (filter) {
        0 -> snap.usedToday
        1 -> snap.used7d
        else -> snap.usedPeriod
    }
    val appTotal = list.sumOf { it.bytes }
    // Device summary and per-UID summary come from different kernel accounting providers and
    // can differ by a few bytes/KB. Use the larger of the two as the 100% denominator so the
    // donut, legend and list always agree; the gap only appears as "Other" when it is positive.
    val denom = maxOf(total, appTotal).coerceAtLeast(1L)
    val other = if (filter == 2) snap.otherPeriod else (total - appTotal).coerceAtLeast(0L)
    val range = when (filter) {
        0 -> "Today"
        1 -> "Last 7 days"
        else -> "This plan period"
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Label("PER-APP USAGE", color = Violet)
        Spacer(Modifier.height(4.dp))
        Text("Usage by app", color = TextHi, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text("Mobile data only · $range", color = TextMid, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        Segmented(listOf("Today", "7 days", "Plan"), filter) { filter = it }
        Spacer(Modifier.height(14.dp))

        val top = list.take(4)
        val moreApps = list.drop(4).sumOf { it.bytes }
        val moreColor = Color(0xFF2B2B3D)
        val otherColor = Color(0xFF3A3A52)
        val segments = ArrayList<Pair<Long, Color>>()
        top.forEachIndexed { i, a -> segments.add(a.bytes to ChartPalette[i % ChartPalette.size]) }
        if (moreApps > 0) segments.add(moreApps to moreColor)
        if (other > 0) segments.add(other to otherColor)

        GlassCard(Modifier.fillMaxWidth()) {
            Label("WHERE IT GOES")
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(128.dp), contentAlignment = Alignment.Center) {
                    DonutChart(segments, Modifier.fillMaxSize(), stroke = 16.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                Fmt.bytes(denom), color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text("total", color = TextMid, fontSize = 10.sp)
                        }
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    top.forEachIndexed { i, a ->
                        LegendRow(
                            ChartPalette[i % ChartPalette.size], a.label,
                            Fmt.pct(a.bytes.toFloat() / denom)
                        )
                    }
                    if (moreApps > 0) {
                        LegendRow(moreColor, "More apps", Fmt.pct(moreApps.toFloat() / denom))
                    }
                    if (other > 0) {
                        LegendRow(otherColor, "Other / unattributed", Fmt.pct(other.toFloat() / denom))
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        if (list.isEmpty()) {
            EmptyNote("No mobile data recorded in this range.")
        } else {
            val max = list.first().bytes.coerceAtLeast(1L)
            GlassCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label("APPS · ${list.size}")
                    Spacer(Modifier.weight(1f))
                    Text(Fmt.bytes(list.sumOf { it.bytes }), color = TextMid, fontSize = 11.sp)
                }
                Spacer(Modifier.height(4.dp))
                list.forEach { AppRow(it, max) }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (other > 0) {
            GlassCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Other / unattributed", color = TextHi, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Bytes in the device total that aren't tied to an app row — typically tethering, kernel or removed-app traffic",
                            color = TextLow, fontSize = 11.sp, lineHeight = 15.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(Fmt.bytes(other), color = TextMid, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun LegendRow(color: Color, label: String, pct: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(color))
        Spacer(Modifier.width(8.dp))
        Text(label, color = TextHi, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(pct, color = TextMid, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
