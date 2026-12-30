package app.chef.cook

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.chef.engine.Cook
import app.chef.engine.CookSession
import app.chef.engine.Step

object Notifications {
    const val ONGOING_ID = 1
    private const val ONGOING = "cooking"
    private const val ALERTS = "alerts"
    private const val RINGING_TAG = "ringing"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(ONGOING, "Cooking now", NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(ALERTS, "Timers", NotificationManager.IMPORTANCE_HIGH).apply {
                    // CookService plays the alarm sound and speaks.
                    setSound(null, null)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 500, 250, 500)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                },
            ),
        )
    }

    fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
    )

    /** The live countdown. On Android 16+ it can also show as a chip in the status bar. */
    fun ongoing(context: Context, session: CookSession?): Notification {
        val builder = NotificationCompat.Builder(context, ONGOING)
            .setSmallIcon(R.drawable.ic_pot)
            .setContentIntent(openApp(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setRequestPromotedOngoing(true)
        if (session == null) return builder.setContentTitle("Cooking").build()

        val recipe = context.kitchen.recipe(session)
        val g = Cook(recipe).guidance(session, context.kitchen.clock())
        val doing = g.current ?: g.readyToStart
        val timer = g.timers.firstOrNull()
        builder.setContentTitle(timer?.title ?: recipe.title)
        val text = doing?.say ?: g.upNext?.let { "Next: ${it.step.title}" } ?: recipe.title
        builder.setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
        if (timer != null) {
            builder.setWhen(session.state(timer.id).endsAt!!).setShowWhen(true)
                .setUsesChronometer(true).setChronometerCountDown(true)
        }
        return builder.build()
    }

    /** Shows one alert per timer that has ended, and clears the ones that were answered. */
    fun showRinging(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val session = context.kitchen.session.value
        val ringing = session
            ?.let { Cook(context.kitchen.recipe(it)).guidance(it, context.kitchen.clock() + Cook.EARLY_MS).ringing }
            .orEmpty()
        val recipeSteps = session?.let { context.kitchen.recipe(it).steps }.orEmpty()
        manager.activeNotifications
            .filter { n -> n.tag == RINGING_TAG && ringing.none { recipeSteps.indexOf(it) == n.id } }
            .forEach { manager.cancel(it.tag, it.id) }
        ringing.forEach { step ->
            val id = recipeSteps.indexOf(step)
            manager.notify(RINGING_TAG, id, ringing(context, step, id))
        }
    }

    private fun ringing(context: Context, step: Step, id: Int): Notification {
        fun action(name: String, code: Int) = PendingIntent.getBroadcast(
            context, code,
            Intent(context, ActionReceiver::class.java).setAction(name)
                .putExtra(Alarms.STEP, step.id).putExtra(ActionReceiver.SECONDS, step.moreSeconds),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = listOfNotNull(step.onDone, step.doneWhen?.let { "Check: $it" }).joinToString(" ").ifEmpty { "Time is up." }
        return NotificationCompat.Builder(context, ALERTS)
            .setSmallIcon(R.drawable.ic_pot)
            .setContentTitle("${step.title}: time is up")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp(context))
            // On a locked phone this opens the app; on an unlocked one it stays a banner.
            .setFullScreenIntent(openApp(context), true)
            .setOngoing(true)
            .addAction(0, "Done", action(ActionReceiver.DONE, id * 2))
            .addAction(0, "${Cook.spokenDuration(step.moreSeconds.toLong())} more", action(ActionReceiver.MORE, id * 2 + 1))
            .build()
    }
}
