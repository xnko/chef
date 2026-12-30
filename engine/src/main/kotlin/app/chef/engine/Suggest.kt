package app.chef.engine

/** A recipe seen from the cook's kitchen. */
data class Dish(
    val recipe: Recipe,
    /** What has to be bought. */
    val missing: List<Ingredient>,
    /** How many of the cook's own foods it uses. */
    val uses: Int,
)

/** What to offer. Dishes that need anything else stay in the recipe list. */
data class Ideas(
    /** Nothing to buy. */
    val ready: List<Dish>,
    /** One or two basics to buy, or the shortest list of basics if nothing else works. */
    val small: List<Dish>,
)

object Suggest {
    /** More than this isn't a small shop any more. */
    const val SMALL_SHOP = 2

    /** The food the cook would use for this ingredient, or null if there is none. */
    fun match(ingredient: Ingredient, have: Set<String>): String? = matches(ingredient, have).firstOrNull()

    /** Everything the cook has that would do for this ingredient, best first. */
    fun matches(ingredient: Ingredient, have: Set<String>): List<String> = ingredient.uses.filter { it in have || it in Foods.atHome }

    /** What to put on the shopping list, by its plain name: a basic if one will do. Any cheese is fine for "cheddar". */
    fun toBuy(ingredient: Ingredient): String = ingredient.uses.firstOrNull { it in Foods.basics } ?: ingredient.uses.first()

    /** The ingredient as this cook will use it: their mushrooms for "vegetables", oil for butter. */
    fun inKitchen(ingredient: Ingredient, have: Set<String>): Ingredient {
        val mine = matches(ingredient, have)
        val first = mine.firstOrNull() ?: return ingredient
        val foods = if (ingredient.mix) mine.take(3) else listOf(first)
        return when {
            ingredient.mix -> ingredient.copy(name = foods.joinToString(", "), uses = mine)
            first == ingredient.uses.first() -> ingredient
            // A tablespoon of oil does the work of 15 grams of butter.
            first == "oil" && ingredient.unit == "g" -> ingredient.copy(name = first, amount = ingredient.amount!! / 15, unit = "tbsp", uses = mine)
            else -> ingredient.copy(name = first, uses = mine)
        }
    }

    fun ideas(have: Set<String>, recipes: List<Recipe> = RecipeBook.all): Ideas {
        val dishes = dishes(have, recipes)
        val ready = dishes.filter { it.missing.isEmpty() }
        val basic = dishes.filter { d -> d.missing.isNotEmpty() && d.missing.all { toBuy(it) in Foods.basics } }
        val least = basic.firstOrNull()?.missing?.size ?: 0
        return Ideas(ready, basic.filter { it.missing.size <= if (ready.isEmpty()) maxOf(SMALL_SHOP, least) else SMALL_SHOP })
    }

    /** Dishes that use something the cook has: least to buy first, then the ones that use up the most. */
    fun dishes(have: Set<String>, recipes: List<Recipe> = RecipeBook.all): List<Dish> = recipes
        .map { r ->
            Dish(
                r,
                missing = r.ingredients.filter { !it.optional && match(it, have) == null },
                uses = r.ingredients.flatMap { matches(it, have) }.filter { it !in Foods.atHome }.toSet().size,
            )
        }
        .filter { it.uses > 0 }
        .sortedWith(compareBy<Dish> { it.missing.size }.thenByDescending { it.uses }.thenBy { it.recipe.title })
}
