package app.chef.cook

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.chef.engine.Foods
import app.chef.engine.Ingredient
import app.chef.engine.Plan
import app.chef.engine.Planner
import app.chef.engine.Recipe
import app.chef.engine.Suggest
import kotlin.math.roundToInt

@Composable
fun RecipeList(recipes: List<Recipe>, onBack: () -> Unit, onOpen: (Recipe) -> Unit) {
    StatusBarIcons()
    Scaffold { insets ->
        LazyVerticalGrid(
            GridCells.Adaptive(150.dp), Modifier.fillMaxSize().padding(top = insets.calculateTopPadding()),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = insets.calculateBottomPadding() + 28.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    RoundButton(Glyph.BACK, "Back", onClick = onBack)
                    Text("All recipes", Modifier.padding(top = 16.dp).semantics { heading() }, style = MaterialTheme.typography.displayMedium)
                }
            }
            items(recipes, key = { it.id }) { recipe ->
                Column(Modifier.clip(RoundedCornerShape(28.dp)).clickable { onOpen(recipe) }, Arrangement.spacedBy(5.dp)) {
                    DishTile(recipe.id, Modifier.fillMaxWidth().aspectRatio(1f), art = 144.dp, corner = 28.dp)
                    Text(recipe.title, Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp), style = MaterialTheme.typography.titleLarge)
                    Box(Modifier.padding(start = 4.dp, bottom = 6.dp)) { Minutes(recipe, MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}

@Composable
fun RecipeScreen(
    recipe: Recipe, have: Set<String>, onBought: (String) -> Unit, onNotBought: (String) -> Unit, onBack: () -> Unit, onCook: (Int) -> Unit,
) {
    var servings by rememberSaveable(recipe.id) { mutableIntStateOf(recipe.servings) }
    // Fixed when the recipe opens, so that things stay on the list when they are ticked off.
    val toBuy = rememberSaveable(recipe.id) { recipe.ingredients.filter { !it.optional && Suggest.match(it, have) == null }.map { it.name } }
        .map { name -> recipe.ingredients.first { it.name == name } }
    val scale = servings.toDouble() / recipe.servings
    val plan = remember(recipe) { Planner.plan(recipe, null, 0L) }
    val look = dishLook(recipe.id)
    val colors = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    val onPicture by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }
    val titleShows by remember { derivedStateOf { list.firstVisibleItemIndex < 2 } }
    StatusBarIcons(dark = onPicture || !isSystemInDarkTheme())
    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            BigButton("Start cooking", Modifier.bottomBar().padding(horizontal = 20.dp, vertical = 12.dp)) { onCook(servings) }
        },
    ) { insets ->
        LazyColumn(Modifier.fillMaxSize().padding(insets), list, contentPadding = PaddingValues(bottom = 28.dp)) {
            item(key = "picture") {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)).background(look.table).statusBarsPadding().height(264.dp)) {
                    // Larger than its table, like a plate pushed towards you.
                    Picture(look.art, 330.dp, Modifier.align(Alignment.Center).requiredSize(330.dp).offset(x = 34.dp, y = 8.dp))
                }
            }
            item(key = "title") {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
                    Text(recipe.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
                    Note(recipe.summary, Modifier.padding(top = 8.dp))
                    Row(Modifier.padding(top = 18.dp), Arrangement.spacedBy(28.dp)) {
                        Fact(Glyph.CLOCK, "${recipe.minutes()} min", "until you eat")
                        Fact(Glyph.HAND, "${recipe.steps.filter { it.handsOn }.sumOf { it.seconds }.div(60.0).roundToInt()} min", "of your time")
                    }
                }
            }
            if (toBuy.isNotEmpty()) item(key = "buy") { ToBuy(toBuy, have, scale, onBought, onNotBought) }
            item(key = "servings") {
                Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 30.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Heading(if (servings == 1) "For 1 person" else "For $servings people", Modifier.weight(1f))
                    RoundButton(Glyph.MINUS, "Fewer people", enabled = servings > 1) { servings-- }
                    RoundButton(Glyph.PLUS, "More people", enabled = servings < 12) { servings++ }
                }
                if (servings > recipe.servings) {
                    Note("Timers stay the same, so check before you serve. A fuller pan takes longer.", Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp))
                }
                Spacer(Modifier.height(6.dp))
            }
            items(recipe.ingredients) { ingredient ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 7.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                    val mine = Suggest.match(ingredient, have)
                    Picture(foodArt(mine ?: if (ingredient.optional) ingredient.uses.first() else Suggest.toBuy(ingredient)), 42.dp)
                    Column(Modifier.weight(1f)) {
                        Text(ingredient.name.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium)
                        val hint = when {
                            mine != null && ingredient.mix -> "Use your " + Suggest.matches(ingredient, have).spoken()
                            mine in Foods.atHome && mine != ingredient.uses.first() -> "${mine!!.replaceFirstChar { it.uppercase() }} will do"
                            mine != null && mine != ingredient.uses.first() -> "Your $mine will do"
                            mine == null && ingredient.optional -> "Fine without"
                            ingredient.mix -> "One kind or a mix"
                            else -> ingredient.note?.replaceFirstChar { it.uppercase() }
                        }
                        if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    Text(ingredient.quantity(scale), style = MaterialTheme.typography.titleLarge)
                }
            }
            item(key = "plan") {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 30.dp)) {
                    Heading("How the time goes")
                    Timeline(plan, Modifier.padding(top = 14.dp))
                    Heading("What you'll do", Modifier.padding(top = 30.dp, bottom = 6.dp))
                }
            }
            itemsIndexed(plan.steps.filter { it.step.handsOn }) { i, p ->
                Row(Modifier.padding(horizontal = 20.dp, vertical = 9.dp), Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(colors.secondaryContainer), Alignment.Center) {
                        Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = colors.onSecondaryContainer)
                    }
                    Text(p.step.say, Modifier.weight(1f).padding(top = 3.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        // Once the picture has scrolled away, the back button gets a bar of its own.
        val bar by animateColorAsState(if (onPicture) colors.background.copy(alpha = 0f) else colors.background, label = "bar")
        Row(Modifier.fillMaxWidth().background(bar).statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            RoundButton(
                Glyph.BACK, "Back", container = if (onPicture) Color.White else colors.secondaryContainer,
                content = if (onPicture) Ink else colors.onSecondaryContainer, onClick = onBack,
            )
            if (!titleShows) Text(recipe.title, Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Fact(glyph: Glyph, value: String, label: String) = Row(Modifier, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    Icon(glyph, size = 28.dp, color = MaterialTheme.colorScheme.primary)
    Column {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToBuy(items: List<Ingredient>, have: Set<String>, scale: Double, onBought: (String) -> Unit, onNotBought: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.surfaceContainer).padding(top = 18.dp, bottom = 10.dp)) {
        Row(Modifier.padding(horizontal = 18.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Icon(Glyph.BASKET, size = 26.dp, color = colors.primary)
            Heading("To buy")
        }
        items.forEach { item ->
            val got = Suggest.match(item, have)
            val fade by animateFloatAsState(if (got != null) 0.45f else 1f, label = "bought")
            Row(
                Modifier.fillMaxWidth().toggleable(got != null, role = Role.Checkbox) { if (it) onBought(Suggest.toBuy(item)) else got?.let(onNotBought) }
                    .heightIn(min = 64.dp).padding(horizontal = 18.dp),
                Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
            ) {
                Picture(foodArt(Suggest.toBuy(item)), 42.dp, Modifier.alpha(fade))
                Text(
                    listOf(Suggest.toBuy(item), item.quantity(scale)).filter { it.isNotEmpty() }.joinToString(", "), Modifier.weight(1f).alpha(fade),
                    style = MaterialTheme.typography.titleMedium, textDecoration = if (got != null) TextDecoration.LineThrough else null,
                )
                Box(
                    Modifier.size(32.dp).clip(CircleShape).then(if (got != null) Modifier.background(colors.secondary) else Modifier.border(2.5.dp, colors.outline, CircleShape)),
                    Alignment.Center,
                ) { if (got != null) Icon(Glyph.CHECK, size = 20.dp, color = colors.onSecondary) }
            }
        }
    }
}

/** The whole meal at a glance: what the cook does on top, what cooks by itself underneath. */
@Composable
private fun Timeline(plan: Plan, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val total = plan.finishAt.toFloat()
    val lanes = remember(plan) { listOf("You" to plan.steps.filter { it.step.handsOn }) + plan.steps.filter { !it.step.handsOn }.groupBy { it.step.title }.toList() }
    val summary = plan.steps.joinToString { "${it.step.title} at minute ${it.startAt / 60_000}" }
    val minutes = plan.finishAt / 60_000
    val tick = if (minutes > 40) 20 else if (minutes > 16) 10 else 5
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "Plan: $summary" }, Arrangement.spacedBy(8.dp)) {
        lanes.forEachIndexed { i, (title, steps) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.width(LANE_NAME.dp).padding(end = 10.dp), style = MaterialTheme.typography.labelMedium, color = if (i == 0) colors.onSurface else colors.onSurfaceVariant)
                BoxWithConstraints(Modifier.weight(1f).height(if (i == 0) 30.dp else 22.dp).clip(RoundedCornerShape(8.dp)).background(colors.surfaceContainer)) {
                    val full = maxWidth
                    steps.forEach { p ->
                        Box(
                            Modifier.offset(x = full * (p.startAt / total)).width(maxOf(3.dp, full * ((p.endAt - p.startAt) / total) - 1.5.dp)).fillMaxHeight()
                                .clip(RoundedCornerShape(5.dp)).background(if (i == 0) colors.primary else if (isSystemInDarkTheme()) Color(0xFF8A5FA0) else Color(0xFFC49BD6)),
                        )
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.padding(start = LANE_NAME.dp).fillMaxWidth().height(18.dp)) {
            val full = maxWidth
            for (m in 0..minutes.toInt() step tick) {
                val x = full * (m * 60_000 / total)
                // The last mark needs room for its label.
                if (x < full - 30.dp) Text(if (m == 0) "Start" else "$m min", Modifier.offset(x = x), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, softWrap = false)
            }
        }
    }
}

private const val LANE_NAME = 92

fun Recipe.minutes(): Int = (Planner.plan(this, null, 0L).finishAt / 60_000.0).roundToInt()

fun Ingredient.quantity(scale: Double): String {
    val exact = (amount ?: return "") * scale
    // Whole things and spoons go to the nearest half; weights to a sensible number.
    val rounded = when {
        exact >= 100 -> (exact / 5).roundToInt() * 5.0
        exact >= 10 -> exact.roundToInt().toDouble()
        else -> maxOf(0.5, (exact * 2).roundToInt() / 2.0)
    }
    val whole = rounded.toInt()
    val number = when {
        rounded == whole.toDouble() -> "$whole"
        whole == 0 -> "½"
        else -> "$whole½"
    }
    return listOfNotNull(number, unit).joinToString(" ")
}
