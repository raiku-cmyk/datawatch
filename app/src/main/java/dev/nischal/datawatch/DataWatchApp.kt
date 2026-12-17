package dev.nischal.datawatch

import android.app.Application
import dev.nischal.datawatch.notify.Notifications
import dev.nischal.datawatch.work.WorkScheduler

class DataWatchApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
        Notifications.ensureChannels(this)
        WorkScheduler.schedule(this)
    }
}
