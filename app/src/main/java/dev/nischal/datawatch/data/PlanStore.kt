package dev.nischal.datawatch.data

import android.content.Context
import dev.nischal.datawatch.core.Plan
import dev.nischal.datawatch.core.Validity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

data class Prefs(
    val limitBytes: Long = 500_000_000L,
    val startEpochDay: Long = LocalDate.now().toEpochDay(),
    val validity: Validity = Validity.MONTHLY,
    val customDays: Int = 30,
    val onboarded: Boolean = false,
    /** Real NetworkStats by default. Demo data only turns on when the user picks it. */
    val demoMode: Boolean = false,
    val persistentNotification: Boolean = true,
    val alertsEnabled: Boolean = true,
    val highestFired: Int = 0,
    val periodKey: String = ""
) {
    val plan: Plan get() = Plan(limitBytes, LocalDate.ofEpochDay(startEpochDay), validity, customDays)
}

class PlanStore(context: Context) {
    private val sp = context.getSharedPreferences("datawatch_prefs", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<Prefs> = _state

    private fun load(): Prefs = Prefs(
        limitBytes = sp.getLong("limit", 500_000_000L),
        startEpochDay = sp.getLong("start", LocalDate.now().toEpochDay()),
        validity = runCatching { Validity.valueOf(sp.getString("validity", "MONTHLY") ?: "MONTHLY") }
            .getOrDefault(Validity.MONTHLY),
        customDays = sp.getInt("customDays", 30),
        onboarded = sp.getBoolean("onboarded", false),
        // Earlier builds defaulted demo mode on. Only keep demo on if the user explicitly
        // toggled it; otherwise installs upgrade straight to real NetworkStats.
        demoMode = sp.getBoolean("demoUserSet", false) && sp.getBoolean("demo", false),
        persistentNotification = sp.getBoolean("notif", true),
        alertsEnabled = sp.getBoolean("alerts", true),
        highestFired = sp.getInt("highest", 0),
        periodKey = sp.getString("periodKey", "") ?: ""
    )

    private fun save(p: Prefs, demoChosen: Boolean) {
        val editor = sp.edit()
            .putLong("limit", p.limitBytes)
            .putLong("start", p.startEpochDay)
            .putString("validity", p.validity.name)
            .putInt("customDays", p.customDays)
            .putBoolean("onboarded", p.onboarded)
            .putBoolean("demo", p.demoMode)
            .putBoolean("notif", p.persistentNotification)
            .putBoolean("alerts", p.alertsEnabled)
            .putInt("highest", p.highestFired)
            .putString("periodKey", p.periodKey)
        if (demoChosen) editor.putBoolean("demoUserSet", true)
        editor.apply()
    }

    fun update(block: (Prefs) -> Prefs): Prefs {
        val prev = _state.value
        val next = block(prev)
        save(next, demoChosen = next.demoMode != prev.demoMode)
        _state.value = next
        return next
    }
}
