package app.chef.cook

import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** A picture on a 100 by 100 sheet, lit from the top left. */
typealias Drawing = Pen.() -> Unit

@Composable
fun Picture(drawing: Drawing, size: Dp, modifier: Modifier = Modifier) {
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    val print = remember(drawing, pixels) { Prints.get(drawing, pixels) }
    Canvas(modifier.size(size)) {
        drawImage(print, dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()), filterQuality = FilterQuality.Medium)
    }
}

/** Finished drawings. Some have hundreds of shapes, too many to draw again for every frame. */
object Prints {
    private val made = object : LruCache<Pair<Drawing, Int>, ImageBitmap>(40_000) {
        override fun sizeOf(key: Pair<Drawing, Int>, value: ImageBitmap) = value.width * value.height * 4 / 1000
    }

    fun get(drawing: Drawing, pixels: Int): ImageBitmap {
        // A few fixed sizes, so that lists, tiles and chips can share.
        val size = SIZES.firstOrNull { it >= pixels } ?: pixels
        return made[drawing to size] ?: print(drawing, size).also { made.put(drawing to size, it) }
    }

    private fun print(drawing: Drawing, size: Int): ImageBitmap {
        val image = ImageBitmap(size, size)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image), Size(size.toFloat(), size.toFloat())) { draw(drawing) }
        image.prepareToDraw()
        return image
    }

    private val SIZES = listOf(96, 128, 192, 256, 384, 512)
}

fun DrawScope.draw(drawing: Drawing) {
    val scale = size.minDimension / 100f
    withTransform({ scale(scale, scale, Offset.Zero) }) { Pen(this).drawing() }
}

/** Draws with SVG path strings. Every solid gets a shaded edge on the side away from the light. */
class Pen(private val on: DrawScope) {
    fun fill(path: String, color: Color) = on.drawPath(parsed(path), color)

    fun solid(path: String, color: Color, shade: Color = color.deeper()) {
        on.drawPath(parsed(path), color)
        on.drawPath(edge(path), shade)
    }

    fun line(path: String, color: Color, width: Float = 4f) =
        on.drawPath(parsed(path), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

    fun dot(x: Number, y: Number, r: Number, color: Color) = on.drawCircle(color, r.toFloat(), Offset(x.toFloat(), y.toFloat()))
    fun ball(x: Number, y: Number, r: Number, color: Color) = solid(oval(x, y, r, r), color)
    fun glint(path: String) = line(path, Color.White.copy(alpha = 0.5f), 4.5f)

    fun turn(degrees: Number, block: Drawing) = on.withTransform({ rotate(degrees.toFloat(), Offset(50f, 50f)) }) { Pen(this).block() }

    /** Another drawing, smaller, with its middle at [x], [y]. */
    fun put(x: Number, y: Number, scale: Number, degrees: Number = 0, block: Drawing) = on.withTransform({
        translate(x.toFloat() - 50f, y.toFloat() - 50f)
        scale(scale.toFloat(), scale.toFloat(), Offset(50f, 50f))
        rotate(degrees.toFloat(), Offset(50f, 50f))
    }) { Pen(this).block() }

    fun within(path: String, block: Drawing) = on.clipPath(parsed(path)) { Pen(this).block() }

    /** Spreads [n] things evenly over a disc, always in the same places. */
    fun scatter(n: Int, radius: Number, x: Number = 50, y: Number = 50, block: Pen.(Float, Float, Int) -> Unit) {
        for (i in 0 until n) {
            val r = radius.toFloat() * sqrt((i + 0.5f) / n)
            val a = i * 2.39996f
            block(x.toFloat() + r * cos(a), y.toFloat() + r * sin(a), i)
        }
    }

    companion object {
        private val paths = ConcurrentHashMap<String, Path>()
        private val edges = ConcurrentHashMap<String, Path>()

        private fun parsed(path: String) = paths.getOrPut(path) { PathParser().parsePathString(path).toPath() }
        private fun edge(path: String) = edges.getOrPut(path) {
            val moved = Path().apply { addPath(parsed(path), Offset(-6f, -6f)) }
            Path.combine(PathOperation.Difference, parsed(path), moved)
        }

        fun oval(x: Number, y: Number, rx: Number, ry: Number): String {
            val (a, b) = rx.toFloat() to ry.toFloat()
            return "M${x.toFloat() - a} ${y.toFloat()} a$a $b 0 1 0 ${2 * a} 0 a$a $b 0 1 0 ${-2 * a} 0Z"
        }

        fun box(x: Number, y: Number, w: Number, h: Number, r: Number): String {
            val (l, t) = x.toFloat() to y.toFloat()
            val (ww, hh) = w.toFloat() to h.toFloat()
            val c = r.toFloat()
            return "M${l + c} $t h${ww - 2 * c} q$c 0 $c $c v${hh - 2 * c} q0 $c ${-c} $c h${-(ww - 2 * c)} q${-c} 0 ${-c} ${-c} v${-(hh - 2 * c)} q0 ${-c} $c ${-c}Z"
        }
    }
}

fun Color.deeper(by: Float = 0.2f) = lerp(this, Color(0xFF2B1730), by)
