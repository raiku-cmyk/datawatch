package dev.nischal.datawatch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.nischal.datawatch.AppGraph
import dev.nischal.datawatch.core.Fmt
import dev.nischal.datawatch.core.Periods
import dev.nischal.datawatch.core.Plan
import dev.nischal.datawatch.core.UsageAccess
import dev.nischal.datawatch.core.Validity
import dev.nischal.datawatch.data.Prefs
import dev.nischal.datawatch.ui.theme.Amber
import dev.nischal.datawatch.ui.theme.Border
import dev.nischal.datawatch.ui.theme.Mint
import dev.nischal.datawatch.ui.theme.TextHi
import dev.nischal.datawatch.ui.theme.TextLow
import dev.nischal.datawatch.ui.theme.TextMid
import dev.nischal.datawatch.ui.theme.Violet
import dev.nischal.datawatch.ui.theme.VioletDeep
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val UNIT_MB = "MB"
private const val UNIT_GB = "GB"

private fun unitMultiplier(unit: String): Double =
    if (unit == UNIT_GB) 1_000_000_000.0 else 1_000_000.0

/** Formats a byte count for the plan field in the chosen unit, trimming trailing zeros. */
private fun formatAmount(bytes: Long, unit: String): String {
    val s = String.format(Locale.US, "%.2f", bytes / unitMultiplier(unit))
    return s.trimEnd('0').trimEnd('.').ifEmpty { "0" }
}

/** Parses the plan field (e.g. "500" MB, "1.5" GB) into bytes. Invalid input becomes 0. */
private fun parseAmount(text: String, unit: String): Long {
    val v = text.replace(',', '.').toDoubleOrNull() ?: 0.0
    return (v * unitMultiplier(unit)).toLong().coerceAtLeast(0L)
}

@Composable
fun OnboardingScreen(
    prefs: Prefs,
    firstRun: Boolean,
    onFinish: () -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    var stage by rememberSaveable { mutableStateOf(if (firstRun) 0 else 1) }
    var granted by remember { mutableStateOf(UsageAccess.granted(ctx)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) granted = UsageAccess.granted(ctx)
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }

    // Plans are entered in MB by default, with an optional switch to GB.
    var unit by rememberSaveable {
        mutableStateOf(if (firstRun || prefs.limitBytes < 1_000_000_000L) UNIT_MB else UNIT_GB)
    }
    var limitText by rememberSaveable {
        mutableStateOf(if (firstRun) "500" else formatAmount(prefs.limitBytes, unit))
    }
    var startEpoch by rememberSaveable { mutableLongStateOf(if (firstRun) LocalDate.now().toEpochDay() else prefs.startEpochDay) }
    var validity by rememberSaveable { mutableStateOf(if (firstRun) Validity.MONTHLY else prefs.validity) }
    var daysText by rememberSaveable { mutableStateOf(prefs.customDays.toString()) }
    // Set when the user skips Usage Access on first run: that path only makes sense with demo data.
    var skipToDemo by rememberSaveable { mutableStateOf(false) }

    ScreenBg {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            if (stage == 0) {
                PermissionStage(
                    granted = granted,
                    onOpenSettings = { UsageAccess.openSettings(ctx) },
                    onContinue = { stage = 1 },
                    onSkip = { skipToDemo = true; stage = 1 }
                )
            } else {
                val start = LocalDate.ofEpochDay(startEpoch)
                val today = LocalDate.now()
                val limitBytes = parseAmount(limitText, unit)
                val days = daysText.toIntOrNull()?.coerceIn(1, 365) ?: 30
                val plan = Plan(limitBytes, start, validity, days)
                val period = Periods.current(plan, today)
                val daysLeft = ChronoUnit.DAYS.between(today, period.endExclusive).toInt().coerceAtLeast(1)
                val perDay = if (limitBytes > 0) limitBytes / daysLeft else 0L

                PlanStage(
                    firstRun = firstRun,
                    limitText = limitText,
                    onLimit = { v -> limitText = v.filter { it.isDigit() || it == '.' || it == ',' }.take(8) },
                    unit = unit,
                    onUnit = { newUnit ->
                        if (newUnit != unit) {
                            val bytes = parseAmount(limitText, unit)
                            unit = newUnit
                            limitText = formatAmount(bytes, newUnit)
                        }
                    },
                    start = start,
                    onStart = { startEpoch = it },
                    validity = validity,
                    onValidity = { validity = it },
                    daysText = daysText,
                    onDays = { v -> daysText = v.filter { it.isDigit() }.take(3) },
                    endDate = period.endExclusive,
                    daysLeft = daysLeft,
                    perDay = perDay,
                    enabled = limitBytes > 0 && daysLeft > 0,
                    useDemo = skipToDemo,
                    onCancel = onCancel,
                    onSave = {
                        AppGraph.prefs.update {
                            it.copy(
                                limitBytes = limitBytes,
                                startEpochDay = startEpoch,
                                validity = validity,
                                customDays = days,
                                onboarded = true,
                                demoMode = if (firstRun) skipToDemo else it.demoMode,
                                highestFired = 0,
                                periodKey = ""
                            )
                        }
                        onFinish()
                    }
                )
            }
        }
    }
}

@Composable
private fun PermissionStage(granted: Boolean, onOpenSettings: () -> Unit, onContinue: () -> Unit, onSkip: () -> Unit) {
    Spacer(Modifier.height(36.dp))
    Box(
        Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Violet, VioletDeep))),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFF140A2B), modifier = Modifier.size(32.dp))
    }
    Spacer(Modifier.height(24.dp))
    Label("STEP 1 OF 2 · PERMISSION", color = Violet)
    Spacer(Modifier.height(8.dp))
    Text("Let DataWatch read\nyour mobile data usage", color = TextHi, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp)
    Spacer(Modifier.height(12.dp))
    Text(
        "Android keeps data counters behind a special permission called Usage Access. DataWatch only reads those numbers — it can't see what you do on your phone.",
        color = TextMid, fontSize = 14.sp, lineHeight = 21.sp
    )
    Spacer(Modifier.height(20.dp))
    GlassCard(Modifier.fillMaxWidth()) {
        Bullet("Mobile data only — Wi-Fi is never counted")
        Spacer(Modifier.height(12.dp))
        Bullet("No INTERNET permission, so data can't leave the phone")
        Spacer(Modifier.height(12.dp))
        Bullet("No account, no ads, no analytics")
    }
    Spacer(Modifier.height(18.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background((if (granted) Mint else Amber).copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dot(if (granted) Mint else Amber, 8.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            if (granted) "Usage Access granted" else "Usage Access not granted yet",
            color = if (granted) Mint else Amber, fontSize = 13.sp, fontWeight = FontWeight.Medium
        )
    }
    Spacer(Modifier.height(20.dp))
    if (granted) {
        PrimaryButton("Continue", onContinue)
    } else {
        PrimaryButton("Open Usage Access settings", onOpenSettings)
        Spacer(Modifier.height(10.dp))
        GhostButton("Skip for now — explore with demo data", onSkip)
    }
    Text(
        "On the next screen, find DataWatch in the list and switch Usage Access on, then come back here.",
        color = TextLow, fontSize = 12.sp, lineHeight = 18.sp, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 28.dp)
    )
}

@Composable
private fun Bullet(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(20.dp).clip(CircleShape).background(Violet.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Violet, modifier = Modifier.size(13.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(text, color = TextHi, fontSize = 13.sp)
    }
}

@Composable
private fun PlanStage(
    firstRun: Boolean,
    limitText: String,
    onLimit: (String) -> Unit,
    unit: String,
    onUnit: (String) -> Unit,
    start: LocalDate,
    onStart: (Long) -> Unit,
    validity: Validity,
    onValidity: (Validity) -> Unit,
    daysText: String,
    onDays: (String) -> Unit,
    endDate: LocalDate,
    daysLeft: Int,
    perDay: Long,
    enabled: Boolean,
    useDemo: Boolean,
    onCancel: (() -> Unit)?,
    onSave: () -> Unit
) {
    Spacer(Modifier.height(28.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (onCancel != null) {
            Text("Cancel", color = TextMid, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onCancel() }.padding(vertical = 4.dp, horizontal = 2.dp))
            Spacer(Modifier.weight(1f))
        }
        Label(if (firstRun) "STEP 2 OF 2 · YOUR PLAN" else "PLAN SETTINGS", color = Violet)
    }
    Spacer(Modifier.height(8.dp))
    Text(if (firstRun) "Set up your data plan" else "Edit your data plan", color = TextHi, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Text("DataWatch compares the mobile data your phone reports against this plan.", color = TextMid, fontSize = 14.sp, lineHeight = 20.sp)
    Spacer(Modifier.height(22.dp))

    Label("DATA LIMIT")
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = limitText,
            onValueChange = onLimit,
            modifier = Modifier.weight(1f),
            singleLine = true,
            placeholder = { Text(if (unit == UNIT_MB) "500" else "5", color = TextLow, fontSize = 16.sp) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors()
        )
        Spacer(Modifier.width(10.dp))
        Segmented(
            options = listOf(UNIT_MB, UNIT_GB),
            selected = if (unit == UNIT_MB) 0 else 1,
            modifier = Modifier.width(124.dp)
        ) { i -> onUnit(if (i == 0) UNIT_MB else UNIT_GB) }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        when {
            useDemo -> "MB or GB — switch units with the buttons. Demo data is on because Usage Access was skipped."
            unit == UNIT_MB -> "Enter your plan in megabytes (MB), or switch to GB for larger plans."
            else -> "Enter your plan in gigabytes (GB), or switch to MB for smaller plans."
        },
        color = TextLow, fontSize = 12.sp, lineHeight = 17.sp
    )
    Spacer(Modifier.height(20.dp))

    Label("START DATE")
    Spacer(Modifier.height(8.dp))
    GlassCard(Modifier.fillMaxWidth(), padding = 8.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("−") { onStart(start.toEpochDay() - 1) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Fmt.dateYear(start), color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (start == LocalDate.now()) "Starts today" else "Cycle anchors on day ${start.dayOfMonth}",
                    color = TextLow, fontSize = 11.sp
                )
            }
            StepButton("+") { onStart(start.toEpochDay() + 1) }
        }
    }
    Spacer(Modifier.height(20.dp))

    Label("VALIDITY")
    Spacer(Modifier.height(8.dp))
    val options = listOf("Daily", "Monthly", "Custom")
    Segmented(options, options.indexOf(when (validity) { Validity.DAILY -> "Daily"; Validity.MONTHLY -> "Monthly"; Validity.CUSTOM -> "Custom" })) { i ->
        onValidity(when (i) { 0 -> Validity.DAILY; 1 -> Validity.MONTHLY; else -> Validity.CUSTOM })
    }
    Text(
        when (validity) {
            Validity.DAILY -> "Resets every day at midnight."
            Validity.MONTHLY -> "Repeats every month on the same day (clamped in shorter months)."
            Validity.CUSTOM -> "Repeats in fixed blocks of N days from the start date."
        },
        color = TextLow, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)
    )
    if (validity == Validity.CUSTOM) {
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = daysText,
            onValueChange = onDays,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            suffix = { Text("days", color = TextMid, fontSize = 14.sp) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors()
        )
    }
    Spacer(Modifier.height(20.dp))

    GlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            PreviewStat("Resets", Fmt.date(endDate))
            PreviewStat("Days left", "$daysLeft")
            PreviewStat("Per day", Fmt.bytes(perDay))
        }
    }
    Spacer(Modifier.height(22.dp))
    PrimaryButton(if (firstRun) "Start tracking" else "Save plan", enabled = enabled, onClick = onSave)
    if (firstRun) {
        Text(
            "You can change all of this later in Settings.",
            color = TextLow, fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 28.dp)
        )
    } else {
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun PreviewStat(label: String, value: String) {
    Column {
        Label(label)
        Spacer(Modifier.height(4.dp))
        Text(value, color = TextHi, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StepButton(symbol: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0xFF1C1C29))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = Violet, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Violet,
    unfocusedBorderColor = Border,
    focusedTextColor = TextHi,
    unfocusedTextColor = TextHi,
    cursorColor = Violet,
    focusedContainerColor = Color(0xFF101018),
    unfocusedContainerColor = Color(0xFF101018),
    focusedSuffixColor = TextMid,
    unfocusedSuffixColor = TextMid
)
