package app.chef.cook

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.chef.cook.Pen.Companion.box
import app.chef.cook.Pen.Companion.oval

/** The app's icons: one weight, round ends, drawn on the same sheet as the food. */
enum class Glyph(vararg val paths: String) {
    CAMERA("M34 28 L40 17 H60 L66 28 H78 Q90 28 90 40 V72 Q90 84 78 84 H22 Q10 84 10 72 V40 Q10 28 22 28Z", oval(50, 55, 16, 16)),
    PHOTOS(box(10, 14, 80, 72, 12), "M12 74 L36 48 L56 68 L68 58 L88 76", oval(66, 36, 6, 6)),
    SEARCH(oval(44, 44, 28, 28), "M65 65 L86 86"),
    CLOCK(oval(50, 50, 39, 39), "M50 27 V50 L65 60"),
    TIMER(oval(50, 57, 33, 33), "M50 57 V39 M40 9 H60 M50 9 V24"),
    HAND("M30 56 V28 Q30 21 37 21 Q43 21 43 28 V48 V18 Q43 11 50 11 Q56 11 56 18 V48 V24 Q56 17 63 17 Q69 17 69 24 V52 V38 Q69 32 75 32 Q82 32 82 38 V62 Q82 90 54 90 Q38 90 30 77 L16 58 Q14 52 19 50 Q24 49 30 56Z"),
    BASKET("M12 42 H88 L79 84 H21Z", "M28 42 L42 14 M72 42 L58 14 M40 56 V70 M60 56 V70"),
    BACK("M56 20 L26 50 L56 80 M28 50 H82"),
    NEXT("M38 20 L68 50 L38 80"),
    CLOSE("M24 24 L76 76 M76 24 L24 76"),
    CHECK("M18 54 L40 76 L82 28"),
    PLUS("M50 18 V82 M18 50 H82"),
    MINUS("M18 50 H82"),
    SPEAK("M14 38 H30 L52 18 V82 L30 62 H14Z", "M66 36 Q76 50 66 64 M78 24 Q96 50 78 76"),
    UNDO("M34 16 L14 36 L34 56 M16 36 H60 Q86 36 86 60 Q86 84 60 84 H34"),
    BELL("M22 72 Q30 62 30 44 Q30 18 50 18 Q70 18 70 44 Q70 62 78 72Z", "M42 86 H58 M50 8 V16"),
}

@Composable
fun Icon(glyph: Glyph, modifier: Modifier = Modifier, size: Dp = 24.dp, color: Color = LocalContentColor.current) =
    Canvas(modifier.size(size)) { draw { glyph.paths.forEach { line(it, color, 8.5f) } } }
