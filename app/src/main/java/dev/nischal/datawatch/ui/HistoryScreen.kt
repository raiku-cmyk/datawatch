package dev.nischal.datawatch.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nischal.datawatch.core.Fmt
import dev.nischal.datawatch.data.DayUsage
import dev.nischal.datawatch.data.Snapshot
import dev.nischal.datawatch.ui.theme.Lilac
import dev.nischal.datawatch.ui.theme.Mint
import dev.nischal.datawatch.ui.theme.TextHi
import dev.nischal.datawatch.ui.theme.TextLow
import dev.nischal.datawatch.ui.theme.TextMid
import dev.nischal.datawatch.ui.theme.Violet
import java.time.LocalDate

@Composable
fun HistoryScreen(snap: Snapshot) {
    val days = snap.history
    val total = days.sumOf { it.bytes }
    val avg = if (days.isNotEmpty()) total / days.size else 0L
    val peak = days.maxByOrNull { it.bytes }
    val today = LocalDate.now()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Label("LAST 30 DAYS", color = Violet)
        Spacer(Modifier.height(4.dp))
        Text("History", color = TextHi, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text("Daily mobile data, saved on this device", color = TextMid, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))

        GlassCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HStat("Total", Fmt.bytes(total))
                HStat("Avg / day", Fmt.bytes(avg))
                HStat("Peak", peak?.let { Fmt.bytes(it.bytes) } ?: "—")
            }
            Spacer(Modifier.height(18.dp))
            BarChart(values = days.map { it.bytes.toFloat() }, highlight = days.size - 1, height = 132.dp)
            Spacer(Modifier.height(8.dp))
            if (days.isNotEmpty()) {
                val labels = listOf(days.first().date, days[days.size / 2].date, days.last().date)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    labels.forEach { Text(Fmt.date(it), color = TextLow, fontSize = 10.sp) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        Label("DAY BY DAY")
        Spacer(Modifier.height(8.dp))
        GlassCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            val max = (peak?.bytes ?: 1L).coerceAtLeast(1L)
            days.reversed().take(14).forEachIndexed { i, d ->
                if (i > 0) Spacer(Modifier.height(2.dp))
                DayRow(d, max, today)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun HStat(label: String, value: String) {
    Column {
        Text(value, color = TextHi, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Label(label)
    }
}

@Composable
private fun DayRow(d: DayUsage, max: Long, today: LocalDate) {
    val name = when (d.date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> Fmt.dateLong(d.date)
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            name, color = TextHi, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, modifier = Modifier.width(104.dp)
        )
        ProgressLine(
            fraction = d.bytes.toFloat() / max,
            modifier = Modifier.weight(1f),
            height = 6.dp,
            from = Violet,
            to = if (d.date == today) Mint else Lilac
        )
        Spacer(Modifier.width(10.dp))
        Text(
            Fmt.bytes(d.bytes), color = TextHi, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(72.dp)
        )
    }
}
