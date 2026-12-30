package app.chef.cook

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import app.chef.engine.CookEvent
import app.chef.engine.EventKind

/** Hands events to the system alarm clock, which rings on time in deep sleep and with the app closed. */
class Alarms(private val context: Context) {
    private val manager = context.getSystemService(AlarmManager::class.java)

    fun schedule(events: List<CookEvent>) {
        for (slot in 0 until SLOTS) {
            val event = events.getOrNull(slot)
            if (event == null) {
                pending(slot, null, PendingIntent.FLAG_NO_CREATE)?.let { manager.cancel(it); it.cancel() }
                continue
            }
            val intent = pending(slot, event, PendingIntent.FLAG_UPDATE_CURRENT)!!
            if (manager.canScheduleExactAlarms()) {
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(event.at, Notifications.openApp(context)), intent)
            } else {
                // Only on Android 12, if the user has turned exact alarms off.
                Log.w("Chef", "Exact alarms are off; alerts may be late")
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, event.at, intent)
            }
        }
    }

    private fun pending(slot: Int, event: CookEvent?, flag: Int): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java)
        if (event != null) intent.putExtra(KIND, event.kind.name).putExtra(STEP, event.stepId)
        return PendingIntent.getBroadcast(context, slot, intent, flag or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val SLOTS = 12
        const val KIND = "kind"
        const val STEP = "step"
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(Alarms.KIND)?.let { EventKind.valueOf(it) } ?: return
        val step = intent.getStringExtra(Alarms.STEP) ?: return
        val words = context.kitchen.onEvent(kind, step) ?: return
        Notifications.showRinging(context)
        CookService.alert(context, words, loud = kind == EventKind.TIME_UP || kind == EventKind.REPEAT)
    }
}

/** The buttons on a ringing notification. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val step = intent.getStringExtra(Alarms.STEP) ?: return
        when (intent.action) {
            DONE -> context.kitchen.finish(step)
            MORE -> context.kitchen.addTime(step, intent.getIntExtra(SECONDS, 120))
        }
        Notifications.showRinging(context)
    }

    companion object {
        const val DONE = "app.chef.cook.DONE"
        const val MORE = "app.chef.cook.MORE"
        const val SECONDS = "seconds"
    }
}

class RestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = context.kitchen.restoreAlarms()
}
