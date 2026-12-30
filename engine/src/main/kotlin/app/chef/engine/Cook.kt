package app.chef.engine

enum class EventKind { WARN, TIME_UP, REPEAT, START_NEXT }

/** Something the companion must say at a given moment, even if the app is closed. */
data class CookEvent(val at: Long, val kind: EventKind, val stepId: String)

/** What the cook should know right now. */
data class Guidance(
    /** Timers that have ended and need an answer. */
    val ringing: List<Step>,
    /** The hands-on step in progress. */
    val current: Step?,
    /** A timed hands-on step to begin now. It waits for the cook because its timing matters. */
    val readyToStart: Step?,
    /** What comes next and when, if nothing is needed right now. */
    val upNext: PlannedStep?,
    /** Timers still counting down, soonest first. */
    val timers: List<Step>,
    val finishAt: Long,
    val complete: Boolean,
)

/** The rules of a cooking session. Pure: every change returns a new session. */
class Cook(val recipe: Recipe) {

    fun begin(servings: Int, now: Long): CookSession =
        advance(startWaiting(CookSession(recipe.id, servings, now), now), now)

    /** Starts a step, and its timer if it has one. */
    fun start(session: CookSession, stepId: String, now: Long): CookSession {
        val step = recipe.step(stepId)
        if (session.state(stepId).status != Status.PENDING || !isReady(session, step)) return session
        val ends = if (step.timer) now + step.seconds * 1000L else null
        return session.with(stepId, StepState(Status.RUNNING, now, ends))
    }

    /** Marks a step done, starts anything that was waiting on it, and moves to the next step. */
    fun finish(session: CookSession, stepId: String, now: Long): CookSession {
        if (!session.isRunning(stepId)) return session
        val done = session.with(stepId, session.state(stepId).copy(status = Status.DONE))
        return advance(startWaiting(done, now), now)
    }

    /** "Not yet": gives a timer more time, counted from now if it has already ended. */
    fun addTime(session: CookSession, stepId: String, seconds: Int, now: Long): CookSession {
        val state = session.state(stepId)
        val ends = state.endsAt ?: return session
        if (state.status != Status.RUNNING) return session
        return session.with(stepId, state.copy(endsAt = maxOf(ends, now) + seconds * 1000L))
    }

    /** Begins the next untimed step if it is time for it and the cook is free. */
    fun advance(session: CookSession, now: Long): CookSession {
        if (handsOnStep(session) != null) return session
        val next = nextStep(session, now)?.takeIf { it.isDue(now) }?.step ?: return session
        return if (next.timer) session else start(session, next.id, now)
    }

    fun guidance(session: CookSession, now: Long): Guidance {
        val current = handsOnStep(session)
        val next = if (current == null) nextStep(session, now) else null
        val due = next?.isDue(now) == true
        return Guidance(
            ringing = recipe.steps.filter { session.isRinging(it.id, now) }.sortedBy { session.state(it.id).endsAt },
            current = current,
            readyToStart = next?.step?.takeIf { due },
            upNext = next?.takeIf { !due },
            timers = recipe.steps
                .filter { session.isRunning(it.id) && (session.state(it.id).endsAt ?: 0L) > now }
                .sortedBy { session.state(it.id).endsAt },
            finishAt = Planner.plan(recipe, session, now).finishAt,
            complete = isComplete(session),
        )
    }

    fun isComplete(session: CookSession) = recipe.steps.all { session.isDone(it.id) }

    /** Everything still to be announced, soonest first. These become the phone's alarms. */
    fun events(session: CookSession, now: Long): List<CookEvent> = buildList {
        for (step in recipe.steps) {
            if (!session.isRunning(step.id)) continue
            val ends = session.state(step.id).endsAt ?: continue
            if (ends > now) {
                add(CookEvent(ends, EventKind.TIME_UP, step.id))
                val warnAt = ends - warningSeconds(step) * 1000L
                if (warningSeconds(step) > 0 && warnAt > now) add(CookEvent(warnAt, EventKind.WARN, step.id))
            } else {
                val round = (now - ends) / REPEAT_MS + 1
                if (round <= MAX_REPEATS) add(CookEvent(ends + round * REPEAT_MS, EventKind.REPEAT, step.id))
            }
        }
        if (handsOnStep(session) == null) {
            nextStep(session, now)?.takeIf { !it.isDue(now) }
                ?.let { add(CookEvent(it.startAt, EventKind.START_NEXT, it.step.id)) }
        }
    }.sortedBy { it.at }

    /** The words for an event, or null if the cook has already dealt with it. */
    fun words(session: CookSession, kind: EventKind, stepId: String, now: Long): String? {
        val step = recipe.steps.firstOrNull { it.id == stepId } ?: return null
        val ends = session.state(stepId).endsAt
        return when (kind) {
            EventKind.WARN ->
                if (session.isRunning(stepId) && ends != null && ends > now) {
                    "${step.title}: ${spokenDuration(((ends - now) + 999) / 1000)} left."
                } else null
            // Alarms may arrive a moment early, so allow a small margin.
            EventKind.TIME_UP, EventKind.REPEAT ->
                if (session.isRinging(stepId, now + EARLY_MS)) {
                    listOfNotNull("${step.title}: time is up.", step.onDone, step.doneWhen?.let { "Check: $it" })
                        .joinToString(" ")
                } else null
            EventKind.START_NEXT ->
                if (session.state(stepId).status == Status.PENDING && isReady(session, step)) "Next: ${step.say}" else null
        }
    }

    /** What to say after the cook does something: timers that started, then the next instruction. */
    fun announcement(before: CookSession?, after: CookSession, now: Long): String? {
        if (isComplete(after)) return "That's everything. Enjoy your meal!"
        val then = before?.let { guidance(it, now) }
        val g = guidance(after, now)
        val parts = buildList {
            recipe.steps
                .filter { !it.handsOn && after.isRunning(it.id) && before?.isRunning(it.id) != true }
                .forEach { add("${it.say} I've set a timer for ${spokenDuration(it.seconds.toLong())}.") }
            val step = g.current ?: g.readyToStart
            val previous = then?.let { it.current ?: it.readyToStart }
            if (step != null && step.id != previous?.id) {
                add(step.say)
            } else if (step == null && g.upNext != null && g.upNext.step.id != then?.upNext?.step?.id) {
                val wait = (g.upNext.startAt - now) / 1000
                add("You have ${spokenDuration(wait)} free. Then: ${g.upNext.step.title}.")
            }
        }
        return parts.joinToString(" ").ifEmpty { null }
    }

    private fun handsOnStep(session: CookSession) = recipe.steps.firstOrNull { it.handsOn && session.isRunning(it.id) }

    private fun isReady(session: CookSession, step: Step) = step.after.all { session.isDone(it) }

    /** The most urgent hands-on step that can begin. Prep that keeps fills any free time. */
    private fun nextStep(session: CookSession, now: Long): PlannedStep? {
        val ready = Planner.plan(recipe, session, now).steps.filter { it.step.handsOn && isReady(session, it.step) }
        val first = ready.firstOrNull() ?: return null
        if (first.isDue(now)) return first
        return ready.firstOrNull { it.step.anytime }?.copy(startAt = now) ?: first
    }

    private fun startWaiting(session: CookSession, now: Long): CookSession =
        recipe.steps.filter { !it.handsOn }.fold(session) { s, step -> start(s, step.id, now) }

    private fun PlannedStep.isDue(now: Long) = startAt <= now + DUE_MS

    private fun CookSession.with(stepId: String, state: StepState) = copy(states = states + (stepId to state))

    companion object {
        const val REPEAT_MS = 30_000L
        const val MAX_REPEATS = 30
        const val EARLY_MS = 1_500L
        private const val DUE_MS = 20_000L

        fun warningSeconds(step: Step): Int = when {
            step.seconds >= 480 -> 120
            step.seconds >= 180 -> 60
            else -> 0
        }

        fun spokenDuration(seconds: Long): String {
            val s = maxOf(0L, seconds)
            if (s < 60) return if (s == 1L) "1 second" else "$s seconds"
            val minutes = s / 60
            val rest = s % 60
            // Nobody needs the seconds on a long wait.
            if (minutes >= 5 || rest == 0L) {
                val rounded = (s + 30) / 60
                return if (rounded == 1L) "1 minute" else "$rounded minutes"
            }
            return "${if (minutes == 1L) "1 minute" else "$minutes minutes"} $rest seconds"
        }
    }
}
