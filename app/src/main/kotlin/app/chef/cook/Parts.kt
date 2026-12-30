package app.chef.cook

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The next thing to do. One per screen. */
@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, glyph: Glyph? = null, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick, modifier.fillMaxWidth().heightIn(min = 68.dp), enabled = enabled, shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(colors.secondary, colors.onSecondary, colors.secondaryContainer, colors.onSurfaceVariant),
    ) { Label(text, glyph, MaterialTheme.typography.titleLarge) }
}

@Composable
fun SoftButton(
    text: String, modifier: Modifier = Modifier, glyph: Glyph? = null, enabled: Boolean = true, height: Dp = 56.dp,
    container: Color = MaterialTheme.colorScheme.secondaryContainer, content: Color = MaterialTheme.colorScheme.onSecondaryContainer, onClick: () -> Unit,
) = Button(
    onClick, modifier.heightIn(min = height), enabled = enabled, shape = RoundedCornerShape(18.dp),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    colors = ButtonDefaults.buttonColors(container, content, container.copy(alpha = 0.5f), content.copy(alpha = 0.45f)),
) { Label(text, glyph, MaterialTheme.typography.labelLarge) }

@Composable
private fun RowScope.Label(text: String, glyph: Glyph?, style: TextStyle) {
    if (glyph != null) { Icon(glyph); Spacer(Modifier.width(10.dp)) }
    Text(text, style = style)
}

@Composable
fun RoundButton(
    glyph: Glyph, says: String, modifier: Modifier = Modifier, enabled: Boolean = true,
    container: Color = MaterialTheme.colorScheme.secondaryContainer, content: Color = MaterialTheme.colorScheme.onSecondaryContainer, onClick: () -> Unit,
) = Box(
    modifier.size(48.dp).clip(CircleShape).background(if (enabled) container else container.copy(alpha = 0.4f))
        .clickable(enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = says },
    contentAlignment = Alignment.Center,
) { Icon(glyph, size = 22.dp, color = if (enabled) content else content.copy(alpha = 0.4f)) }

/** A text button that lines up with the text around it. */
@Composable
fun TextLink(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) = Row(
    modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 14.dp),
    Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    Icon(Glyph.NEXT, size = 16.dp, color = MaterialTheme.colorScheme.primary)
}

@Composable
fun Heading(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)

@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) =
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = color)

/** A dish on its table. */
@Composable
fun DishTile(recipeId: String, modifier: Modifier = Modifier, art: Dp, corner: Dp = 24.dp) {
    val look = dishLook(recipeId)
    Box(modifier.clip(RoundedCornerShape(corner)).background(look.table), contentAlignment = Alignment.Center) { Picture(look.art, art) }
}

/** Fills up clockwise as time passes. */
@Composable
fun Ring(progress: Float, size: Dp, width: Dp, color: Color, track: Color, content: @Composable () -> Unit) = Box(
    Modifier.size(size).drawBehind {
        val w = width.toPx()
        val box = Size(this.size.width - w, this.size.height - w)
        drawArc(track, 0f, 360f, false, Offset(w / 2, w / 2), box, style = Stroke(w))
        if (progress > 0f) drawArc(color, -90f, 360f * progress.coerceAtMost(1f), false, Offset(w / 2, w / 2), box, style = Stroke(w, cap = StrokeCap.Round))
    },
    contentAlignment = Alignment.Center,
) { content() }

/** Buttons at the bottom of a list. The list fades out above them. */
@Composable
fun Modifier.bottomBar(): Modifier {
    val color = MaterialTheme.colorScheme.background
    return drawBehind {
        val fade = 22.dp.toPx()
        drawRect(Brush.verticalGradient(listOf(color.copy(alpha = 0f), color), -fade, 0f), Offset(0f, -fade), Size(size.width, fade + 1))
    }.background(color).navigationBarsPadding()
}
