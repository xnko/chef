package app.chef.cook

import androidx.compose.ui.graphics.Color
import app.chef.cook.Pen.Companion.box
import app.chef.cook.Pen.Companion.oval

/** A dish seen from above, and the colour of the table it stands on. */
class DishLook(val table: Color, val art: Drawing)

fun dishLook(recipeId: String): DishLook = looks[recipeId] ?: DishLook(Lilac, plate {})

internal fun hasLook(recipeId: String) = recipeId in looks

private val Sky = Color(0xFFA9D3EE)
private val Pink = Color(0xFFF6B9C4)
private val Sage = Color(0xFFBFD99A)
private val Yolk = Color(0xFFFBD25A)
private val Lilac = Color(0xFFD3BDE4)
private val Peach = Color(0xFFFBBE92)

private val China = Color(0xFFFFFCF8)
private val ChinaShade = Color(0xFFDCD0DC)
private val Leaf = Color(0xFF4C9A3F)
private val DarkLeaf = Color(0xFF2F7038)
private val Noodle = Color(0xFFF7D46E)
private val TomatoRed = Color(0xFFDB3B24)
private val Cream = Color(0xFFFFF6E4)

private fun Pen.shadow() = dot(54, 55, 44, Color(0x332B1730))

private fun plate(food: Drawing): Drawing = {
    shadow()
    solid(oval(50, 50, 45, 45), China, ChinaShade)
    dot(50, 50, 34, Color(0xFFF1E8EF))
    food()
}

private fun bowl(glaze: Color, filling: Color, food: Drawing): Drawing = {
    shadow()
    solid(oval(50, 50, 45, 45), glaze)
    dot(50, 50, 38, glaze.deeper(0.35f))
    dot(51, 51, 36, filling)
    within(oval(51, 51, 36, 36)) { food() }
}

private fun pan(filling: Color, food: Drawing): Drawing = {
    line("M76 24 L97 3", Color(0x332B1730), 11f)
    line("M74 22 L94 2", Color(0xFF5B4A66), 9f)
    dot(51, 58, 40, Color(0x332B1730))
    solid(oval(47, 54, 40, 40), Color(0xFF4A3B55))
    dot(48, 55, 34, filling)
    within(oval(48, 55, 34, 34)) { put(48, 55, 1) { food() } }
}

private fun Pen.noodles(color: Color, radius: Number = 25) = scatter(30, radius) { x, y, i ->
    line(oval(x, y, 7 + i % 3 * 2, 6 + i % 4 * 1.6f), if (i % 3 == 0) color.deeper(0.18f) else color, 2.8f)
}

private fun Pen.herbs(n: Int, radius: Number, x: Number = 50, y: Number = 50) = scatter(n, radius, x, y) { a, b, i ->
    put(a, b, 0.07, i * 67) { fill("M50 96 C14 76 14 30 50 4 C86 30 86 76 50 96Z", if (i % 2 == 0) Leaf else DarkLeaf) }
}

private fun Pen.leafAt(x: Number, y: Number, size: Number, degrees: Number, color: Color = Leaf) = put(x, y, size, degrees) {
    solid("M50 96 C14 76 14 30 50 4 C86 30 86 76 50 96Z", color)
    line("M50 88 V26", color.deeper(), 5f)
}

private fun Pen.rice(x: Number, y: Number, radius: Number) {
    ball(x, y, radius.toFloat() + 2, Color(0xFFFBF7F2))
    scatter(26, radius, x, y) { a, b, i -> put(a, b, 1, i * 50) { line("M48.6 50 H51.4", if (i % 2 == 0) Color.White else Color(0xFFE2D8E2), 1.9f) } }
}

private fun Pen.tomatoSlice(x: Number, y: Number, r: Number) = put(x, y, r.toFloat() / 50) {
    dot(50, 50, 48, TomatoRed); dot(50, 50, 40, Color(0xFFF2684F))
    for (a in 0..3) turn(a * 90 + 45) { fill(oval(50, 29, 11, 13), Color(0xFFC92F1C)); dot(47, 28, 2.6, Yolk); dot(54, 32, 2.6, Yolk) }
}

private fun Pen.cucumberSlice(x: Number, y: Number, r: Number) = put(x, y, r.toFloat() / 50) {
    dot(50, 50, 48, DarkLeaf); dot(50, 50, 41, Color(0xFFDDEFB2))
    for (a in 0..5) turn(a * 60) { fill(oval(50, 30, 4, 8), Color(0xFFF7FBE4)) }
}

private fun Pen.lemonSlice(x: Number, y: Number, r: Number) = put(x, y, r.toFloat() / 50) {
    dot(50, 50, 48, Color(0xFFF6BE24)); dot(50, 50, 42, Color(0xFFFFF7D2))
    for (a in 0..7) turn(a * 45) { fill("M50 46 L38 17 C44 11 56 11 62 17Z", Color(0xFFFBDD55)) }
}

private fun Pen.cube(x: Number, y: Number, size: Number, degrees: Number, color: Color) = put(x, y, size.toFloat() / 50, degrees) {
    solid(box(25, 25, 50, 50, 9), color, color.deeper(0.17f))
}

private fun Pen.friedEgg(x: Number, y: Number, size: Number, degrees: Number) = put(x, y, size, degrees) {
    solid("M50 10 C72 6 92 24 90 46 C96 66 80 90 58 88 C40 96 14 86 12 64 C4 42 24 12 50 10Z", Color(0xFFFFFBF2), Color(0xFFE9DCE0))
    ball(50, 48, 20, Color(0xFFFAB823)); line("M39 45 C40 40 43 37 47 36", Color.White.copy(alpha = 0.7f), 4.5f)
}

private fun Pen.swirl(color: Color) = line("M50 50 C56 44 64 52 56 60 C44 68 32 56 38 42 C46 26 70 30 74 48", color, 3.6f)

private fun Pen.sausage(x: Number, y: Number, size: Number, degrees: Number) = put(x, y, size, degrees) {
    line("M12 40 C34 26 66 26 88 40", Color(0xFF8F3F22), 22f); line("M12 38 C34 24 66 24 88 38", Color(0xFFBF5C32), 16f)
    line("M26 28 C36 23 46 22 52 22", Color.White.copy(alpha = 0.45f), 4f)
}

private fun Pen.potato(x: Number, y: Number, degrees: Number, size: Number = 0.17) = put(x, y, size, degrees) {
    solid(oval(50, 50, 48, 36), Color(0xFFF3C65F)); line("M24 44 H70", Color(0xFFC98B32), 8f)
}

private fun tray(food: Drawing): Drawing = {
    fill(box(9, 19, 86, 72, 12), Color(0x332B1730)); solid(box(5, 14, 86, 72, 12), Color(0xFF6A5A75)); fill(box(11, 20, 74, 60, 8), Color(0xFF51435C))
    food()
}

private fun Pen.toast(x: Number, y: Number, size: Number, degrees: Number) = put(x, y, size, degrees) { foodArt("bread")() }

/** Soft folds of scrambled egg. */
private fun Pen.curds(n: Int, radius: Number, size: Float) = scatter(n, radius) { x, y, i -> (size + i % 3).let { r -> solid(oval(x, y, r, r * 0.85f), if (i % 3 == 0) Color(0xFFFFE27E) else Color(0xFFFFCE45), Color(0xFFEDA32E)) } }

private val looks: Map<String, DishLook> = mapOf(
    "tomato-pasta" to DishLook(Sky, bowl(Color(0xFF3F7FBF), Color(0xFFE9A53C)) {
        noodles(Noodle, 30)
        scatter(9, 21) { x, y, i -> ball(x, y, 5.5f + i % 3, TomatoRed) }
        leafAt(45, 45, 0.22, -40); leafAt(58, 47, 0.22, 50); leafAt(51, 58, 0.2, 170)
    }),
    "chicken-rice" to DishLook(Yolk, plate {
        rice(35, 60, 14)
        for ((i, y) in listOf(66, 71, 76).withIndex()) line("M${50 + i * 2} $y C60 ${y - 6} 68 ${y - 8} ${76 - i * 3} ${y - 9}", if (i % 2 == 0) Leaf else DarkLeaf, 4.4f)
        put(52, 38, 0.52, -4) { foodArt("chicken")() }
        herbs(5, 9, 35, 58)
    }),
    "salmon-potatoes" to DishLook(Sage, plate {
        for ((x, y, r) in listOf(Triple(30, 62, 20), Triple(42, 70, -30), Triple(56, 73, 60), Triple(35, 74, 0), Triple(26, 50, 80))) potato(x, y, r)
        put(54, 43, 0.56, -12) { foodArt("salmon")() }
        lemonSlice(74, 66, 9)
        herbs(7, 12, 54, 42)
    }),
    "lentil-soup" to DishLook(Lilac, bowl(Color(0xFF3E8A83), Color(0xFFEE8A3C)) {
        scatter(34, 33) { x, y, i -> dot(x, y, 1.7, if (i % 2 == 0) Color(0xFFD9702A) else Color(0xFFFBAA62)) }
        swirl(Cream); herbs(8, 17)
    }),
    "omelette" to DishLook(Pink, plate {
        solid("M20 46 C26 22 76 20 82 46 C84 62 70 74 50 74 C30 74 17 62 20 46Z", Color(0xFFFFCE45), Color(0xFFE59F2B))
        fill("M20 47 C34 60 68 60 82 47 C84 62 70 74 50 74 C30 74 17 62 20 47Z", Color(0xFFFFDE72))
        fill("M23 53 C36 64 66 64 79 53 C76 60 72 61 68 60 L65 67 L60 62 L52 65 L47 71 L43 63 L35 62 L31 65Z", Color(0xFFFFF0B8))
        line("M36 36 C40 32 46 31 50 31 M58 34 L64 37", Color(0xFFD98C28), 3f)
        herbs(8, 17, 50, 40)
    }),
    "shakshuka" to DishLook(Yolk, pan(TomatoRed) {
        scatter(18, 32) { x, y, i -> dot(x, y, 3.4f + i % 3, if (i % 2 == 0) Color(0xFFC12C1A) else Color(0xFFEE5B3C)) }
        friedEgg(36, 38, 0.28, 0); friedEgg(64, 42, 0.27, 80); friedEgg(48, 66, 0.28, 200)
        herbs(12, 29)
    }),
    "stir-fry" to DishLook(Peach, bowl(Color(0xFFC2352F), Color(0xFFFBF7F2)) {
        rice(34, 62, 24)
        for ((x, y, r) in listOf(Triple(58, 32, 0), Triple(74, 50, 40), Triple(42, 34, -30), Triple(64, 68, 90))) put(x, y, 0.24, r) { foodArt("broccoli")() }
        for ((x, y, r) in listOf(Triple(50, 44, 0), Triple(66, 42, 30), Triple(54, 58, 70), Triple(74, 64, 20), Triple(33, 38, 50))) put(x, y, 0.13, r) {
            solid(oval(50, 50, 48, 38), Color(0xFFF58A2E)); dot(48, 48, 14, Color(0xFFFBB469))
        }
        for ((x, y, r) in listOf(Triple(48, 28, 20), Triple(64, 54, 80), Triple(56, 76, 140))) put(x, y, 0.2, r) { line("M10 50 C30 30 70 30 90 50", Yolk, 18f) }
    }),
    "chicken-curry" to DishLook(Sky, bowl(Color(0xFF6B2F7D), Color(0xFFEFAF35)) {
        rice(30, 34, 18)
        for ((x, y, r) in listOf(Triple(58, 40, 10), Triple(70, 56, 50), Triple(50, 60, 30), Triple(60, 74, 70), Triple(36, 66, 0))) cube(x, y, 13, r, Color(0xFFF6D79C))
        leafAt(64, 30, 0.2, 60, DarkLeaf); leafAt(46, 74, 0.2, -50, DarkLeaf); leafAt(60, 58, 0.18, 120, Leaf)
        line("M44 48 C52 44 56 52 64 48", Cream, 2.6f); herbs(6, 10, 30, 34)
    }),
    "bolognese" to DishLook(Sage, plate {
        noodles(Noodle, 24)
        scatter(20, 15) { x, y, i -> ball(x, y, 5, if (i % 3 == 0) TomatoRed else Color(0xFFA83A26)) }
        scatter(12, 14) { x, y, i -> put(x, y, 1, i * 40) { line("M48 50 H52", Cream, 1.7f) } }
        leafAt(46, 47, 0.18, -50); leafAt(57, 48, 0.18, 40)
    }),
    "potato-omelette" to DishLook(Lilac, plate {
        solid(oval(50, 50, 32, 32), Color(0xFFF7BD3E), Color(0xFFD88F27))
        within(oval(50, 50, 32, 32)) {
            scatter(13, 28) { x, y, i -> dot(x, y, 7.4, if (i % 2 == 0) Color(0xFFFFE08A) else Color(0xFFFFD468)); line("M${x - 3} $y L${x + 2} ${y + 1}", Color(0xFFDD9A35), 1.6f) }
            line("M34 30 C40 34 44 30 48 34 M58 62 C64 58 68 64 74 60", Color(0xFFC98B9F), 2f)
        }
        fill("M50 50 L84 38 L88 62Z", Color(0xFFF1E8EF)); fill("M50 50 L82 38 L82 42 L52 52Z", Color(0xFFD88F27))
        herbs(6, 16, 42, 52)
    }),
    "mushroom-pasta" to DishLook(Peach, bowl(Color(0xFF8A6A54), Color(0xFFF1DDB0)) {
        noodles(Color(0xFFFBE6B0), 30)
        for ((x, y, r) in listOf(Triple(40, 38, -20), Triple(63, 44, 30), Triple(46, 62, 160), Triple(66, 66, 70), Triple(32, 54, 100))) put(x, y, 0.2, r) {
            solid("M37 56 H63 C60 70 67 80 64 90 H36 C33 80 40 70 37 56Z", Color(0xFFF6EADB)); solid("M8 54 C8 26 29 10 50 10 C71 10 92 26 92 54 C80 62 64 56 50 58 C36 56 20 62 8 54Z", Color(0xFFB98A62))
        }
        herbs(10, 24)
    }),
    "chickpea-curry" to DishLook(Pink, bowl(Color(0xFF2F7038), Color(0xFFD9682B)) {
        leafAt(36, 36, 0.28, -40, DarkLeaf); leafAt(68, 40, 0.26, 60, DarkLeaf); leafAt(48, 72, 0.28, 170, DarkLeaf); leafAt(72, 66, 0.22, 110)
        scatter(17, 28) { x, y, _ -> ball(x, y, 5, Color(0xFFF8D892)) }
        line("M34 56 C42 48 50 60 60 50", Cream, 3f)
    }),
    "roast-vegetables" to DishLook(Sky, tray {
        val bits = listOf(TomatoRed, Color(0xFF7FB84E), Color(0xFFF9CB36), Color(0xFF8E4FA0), Color(0xFFF2812B))
        for (row in 0..3) for (col in 0..4) cube(20 + col * 14 + row % 2 * 3, 28 + row * 14, 13 + (row + col) % 3 * 1.6f, row * 31 + col * 47, bits[(row * 2 + col) % 5])
        for ((x, y, r) in listOf(Triple(30, 36, 10), Triple(56, 32, 40), Triple(72, 50, 20), Triple(42, 58, 60), Triple(62, 68, 15), Triple(26, 66, 35))) cube(x, y, 8, r, Cream)
        herbs(12, 28, 48, 50)
    }),
    "quesadillas" to DishLook(Sage, plate {
        for (a in listOf(-58, 62, 182)) put(50, 51, 0.92, a) {
            fill("M50 47 L26 21 C40 10 60 10 74 21Z", Color(0xFFFFC93F))
            solid("M50 43 L27 17 C40 7 60 7 73 17Z", Color(0xFFF3D399))
            for ((x, y) in listOf(40 to 18, 52 to 14, 60 to 21, 49 to 27)) fill(oval(x, y, 3.4, 2), Color(0xFFC98B45))
        }
        dot(50, 51, 8, China); dot(50, 51, 6.4, TomatoRed); herbs(3, 3, 50, 51)
    }),
    "sausage-mash" to DishLook(Yolk, plate {
        solid("M22 54 C18 36 38 24 54 30 C72 30 78 48 70 60 C62 76 28 74 22 54Z", Color(0xFFFFEDB5), Color(0xFFE9C978))
        line("M34 44 C42 38 48 48 58 42 M34 54 C42 48 50 58 62 52", Color(0xFFE9C978), 2.6f)
        sausage(56, 56, 0.56, -24); sausage(60, 69, 0.52, -18)
        for ((x, y) in listOf(30 to 70, 36 to 74, 28 to 63, 43 to 78)) put(x, y, 0.1, x * 9) { line("M10 50 C30 20 70 20 90 50", Color(0xFFB57A3C), 26f) }
    }),
    "tuna-pasta" to DishLook(Pink, bowl(Color(0xFF6FA8DC), Color(0xFFF0CB62)) {
        noodles(Color(0xFFFBDF86), 30)
        for ((x, y, r) in listOf(Triple(40, 42, 0), Triple(60, 38, 40), Triple(50, 60, 70), Triple(68, 60, 20), Triple(34, 62, 50))) cube(x, y, 10, r, Color(0xFFE9C3AE))
        for ((x, y, r) in listOf(Triple(50, 34, 10), Triple(62, 50, 80), Triple(40, 72, 130), Triple(30, 48, 60))) put(x, y, 0.09, r) { line(oval(50, 50, 34, 34), TomatoRed, 24f) }
        herbs(10, 24); lemonSlice(70, 34, 11)
    }),
    "beef-chilli" to DishLook(Sage, bowl(Color(0xFFE9B04A), Color(0xFF9C2F1E)) {
        scatter(26, 32) { x, y, i -> ball(x, y, 4.2f + i % 3, if (i % 2 == 0) Color(0xFF7E2A1C) else Color(0xFFB8442B)) }
        for ((x, y, r) in listOf(Triple(60, 34, 20), Triple(70, 54, 80), Triple(56, 70, 40), Triple(38, 74, 10), Triple(52, 52, 130))) put(x, y, 0.14, r) { solid("M10 50 C10 20 90 20 90 50 C90 86 64 76 50 66 C36 76 10 86 10 50Z", Color(0xFF5A1D25)) }
        for ((x, y, r) in listOf(Triple(48, 38, 20), Triple(64, 62, 60), Triple(44, 64, 10))) cube(x, y, 6.5, r, Color(0xFFF9CB36))
        rice(32, 40, 15); herbs(5, 8, 32, 40)
    }),
    "tomato-salad" to DishLook(Yolk, plate {
        for ((x, y) in listOf(34 to 34, 64 to 32, 72 to 58, 46 to 72, 28 to 58)) tomatoSlice(x, y, 13)
        for ((x, y) in listOf(50 to 28, 74 to 44, 60 to 70, 32 to 70, 26 to 45, 50 to 50)) cucumberSlice(x, y, 10)
        for ((x, y, r) in listOf(Triple(42, 44, 10), Triple(60, 46, 40), Triple(54, 62, 20), Triple(38, 58, 60))) cube(x, y, 9, r, Cream)
        for ((x, y) in listOf(48 to 38, 66 to 56, 40 to 66)) { ball(x, y, 4.2, Color(0xFF4A2A4F)); dot(x, y, 1.6, Color(0xFF2B1730)) }
        herbs(9, 24)
    }),
    "pancakes" to DishLook(Sky, plate {
        for ((x, y) in listOf(54 to 56, 47 to 52, 51 to 47)) { solid(oval(x, y, 28, 28), Color(0xFFF1C987), Color(0xFFC98B45)); dot(x, y, 23.5, Color(0xFFD9964B)) }
        fill("M34 44 C38 30 62 28 68 40 C74 50 70 58 72 66 C72 71 66 71 66 66 C66 60 60 62 58 58 C54 54 50 60 48 66 C46 72 40 70 41 64 C42 56 32 54 34 44Z", Color(0xFFF5AE2A))
        cube(50, 43, 13, 12, Color(0xFFFFE98F))
        lemonSlice(74, 72, 10)
    }),
    "carrot-soup" to DishLook(Lilac, bowl(Color(0xFFF7F1EA), Color(0xFFF58A2E)) {
        swirl(Cream); scatter(16, 26) { x, y, i -> if (i % 2 == 0) dot(x, y, 0.9, Color(0xFF5A2A18)) }
        herbs(9, 12, 46, 46)
    }),
    "eggs-on-toast" to DishLook(Sage, plate {
        toast(37, 45, 0.5, -10); toast(63, 56, 0.5, 8)
        friedEgg(37, 46, 0.38, -20); friedEgg(63, 57, 0.38, 70)
        scatter(14, 24) { x, y, i -> dot(x, y, 0.8, if (i % 2 == 0) Color(0xFF5A2A18) else DarkLeaf) }
    }),
    "vegetable-omelette" to DishLook(Sky, plate {
        solid(oval(50, 50, 32, 32), Color(0xFFFFCE45), Color(0xFFE59F2B)); dot(49, 49, 27, Color(0xFFFFDE72))
        for ((x, y, r) in listOf(Triple(38, 38, 10), Triple(62, 36, 50), Triple(66, 58, 100), Triple(44, 66, 20), Triple(32, 54, 70))) cube(x, y, 9, r, Color(0xFF7FB84E))
        for ((x, y, r) in listOf(Triple(50, 46, 20), Triple(54, 64, 80), Triple(48, 28, 130), Triple(70, 46, 60))) put(x, y, 0.12, r) { line("M10 50 C30 20 70 20 90 50", TomatoRed, 24f) }
        for ((x, y, r) in listOf(Triple(40, 52, -20), Triple(58, 50, 30))) put(x, y, 0.15, r) { solid("M8 54 C8 26 29 10 50 10 C71 10 92 26 92 54 C80 62 64 56 50 58 C36 56 20 62 8 54Z", Color(0xFFB98A62)) }
        herbs(9, 26)
    }),
    "tomato-eggs" to DishLook(Lilac, pan(Color(0xFFE8562F)) {
        curds(26, 29, 5f)
        for ((x, y, r) in listOf(Triple(38, 38, 10), Triple(62, 44, 50), Triple(46, 64, 80), Triple(68, 66, 20), Triple(30, 56, 30))) cube(x, y, 10, r, TomatoRed)
        herbs(12, 27)
    }),
    "garlic-pasta" to DishLook(Pink, plate {
        noodles(Noodle, 25)
        scatter(9, 21) { x, y, i -> put(x, y, 0.08, i * 50) { solid(oval(50, 50, 48, 30), Color(0xFFFFF3CF), Color(0xFFD9A548)) } }
        for ((x, y, r) in listOf(Triple(42, 38, 10), Triple(62, 56, 80), Triple(46, 64, 130), Triple(60, 38, 60))) put(x, y, 0.07, r) { line(oval(50, 50, 34, 34), TomatoRed, 26f) }
        herbs(12, 23)
    }),
    "cheese-pasta" to DishLook(Lilac, bowl(Color(0xFFE2703A), Color(0xFFF9BE3C)) {
        scatter(30, 32) { x, y, i -> put(x, y, 0.16, i * 53) { line("M14 66 C14 22 86 22 86 66", Color(0xFFDE9A25), 32f); line("M14 64 C14 20 86 20 86 64", Color(0xFFFFDA6B), 23f) } }
        scatter(16, 26) { x, y, i -> if (i % 2 == 0) dot(x, y, 1, Color(0xFF5A2A18)) }
    }),
    "egg-rice" to DishLook(Sage, bowl(Color(0xFF3F7FBF), Color(0xFFFBF7F2)) {
        rice(51, 51, 33)
        curds(9, 24, 3.6f)
        scatter(13, 29) { x, y, i -> cube(x + 2, y - 2, 6, i * 41, Color(0xFFF2812B)) }
        scatter(11, 27) { x, y, i -> put(x - 3, y + 3, 0.055, i * 70) { line(oval(50, 50, 30, 30), Leaf, 30f) } }
    }),
    "rice-beans" to DishLook(Peach, plate {
        rice(37, 48, 19)
        solid("M50 26 C72 24 86 44 78 62 C70 78 48 78 40 68 C52 62 58 44 50 26Z", Color(0xFFA9382A))
        for ((x, y, r) in listOf(Triple(60, 34, 20), Triple(70, 44, 80), Triple(62, 50, 40), Triple(72, 58, 10), Triple(60, 65, 130), Triple(50, 69, 60))) put(x, y, 0.13, r) { solid("M10 50 C10 20 90 20 90 50 C90 86 64 76 50 66 C36 76 10 86 10 50Z", Color(0xFF5A1D25)) }
        herbs(8, 13, 38, 48)
    }),
    "vegetable-soup" to DishLook(Yolk, bowl(Color(0xFF5C8F4A), Color(0xFFF0C063)) {
        val bits = listOf(Color(0xFFF2812B), Color(0xFFFFE9A8), Color(0xFF7FB84E), TomatoRed, Color(0xFFFFE9A8))
        scatter(19, 30) { x, y, i -> cube(x, y, 9 + i % 3 * 1.5f, i * 37, bits[i % 5]) }
        scatter(10, 32) { x, y, _ -> dot(x + 3, y + 2, 1.6, Color(0x99FFF3C4)) }
        herbs(9, 27)
    }),
    "roast-potatoes" to DishLook(Pink, tray {
        for (row in 0..3) for (col in 0..4) potato(20 + col * 14 + row % 2 * 3, 28 + row * 14, row * 41 + col * 67, 0.15f + (row + col) % 3 * 0.015f)
        herbs(12, 28, 48, 50)
    }),
    "chicken-potatoes" to DishLook(Lilac, tray {
        for ((x, y, r) in listOf(Triple(20, 28, 20), Triple(22, 44, 80), Triple(20, 60, 10), Triple(28, 73, 50), Triple(44, 74, 0), Triple(60, 74, 60), Triple(76, 70, 20), Triple(78, 54, 100), Triple(76, 28, 40), Triple(48, 26, 10))) potato(x, y, r, 0.15)
        put(40, 47, 0.42, -14) { foodArt("chicken")() }; put(63, 48, 0.42, 16) { foodArt("chicken")() }
        lemonSlice(62, 28, 7); herbs(9, 27, 48, 50)
    }),
    "sausage-tray" to DishLook(Sage, tray {
        for (row in 0..3) for (col in 0..4) potato(20 + col * 14 + row % 2 * 3, 28 + row * 14, row * 29 + col * 71, 0.15)
        sausage(36, 38, 0.42, -28); sausage(62, 46, 0.42, 22); sausage(42, 64, 0.42, -8)
        for ((x, y) in listOf(56 to 30, 26 to 54, 70 to 66)) put(x, y, 0.13, x * 9) { line("M10 50 C30 20 70 20 90 50", Color(0xFF8E4FA0), 20f) }
        herbs(7, 26, 48, 50)
    }),
    "cheese-toasties" to DishLook(Sky, plate {
        for ((x, y, a) in listOf(Triple(40, 42, -18), Triple(61, 60, 168))) put(x, y, 0.56, a) {
            fill("M6 86 L50 14 L96 88 C80 98 68 84 56 92 C44 98 30 84 6 86Z", Color(0xFFFFC93F))
            solid("M8 78 L46 10 Q50 4 54 10 L92 78 Q94 84 88 84 H12 Q6 84 8 78Z", Color(0xFFE2A354), Color(0xFFB8732F))
            for (l in listOf("M34 44 L58 76", "M44 28 L72 68", "M24 62 L36 78")) line(l, Color(0xFFB8732F), 5f)
        }
    }),
    "french-toast" to DishLook(Yolk, plate {
        toast(40, 43, 0.52, -14); toast(60, 57, 0.52, 10)
        for ((x, y) in listOf(38 to 42, 50 to 50, 62 to 56, 58 to 68)) put(x, y, 0.13) { dot(50, 50, 48, Color(0xFFF3D77C)); dot(50, 50, 38, Color(0xFFFFF4C9)); for (a in 0..2) turn(a * 120) { dot(50, 38, 4, Color(0xFF9A7B45)) } }
        scatter(26, 26) { x, y, _ -> dot(x, y, 0.9, Color.White) }
    }),
)
