package dev.nischal.datawatch.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nischal.datawatch.AppGraph
import dev.nischal.datawatch.core.Fmt
import dev.nischal.datawatch.data.AppKind
import dev.nischal.datawatch.data.AppUsage
import dev.nischal.datawatch.ui.theme.Amber
import dev.nischal.datawatch.ui.theme.Bg
import dev.nischal.datawatch.ui.theme.Border
import dev.nischal.datawatch.ui.theme.Card
import dev.nischal.datawatch.ui.theme.CardHi
import dev.nischal.datawatch.ui.theme.Lilac
import dev.nischal.datawatch.ui.theme.Mint
import dev.nischal.datawatch.ui.theme.TextHi
import dev.nischal.datawatch.ui.theme.TextLow
import dev.nischal.datawatch.ui.theme.TextMid
import dev.nischal.datawatch.ui.theme.Violet
import dev.nischal.datawatch.ui.theme.VioletDeep

/** Full-screen canvas with the soft violet/mint glow from the reference design. */
@Composable
fun ScreenBg(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Bg)
                val r = size.width * 1.05f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x38A78BFA), Color(0x147C5CFF), Color(0x00000000)),
                        center = Offset(size.width * 0.15f, 0f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(size.width * 0.15f, 0f)
                )
                val r2 = size.width * 0.75f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x1C5EEAD4), Color(0x00000000)),
                        center = Offset(size.width, size.height * 0.38f),
                        radius = r2
                    ),
                    radius = r2,
                    center = Offset(size.width, size.height * 0.38f)
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(CardHi, Card)))
            .border(1.dp, Border, RoundedCornerShape(20.dp))
            .padding(padding),
        content = content
    )
}

@Composable
fun Label(text: String, color: Color = TextMid) {
    Text(
        text = text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.7.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun Chip(text: String, color: Color = Violet) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0E0E16))
            .border(1.dp, Border, RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) Violet.copy(alpha = 0.20f) else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) Violet else TextMid,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ProgressLine(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    from: Color = Violet,
    to: Color = Mint,
    track: Color = Color(0xFF1E1E2B)
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(track)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(from, to)))
        )
    }
}

@Composable
fun AreaChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    height: Dp = 132.dp,
    accent: Color = Violet
) {
    Box(modifier.fillMaxWidth().height(height)) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            if (values.size < 2) return@Canvas
            val maxV = (values.maxOrNull() ?: 0f).coerceAtLeast(0.0001f)
            val stepX = size.width / (values.size - 1)
            val top = 10.dp.toPx()
            val bottom = size.height - 6.dp.toPx()
            fun y(v: Float): Float = bottom - (v / maxV) * (bottom - top)

            val line = Path()
            line.moveTo(0f, y(values[0]))
            for (i in 1 until values.size) {
                val x0 = (i - 1) * stepX
                val x1 = i * stepX
                val y0 = y(values[i - 1])
                val y1 = y(values[i])
                val mid = (x0 + x1) / 2f
                line.cubicTo(mid, y0, mid, y1, x1, y1)
            }
            val fill = Path().apply {
                addPath(line)
                lineTo(size.width, bottom)
                lineTo(0f, bottom)
                close()
            }
            drawPath(
                path = fill,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.42f), accent.copy(alpha = 0.04f), accent.copy(alpha = 0f)),
                    startY = top,
                    endY = bottom
                )
            )
            drawPath(
                path = line,
                color = accent,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            values.forEachIndexed { i, v ->
                drawCircle(color = accent, radius = 2.6.dp.toPx(), center = Offset(i * stepX, y(v)))
            }
            // highlight the last point
            drawCircle(color = Color.White, radius = 3.4.dp.toPx(), center = Offset((values.size - 1) * stepX, y(values.last())))
            drawCircle(color = accent, radius = 2.0.dp.toPx(), center = Offset((values.size - 1) * stepX, y(values.last())))
        }
    }
}

@Composable
fun AxisLabels(labels: List<String>, modifier: Modifier = Modifier, color: Color = TextLow) {
    if (labels.isEmpty()) return
    Row(modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
        labels.forEach { Text(it, color = color, fontSize = 10.sp) }
    }
}

@Composable
fun BarChart(
    values: List<Float>,
    highlight: Int = -1,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp
) {
    androidx.compose.foundation.Canvas(modifier.fillMaxWidth().height(height)) {
        if (values.isEmpty()) return@Canvas
        val n = values.size
        val maxV = (values.maxOrNull() ?: 0f).coerceAtLeast(0.0001f)
        val slot = size.width / n
        val barW = (slot * 0.56f).coerceAtLeast(3.dp.toPx())
        val radius = CornerRadius(barW / 2f, barW / 2f)
        values.forEachIndexed { i, v ->
            val h = ((v / maxV) * (size.height - 8.dp.toPx())).coerceAtLeast(3.dp.toPx())
            val x = i * slot + (slot - barW) / 2f
            val brush = if (i == highlight) {
                Brush.verticalGradient(listOf(Mint, Violet))
            } else {
                Brush.verticalGradient(listOf(Violet, VioletDeep.copy(alpha = 0.55f)))
            }
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, size.height - h),
                size = Size(barW, h),
                cornerRadius = radius
            )
        }
    }
}

@Composable
fun DonutChart(
    segments: List<Pair<Long, Color>>,
    modifier: Modifier = Modifier,
    stroke: Dp = 18.dp,
    center: @Composable () -> Unit = {}
) {
    val total = segments.sumOf { it.first }.coerceAtLeast(1L)
    Box(modifier, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val inset = w / 2f
            val arcSize = Size(size.width - w, size.height - w)
            var start = -90f
            segments.forEach { (v, c) ->
                val sweep = v.toFloat() / total * 360f
                if (sweep > 1f) {
                    drawArc(
                        color = c,
                        startAngle = start + 1.5f,
                        sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = w, cap = StrokeCap.Round)
                    )
                }
                start += sweep
            }
        }
        center()
    }
}

@Composable
fun AppIcon(uid: Int, pkg: String?, size: Dp = 42.dp, kind: AppKind = AppKind.APP) {
    val bmp = remember(uid, pkg) { AppGraph.apps.icon(uid, pkg) }
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            modifier = Modifier.size(size).clip(RoundedCornerShape(12.dp))
        )
    } else {
        val glyph: ImageVector = when (kind) {
            AppKind.TETHER -> Icons.Filled.Share
            AppKind.REMOVED -> Icons.Filled.Delete
            AppKind.SYSTEM -> Icons.Filled.Build
            AppKind.APP -> Icons.Filled.Star
        }
        val tint: Color = when (kind) {
            AppKind.TETHER -> Mint
            AppKind.REMOVED -> Amber
            else -> Violet
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1D1D2A)),
            contentAlignment = Alignment.Center
        ) {
            Icon(glyph, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.48f))
        }
    }
}

@Composable
fun AppRow(app: AppUsage, maxBytes: Long, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(app.uid, app.pkg, kind = app.kind)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = app.label,
                    color = TextHi,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (app.kind == AppKind.TETHER || app.kind == AppKind.REMOVED) {
                    Spacer(Modifier.width(6.dp))
                    Chip(if (app.kind == AppKind.TETHER) "Hotspot" else "Removed", if (app.kind == AppKind.TETHER) Mint else Amber)
                }
            }
            Spacer(Modifier.height(6.dp))
            ProgressLine(
                fraction = if (maxBytes > 0) app.bytes.toFloat() / maxBytes else 0f,
                height = 4.dp,
                from = Violet,
                to = Lilac
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(Fmt.bytes(app.bytes), color = TextHi, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

@Composable
fun EmptyNote(text: String) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF101018)).padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = TextMid, fontSize = 13.sp)
    }
}
