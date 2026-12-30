package app.chef.cook

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import app.chef.engine.Cook
import app.chef.engine.RecipeBook
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Walks through the app and saves pictures of the screens to app/build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h860dp-420dpi")
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val chicken = RecipeBook.find("chicken-rice")!!
    private val t0 = 1_800_000_000_000L

    private fun save(name: String) {
        rule.waitForIdle()
        val file = File("build/screens/$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun show(name: String, content: @Composable () -> Unit) {
        rule.activity.runOnUiThread { rule.activity.setContent { ChefTheme(content) } }
        save(name)
    }

    private fun tap(text: String) = rule.onNodeWithText(text).performScrollTo().performClick()
    private fun row(text: String) = rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text)).let { rule.onNodeWithText(text) }

    @Test fun `from ingredients to cooking`() {
        rule.onNodeWithText("What do you have?").assertIsDisplayed()
        rule.onNodeWithText("See what I can cook").assertDoesNotExist()
        save("1-start")
        for (food in listOf("egg", "butter", "chedd", "potat")) {
            rule.onNode(hasSetTextAction()).performTextInput(food)
            rule.onNode(hasSetTextAction()).performImeAction()
        }
        rule.onNodeWithContentDescription("Remove eggs").assertExists()
        rule.onNodeWithContentDescription("Remove cheese").assertExists()
        rule.onNodeWithText("See what I can cook").performClick()
        rule.onNodeWithText("Nothing to buy").assertIsDisplayed()
        rule.onNodeWithText("Cheese omelette").assertIsDisplayed()
        save("3-dishes")
        row("Potato and onion omelette").performClick()
        rule.onNodeWithText("To buy").assertIsDisplayed()
        rule.onNodeWithText("onions, 1").assertIsOff()
        save("4-to-buy")
        rule.onNodeWithText("onions, 1").performClick()
        rule.onNodeWithText("onions, 1").assertIsOn()
        rule.onNodeWithText("Start cooking").performClick()
        rule.waitForIdle()
        check(shadowOf(RuntimeEnvironment.getApplication()).nextStartedService.component!!.className.endsWith("CookService"))
        rule.onNodeWithText("Peel the potatoes", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Stop").performClick()
        rule.onNodeWithText("Stop and cancel timers").performClick()
        rule.onNodeWithText("What do you have?").assertIsDisplayed()
        rule.onNodeWithContentDescription("Remove onions").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Remove onions").assertDoesNotExist()
    }

    @Test fun `pick from all recipes and cook`() {
        tap("Just show me the recipes")
        save("5-recipes")
        row("Roast chicken, rice and beans").performClick()
        save("6-recipe")
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Fluff the rice", substring = true))
        save("6-recipe-end")
        rule.onNodeWithText("Start cooking").performClick()
        rule.onNodeWithText("Heat the oven", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Done").performClick()
        rule.onNodeWithText("Pat the chicken dry", substring = true).assertIsDisplayed()
        save("7-cooking")
        rule.onNodeWithText("Undo last tap").performClick()
        rule.onNodeWithText("Heat the oven", substring = true).assertIsDisplayed()
    }

    @Test fun `photo results`() {
        val picture = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFB7793A.toInt()) }
        var added = ""
        show("2-photo") {
            LarderContent(
                Shelf(
                    have = setOf("tomatoes", "garlic", "peppers", "eggs", "spring onions"), maybe = setOf("coriander", "parsley"),
                    photos = listOf(Photo(1, Look.DONE, picture), Photo(2, Look.LOOKING, picture)),
                ),
                onAdd = { added = it },
            )
        }
        rule.onNodeWithText("Looking at your photos", substring = true).assertIsDisplayed()
        rule.onNodeWithText("See what I can cook").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Yes, I have parsley").performScrollTo().performClick()
        check(added == "parsley")
    }

    @Test fun `about and licences`() {
        tap("About Chef")
        rule.onNodeWithText(PROMISE).assertIsDisplayed()
        save("20-about")
        for (n in Notice.entries) {
            row(n.title).performClick()
            rule.waitUntil(5_000) { rule.onAllNodes(hasText("icense", substring = true)).fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithContentDescription("Back").performClick()
        }
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("What do you have?").assertIsDisplayed()
    }

    private fun ringingSession() = Cook(chicken).run {
        var s = begin(4, t0)
        s = finish(s, "oven", t0 + 30_000)
        s = finish(s, "season", t0 + 330_000)
        this to s
    }

    @Test fun `nothing ready, a few basics to buy`() {
        show("18-almost") { DishList(app.chef.engine.Suggest.ideas(setOf("salmon")), {}, {}, {}) }
        rule.onNodeWithText("Almost there").assertIsDisplayed()
        rule.onNodeWithText("Buy potatoes").assertIsDisplayed()
    }

    @Test fun `your own vegetables take the place of the recipe's`() {
        val have = setOf("eggs", "mushrooms", "spinach")
        val recipe = RecipeBook.find("vegetable-omelette")!!
        val cook = Cook(recipe)
        show("19-mix") { CookContent(recipe.title, cook, cook.begin(2, t0), t0, CookActions(), have) }
        rule.onNodeWithText("mushrooms, spinach").assertIsDisplayed()
    }

    @Test fun `ringing timer`() {
        val (cook, s) = ringingSession()
        show("8-ringing") { CookContent(chicken.title, cook, s, t0 + 795_000, CookActions(canUndo = true)) }
        rule.onNodeWithText("Oven: time is up").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "+night") fun `ringing timer at night`() {
        val (cook, s) = ringingSession()
        show("9-ringing-dark") { CookContent(chicken.title, cook, s, t0 + 795_000, CookActions(canUndo = true)) }
    }

    @Test fun `free time between steps`() {
        val cook = Cook(chicken)
        var s = cook.begin(4, t0)
        for (id in listOf("oven", "season", "trim")) s = cook.finish(s, id, t0 + 60_000)
        s = cook.finish(s, "preheat", t0 + 780_000)
        s = cook.finish(s, "chicken-in", t0 + 810_000)
        show("10-free") { CookContent(chicken.title, cook, s, t0 + 830_000, CookActions(canUndo = true)) }
        rule.onNodeWithText("You're free for").assertIsDisplayed()
    }

    @Test fun `a timer on the step itself, then the end`() {
        val recipe = RecipeBook.find("omelette")!!
        val cook = Cook(recipe)
        var s = cook.begin(1, t0)
        for (id in listOf("beat", "butter")) s = cook.finish(s, id, t0 + 60_000)
        s = cook.start(s, "set", t0 + 60_000)
        show("11-step-timer") { CookContent(recipe.title, cook, s, t0 + 90_000, CookActions(canUndo = true)) }
        show("17-step-ringing") { CookContent(recipe.title, cook, s, t0 + 160_000, CookActions(canUndo = true)) }
        rule.onNodeWithText("cheddar").assertIsDisplayed()
        rule.onNodeWithText("Pour in the eggs", substring = true).assertDoesNotExist()
        for (id in listOf("set", "fold")) s = cook.finish(s, id, t0 + 150_000)
        show("12-finished") { CookContent(recipe.title, cook, s, t0 + 150_000, CookActions()) }
        rule.onNodeWithText("Enjoy your meal").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "+night") fun `the way in at night`() {
        save("13-start-dark")
        val have = setOf("eggs", "butter", "cheese", "potatoes")
        show("14-have-dark") { LarderContent(Shelf(have = have)) }
        show("15-dishes-dark") { DishList(app.chef.engine.Suggest.ideas(have), {}, {}, {}) }
        show("16-recipe-dark") { RecipeScreen(chicken, have, {}, {}, {}, {}) }
    }
}
