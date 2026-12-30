package app.chef.cook

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.chef.engine.Dish
import app.chef.engine.Foods
import app.chef.engine.Ideas
import app.chef.engine.Recipe
import app.chef.engine.Suggest
import java.io.File

/** Where everything starts: photos in, a list of ingredients out. */
@Composable
fun LarderScreen(larder: Larder, shelf: Shelf, onDishes: () -> Unit, onAllRecipes: () -> Unit, onAbout: () -> Unit) {
    val context = LocalContext.current
    var shot by rememberSaveable { mutableStateOf<String?>(null) }
    var noCamera by remember { mutableStateOf(false) }
    val camera = rememberLauncherForActivityResult(TakePicture()) { taken ->
        val file = shot?.let(::File)
        shot = null
        if (file != null) { if (taken) larder.look(Uri.fromFile(file)) { file.delete() } else file.delete() }
    }
    val gallery = rememberLauncherForActivityResult(PickMultipleVisualMedia(5)) { uris -> uris.forEach { larder.look(it) } }

    LarderContent(
        shelf, noCamera,
        onCamera = {
            val file = File(context.cacheDir, "shots").apply { mkdirs() }.resolve("${System.currentTimeMillis()}.jpg")
            shot = file.path
            try {
                camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.photos", file))
            } catch (_: ActivityNotFoundException) {
                noCamera = true
            }
        },
        onGallery = { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
        onAdd = larder::add, onRemove = larder::remove, onDismiss = larder::dismiss, onClear = larder::clear,
        onDishes = onDishes, onAllRecipes = onAllRecipes, onAbout = onAbout,
    )
}

@Composable
fun LarderContent(
    shelf: Shelf, noCamera: Boolean = false,
    onCamera: () -> Unit = {}, onGallery: () -> Unit = {},
    onAdd: (String) -> Unit = {}, onRemove: (String) -> Unit = {}, onDismiss: (String) -> Unit = {}, onClear: () -> Unit = {},
    onDishes: () -> Unit = {}, onAllRecipes: () -> Unit = {}, onAbout: () -> Unit = {},
) {
    val empty = shelf.have.isEmpty() && shelf.maybe.isEmpty() && shelf.photos.isEmpty()
    val colors = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    val onHeader by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }
    StatusBarIcons(dark = !onHeader && !isSystemInDarkTheme())
    Scaffold(
        Modifier.imePadding(),
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            if (shelf.have.isNotEmpty()) {
                BigButton(
                    "See what I can cook", Modifier.bottomBar().padding(horizontal = 20.dp, vertical = 12.dp),
                    enabled = !shelf.busy, onClick = onDishes,
                )
            }
        },
    ) { insets ->
        LazyColumn(Modifier.fillMaxSize().padding(insets), list, contentPadding = PaddingValues(bottom = 28.dp)) {
            item(key = "header") {
                Column(
                    Modifier.fillMaxWidth().clip(if (empty) RectangleShape else RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)).background(colors.tertiary).statusBarsPadding(),
                ) {
                    Text(
                        "What do you have?", Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp).semantics { heading() },
                        style = MaterialTheme.typography.displayMedium, color = colors.onTertiary,
                    )
                    if (empty) {
                        Spacer(Modifier.height(24.dp))
                        StockedFridge()
                    } else {
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 20.dp), Arrangement.spacedBy(10.dp)) {
                            SoftButton("Take a photo", Modifier.weight(1f), Glyph.CAMERA, height = 60.dp, container = colors.secondary, content = colors.onSecondary, onClick = onCamera)
                            RoundButton(
                                Glyph.PHOTOS, "Choose from my photos", Modifier.size(60.dp),
                                container = Color.White.copy(alpha = 0.16f), content = Color.White, onClick = onGallery,
                            )
                        }
                        if (noCamera) Note(NO_CAMERA, Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp), Color.White)
                        if (shelf.photos.isNotEmpty()) Photos(shelf)
                    }
                }
            }
            if (empty) item(key = "begin") {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp), Arrangement.spacedBy(12.dp)) {
                    Note("Take a photo of your fridge or the food on the counter, the closer the better.")
                    BigButton("Take a photo", glyph = Glyph.CAMERA, onClick = onCamera)
                    SoftButton("Choose from my photos", Modifier.fillMaxWidth(), Glyph.PHOTOS, onClick = onGallery)
                    if (noCamera) Note(NO_CAMERA)
                    Text(PROMISE, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium)
                }
            }
            if (shelf.have.isNotEmpty()) item(key = "have") {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp).animateContentSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Heading("You have", Modifier.weight(1f))
                        TextButton(onClear) { Text("Clear all", style = MaterialTheme.typography.labelLarge) }
                    }
                    Note("Tap anything that's wrong to remove it.", Modifier.padding(bottom = 12.dp))
                    MyShelves(Foods.pickable.map { it.name }.filter { it in shelf.have }, onRemove)
                }
            }
            if (shelf.maybe.isNotEmpty()) item(key = "maybe") {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp).animateContentSize()) {
                    Heading("Is this there too?", Modifier.padding(bottom = 4.dp))
                    Foods.pickable.filter { it.name in shelf.maybe }.forEach { food ->
                        Row(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                            Picture(foodArt(food.name), 48.dp)
                            Text(food.name.replaceFirstChar { it.uppercase() }, Modifier.weight(1f).padding(start = 4.dp), style = MaterialTheme.typography.titleMedium)
                            RoundButton(Glyph.CLOSE, "No ${food.name}") { onDismiss(food.name) }
                            RoundButton(Glyph.CHECK, "Yes, I have ${food.name}", container = colors.secondary, content = colors.onSecondary) { onAdd(food.name) }
                        }
                    }
                }
            }
            item(key = "add") { AddFood(shelf.have, onAdd) }
            item(key = "end") {
                if (empty) TextLink("Just show me the recipes", Modifier.padding(horizontal = 20.dp), onAllRecipes)
                else Note("Salt, pepper and oil are taken for granted.", Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp))
                TextLink("About Chef", Modifier.padding(horizontal = 20.dp), onAbout)
            }
        }
        // Scrolled past the header, the list must not run through the clock.
        if (!onHeader) Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(colors.background))
    }
}

private const val NO_CAMERA = "There is no camera app on this phone. Choose a photo instead, or type what you have."

/** The welcome picture: an open fridge. */
@Composable
private fun StockedFridge() {
    val shelves = listOf(
        listOf("milk" to 116, "eggs" to 72, "cheese" to 78, "yoghurt" to 68),
        listOf("tomatoes" to 74, "broccoli" to 88, "peppers" to 78, "aubergine" to 84),
    )
    Column(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(fridge())
            .clearAndSetSemantics { },
    ) {
        for (shelf in shelves) {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 16.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                for ((food, size) in shelf) Picture(foodArt(food), size.dp, Modifier.offset(y = (size * 0.07f).dp))
            }
            Board()
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun fridge() = if (isSystemInDarkTheme()) Color(0xFF3A2247) else Color(0xFFF3EAF6)

@Composable
private fun Board() = Box(Modifier.fillMaxWidth().height(7.dp).background(if (isSystemInDarkTheme()) Color(0xFF6A4A7A) else Color(0xFFCDB6D8)))

/** What the cook has, standing on fridge shelves with the names on the edge. */
@Composable
private fun MyShelves(foods: List<String>, onRemove: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(fridge()).padding(top = 12.dp, bottom = 6.dp)) {
        for (row in foods.chunked(4)) {
            Box {
                Column(Modifier.matchParentSize()) { Spacer(Modifier.height(ON_BOARD.dp)); Board() }
                Row(Modifier.padding(horizontal = 6.dp)) {
                    for (food in row) key(food) {
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { onRemove(food) }
                                .semantics { contentDescription = "Remove $food" },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.height(ON_BOARD.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                                Picture(foodArt(food), 62.dp, Modifier.offset(y = 4.dp))
                                Box(
                                    Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 6.dp).size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.background),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Glyph.CLOSE, size = 10.dp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                            Text(
                                food, Modifier.padding(start = 2.dp, end = 2.dp, top = 12.dp, bottom = 10.dp), textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private const val ON_BOARD = 72

@Composable
private fun Photos(shelf: Shelf) {
    Column(Modifier.padding(bottom = 22.dp)) {
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(shelf.photos.asReversed(), key = { it.id }) { photo ->
                Box(
                    Modifier.animateItem().size(112.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    photo.picture?.let { Image(remember(it) { it.asImageBitmap() }, "Your photo", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    if (photo.look == Look.WAITING || photo.look == Look.LOOKING) {
                        Box(Modifier.fillMaxSize().background(Ink.copy(alpha = 0.55f)))
                        if (photo.look == Look.LOOKING) CircularProgressIndicator(Modifier.size(36.dp), color = MaterialTheme.colorScheme.secondary, strokeWidth = 5.dp)
                        else Icon(Glyph.CLOCK, size = 28.dp, color = Color.White)
                    }
                }
            }
        }
        val last = shelf.photos.last().look
        val status = when {
            shelf.busy -> "Looking at your ${if (shelf.photos.size == 1) "photo" else "photos"}. The first one takes the longest."
            last == Look.FAILED -> "That photo couldn't be read. Try another one, or type what you have."
            last == Look.NOTHING -> "No food recognised in that photo. Try from closer, or type what you have."
            else -> null
        }
        if (status != null) Note(status, Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp).semantics { liveRegion = LiveRegionMode.Polite }, Color.White)
    }
}

@Composable
private fun AddFood(have: Set<String>, onAdd: (String) -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    val hits = remember(typed, have) { Foods.search(typed).filter { it.name !in have }.take(6) }
    val add = { food: String -> onAdd(food); typed = "" }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp)) {
        TextField(
            typed, { typed = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(20.dp),
            placeholder = { Text("Add something by name", style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = { Icon(Glyph.SEARCH, size = 22.dp, color = colors.onSurfaceVariant) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { hits.firstOrNull()?.let { add(it.name) } }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainer, unfocusedContainerColor = colors.surfaceContainer,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        FlowRow(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
            hits.forEach { food ->
                Row(
                    Modifier.clip(RoundedCornerShape(18.dp)).background(colors.secondaryContainer).clickable(role = Role.Button) { add(food.name) }
                        .heightIn(min = 52.dp).padding(start = 10.dp, end = 16.dp),
                    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
                ) {
                    Picture(foodArt(food.name), 34.dp)
                    Text(food.name, style = MaterialTheme.typography.titleMedium, color = colors.onSecondaryContainer)
                }
            }
        }
        if (typed.isNotBlank() && hits.isEmpty()) {
            Note(if (Foods.search(typed).isEmpty()) "Chef doesn't know that one, so no recipe uses it." else "That's already on your list.")
        }
    }
}

/** What can be cooked, starting with what needs no shopping. */
@Composable
fun DishList(ideas: Ideas, onBack: () -> Unit, onOpen: (Dish) -> Unit, onAllRecipes: () -> Unit) {
    val (ready, small) = ideas
    var allSmall by rememberSaveable { mutableStateOf(false) }
    // With something to cook right away, shopping is a side note.
    val shown = if (allSmall) small else small.take(if (ready.isEmpty()) 6 else 3)
    StatusBarIcons()
    Scaffold { insets ->
        LazyColumn(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding()), contentPadding = PaddingValues(bottom = insets.calculateBottomPadding() + 24.dp)) {
            item(key = "title") {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
                    RoundButton(Glyph.BACK, "Change ingredients", onClick = onBack)
                    Text(
                        when {
                            ready.isNotEmpty() -> "Pick a dish"
                            small.isNotEmpty() -> "Almost there"
                            else -> "Nothing fits yet"
                        },
                        Modifier.padding(top = 16.dp).semantics { heading() }, style = MaterialTheme.typography.displayMedium,
                    )
                    if (ready.isEmpty()) {
                        Note(
                            if (small.isEmpty()) "Add a few more ingredients, or look through all recipes."
                            else "Every dish here needs only cheap basics that nearly any shop has.",
                            Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
            section("Nothing to buy", ready, onOpen, feature = true)
            section(if (small.any { it.missing.size > Suggest.SMALL_SHOP }) "With a few basics" else "With one or two basics", shown, onOpen, feature = ready.isEmpty())
            if (shown.size < small.size) item(key = "more") { TextLink("Show ${small.size - shown.size} more", Modifier.padding(start = 20.dp, top = 4.dp)) { allSmall = true } }
            item(key = "all") { TextLink("All recipes", Modifier.padding(start = 20.dp, top = 4.dp), onAllRecipes) }
        }
    }
}

private fun LazyListScope.section(title: String, dishes: List<Dish>, onOpen: (Dish) -> Unit, feature: Boolean) {
    if (dishes.isEmpty()) return
    item(key = title) { Heading(title, Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 10.dp)) }
    items(dishes, key = { it.recipe.id }) { dish ->
        if (feature && dish === dishes.first()) BestDish(dish) { onOpen(dish) } else DishRow(dish) { onOpen(dish) }
    }
}

/** The best match gets the big table. */
@Composable
private fun BestDish(dish: Dish, onClick: () -> Unit) {
    val look = dishLook(dish.recipe.id)
    Box(
        Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp).fillMaxWidth().height(236.dp).clip(RoundedCornerShape(32.dp)).background(look.table)
            .clickable(onClick = onClick),
    ) {
        Picture(look.art, 262.dp, Modifier.align(Alignment.CenterEnd).requiredSize(262.dp).offset(x = 74.dp))
        Column(Modifier.fillMaxHeight().fillMaxWidth(0.5f).padding(start = 22.dp, top = 22.dp, bottom = 20.dp)) {
            Text(dish.recipe.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.weight(1f))
            Minutes(dish.recipe, Ink)
            if (dish.missing.isNotEmpty()) Buy(dish, Ink)
        }
    }
}

@Composable
private fun DishRow(dish: Dish, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically,
) {
    DishTile(dish.recipe.id, Modifier.size(100.dp), art = 88.dp)
    Column(Modifier.weight(1f).padding(start = 16.dp), Arrangement.spacedBy(5.dp)) {
        Text(dish.recipe.title, style = MaterialTheme.typography.titleLarge)
        Minutes(dish.recipe, MaterialTheme.colorScheme.onSurfaceVariant)
        if (dish.missing.isNotEmpty()) Buy(dish, MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun Minutes(recipe: Recipe, color: Color) {
    val minutes = remember(recipe) { recipe.minutes() }
    Row(Modifier, Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
        Icon(Glyph.CLOCK, size = 18.dp, color = color)
        Text("$minutes min", style = MaterialTheme.typography.titleSmall, color = color)
    }
}

@Composable
private fun Buy(dish: Dish, color: Color) = Row(Modifier.padding(top = 1.dp), Arrangement.spacedBy(7.dp)) {
    Icon(Glyph.BASKET, Modifier.padding(top = 1.dp), size = 18.dp, color = color)
    val list = if (dish.missing.size > 3) "${dish.missing.size} things to buy" else "Buy " + dish.missing.map { Suggest.toBuy(it) }.spoken()
    Text(list, style = MaterialTheme.typography.titleSmall, color = color)
}

fun List<String>.spoken(): String = if (size < 2) joinToString() else dropLast(1).joinToString() + " and " + last()
