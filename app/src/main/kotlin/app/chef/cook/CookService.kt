package app.chef.cook

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.chef.engine.Cook
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Runs while cooking: keeps the live countdown up to date and does the talking. */
class CookService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val alerts = Channel<Pair<String, Boolean>>(Channel.UNLIMITED)
    private lateinit var voice: Voice
    private lateinit var wakeLock: PowerManager.WakeLock

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        voice = Voice(this)
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "chef:alert")
        scope.launch { for (line in kitchen.lines) alerts.send(line to false) }
        scope.launch { for ((words, loud) in alerts) voice.alert(words, loud) }
        scope.launch {
            kitchen.session.collectLatest { session ->
                Notifications.showRinging(this@CookService)
                val complete = session != null && Cook(kitchen.recipe(session)).isComplete(session)
                if (complete) delay(LAST_WORDS_MS)
                if (session == null || complete) {
                    ServiceCompat.stopForeground(this@CookService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@collectLatest
                }
                while (true) {
                    getSystemService(NotificationManager::class.java)
                        .notify(Notifications.ONGOING_ID, Notifications.ongoing(this@CookService, session))
                    // The countdown ticks by itself; this only moves on to the next timer.
                    val now = kitchen.clock()
                    val next = Cook(kitchen.recipe(session)).events(session, now).firstOrNull() ?: break
                    delay(next.at - now + 500)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED else 0
        ServiceCompat.startForeground(
            this, Notifications.ONGOING_ID, Notifications.ongoing(this, kitchen.session.value), type,
        )
        intent?.getStringExtra(WORDS)?.let { words ->
            wakeLock.acquire(ALERT_AWAKE_MS)
            alerts.trySend(words to intent.getBooleanExtra(LOUD, false))
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        voice.close()
        if (wakeLock.isHeld) wakeLock.release()
        super.onDestroy()
    }

    companion object {
        private const val WORDS = "words"
        private const val LOUD = "loud"
        private const val ALERT_AWAKE_MS = 30_000L
        private const val LAST_WORDS_MS = 8_000L

        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, CookService::class.java))

        fun alert(context: Context, words: String, loud: Boolean) {
            val intent = Intent(context, CookService::class.java).putExtra(WORDS, words).putExtra(LOUD, loud)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: IllegalStateException) {
                // The notification still shows and vibrates.
                Log.e("Chef", "Could not start the voice", e)
            }
        }
    }
}
