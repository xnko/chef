package app.chef.engine

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Ingredient(
    val name: String,
    val amount: Double? = null,
    val unit: String? = null,
    val note: String? = null,
    /** Names from foods.txt. Any one of them will do, the first is what the recipe is written for. */
    val uses: List<String> = emptyList(),
    /** The dish works without it, so it is never a reason to go shopping. */
    val optional: Boolean = false,
    /** Several of [uses] can go in together, like the vegetables in a soup. */
    val mix: Boolean = false,
)

/**
 * One thing to do or wait for.
 *
 * [handsOn] steps need the cook, so only one runs at a time. The others (simmering, roasting) run
 * by themselves, start as soon as the steps in [after] are done, and always have a timer.
 */
@Serializable
data class Step(
    val id: String,
    /** Short name, used on timers: "Rice". */
    val title: String,
    /** The full instruction, shown and spoken. */
    val say: String,
    val seconds: Int,
    val handsOn: Boolean = true,
    /** Rings when [seconds] have passed. Without it, [seconds] is only an estimate for planning. */
    val timer: Boolean = false,
    val after: List<String> = emptyList(),
    /** Prep that can be done early without going cold or soggy. */
    val anytime: Boolean = false,
    /** What to look for when the timer ends: "The rice is tender." */
    val doneWhen: String? = null,
    /** Spoken when the timer ends: "Take the rice off the heat." */
    val onDone: String? = null,
    /** How much "needs more time" adds. */
    val moreSeconds: Int = 120,
)

@Serializable
data class Recipe(
    val id: String,
    val title: String,
    val summary: String,
    val servings: Int,
    val ingredients: List<Ingredient>,
    val steps: List<Step>,
) {
    fun step(id: String): Step = steps.first { it.id == id }

    /**
     * What to get out for a step: everything its instruction names for the first time. Later steps
     * work with what is already chopped or in the pan.
     */
    fun neededFor(step: Step): List<Ingredient> = firstUses[step.id to false].orEmpty()

    /** The same for what is said when the step's timer ends: "Scatter over the cheese." */
    fun neededAfter(step: Step): List<Ingredient> = firstUses[step.id to true].orEmpty()

    private val firstUses: Map<Pair<String, Boolean>, List<Ingredient>> by lazy {
        val said = steps.flatMap { s ->
            listOfNotNull(s.say.takeIf { s.handsOn }?.let { (s.id to false) to it }, s.onDone?.let { (s.id to true) to it })
        }
        // Salt and pepper have no amount and are never far away.
        ingredients.filter { it.amount != null || it.uses.none { u -> u in Foods.atHome } }
            .mapNotNull { i ->
                // The food the recipe is written for, before any stand-in: butter isn't the oil of an earlier step.
                val proper = i.copy(uses = i.uses.take(1))
                (said.firstOrNull { (_, text) -> Foods.names(text, proper) } ?: said.firstOrNull { (_, text) -> Foods.names(text, i) })?.let { it.first to i }
            }
            .groupBy({ it.first }, { it.second })
    }

    /** Returns what is wrong with the recipe, or an empty list. */
    fun problems(): List<String> = buildList {
        val ids = steps.map { it.id }
        if (steps.isEmpty()) add("no steps")
        ingredients.forEach { i ->
            if (i.uses.isEmpty()) add("${i.name}: doesn't say which food it is")
            i.uses.filter { it !in Foods.names }.forEach { add("${i.name}: '$it' is not in foods.txt") }
        }
        if (ids.toSet().size != ids.size) add("duplicate step ids")
        steps.forEachIndexed { i, s ->
            if (s.seconds <= 0) add("${s.id}: needs a duration")
            if (!s.handsOn && !s.timer) add("${s.id}: a waiting step needs a timer")
            // Steps are listed after the ones they depend on, which also rules out cycles.
            s.after.filter { it !in ids.take(i) }.forEach { add("${s.id}: '$it' is not an earlier step") }
        }
    }
}

object RecipeBook {
    private val json = Json { ignoreUnknownKeys = true }

    val all: List<Recipe> by lazy {
        val text = RecipeBook::class.java.getResourceAsStream("/recipes.json")!!
            .bufferedReader().use { it.readText() }
        json.decodeFromString<List<Recipe>>(text)
    }

    fun find(id: String): Recipe? = all.firstOrNull { it.id == id }
}
