package app.chef.cook

import android.content.Context
import android.util.Log
import app.chef.engine.Cook
import app.chef.engine.CookSession
import app.chef.engine.EventKind
import app.chef.engine.Recipe
import app.chef.engine.RecipeBook
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption

/**
 * Holds the one cooking session. Every change is saved and turned into alarms before anything
 * else happens, so closing the app or restarting the phone never loses a timer.
 */
class Kitchen(private val context: Context, val clock: () -> Long = System::currentTimeMillis) {
    private val file = File(context.filesDir, "session.json")
    private val alarms = Alarms(context)
    private val _session = MutableStateFlow(load())
    private var previous: CookSession? = null

    val session: StateFlow<CookSession?> = _session.asStateFlow()

    /** Lines for [CookService] to say out loud. */
    val lines = Channel<String>(Channel.UNLIMITED)

    fun recipe(session: CookSession): Recipe = RecipeBook.find(session.recipeId)!!

    @Synchronized
    fun begin(recipe: Recipe, servings: Int) {
        clearLines()
        previous = null
        val now = clock()
        val cook = Cook(recipe)
        val session = cook.begin(servings, now)
        cook.announcement(null, session, now)?.let { lines.trySend(it) }
        set(session, now)
    }

    fun start(stepId: String) = change { cook, s, now -> cook.start(s, stepId, now) }
    fun finish(stepId: String) = change { cook, s, now -> cook.finish(s, stepId, now) }
    fun addTime(stepId: String, seconds: Int) = change { cook, s, now -> cook.addTime(s, stepId, seconds, now) }

    /** Takes back the last tap. */
    @Synchronized
    fun undo() {
        val back = previous ?: return
        previous = null
        set(back, clock())
    }

    @Synchronized
    fun canUndo() = previous != null

    @Synchronized
    fun stop() {
        previous = null
        clearLines()
        _session.value = null
        file.delete()
        alarms.schedule(emptyList())
    }

    private fun clearLines() {
        do { val line = lines.tryReceive() } while (line.isSuccess)
    }

    /** Says the current instruction again. */
    fun repeat() {
        val s = session.value ?: return
        val g = Cook(recipe(s)).guidance(s, clock())
        val step = g.ringing.firstOrNull() ?: g.current ?: g.readyToStart
        lines.trySend(step?.say ?: g.upNext?.let { "Coming up: ${it.step.title}." } ?: "Nothing to do right now.")
    }

    /** Handles an alarm. Returns what to say, or null if the cook already dealt with it. */
    @Synchronized
    fun onEvent(kind: EventKind, stepId: String): String? {
        val s = _session.value ?: return null
        val now = clock()
        val cook = Cook(recipe(s))
        val words = cook.words(s, kind, stepId, now)
        val next = if (kind == EventKind.START_NEXT) cook.advance(s, now) else s
        if (next != s) set(next, now) else alarms.schedule(cook.events(s, now))
        return words
    }

    /** Sets the alarms again, after a restart or a clock change. */
    @Synchronized
    fun restoreAlarms() {
        val s = _session.value ?: return
        alarms.schedule(Cook(recipe(s)).events(s, clock()))
    }

    @Synchronized
    private fun change(action: (Cook, CookSession, Long) -> CookSession) {
        val before = _session.value ?: return
        val now = clock()
        val cook = Cook(recipe(before))
        val after = action(cook, before, now)
        if (after == before) return
        previous = before
        set(after, now)
        cook.announcement(before, after, now)?.let { lines.trySend(it) }
    }

    private fun set(session: CookSession, now: Long) {
        try {
            save(session)
        } catch (e: java.io.IOException) {
            Log.e("Chef", "Could not save the session", e)
        }
        alarms.schedule(Cook(recipe(session)).events(session, now))
        _session.value = session
    }

    /** Writes a new file, then swaps it in, so a crash halfway leaves the old session intact. */
    private fun save(session: CookSession) {
        val fresh = File(file.path + ".new")
        fresh.outputStream().use {
            it.write(Json.encodeToString(CookSession.serializer(), session).toByteArray())
            it.fd.sync()
        }
        Files.move(fresh.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }

    private fun load(): CookSession? = try {
        Json.decodeFromString<CookSession>(Files.readAllBytes(file.toPath()).decodeToString())
            .takeIf { RecipeBook.find(it.recipeId) != null && clock() - it.startedAt < FORGET_AFTER_MS }
    } catch (_: NoSuchFileException) {
        null
    } catch (e: Exception) {
        Log.w("Chef", "Ignoring an unreadable session", e)
        null
    }

    private companion object {
        const val FORGET_AFTER_MS = 12 * 60 * 60_000L
    }
}
