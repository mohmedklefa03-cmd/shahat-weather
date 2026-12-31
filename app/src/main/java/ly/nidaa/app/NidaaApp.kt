package ly.nidaa.app

import android.app.Application
import ly.nidaa.app.alarm.AlarmScheduler
import ly.nidaa.app.alarm.NotificationHelper
import ly.nidaa.app.widget.WidgetUpdater

class NidaaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        AlarmScheduler.rescheduleAll(this)
        WidgetUpdater.updateAll(this)
    }
}
