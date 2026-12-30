package app.chef.engine

data class Food(val name: String, val group: String, /** Cheap, and sold in nearly every shop. */ val basic: Boolean = false)

/** What a photo seems to show. The cook gets the last word on both. */
data class Sighting(val sure: Set<String>, val unsure: Set<String>)

/** The list of foods the app knows, and the way from loose words to an entry on it. */
object Foods {
    private const val AT_HOME = "Always at home"
    private const val IGNORED = "Not ingredients"

    /** Known wordings, each as single words in the singular, with the food they mean. Null: not an ingredient. */
    private val wordings = mutableMapOf<List<String>, String?>()

    val all: List<Food> = buildList {
        var group = ""
        for (line in Foods::class.java.getResourceAsStream("/foods.txt")!!.bufferedReader().readLines()) {
            if (line.isBlank() || line.startsWith("#")) continue
            if (line.startsWith("[")) { group = line.trim('[', ']'); continue }
            val entry = line.substringBefore(":").trim()
            val name = entry.removeSuffix("*")
            val others = line.substringAfter(":", "").split(",").filter { it.isNotBlank() }
            val food = name.takeIf { group != IGNORED }
            for (w in others + listOfNotNull(food)) {
                val key = words(w)
                check(wordings.getOrDefault(key, food) == food) { "foods.txt has '$w' for two foods" }
                wordings[key] = food
            }
            if (food != null) add(Food(food, group, basic = entry.endsWith("*")))
        }
    }

    val names: Set<String> = all.map { it.name }.toSet()

    /** Salt, oil and the like: never asked about and never on the shopping list. */
    val atHome: Set<String> = all.filter { it.group == AT_HOME }.map { it.name }.toSet()

    /** What Chef may send the cook out to buy. */
    val basics: Set<String> = all.filter { it.basic }.map { it.name }.toSet()

    /** Foods the cook can pick from, in the order of the list. */
    val pickable: List<Food> = all.filter { it.group != AT_HOME }

    fun search(text: String): List<Food> {
        val typed = words(text).joinToString(" ")
        if (typed.isEmpty()) return emptyList()
        val hits = wordings.entries.filter { (w, _) -> (" " + w.joinToString(" ")).contains(" $typed") }.mapNotNull { it.value }.toSet()
        // Names that start with what was typed come first.
        return pickable.filter { it.name in hits }.sortedBy { !it.name.startsWith(text.trim().lowercase()) }
    }

    /** Reads a model's free-form answer. Anything not on the list is dropped. */
    fun read(answer: String): Sighting {
        val sure = linkedSetOf<String>()
        val unsure = linkedSetOf<String>()
        for (line in answer.lines()) {
            if (isRemark(line)) continue
            var guess = false
            for (part in line.split(Regex("""[,;:()/]|\band\b|\bor\b|\bwith\b"""))) {
                if (GUESS.containsMatchIn(part)) guess = true
                find(part)?.let { (if (guess) unsure else sure) += it }
            }
        }
        return Sighting(sure - atHome, unsure - sure - atHome)
    }

    /** True if an instruction speaks of this ingredient, by name or as part of "the vegetables". */
    fun names(say: String, ingredient: Ingredient): Boolean {
        val said = words(say)
        val food = all.first { it.name == ingredient.uses.first() }
        val known = wordings.entries.filter { it.value in ingredient.uses }.map { it.key }
        // "chopped tomatoes" are just "tomatoes" in an instruction.
        val short = listOf(words(food.name).takeLast(1)).filter { food.name != "coconut milk" }
        return (known + short).any { w -> said.windowed(w.size).any { it == w } } ||
            (food.group == "Vegetables" && "vegetable" in said) || (food.group == "Herbs" && "herb" in said)
    }

    /** True once the list is over and the model goes on to describe the scene. What follows only repeats or guesses. */
    fun isListOver(answer: String): Boolean {
        val lines = answer.lines().dropWhile { !LIST_ITEM.containsMatchIn(it) }
        return lines.drop(1).any(::isRemark)
    }

    private fun isRemark(line: String) = REMARK.containsMatchIn(line)

    /** The food a phrase is about. In "orange bell pepper" that's the last one named. */
    private fun find(phrase: String): String? {
        val w = words(phrase)
        for (end in w.size downTo 1) for (start in 0 until end) {
            val key = w.subList(start, end)
            if (key in wordings) return wordings[key]
        }
        return null
    }

    private fun words(text: String): List<String> =
        text.lowercase().split(Regex("[^a-zé-]+")).filter { it.isNotEmpty() }.map(::singular)

    private fun singular(w: String) = when {
        w.length < 4 || w.endsWith("ss") || w == "hummus" || w == "asparagus" || w == "molasses" -> w
        w.endsWith("ies") -> w.dropLast(3) + "y"
        w.endsWith("oes") || w.endsWith("shes") || w.endsWith("ches") -> w.dropLast(2)
        w.endsWith("s") -> w.dropLast(1)
        else -> w
    }

    private val LIST_ITEM = Regex("""^\s*(\d+[.)]|[-*•])\s""")
    private val REMARK = Regex("""^\s*(The|These|This|Here|Overall|It|They)\b""")
    private val GUESS = Regex("""\b(possibly|maybe|perhaps|might|may|could|likely|looks like|appears|seems|probably|unidentified)\b""", RegexOption.IGNORE_CASE)
}
