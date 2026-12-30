package app.chef.cook

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import app.chef.engine.EventKind
import app.chef.engine.RecipeBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowTextToSpeech
import android.speech.tts.TextToSpeech
import org.robolectric.Robolectric

/** Checks that timers become system alarms and still work after the app is closed. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CompanionTest {
    private var now = 1_800_000_000_000L
    private val app: Application = RuntimeEnvironment.getApplication()
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val notifications = app.getSystemService(NotificationManager::class.java)
    private val recipe = RecipeBook.find("chicken-rice")!!
    private lateinit var kitchen: Kitchen

    @Before fun setUp() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        restartApp()
    }

    private fun restartApp() {
        kitchen = Kitchen(app) { now }
        (app as ChefApp).kitchen = kitchen
    }

    private fun startOven() {
        kitchen.begin(recipe, 4)
        kitchen.finish("oven")
    }

    private fun ring(kind: EventKind, step: String) = AlarmReceiver().onReceive(
        app, Intent(app, AlarmReceiver::class.java).putExtra(Alarms.KIND, kind.name).putExtra(Alarms.STEP, step),
    )

    private fun ringing() = notifications.activeNotifications.filter { it.tag == "ringing" }

    @Test fun `a timer is set as a real alarm clock`() {
        startOven()
        val times = alarms.scheduledAlarms.map { it.alarmClockInfo?.triggerTime }
        assertTrue("$times", times.contains(now + 12 * 60_000) && times.contains(now + 10 * 60_000))
        assertFalse(times.contains(null))
    }

    @Test fun `closing the app keeps the session and its timers`() {
        startOven()
        val before = kitchen.session.value
        now += 5 * 60_000
        restartApp()
        assertEquals(before, kitchen.session.value)
        alarms.scheduledAlarms.toList().forEach { app.getSystemService(AlarmManager::class.java).cancel(it.operation!!) }
        assertTrue(alarms.scheduledAlarms.isEmpty())
        RestoreReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(alarms.scheduledAlarms.any { it.alarmClockInfo?.triggerTime == before!!.state("preheat").endsAt })
    }

    @Test fun `time up shows an alert, starts the voice and schedules a repeat`() {
        startOven()
        now += 12 * 60_000
        ring(EventKind.TIME_UP, "preheat")
        assertEquals(1, ringing().size)
        assertNotNull("lights up a locked phone", ringing().single().notification.fullScreenIntent)
        assertEquals("Check: The oven is up to temperature.", ringing().single().notification.extras.getString("android.text"))
        var service: Intent? = shadowOf(app).nextStartedService
        assertNotNull(service)
        assertTrue(service!!.getStringExtra("words")!!.startsWith("Oven: time is up."))
        assertTrue(alarms.scheduledAlarms.any { it.alarmClockInfo?.triggerTime == now + 30_000 })

        // "Done" on the notification clears it and stops the repeats.
        ActionReceiver().onReceive(app, Intent(ActionReceiver.DONE).putExtra(Alarms.STEP, "preheat"))
        assertTrue(ringing().isEmpty())
        assertTrue(kitchen.session.value!!.isDone("preheat"))
        ring(EventKind.REPEAT, "preheat")
        service = shadowOf(app).nextStartedService
        assertNull("a stale alarm must stay quiet", service)
    }

    @Test fun `more time from the notification resets the alarm`() {
        startOven()
        now += 13 * 60_000
        ring(EventKind.TIME_UP, "preheat")
        ActionReceiver().onReceive(app, Intent(ActionReceiver.MORE).putExtra(Alarms.STEP, "preheat").putExtra(ActionReceiver.SECONDS, 120))
        assertTrue(ringing().isEmpty())
        assertTrue(alarms.scheduledAlarms.any { it.alarmClockInfo?.triggerTime == now + 120_000 })
    }

    @Test fun `timers are still set if exact alarms are turned off`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        startOven()
        assertTrue(alarms.scheduledAlarms.isNotEmpty())
    }

    @Test fun `the service shows the countdown and speaks, even without an alarm sound`() {
        startOven()
        val alert = Intent(app, CookService::class.java).putExtra("words", "Oven: time is up.").putExtra("loud", true)
        val service = Robolectric.buildService(CookService::class.java, alert).create().startCommand(0, 1)
        val shown = shadowOf(service.get()).lastForegroundNotification
        assertEquals("Oven", shown.extras.getString("android.title"))
        assertEquals(kitchen.session.value!!.state("preheat").endsAt, shown.`when`)

        val tts = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
        tts.onInitListener.onInit(TextToSpeech.SUCCESS)
        ShadowLooper.idleMainLooper(120, java.util.concurrent.TimeUnit.SECONDS)
        assertTrue("${tts.spokenTextList}", tts.spokenTextList.contains("Oven: time is up."))
        assertTrue(tts.spokenTextList.any { it.contains("Pat the chicken dry") })

        kitchen.stop()
        ShadowLooper.idleMainLooper()
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        service.destroy()
    }

    @Test fun `undo brings back the last step and stop clears everything`() {
        startOven()
        kitchen.undo()
        assertTrue(kitchen.session.value!!.isRunning("oven"))
        assertFalse(kitchen.canUndo())
        kitchen.stop()
        assertTrue(alarms.scheduledAlarms.isEmpty())
        restartApp()
        assertNull(kitchen.session.value)
    }

    @Test fun `yesterday's session is forgotten`() {
        startOven()
        now += 13 * 60 * 60_000
        restartApp()
        assertNull(kitchen.session.value)
    }

    @Test fun `the app cannot go online`() {
        val info = app.packageManager.getPackageInfo(app.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
        assertFalse(info.requestedPermissions!!.contains("android.permission.INTERNET"))
    }

    @Test fun `quantities scale to something you can measure`() {
        val pasta = recipe.ingredients
        assertEquals("8", pasta[0].quantity(1.0))
        assertEquals("150 g", pasta[1].quantity(0.5))
        assertEquals("½ tsp", pasta[6].quantity(0.25))
        assertEquals("", pasta[7].quantity(2.0))
    }
}
