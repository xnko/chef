package app.chef.engine

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val T0 = 1_800_000_000_000L
private const val MIN = 60_000L

class CookTest {
    private val chicken = RecipeBook.find("chicken-rice")!!
    private val pasta = RecipeBook.find("tomato-pasta")!!

    private fun recipe(vararg steps: Step) = Recipe("r", "R", "", 1, emptyList(), steps.toList())
    private fun wait(id: String, sec: Int, vararg after: String) =
        Step(id, id, "Wait $id.", sec, handsOn = false, timer = true, after = after.toList())
    private fun act(id: String, sec: Int, vararg after: String, timer: Boolean = false, anytime: Boolean = false) =
        Step(id, id, "Do $id.", sec, timer = timer, after = after.toList(), anytime = anytime)

    @Test fun `every recipe is well formed`() {
        assertEquals(RecipeBook.all.size, RecipeBook.all.map { it.id }.toSet().size)
        RecipeBook.all.forEach { assertEquals(emptyList(), it.problems(), it.id) }
    }

    @Test fun `plans respect order and never need two pairs of hands`() {
        for (r in RecipeBook.all) {
            val plan = Planner.plan(r, null, T0)
            assertTrue(plan.steps.all { it.startAt >= T0 }, r.id)
            for (p in plan.steps) p.step.after.forEach { dep ->
                assertTrue(plan.of(dep)!!.endAt <= p.startAt, "${r.id}: ${p.step.id} starts before $dep ends")
            }
            val handsOn = plan.steps.filter { it.step.handsOn }
            handsOn.zipWithNext { a, b -> assertTrue(a.endAt <= b.startAt, "${r.id}: ${a.step.id} overlaps ${b.step.id}") }
            assertEquals(plan.finishAt, plan.steps.maxOf { it.endAt }, r.id)
        }
    }

    @Test fun `side dishes are timed to finish with the main`() {
        val plan = Planner.plan(chicken, null, T0)
        val serve = plan.of("serve")!!.startAt
        for (id in listOf("rest", "rice-rest", "beans")) {
            assertTrue(serve - plan.of(id)!!.endAt <= 8 * MIN, "$id is ready too early")
        }
        assertTrue(plan.of("rice-on")!!.startAt > plan.of("chicken-in")!!.startAt)
    }

    @Test fun `every recipe can be cooked start to finish`() {
        for (r in RecipeBook.all) {
            val cook = Cook(r)
            var now = T0
            var s = cook.begin(r.servings, now)
            val finishEstimate = cook.guidance(s, now).finishAt
            var turns = 0
            while (!cook.isComplete(s)) {
                assertTrue(turns++ < 200, "${r.id} got stuck")
                val g = cook.guidance(s, now)
                s = when {
                    g.ringing.isNotEmpty() -> cook.finish(s, g.ringing.first().id, now)
                    g.readyToStart != null -> cook.start(s, g.readyToStart.id, now)
                    g.current != null && !g.current.timer -> {
                        val end = s.state(g.current.id).startedAt!! + g.current.seconds * 1000L
                        val timer = g.timers.firstOrNull()?.let { s.state(it.id).endsAt!! }
                        if (timer != null && timer < end) { now = timer; s } else { now = maxOf(now, end); cook.finish(s, g.current.id, now) }
                    }
                    else -> { now = assertNotNull(cook.events(s, now).firstOrNull(), "${r.id} went silent").at; cook.advance(s, now) }
                }
            }
            val late = (now - finishEstimate) / MIN
            assertTrue(late in -3..5, "${r.id} finished $late min off its estimate")
        }
    }

    @Test fun `waiting steps start by themselves and prep fills the gap`() {
        val cook = Cook(chicken)
        var s = cook.begin(4, T0)
        assertEquals("oven", cook.guidance(s, T0).current?.id)
        s = cook.finish(s, "oven", T0 + 30_000)
        assertTrue(s.isRunning("preheat"))
        assertEquals("season", cook.guidance(s, T0 + 30_000).current?.id)
    }

    @Test fun `several timers run at once and ring in order`() {
        val cook = Cook(recipe(act("a", 10), wait("long", 600, "a"), wait("short", 300, "a"), act("end", 10, "long", "short")))
        val s = cook.finish(cook.begin(1, T0), "a", T0)
        assertEquals(listOf("short", "long"), cook.guidance(s, T0).timers.map { it.id })
        val g = cook.guidance(s, T0 + 11 * MIN)
        assertEquals(listOf("short", "long"), g.ringing.map { it.id })
        assertNull(g.current)
        assertNull(g.readyToStart)
    }

    @Test fun `a timer warns, rings, then repeats until answered`() {
        val cook = Cook(recipe(wait("rice", 600), act("serve", 60, "rice")))
        var s = cook.begin(1, T0)
        assertEquals(listOf(EventKind.WARN to T0 + 8 * MIN, EventKind.TIME_UP to T0 + 10 * MIN), cook.events(s, T0).map { it.kind to it.at })
        val rang = T0 + 10 * MIN
        assertEquals(listOf(EventKind.REPEAT to rang + 30_000), cook.events(s, rang).map { it.kind to it.at })
        assertEquals(rang + 60_000, cook.events(s, rang + 30_000).single().at)
        assertTrue(cook.events(s, rang + 60 * MIN).isEmpty(), "gives up eventually")
        s = cook.finish(s, "rice", rang + 45_000)
        assertTrue(cook.events(s, rang + 45_000).isEmpty())
        assertNull(cook.words(s, EventKind.REPEAT, "rice", rang + 60_000), "a stale alarm stays quiet")
        assertEquals("serve", cook.guidance(s, rang + 45_000).current?.id)
    }

    @Test fun `not yet adds time from now and moves the finish`() {
        val cook = Cook(recipe(wait("rice", 600), act("serve", 60, "rice")))
        val s = cook.begin(1, T0)
        val late = T0 + 11 * MIN
        val more = cook.addTime(s, "rice", 120, late)
        assertEquals(late + 2 * MIN, more.state("rice").endsAt)
        assertFalse(more.isRinging("rice", late))
        assertEquals(late + 3 * MIN, cook.guidance(more, late).finishAt)
    }

    @Test fun `an early alarm still counts but a rescheduled one does not`() {
        val cook = Cook(recipe(wait("rice", 600)))
        val s = cook.begin(1, T0)
        assertNotNull(cook.words(s, EventKind.TIME_UP, "rice", T0 + 10 * MIN - 1_000))
        val more = cook.addTime(s, "rice", 300, T0 + 9 * MIN)
        assertNull(cook.words(more, EventKind.TIME_UP, "rice", T0 + 10 * MIN))
    }

    @Test fun `it tells the cook when to begin the next dish`() {
        val cook = Cook(recipe(act("a", 60), wait("roast", 1800, "a"), act("beans", 300), act("serve", 60, "roast", "beans")))
        val now = T0 + MIN
        val s = cook.finish(cook.begin(1, T0), "a", now)
        val next = assertNotNull(cook.guidance(s, now).upNext)
        assertEquals("beans", next.step.id)
        assertEquals(now + 25 * MIN, next.startAt)
        val event = cook.events(s, now).first()
        assertEquals(EventKind.START_NEXT, event.kind)
        assertEquals("beans", cook.guidance(cook.advance(s, event.at), event.at).current?.id)
        assertContains(cook.announcement(null, s, now)!!, "25 minutes free")
    }

    @Test fun `running late replans the rest`() {
        val cook = Cook(pasta)
        val s = cook.begin(2, T0)
        val first = cook.guidance(s, T0).finishAt
        assertTrue(cook.guidance(s, T0 + 15 * MIN).finishAt > first)
    }

    @Test fun `timed hands-on steps wait for the cook to say go`() {
        val cook = Cook(RecipeBook.find("omelette")!!)
        var s = cook.begin(1, T0)
        s = cook.finish(s, "beat", T0 + MIN)
        s = cook.finish(s, "butter", T0 + 2 * MIN)
        assertEquals("set", cook.guidance(s, T0 + 2 * MIN).readyToStart?.id)
        s = cook.start(s, "set", T0 + 3 * MIN)
        assertEquals(T0 + 3 * MIN + 90_000, s.state("set").endsAt)
    }

    @Test fun `actions out of turn change nothing`() {
        val cook = Cook(pasta)
        val s = cook.begin(2, T0)
        assertEquals(s, cook.finish(s, "toss", T0))
        assertEquals(s, cook.start(s, "pasta-in", T0))
        assertEquals(s, cook.addTime(s, "simmer", 60, T0))
    }

    @Test fun `announcements name the timer and the next step`() {
        val cook = Cook(chicken)
        val before = cook.begin(4, T0)
        val after = cook.finish(before, "oven", T0 + 30_000)
        val said = cook.announcement(before, after, T0 + 30_000)!!
        assertContains(said, "timer for 12 minutes")
        assertContains(said, "Pat the chicken dry")
        assertNull(cook.announcement(after, after, T0 + 40_000))
    }

    @Test fun `durations are spoken naturally`() {
        assertEquals("45 seconds", Cook.spokenDuration(45))
        assertEquals("1 minute", Cook.spokenDuration(60))
        assertEquals("1 minute 30 seconds", Cook.spokenDuration(90))
        assertEquals("12 minutes", Cook.spokenDuration(720))
        assertEquals("35 minutes", Cook.spokenDuration(2_101))
    }

    @Test fun `a session survives being saved`() {
        val s = Cook(chicken).let { it.finish(it.begin(4, T0), "oven", T0 + 1) }
        assertEquals(s, Json.decodeFromString<CookSession>(Json.encodeToString(CookSession.serializer(), s)))
    }

    @Test fun `every ingredient is used in a step`() {
        for (r in RecipeBook.all) {
            val used = r.steps.flatMap { r.neededFor(it) + r.neededAfter(it) }
            val forgotten = r.ingredients.filter { it.uses.none { u -> u in Foods.atHome } && it !in used }
            assertEquals(emptyList<String>(), forgotten.map { it.name }, r.title)
        }
    }

    @Test fun `a step asks only for what is new`() {
        val r = RecipeBook.find("tomato-pasta")!!
        assertEquals(listOf("garlic cloves"), r.neededFor(r.step("slice")).map { it.name })
        assertEquals(listOf("olive oil"), r.neededFor(r.step("fry")).map { it.name })
        assertEquals(listOf("spaghetti"), r.neededFor(r.step("pasta-in")).map { it.name })
        val omelette = RecipeBook.find("omelette")!!
        assertEquals(listOf("cheddar"), omelette.neededAfter(omelette.step("set")).map { it.name })
    }
}
