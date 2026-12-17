package dev.nischal.datawatch.tile

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.nischal.datawatch.AppGraph
import dev.nischal.datawatch.MainActivity
import dev.nischal.datawatch.R
import dev.nischal.datawatch.core.Fmt
import dev.nischal.datawatch.data.Snapshot

/**
 * Quick Settings tile: "Data" + "<today> today · <remaining> left".
 * The subtitle is refreshed in onStartListening(), i.e. every time the panel is pulled down.
 * Tapping opens the app.
 */
class DataTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        // Show the last cached numbers immediately, then refresh from NetworkStats.
        updateTile(AppGraph.repo.state.value.snapshot)
        AppGraph.repo.refresh { snap -> updateTile(snap) }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (Build.VERSION.SDK_INT >= 34) {
            val pi = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun updateTile(s: Snapshot?) {
        val tile = qsTile ?: return
        try {
            tile.icon = Icon.createWithResource(this, R.drawable.ic_stat_data)
            // Android 16's two-column panel fits ~15 subtitle characters and an 18-character
            // label, so remaining goes in the label and today's usage in the subtitle:
            //   "Data 700M left" / "304M today"
            // No separator on purpose: wide glyphs like "700M" would otherwise truncate.
            // The full sentence is exposed to TalkBack through contentDescription.
            tile.label = when {
                s == null -> "Data"
                else -> "Data ${Fmt.bytesShort(s.remaining)} left"
            }
            tile.subtitle = when {
                s == null -> "Tap to open"
                else -> "${Fmt.bytesShort(s.usedToday)} today"
            }
            tile.contentDescription = when {
                s == null -> "DataWatch, tap to open"
                s.usedPeriod >= s.limit -> "DataWatch, limit reached. ${Fmt.bytes(s.usedToday)} used today"
                else -> "DataWatch, ${Fmt.bytes(s.usedToday)} used today, ${Fmt.bytes(s.remaining)} remaining"
            }
            if (Build.VERSION.SDK_INT >= 30) {
                tile.stateDescription = when {
                    s == null -> "No data yet"
                    s.usedPeriod >= s.limit -> "Limit reached"
                    else -> "${Fmt.pct(s.usedPct)} of plan used"
                }
            }
            tile.state = if (s != null && s.limit > 0 && s.usedPeriod >= s.limit) {
                Tile.STATE_INACTIVE
            } else {
                Tile.STATE_ACTIVE
            }
            tile.updateTile()
        } catch (_: Throwable) {
        }
    }
}
