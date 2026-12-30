package app.chef.cook

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.chef.engine.CookSession
import app.chef.engine.RecipeBook
import app.chef.engine.Suggest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ChefTheme { Chef(kitchen, larder, onCooking = { CookService.start(this) }) } }
    }

    override fun onStart() {
        super.onStart()
        if (kitchen.session.value != null) {
            kitchen.restoreAlarms()
            CookService.start(this)
        }
    }
}

private enum class Place { LARDER, DISHES, RECIPES, ABOUT, NOTICE }

@Composable
fun Chef(kitchen: Kitchen, larder: Larder, onCooking: () -> Unit) {
    val session by kitchen.session.collectAsStateWithLifecycle()
    val shelf by larder.shelf.collectAsStateWithLifecycle()
    var place by rememberSaveable { mutableStateOf(Place.LARDER) }
    var cameFrom by rememberSaveable { mutableStateOf(Place.LARDER) }
    var openRecipe by rememberSaveable { mutableStateOf<String?>(null) }
    var notice by rememberSaveable { mutableStateOf(Notice.MODEL) }
    val pixels = LocalDensity.current.density
    LaunchedEffect(Unit) {
        // Ready before the lists of dishes open.
        withContext(Dispatchers.Default) { for (r in RecipeBook.all) for (dp in listOf(88, 144)) Prints.get(dishLook(r.id).art, (dp * pixels).roundToInt()) }
    }
    // Cooking works without notifications, so the answer doesn't change what happens next.
    val askToNotify = rememberLauncherForActivityResult(RequestPermission()) { }

    val allRecipes = { cameFrom = place; place = Place.RECIPES }
    val here = Here(session, openRecipe, place)
    BackHandler(session == null && (openRecipe != null || place != Place.LARDER)) {
        when {
            openRecipe != null -> openRecipe = null
            place == Place.RECIPES -> place = cameFrom
            place == Place.NOTICE -> place = Place.ABOUT
            else -> place = Place.LARDER
        }
    }
    AnimatedContent(
        here, Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentKey = { it.key }, label = "screen",
        transitionSpec = {
            val way = if (targetState.depth >= initialState.depth) 1 else -1
            (fadeIn(tween(220, 60)) + slideInHorizontally(tween(320)) { way * it / 8 }) togetherWith fadeOut(tween(140))
        },
    ) { at ->
        val recipe = at.recipe?.let { RecipeBook.find(it) }
        when {
            at.session != null -> CookScreen(kitchen, at.session, shelf.have, onClose = { kitchen.stop(); openRecipe = null; place = Place.LARDER })
            recipe != null -> RecipeScreen(recipe, shelf.have, onBought = larder::add, onNotBought = larder::remove, onBack = { openRecipe = null }, onCook = { servings ->
                kitchen.begin(recipe, servings)
                onCooking()
                if (Build.VERSION.SDK_INT >= 33) askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
            })
            at.place == Place.ABOUT -> AboutScreen(onBack = { place = Place.LARDER }, onNotice = { notice = it; place = Place.NOTICE })
            at.place == Place.NOTICE -> NoticeScreen(notice, onBack = { place = Place.ABOUT })
            at.place == Place.RECIPES -> RecipeList(RecipeBook.all, onBack = { place = cameFrom }, onOpen = { openRecipe = it.id })
            at.place == Place.DISHES -> DishList(
                remember(shelf.have) { Suggest.ideas(shelf.have) },
                onBack = { place = Place.LARDER }, onOpen = { openRecipe = it.recipe.id }, onAllRecipes = allRecipes,
            )
            else -> LarderScreen(larder, shelf, onDishes = { place = Place.DISHES }, onAllRecipes = allRecipes, onAbout = { place = Place.ABOUT })
        }
    }
}

/** Which screen is showing. Screens that share a key update in place, the others slide. */
private data class Here(val session: CookSession?, val recipe: String?, val place: Place) {
    val key = if (session != null) "cook" else recipe ?: place.name
    val depth = if (session != null) 9 else if (recipe != null) 5 else place.ordinal
}
