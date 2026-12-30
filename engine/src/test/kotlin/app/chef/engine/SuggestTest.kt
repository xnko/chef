package app.chef.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SuggestTest {
    // Real answers from the vision model.
    @Test fun `reads a list and ignores what isn't food`() {
        val seen = Foods.read(
            """
            The food items visible in this photo include:

            1. Eggs in a carton
            2. Two bottles of orange juice
            3. Two bottles of Colgate toothpaste
            4. A box of what appears to be bread
            5. A box of what might be cheese or another type of food

            These items are arranged in the refrigerator, with butter on the top shelf.
            """.trimIndent(),
        )
        assertEquals(setOf("eggs"), seen.sure)
        assertEquals(setOf("bread", "cheese"), seen.unsure)
    }

    @Test fun `names the food a phrase is about`() {
        val expected = mapOf(
            "Orange bell pepper" to "peppers", "White garlic cloves" to "garlic", "Cherry tomatoes" to "tomatoes",
            "A glass of milk" to "milk", "coconut milk" to "coconut milk", "2 zucchinis" to "courgettes",
            "Raw chicken breasts" to "chicken", "Red chillies" to "chillies", "canned tomatoes" to "tinned tomatoes",
            "Green olives" to "olives", "a bag of potatoes" to "potatoes", "Radishes" to "radishes",
        )
        for ((said, food) in expected) assertEquals(setOf(food), Foods.read("1. $said").sure, said)
        for (said in listOf("Orange juice", "Peanut butter", "A wooden table", "Salt", "")) {
            assertEquals(emptySet(), Foods.read("1. $said").sure, said)
        }
    }

    @Test fun `notices when the list is over`() {
        val list = "The food items in this photo are:\n\n1. A glass of milk\n2. A brown egg\n"
        for (end in 0..list.length) assertTrue(!Foods.isListOver(list.take(end)), list.take(end))
        assertTrue(Foods.isListOver(list + "\nThese items are"))
        assertEquals(setOf("milk", "eggs"), Foods.read(list + "\nThese").sure)
    }

    @Test fun `every food is found under its own name`() {
        for (f in Foods.pickable) {
            assertEquals(setOf(f.name), Foods.read("1. ${f.name}").sure, f.name)
            assertEquals(f, Foods.search(f.name).first(), f.name)
        }
    }

    @Test fun `search finds other names and starts of words`() {
        assertEquals("courgettes", Foods.search("Zucc").single().name)
        assertEquals("tomatoes", Foods.search("tom").first().name)
        assertTrue(Foods.search("salt").isEmpty())
        assertTrue(Foods.search("  ").isEmpty())
    }

    @Test fun `ready dishes come first, then the smallest shop`() {
        val dishes = Suggest.dishes(setOf("eggs", "butter", "cheese", "potatoes"))
        assertEquals("omelette", dishes.first().recipe.id)
        assertEquals(emptyList(), dishes.first().missing)
        val spanish = dishes.first { it.recipe.id == "potato-omelette" }
        assertEquals(listOf("onion"), spanish.missing.map { it.name })
        assertEquals(dishes.map { it.missing.size }.sorted(), dishes.map { it.missing.size })
    }

    @Test fun `salt, oil and extras are never on the shopping list`() {
        for (d in Suggest.dishes(setOf("eggs"))) for (i in d.missing) {
            assertTrue(!i.optional && i.uses.none { it in Foods.atHome }, "${d.recipe.id}: ${i.name}")
        }
    }

    @Test fun `a stand-in counts as having the ingredient`() {
        val feta = Suggest.dishes(setOf("eggs", "butter", "feta")).first { it.recipe.id == "omelette" }
        assertEquals(emptyList(), feta.missing)
        assertEquals("feta", Suggest.match(feta.recipe.ingredients.first { it.name == "cheddar" }, setOf("feta")))
    }

    @Test fun `nothing in, nothing suggested`() = assertEquals(Ideas(emptyList(), emptyList()), Suggest.ideas(emptySet()))

    @Test fun `ordinary kitchens can cook without shopping`() {
        for (kitchen in listOf(
            "eggs, bread, milk", "potatoes, onions, eggs, butter, milk", "pasta, tinned tomatoes, garlic, cheese", "carrots, onions, potatoes, cabbage",
            "rice, eggs, carrots, onions", "chicken, potatoes, onions, garlic", "minced beef, onions, pasta, tomatoes", "bananas, apples, milk, eggs, flour",
            "rice, beans, tinned tomatoes, onions", "sausages, potatoes, eggs, bread", "courgettes, eggs, cheese, garlic", "eggs, yoghurt, bread",
        )) assertTrue(Suggest.ideas(kitchen.split(", ").toSet()).ready.isNotEmpty(), kitchen)
    }

    @Test fun `only basics are ever suggested for the shop`() {
        for (f in Foods.pickable) for (d in Suggest.ideas(setOf(f.name)).small) {
            assertTrue(d.missing.isNotEmpty() && d.missing.all { Suggest.toBuy(it) in Foods.basics }, "${f.name}: ${d.recipe.id}")
        }
        assertTrue(Suggest.ideas(setOf("tortillas", "chicken")).small.none { d -> d.missing.any { it.name == "curry powder" } })
    }

    @Test fun `the shopping list asks for the basic one`() {
        val veg = RecipeBook.find("vegetable-omelette")!!.ingredients.first { it.mix }
        assertEquals("tomatoes", Suggest.toBuy(veg))
        assertEquals("cheese", Suggest.toBuy(RecipeBook.find("omelette")!!.ingredients.first { it.name == "cheddar" }))
    }

    @Test fun `an ingredient as this kitchen has it`() {
        val veg = RecipeBook.find("vegetable-omelette")!!.ingredients.first { it.mix }
        assertEquals("mushrooms, peppers", Suggest.inKitchen(veg, setOf("peppers", "mushrooms", "eggs")).name)
        val butter = RecipeBook.find("omelette")!!.ingredients.first { it.name == "butter" }
        assertEquals(butter, Suggest.inKitchen(butter, setOf("butter")))
        val oil = Suggest.inKitchen(butter, setOf("eggs"))
        assertEquals(listOf("oil", 1.0, "tbsp"), listOf(oil.name, oil.amount, oil.unit))
    }

    @Test fun `a single main food leads somewhere`() {
        for (f in listOf("eggs", "potatoes", "tomatoes", "courgettes", "cabbage", "mushrooms", "chicken", "minced beef", "sausages", "salmon", "white fish", "ham", "pasta", "rice", "beans", "bread", "cheese", "red lentils")) {
            assertTrue(Suggest.ideas(setOf(f)).let { it.ready + it.small }.isNotEmpty(), f)
        }
    }
}
