package app.chef.engine

data class PlannedStep(val step: Step, val startAt: Long, val endAt: Long)

data class Plan(val finishAt: Long, val steps: List<PlannedStep>) {
    fun of(stepId: String): PlannedStep? = steps.firstOrNull { it.step.id == stepId }
}

/**
 * Works out when to start each remaining step so that everything is ready at the same time, with
 * one cook doing one hands-on step at a time.
 *
 * It plans backwards from the end of the meal, placing each step as late as it can go, then moves
 * the whole plan to the earliest finish that running steps allow. Calling it again after every
 * change is what makes the plan follow the cook.
 */
object Planner {
    fun plan(recipe: Recipe, session: CookSession?, now: Long): Plan {
        val state = { s: Step -> session?.state(s.id) ?: StepState() }
        val pending = recipe.steps.filter { state(it).status == Status.PENDING }
        val running = recipe.steps.filter { state(it).status == Status.RUNNING }
        val runningEnd = running.associate { s ->
            s.id to maxOf(now, state(s).endsAt ?: (state(s).startedAt!! + s.seconds * 1000L))
        }

        // Distances back from the end of the meal, in ms.
        val gapToFinish = mutableMapOf<String, Long>() // step end -> meal end
        val leadTime = mutableMapOf<String, Long>() // step start -> meal end
        val cookBusy = mutableListOf<LongRange>()
        val chainBefore = mutableMapOf<String, Long>()
        pending.forEach { s ->
            chainBefore[s.id] = s.seconds * 1000L + (s.after.mapNotNull { chainBefore[it] }.maxOrNull() ?: 0L)
        }

        val left = pending.toMutableList()
        while (left.isNotEmpty()) {
            val (step, gap) = left
                .filter { s -> left.none { s.id in it.after } }
                .map { s ->
                    val earliest = pending.filter { s.id in it.after }.maxOfOrNull { leadTime.getValue(it.id) } ?: 0L
                    s to if (s.handsOn) firstFreeSlot(cookBusy, earliest, s.seconds * 1000L) else earliest
                }
                .minWith(compareBy({ it.second }, { -chainBefore.getValue(it.first.id) }))
            left -= step
            gapToFinish[step.id] = gap
            leadTime[step.id] = gap + step.seconds * 1000L
            if (step.handsOn) cookBusy += gap until gap + step.seconds * 1000L
        }

        val cookFreeAt = running.filter { it.handsOn }.maxOfOrNull { runningEnd.getValue(it.id) } ?: now
        val finish = maxOf(
            runningEnd.values.maxOrNull() ?: now,
            pending.maxOfOrNull { s ->
                val ready = s.after.mapNotNull { runningEnd[it] }.maxOrNull() ?: now
                maxOf(ready, if (s.handsOn) cookFreeAt else now) + leadTime.getValue(s.id)
            } ?: now,
        )
        return Plan(
            finishAt = finish,
            steps = pending
                .map { PlannedStep(it, finish - leadTime.getValue(it.id), finish - gapToFinish.getValue(it.id)) }
                .sortedBy { it.startAt },
        )
    }

    private fun firstFreeSlot(busy: List<LongRange>, from: Long, length: Long): Long {
        var at = from
        for (slot in busy.sortedBy { it.first }) {
            if (at + length <= slot.first) break
            if (at <= slot.last) at = slot.last + 1
        }
        return at
    }
}
