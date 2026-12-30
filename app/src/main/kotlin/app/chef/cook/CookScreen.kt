package app.chef.cook

import android.media.AudioManager
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.chef.engine.Cook
import app.chef.engine.CookSession
import app.chef.engine.Foods
import app.chef.engine.Guidance
import app.chef.engine.Ingredient
import app.chef.engine.PlannedStep
import app.chef.engine.Planner
import app.chef.engine.Step
import app.chef.engine.Suggest
import java.util.Date
import kotlinx.coroutines.delay

@Composable
fun CookScreen(kitchen: Kitchen, session: CookSession, have: Set<String>, onClose: () -> Unit) {
    KeepScreenOn()
    var now by remember { mutableLongStateOf(kitchen.clock()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = kitchen.clock()
            delay(1_000 - now % 1_000)
        }
    }
    val recipe = remember(session.recipeId) { kitchen.recipe(session) }
    // A tap can land between ticks; never show the session at a time before it changed.
    CookContent(
        recipe.title, Cook(recipe), session, maxOf(now, session.states.values.maxOfOrNull { it.startedAt ?: 0L } ?: 0L),
        CookActions(
            start = kitchen::start, finish = kitchen::finish, more = kitchen::addTime,
            repeat = kitchen::repeat, undo = kitchen::undo, close = onClose, canUndo = kitchen.canUndo(),
        ),
        have,
    )
}

class CookActions(
    val start: (String) -> Unit = {},
    val finish: (String) -> Unit = {},
    val more: (String, Int) -> Unit = { _, _ -> },
    val repeat: () -> Unit = {},
    val undo: () -> Unit = {},
    val close: () -> Unit = {},
    val canUndo: Boolean = false,
)

@Composable
fun CookContent(title: String, cook: Cook, session: CookSession, now: Long, on: CookActions, have: Set<String> = emptySet()) {
    val g = cook.guidance(session, now)
    var confirmStop by remember { mutableStateOf(false) }
    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text("Stop cooking?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("All timers will be cancelled.", style = MaterialTheme.typography.bodyLarge) },
            confirmButton = { TextButton({ confirmStop = false; on.close() }) { Text("Stop and cancel timers", style = MaterialTheme.typography.labelLarge) } },
            dismissButton = { TextButton({ confirmStop = false }) { Text("Keep cooking", style = MaterialTheme.typography.labelLarge) } },
        )
    }
    if (g.complete) return Finished(title, session.recipeId, on.close)
    StatusBarIcons()

    Scaffold(bottomBar = { BottomBar(g, on) }) { insets ->
        LazyColumn(
            Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "top") {
                Row(Modifier.padding(start = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    DishTile(session.recipeId, Modifier.size(52.dp), art = 46.dp, corner = 16.dp)
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Ready at ${clockTime(g.finishAt)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SoftButton("Stop", height = 44.dp) { confirmStop = true }
                }
                Progress(cook, session)
                SilentWarning()
            }
            items(g.ringing, key = { "ring-${it.id}" }) { Ringing(cook, it, session, now, on, have, Modifier.animateItem()) }
            // A step that is ringing has said its piece above.
            if (g.ringing.none { it.id == g.current?.id }) item(key = "now") { Now(cook, g, session, now, on, have) }
            val timers = g.timers.filter { it.id != g.current?.id }
            items(timers, key = { "timer-${it.id}" }) { TimerRow(cook, it, session, now, on, Modifier.animateItem()) }
            val later = Planner.plan(cook.recipe, session, now).steps.filter { it.step.id != g.readyToStart?.id }
            if (later.isNotEmpty()) {
                item(key = "later") { Heading("Coming up", Modifier.padding(start = 4.dp, top = 14.dp)) }
                items(later, key = { "later-${it.step.id}" }) { Later(it, Modifier.animateItem()) }
            }
        }
    }
}

/** One mark for each thing the cook does. */
@Composable
private fun Progress(cook: Cook, session: CookSession) {
    val mine = cook.recipe.steps.filter { it.handsOn }
    val done = mine.count { session.isDone(it.id) }
    Row(
        Modifier.padding(start = 4.dp, end = 4.dp, top = 14.dp).fillMaxWidth().clearAndSetSemantics { contentDescription = "$done of ${mine.size} steps done" },
        Arrangement.spacedBy(5.dp),
    ) {
        repeat(mine.size) { i ->
            val color by animateColorAsState(if (i < done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant, label = "step done")
            Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(color))
        }
    }
}

/** The one thing to do now, readable from across the counter. Dark means act, pale means wait. */
@Composable
private fun Now(cook: Cook, g: Guidance, session: CookSession, now: Long, on: CookActions, have: Set<String>) {
    val colors = MaterialTheme.colorScheme
    AnimatedContent(
        g, contentKey = { (it.current ?: it.readyToStart)?.id ?: if (it.upNext != null) "free" else "idle" },
        transitionSpec = { (fadeIn(tween(260, 60)) + slideInVertically(tween(320)) { it / 6 }) togetherWith fadeOut(tween(120)) }, label = "now",
    ) { shown ->
        val step = shown.current ?: shown.readyToStart
        val next = shown.upNext
        if (step != null) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(colors.tertiary).padding(24.dp), Arrangement.spacedBy(18.dp)) {
                val ends = session.state(step.id).endsAt
                // Once it runs, the time matters more than the words, and it must be seen without scrolling.
                if (ends != null && ends > now) BigCountdown(ends, now, session.state(step.id).startedAt!!, colors.onTertiary, colors.secondary, Color.White.copy(alpha = 0.16f))
                Text(step.say, style = MaterialTheme.typography.headlineMedium, color = colors.onTertiary)
                Needed(cook, cook.recipe.neededFor(step), session, have, step.say)
                when {
                    ends != null && ends > now ->
                        step.doneWhen?.let { Text("Done when: $it", style = MaterialTheme.typography.bodyLarge, color = colors.onTertiary) }
                    ends == null && !step.timer -> Row(Modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Icon(Glyph.CLOCK, size = 20.dp, color = colors.onTertiary.copy(alpha = 0.8f))
                        Text("About ${Cook.spokenDuration(step.seconds.toLong())}", style = MaterialTheme.typography.titleMedium, color = colors.onTertiary.copy(alpha = 0.8f))
                    }
                }
            }
        } else if (next != null) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(colors.surfaceContainer).padding(24.dp)) {
                Text("You're free for", style = MaterialTheme.typography.headlineSmall)
                Text(countdown(next.startAt - now), style = MaterialTheme.typography.displayLarge, color = colors.primary)
                Text("Then", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall, color = colors.onSurfaceVariant)
                Text(next.step.say, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyLarge)
                SoftButton("Do it now", Modifier.padding(top = 16.dp)) { on.start(next.step.id) }
            }
        } else if (shown.ringing.isEmpty()) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(colors.surfaceContainer).padding(24.dp)) {
                Text("Nothing to do. I'll call you when a timer ends.", style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

@Composable
private fun BigCountdown(ends: Long, now: Long, started: Long, text: Color, color: Color, track: Color) =
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Ring((now - started).toFloat() / (ends - started).coerceAtLeast(1), 212.dp, 14.dp, color, track) {
            Text(countdown(ends - now), style = MaterialTheme.typography.displayLarge.let { if (ends - now >= 3_600_000) MaterialTheme.typography.displaySmall else it.copy(fontSize = 60.sp) }, color = text)
        }
    }

/** What to reach for, with amounts for the number of people. */
@Composable
private fun Needed(cook: Cook, named: List<Ingredient>, session: CookSession, have: Set<String>, say: String) {
    // Extras the cook doesn't have stay out of the way. If we know of no food at all, show everything.
    val needed = named.filter { have.isEmpty() || !it.optional || Suggest.match(it, have) != null }.map { Suggest.inKitchen(it, have) }
    if (needed.isEmpty()) return
    val scale = session.servings.toDouble() / cook.recipe.servings
    FlowRow(Modifier, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
        for (i in needed) Row(
            Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.13f)).padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            Picture(foodArt(i.uses.first()), 34.dp)
            Column {
                Text(i.name, style = MaterialTheme.typography.labelMedium, color = Color.White)
                val amount = i.quantity(scale)
                // "A little butter" isn't all of it.
                if (amount.isNotEmpty() && " a little " !in say) Text(amount, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun Ringing(cook: Cook, step: Step, session: CookSession, now: Long, on: CookActions, have: Set<String>, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val swing by rememberInfiniteTransition(label = "bell").animateFloat(-14f, 14f, infiniteRepeatable(tween(260), RepeatMode.Reverse), label = "bell")
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(colors.error).padding(22.dp), Arrangement.spacedBy(12.dp)) {
        Row(Modifier, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Icon(Glyph.BELL, Modifier.graphicsLayer { rotationZ = swing }, 32.dp, colors.onError)
            Text("+" + countdown(now - session.state(step.id).endsAt!!), style = MaterialTheme.typography.headlineMedium, color = colors.onError)
        }
        Text("${step.title}: time is up", style = MaterialTheme.typography.headlineLarge, color = colors.onError)
        listOfNotNull(step.doneWhen?.let { "Check: $it" }, step.onDone).forEach {
            Text(it, style = MaterialTheme.typography.bodyLarge, color = colors.onError)
        }
        Needed(cook, cook.recipe.neededAfter(step), session, have, step.onDone.orEmpty())
        Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(10.dp)) {
            SoftButton("It's done", Modifier.weight(1f), Glyph.CHECK, height = 64.dp, container = colors.onError, content = Color(0xFFA32712)) { on.finish(step.id) }
            SoftButton("+${shortDuration(step.moreSeconds)}", Modifier.weight(1f), height = 64.dp, container = Color(0x40000000), content = colors.onError) { on.more(step.id, step.moreSeconds) }
        }
    }
}

@Composable
private fun TimerRow(cook: Cook, step: Step, session: CookSession, now: Long, on: CookActions, modifier: Modifier) {
    val state = session.state(step.id)
    val ends = state.endsAt!!
    val started = state.startedAt!!
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.surfaceContainer).padding(16.dp)) {
        Row(Modifier, Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Ring((now - started).toFloat() / (ends - started).coerceAtLeast(1), 64.dp, 6.dp, colors.primary, colors.outlineVariant) {
                val food = cook.recipe.ingredients.firstOrNull { Foods.names(step.title + ". " + step.say, it) }
                if (food != null) Picture(foodArt(food.uses.first()), 34.dp) else Icon(Glyph.TIMER, size = 28.dp, color = colors.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(step.title, style = MaterialTheme.typography.titleLarge)
                Text("Until ${clockTime(ends)}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Text(countdown(ends - now), style = MaterialTheme.typography.displaySmall)
        }
        Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(10.dp)) {
            SoftButton("+1 min", Modifier.weight(1f), height = 48.dp) { on.more(step.id, 60) }
            SoftButton("Done early", Modifier.weight(1f), height = 48.dp) { on.finish(step.id) }
        }
    }
}

@Composable
private fun Later(p: PlannedStep, modifier: Modifier) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Icon(if (p.step.handsOn) Glyph.HAND else Glyph.TIMER, size = 24.dp, color = if (p.step.handsOn) MaterialTheme.colorScheme.primary else quiet)
        Column(Modifier.weight(1f)) {
            Text(p.step.title, style = MaterialTheme.typography.titleMedium)
            val length = shortDuration(p.step.seconds)
            Text(if (p.step.handsOn) length else "$length by itself", style = MaterialTheme.typography.bodySmall, color = quiet)
        }
        Text(clockTime(p.startAt), style = MaterialTheme.typography.titleMedium, color = quiet)
    }
}

@Composable
private fun BottomBar(g: Guidance, on: CookActions) {
    val haptics = LocalHapticFeedback.current
    Column(
        Modifier.fillMaxWidth().bottomBar()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        val current = g.current
        val ready = g.readyToStart
        val big = Modifier.heightIn(min = 80.dp)
        val tap = { action: () -> Unit -> haptics.performHapticFeedback(HapticFeedbackType.Confirm); action() }
        when {
            // A ringing step has its own buttons.
            current != null && g.ringing.none { it.id == current.id } ->
                BigButton(if (current.timer) "Done early" else "Done", big, glyph = Glyph.CHECK) { tap { on.finish(current.id) } }
            ready != null -> BigButton(
                if (ready.timer) "Start ${shortDuration(ready.seconds)} timer" else "Start", big, glyph = if (ready.timer) Glyph.TIMER else null,
            ) { tap { on.start(ready.id) } }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            SoftButton("Say it again", Modifier.weight(1f), Glyph.SPEAK, onClick = on.repeat)
            SoftButton("Undo last tap", Modifier.weight(1f), Glyph.UNDO, enabled = on.canUndo, onClick = on.undo)
        }
    }
}

@Composable
private fun Finished(title: String, recipeId: String, onClose: () -> Unit) {
    val look = dishLook(recipeId)
    val grown = remember { Animatable(0.8f) }
    LaunchedEffect(Unit) { grown.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    StatusBarIcons(dark = true)
    Column(Modifier.fillMaxSize().background(look.table).systemBarsPadding().padding(24.dp)) {
        Text("Enjoy your meal", Modifier.padding(top = 20.dp).semantics { heading() }, style = MaterialTheme.typography.displayMedium.copy(fontSize = 52.sp, lineHeight = 52.sp), color = Ink)
        Text("$title is ready.", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyLarge, color = Ink)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            Picture(look.art, minOf(maxWidth, maxHeight), Modifier.graphicsLayer { scaleX = grown.value; scaleY = grown.value })
        }
        SoftButton("Back to my ingredients", Modifier.fillMaxWidth(), height = 72.dp, container = Ink, content = Color.White, onClick = onClose)
    }
}

/** Alerts play at alarm volume, so warn if that is off. */
@Composable
private fun SilentWarning() {
    val audio = LocalContext.current.getSystemService(AudioManager::class.java)
    if (audio.getStreamVolume(AudioManager.STREAM_ALARM) > 0) return
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).border(2.dp, colors.error, RoundedCornerShape(20.dp)).padding(14.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Icon(Glyph.BELL, size = 26.dp, color = colors.error)
        Text("Your alarm volume is off, so you won't hear timers. Turn it up in Settings.", style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun KeepScreenOn() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

@Composable
private fun clockTime(at: Long): String = DateFormat.getTimeFormat(LocalContext.current).format(Date(at))

fun countdown(ms: Long): String {
    val s = (ms.coerceAtLeast(0) + 999) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

fun shortDuration(seconds: Int): String = when {
    seconds < 60 -> "$seconds sec"
    seconds % 60 == 0 -> "${seconds / 60} min"
    else -> "${seconds / 60} min ${seconds % 60} sec"
}
