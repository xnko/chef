package app.chef.cook

import android.app.Application
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.chef.engine.Foods
import app.chef.engine.RecipeBook
import org.junit.Assert.assertNotSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Draws every picture on one sheet, to look at in app/build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class)
class ArtTest {
    private fun sheet(name: String, columns: Int, cell: Int, drawings: List<Drawing>) {
        val rows = (drawings.size + columns - 1) / columns
        val image = ImageBitmap(columns * cell, rows * cell)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(image.width.toFloat(), image.height.toFloat())) {
            drawRect(Color(0xFFF5EFF6))
            drawings.forEachIndexed { i, d ->
                translate((i % columns * cell).toFloat(), (i / columns * cell).toFloat()) {
                    inset(0f, 0f, size.width - cell, size.height - cell) { inset(cell * 0.08f) { draw(d) } }
                }
            }
        }
        val file = File("build/screens/$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use { image.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun `every food has its own picture`() {
        for (f in Foods.all) assertNotSame(f.name, foodArt("no such food"), foodArt(f.name))
        sheet("art-foods", 10, 150, Foods.all.map { foodArt(it.name) })
    }

    @Test fun `every dish has its own picture`() {
        for (r in RecipeBook.all) check(hasLook(r.id)) { r.title }
        sheet("art-dishes", 7, 240, RecipeBook.all.map { r -> { fill(Pen.box(-9, -9, 118, 118, 10), dishLook(r.id).table); dishLook(r.id).art(this) } })
    }

    @Test fun icons() = sheet("art-icons", 8, 120, Glyph.entries.map { g -> { g.paths.forEach { line(it, Color(0xFF3A1547), 8.5f) } } })
}
