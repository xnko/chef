package app.chef.cook

import androidx.compose.ui.graphics.Color
import app.chef.cook.Pen.Companion.box
import app.chef.cook.Pen.Companion.oval

private val Red = Color(0xFFE23B25)
private val Green = Color(0xFF4C9A3F)
private val DeepGreen = Color(0xFF2F7038)
private val PaleGreen = Color(0xFFB9D978)
private val Orange = Color(0xFFF2812B)
private val Yellow = Color(0xFFF9CB36)
private val Brown = Color(0xFFC0894F)
private val DarkBrown = Color(0xFF7A4A2C)
private val Milk = Color(0xFFFBF6EE)
private val MilkShade = Color(0xFFDDD0DC)
private val Purple = Color(0xFF6B2F7D)
private val Steel = Color(0xFFC9CDD6)
private val Blue = Color(0xFF3F7FBF)

/** The picture for a food in foods.txt. */
fun foodArt(name: String): Drawing = art[name] ?: basket

private val basket: Drawing = {
    line("M22 46 C24 14 76 14 78 46", Brown.deeper(), 6f)
    solid("M10 44 H90 L80 88 C78 92 22 92 20 88Z", Brown)
    line("M18 58 H82 M21 72 H79", Brown.deeper(), 3f)
}

private const val BULB = "M50 14 C53 27 62 31 73 37 C92 49 92 73 76 83 C68 88 58 88 50 90 C42 88 32 88 24 83 C8 73 8 49 27 37 C38 31 47 27 50 14Z"

private fun long(skin: Color, stripe: Color, slice: Color?): Drawing = {
    turn(-36) {
        solid("M10 50 C10 38 20 36 30 36 H76 C90 36 96 42 96 50 C96 58 90 64 76 64 H30 C20 64 10 62 10 50Z", skin)
        line("M26 45 H82 M24 55 H80", stripe, 2.5f)
        if (slice == null) solid("M14 42 L2 44 V56 L14 58Z", skin.deeper())
    }
    if (slice != null) {
        ball(74, 74, 19, skin)
        dot(74, 74, 15.5, slice)
        for (a in 0..5) put(74, 74, 1, a * 60) { fill(oval(50, 42, 1.6, 3), Milk) }
    }
}

private fun sprig(leaf: Color, block: Pen.(Color) -> Unit): Drawing = {
    line("M50 94 C50 70 50 46 50 22", leaf.deeper(), 4.5f)
    block(leaf)
}

private fun Pen.leaf(x: Number, y: Number, scale: Number, degrees: Number, color: Color) = put(x, y, scale, degrees) {
    solid("M50 96 C14 76 14 30 50 4 C86 30 86 76 50 96Z", color)
    line("M50 88 V26", color.deeper(), 4f)
}

private fun Pen.frill(x: Number, y: Number, r: Float, color: Color) {
    for ((dx, dy) in listOf(-0.7f to 0.1f, 0.7f to 0.1f, -0.35f to -0.55f, 0.4f to -0.5f, 0f to 0.35f)) ball(x.toFloat() + dx * r, y.toFloat() + dy * r, r * 0.55f, color)
}

private fun cluster(color: Color, block: Pen.(Float, Float) -> Unit = { _, _ -> }): Drawing = {
    for ((x, y) in listOf(30 to 40, 56 to 32, 74 to 52, 44 to 60, 22 to 68, 66 to 76)) {
        ball(x, y, 15, color)
        block(x.toFloat(), y.toFloat())
    }
}

private fun tin(label: Color, motif: Drawing): Drawing = {
    solid("M18 20 V82 C18 94 82 94 82 82 V20Z", Steel)
    fill("M18 34 V76 C18 87 82 87 82 76 V34 C82 44 18 44 18 34Z", label)
    fill("M70 41 C78 39 82 37 82 34 V76 C82 79 78 82 70 84Z", label.deeper())
    fill(oval(50, 20, 32, 9), Color(0xFFE4E7EC))
    line("M26 20 C32 25 68 25 74 20", Steel.deeper(), 2f)
    put(48, 62, 0.34, 0, motif)
}

private fun brick(face: Color, wrap: Color?): Drawing = {
    fill("M8 48 L36 28 H94 L70 48Z", face)
    fill("M8 48 H70 V80 H8Z", face.deeper(0.07f))
    fill("M70 48 L94 28 V58 L70 80Z", face.deeper(0.24f))
    if (wrap != null) {
        fill("M34 48 L60 28 H94 L70 48Z", wrap)
        fill("M34 48 H70 V80 H34 L38 72 L34 64 L38 56Z", wrap.deeper(0.08f))
        fill("M70 48 L94 28 V58 L70 80Z", wrap.deeper(0.28f))
    }
}

private fun wedge(face: Color, rind: Color, holes: Boolean): Drawing = {
    fill("M6 52 L66 20 C82 22 92 32 94 44Z", face)
    fill("M6 52 L94 44 V74 L6 82Z", face.deeper(0.1f))
    fill("M66 20 C82 22 92 32 94 44 L88 45 C86 35 76 27 62 23Z", rind)
    if (holes) for ((x, y, r) in listOf(Triple(28, 66, 6), Triple(54, 60, 5), Triple(74, 66, 7), Triple(46, 74, 3))) dot(x, y, r, face.deeper(0.28f))
    else line("M20 70 L24 66 M40 72 L46 66 M62 66 L68 62 M76 70 L82 64", face.deeper(0.28f), 2.5f)
}

private fun tub(color: Color): Drawing = {
    solid("M20 34 H80 L73 86 C72 92 28 92 27 86Z", Milk, MilkShade)
    fill("M22.5 50 H77.5 L74 76 H26Z", color)
    solid(box(15, 24, 70, 13, 5), color.deeper(0.1f))
}

private fun jar(glass: Color, lid: Color): Drawing = {
    solid(box(22, 32, 56, 58, 13), glass)
    fill(box(27, 50, 46, 24, 4), Milk)
    line("M35 58 H64 M35 66 H56", glass.deeper(), 3f)
    solid(box(26, 14, 48, 17, 5), lid)
    glint("M30 40 V44")
}

private fun shaker(body: Color): Drawing = {
    solid("M28 40 H72 L78 84 C78 92 22 92 22 84Z", body); fill("M26 56 H74 L76 74 H24Z", Milk)
    solid("M28 40 C28 8 72 8 72 40Z", Steel); for (x in listOf(40, 50, 60)) dot(x, 26, 2.6, Steel.deeper(0.6f))
}

private fun sack(color: Color, content: Color): Drawing = {
    solid("M22 26 C14 50 12 72 18 88 C30 94 70 94 82 88 C88 72 86 50 78 26Z", color)
    fill(oval(50, 26, 28, 9), content)
    line("M20 36 C36 44 64 44 80 36", color.deeper(), 3f)
    fill(oval(50, 66, 17, 14), Milk.copy(alpha = 0.85f))
}

private fun bowlOf(grain: Color, bowl: Color): Drawing = {
    solid("M16 50 C20 22 80 22 84 50Z", grain)
    for ((x, y) in listOf(34 to 38, 46 to 32, 58 to 36, 68 to 42, 28 to 46, 42 to 45, 54 to 46, 74 to 48)) line("M$x $y l4 -2", grain.deeper(0.25f), 2.6f)
    solid("M8 48 H92 C90 72 74 88 50 88 C26 88 10 72 8 48Z", bowl)
}

private fun carton(color: Color): Drawing = {
    solid("M24 38 L36 16 H70 L80 38Z", Milk, MilkShade)
    fill(box(34, 8, 38, 9, 2), color)
    fill("M24 38 H62 V92 H24Z", Milk)
    fill("M62 38 H80 V92 H62Z", MilkShade)
    fill("M24 56 C36 48 48 64 62 56 V92 H24Z", color)
    fill("M62 56 C68 52 74 54 80 58 V92 H62Z", color.deeper())
}

private fun steak(meat: Color, fat: Color): Drawing = {
    solid("M14 40 C20 18 50 12 72 20 C94 28 96 56 82 72 C70 86 52 74 40 80 C24 88 6 70 14 40Z", fat)
    fill("M21 44 C26 26 50 20 69 27 C86 33 88 54 76 66 C66 75 52 65 38 71 C26 76 14 64 21 44Z", meat)
    line("M34 44 C44 38 50 48 60 42 M46 60 C54 54 62 58 68 50", fat, 3f)
}

private val art: Map<String, Drawing> = mapOf(
    "tomatoes" to {
        solid("M50 27 C74 16 93 33 91 57 C89 79 70 91 50 91 C30 91 11 79 9 57 C7 33 26 16 50 27Z", Red)
        fill("M50 31 C44 22 33 19 26 23 C31 30 38 34 45 34 C42 40 42 47 45 52 C50 47 53 41 53 35 C60 38 69 36 75 28 C67 22 57 23 52 28 L55 14 L48 13Z", Green)
        glint("M21 56 C20 47 24 41 29 38")
    },
    "onions" to {
        solid(BULB, Color(0xFFD9883A))
        line("M48 30 C32 44 28 70 44 86 M52 30 C68 44 72 70 56 86", Color(0xFFD9883A).deeper(), 2.8f)
        line("M44 91 L42 95 M50 91 V96 M56 91 L58 95", Brown.deeper(), 2.5f)
        glint("M20 62 C20 54 24 49 29 46")
    },
    "garlic" to {
        solid(BULB, Milk, MilkShade)
        line("M50 30 C36 46 34 70 44 87 M50 30 C64 46 66 70 56 87 M34 40 C20 52 18 68 26 80", Color(0xFFC79CC4), 2.6f)
        fill("M44 18 L50 6 L57 18 L52 30 H48Z", MilkShade)
    },
    "potatoes" to {
        solid("M22 36 C34 16 66 12 82 30 C96 47 92 72 74 83 C56 93 28 89 15 73 C6 61 12 49 22 36Z", Color(0xFFCF9F5E))
        for ((x, y) in listOf(38 to 40, 60 to 34, 70 to 56, 44 to 64, 28 to 58)) line("M$x $y l5 2", Brown.deeper(0.3f), 3f)
        glint("M30 38 C34 32 38 29 43 27")
    },
    "sweet potatoes" to {
        solid("M4 66 C14 38 42 22 70 26 C84 28 98 34 97 40 C92 58 70 80 42 82 C24 83 8 78 4 66Z", Color(0xFFC75B3A))
        line("M30 54 l8 -2 M52 44 l9 -2 M44 66 l8 -3 M68 52 l7 -3", Color(0xFFC75B3A).deeper(0.35f), 3f)
    },
    "carrots" to {
        turn(38) {
            line("M50 28 C44 16 38 10 30 8 M50 28 C50 14 50 8 50 2 M50 28 C56 16 62 10 70 8", Green, 6f)
            solid("M35 34 C40 24 60 24 65 34 C68 54 60 82 50 98 C40 82 32 54 35 34Z", Orange)
            line("M37 44 h12 M52 56 h9 M41 66 h9", Orange.deeper(0.25f), 3f)
        }
    },
    "peppers" to {
        solid("M50 29 C58 20 85 20 89 43 C92 64 80 91 66 91 C58 91 56 87 50 87 C44 87 42 91 34 91 C20 91 8 64 11 43 C15 20 42 20 50 29Z", Yellow, Color(0xFFE59A1E))
        line("M36 32 C28 48 30 72 38 86 M64 32 C72 48 70 72 62 86", Color(0xFFE59A1E), 3f)
        solid("M43 30 C44 20 42 13 35 9 L45 4 C53 10 57 20 57 30Z", Green)
        glint("M20 52 C19 45 21 40 25 36")
    },
    "chillies" to {
        solid("M20 30 C28 18 42 20 47 32 C54 52 70 70 95 82 C68 90 34 78 22 48 C19 41 18 35 20 30Z", Red)
        solid("M16 34 C18 22 40 14 50 30 C42 28 26 28 16 34Z", Green)
        line("M30 22 C28 14 22 9 14 9", Green, 6f)
        glint("M32 44 C36 53 42 60 49 66")
    },
    "courgettes" to long(Color(0xFF5B9A45), Color(0xFF9CCB74), null),
    "cucumber" to long(DeepGreen, Green, Color(0xFFD9EBA8)),
    "aubergine" to {
        turn(32) {
            solid("M50 20 C64 24 66 40 75 56 C86 78 70 97 50 97 C30 97 14 78 25 56 C34 40 36 24 50 20Z", Purple)
            solid("M32 34 C34 20 44 18 46 14 L45 3 H55 L54 14 C56 18 66 20 68 34 C62 32 58 36 56 42 C52 36 48 36 44 42 C42 36 38 32 32 34Z", Green)
            glint("M31 66 C30 74 33 80 37 84")
        }
    },
    "celery" to {
        for ((x, r) in listOf(34 to -10, 66 to 10, 50 to 0)) put(x, 56, 0.86, r) {
            solid("M38 96 C42 70 42 48 41 26 H59 C58 48 58 70 62 96Z", PaleGreen)
            line("M50 90 V36", PaleGreen.deeper(), 3f)
            frill(50, 20, 17f, Green)
        }
    },
    "broccoli" to {
        solid("M40 50 H62 L68 88 C60 95 42 95 34 88Z", PaleGreen)
        for ((x, y, r) in listOf(Triple(26, 46, 17), Triple(74, 46, 17), Triple(38, 28, 17), Triple(62, 28, 17), Triple(50, 46, 18))) ball(x, y, r, DeepGreen)
        for ((x, y) in listOf(24 to 40, 38 to 22, 60 to 22, 48 to 40, 70 to 40)) dot(x, y, 4, Green)
    },
    "cauliflower" to {
        solid("M8 48 C18 40 34 60 50 60 C66 60 82 40 92 48 C92 76 74 92 50 92 C26 92 8 76 8 48Z", Green)
        for ((x, y, r) in listOf(Triple(28, 46, 15), Triple(72, 46, 15), Triple(38, 30, 15), Triple(62, 30, 15), Triple(50, 48, 18))) solid(oval(x, y, r, r), Milk, MilkShade)
        line("M22 66 C28 74 36 80 44 84 M78 66 C72 74 64 80 56 84", PaleGreen, 3f)
    },
    "cabbage" to {
        ball(50, 52, 40, Color(0xFF9CCB6A))
        solid("M50 14 C74 22 84 48 70 84 C40 90 18 70 20 40 C28 26 40 18 50 14Z", PaleGreen)
        line("M62 84 C58 60 50 38 40 26 M55 60 C46 58 36 58 28 62 M52 44 C58 40 64 38 70 38", Milk, 3f)
    },
    "lettuce" to {
        frill(50, 48, 34f, Color(0xFF7FBF4D))
        frill(50, 60, 24f, PaleGreen)
        line("M50 92 C50 78 50 64 50 50 M50 72 L38 62 M50 68 L62 58", Milk, 3.5f)
    },
    "spinach" to { leaf(28, 52, 0.62, -34, DeepGreen); leaf(72, 52, 0.62, 34, DeepGreen); leaf(50, 44, 0.76, 0, Green) },
    "kale" to {
        line("M50 96 V40", PaleGreen, 6f)
        frill(50, 34, 26f, DeepGreen); frill(32, 58, 17f, DeepGreen); frill(68, 58, 17f, DeepGreen)
        line("M50 60 V24 M50 58 L36 48 M50 54 L64 44", PaleGreen, 3f)
    },
    "mushrooms" to {
        solid("M37 56 H63 C60 70 67 80 67 87 C61 95 39 95 33 87 C33 80 40 70 37 56Z", Color(0xFFF4E8DA))
        solid("M8 52 C8 26 29 10 50 10 C71 10 92 26 92 52 C92 62 74 64 50 64 C26 64 8 62 8 52Z", Color(0xFFCFA781))
        glint("M22 42 C25 32 32 25 40 22")
    },
    "green beans" to {
        for ((d, c) in listOf("M10 58 C30 30 58 18 90 20" to Green, "M8 78 C34 52 62 40 94 44" to DeepGreen, "M18 94 C42 74 66 64 90 68" to Green)) {
            line(d, c, 11f); line(d, c.deeper(), 2f)
        }
    },
    "peas" to {
        turn(-24) {
            solid("M2 50 C22 22 78 22 98 50 C78 82 22 82 2 50Z", DeepGreen)
            fill("M10 50 C28 34 72 34 90 50 C72 68 28 68 10 50Z", PaleGreen)
            for (x in listOf(27, 42, 58, 73)) ball(x, 50, if (x in 40..60) 10 else 8.5, Green)
        }
    },
    "sweetcorn" to {
        turn(20) {
            solid("M50 4 C68 10 72 44 68 80 H32 C28 44 32 10 50 4Z", Yellow, Color(0xFFE59A1E))
            for (y in 20..72 step 10) for (x in listOf(38, 46, 54, 62)) dot(x, y, 2.4, Color(0xFFE9A92A))
            solid("M50 97 C20 92 14 66 20 44 C34 54 44 72 50 97Z", Green)
            solid("M50 97 C80 92 86 66 80 44 C66 54 56 72 50 97Z", Green)
        }
    },
    "leeks" to {
        turn(28) {
            solid("M40 96 V46 H60 V96 C56 99 44 99 40 96Z", Milk, MilkShade)
            solid("M40 58 C38 40 24 26 14 18 C32 12 46 22 50 40 C54 22 68 12 86 18 C76 26 62 40 60 58Z", Green)
            line("M50 62 V36 M45 90 V60 M55 90 V60", PaleGreen, 2.6f)
        }
    },
    "spring onions" to {
        for ((x, r) in listOf(38 to -8, 62 to 8)) put(x, 50, 0.96, r) {
            line("M50 70 C50 46 44 26 36 6 M50 70 C50 46 54 26 62 4", Green, 6f)
            line("M50 82 V58", Milk, 8f)
            solid(oval(50, 84, 9, 10), Milk, MilkShade)
        }
    },
    "avocado" to {
        turn(24) {
            solid("M50 4 C66 6 66 30 76 48 C90 74 72 96 50 96 C28 96 10 74 24 48 C34 30 34 6 50 4Z", DeepGreen)
            fill("M50 12 C60 14 60 34 69 51 C81 73 66 88 50 88 C34 88 19 73 31 51 C40 34 40 14 50 12Z", Color(0xFFE3EB95))
            ball(50, 66, 15, DarkBrown)
            glint("M42 62 C43 58 45 56 48 55")
        }
    },
    "beetroot" to {
        line("M50 40 C46 26 38 16 28 8 M50 40 V6 M50 40 C54 26 62 16 72 8", Color(0xFFB3265E), 5f)
        leaf(28, 14, 0.24, -30, Green); leaf(50, 12, 0.26, 0, Green); leaf(72, 14, 0.24, 30, Green)
        solid("M50 34 C78 32 88 50 80 66 C74 80 56 84 50 97 C44 84 26 80 20 66 C12 50 22 32 50 34Z", Color(0xFF8E1F4F))
        glint("M27 56 C27 50 30 46 35 44")
    },
    "pumpkin" to {
        solid(oval(26, 58, 20, 30), Orange); solid(oval(74, 58, 20, 30), Orange.deeper(0.08f)); solid(oval(50, 58, 23, 33), Color(0xFFF7943C))
        solid("M44 28 C45 18 42 12 38 8 L50 4 C55 12 57 20 57 28Z", DeepGreen)
        glint("M36 50 C37 42 40 38 44 35")
    },
    "asparagus" to {
        for ((x, r) in listOf(30 to -9, 70 to 9, 50 to 0)) put(x, 50, 0.96, r) {
            solid("M43 97 V34 C43 18 47 8 50 3 C53 8 57 18 57 34 V97Z", Green)
            fill("M43 34 C43 18 47 8 50 3 C53 8 57 18 57 34 L50 40Z", Purple.copy(alpha = 0.55f))
            line("M46 56 l5 -5 M50 74 l5 -5", PaleGreen, 3f)
        }
    },
    "ginger" to {
        solid("M8 60 C6 48 20 42 30 46 C32 34 24 24 34 16 C46 10 54 22 52 38 C62 34 72 40 80 32 C92 28 98 42 88 50 C80 56 70 54 66 62 C68 74 62 88 50 86 C40 84 42 72 36 68 C26 72 12 72 8 60Z", Color(0xFFD8A864))
        line("M36 24 l10 -2 M36 32 l12 -2 M20 54 l2 10 M48 76 l12 0 M78 40 l5 8", Brown.deeper(0.15f), 2.6f)
    },
    "radishes" to {
        line("M50 40 C46 26 40 18 32 12 M50 40 C54 26 60 18 68 12", Green, 5f)
        leaf(32, 18, 0.3, -30, Green); leaf(68, 18, 0.3, 30, Green)
        solid("M50 36 C74 34 82 52 74 66 C68 76 56 80 50 97 C44 80 32 76 26 66 C18 52 26 34 50 36Z", Color(0xFFE0457B))
        fill("M35 74 C44 80 56 80 65 74 C58 80 54 84 50 97 C46 84 42 80 35 74Z", Milk)
        glint("M31 54 C31 49 34 46 38 45")
    },
    "lemons" to {
        solid("M6 56 C14 30 40 18 62 25 C72 28 80 32 86 36 L97 36 L93 48 C94 72 68 88 44 84 C28 81 16 74 13 64Z", Yellow, Color(0xFFE9AE22))
        glint("M27 48 C32 40 39 36 47 34")
        leaf(78, 18, 0.34, 70, Green)
    },
    "limes" to {
        solid("M6 56 C14 30 40 18 62 25 C72 28 80 32 86 36 L97 36 L93 48 C94 72 68 88 44 84 C28 81 16 74 13 64Z", Color(0xFF86BF3C))
        glint("M27 48 C32 40 39 36 47 34")
    },
    "oranges" to {
        ball(50, 54, 39, Color(0xFFF68F1E))
        for ((x, y) in listOf(36 to 60, 48 to 72, 62 to 62, 58 to 44, 42 to 46)) dot(x, y, 1.6, Color(0xFFD9711A))
        leaf(66, 15, 0.36, 60, Green)
        dot(50, 20, 4, DeepGreen)
        glint("M20 52 C21 43 25 37 31 33")
    },
    "apples" to {
        line("M50 30 C50 20 54 12 60 7", DarkBrown, 5f)
        solid("M50 30 C62 18 90 22 90 50 C90 74 74 94 62 93 C56 93 54 90 50 90 C46 90 44 93 38 93 C26 94 10 74 10 50 C10 22 38 18 50 30Z", Color(0xFFD9323A))
        leaf(70, 14, 0.32, 60, Green)
        glint("M20 52 C20 44 23 38 28 35")
    },
    "bananas" to {
        solid("M14 22 C18 58 44 80 88 74 C92 72 95 78 92 82 C54 102 8 74 6 26Z", Yellow, Color(0xFFE5A823))
        solid("M20 14 C28 46 52 64 90 56 L95 63 C56 84 18 60 12 18Z", Color(0xFFFFDB57), Color(0xFFE5A823))
        fill("M10 20 L11 8 L20 7 L21 16Z", DarkBrown)
    },
    "grapes" to {
        line("M50 24 C50 14 54 8 60 5", DarkBrown, 5f)
        for ((x, y) in listOf(26 to 34, 42 to 32, 58 to 32, 74 to 34, 34 to 48, 50 to 48, 66 to 48, 42 to 62, 58 to 62, 50 to 77)) ball(x, y, 11, Color(0xFF9CC653))
        leaf(74, 15, 0.3, 70, Green)
    },
    "strawberries" to {
        solid("M50 30 C72 18 92 32 86 54 C80 76 62 92 50 95 C38 92 20 76 14 54 C8 32 28 18 50 30Z", Color(0xFFE5323F))
        for ((x, y) in listOf(32 to 46, 50 to 48, 68 to 46, 40 to 62, 60 to 62, 50 to 77)) fill(oval(x, y, 2, 3.2), Yellow)
        fill("M50 34 C38 38 26 36 20 26 C30 26 34 22 40 22 L46 8 H54 L58 22 C66 22 70 26 80 26 C74 36 62 38 50 34Z", Green)
    },
    "blueberries" to cluster(Color(0xFF4A5FA8)) { x, y -> dot(x - 2, y - 4, 5, Color(0xFF2F3B73)); dot(x - 2, y - 4, 2, Color(0xFF8593C9)) },
    "pears" to {
        line("M52 18 C52 12 55 7 60 5", DarkBrown, 5f)
        solid("M50 14 C66 14 64 34 72 50 C86 72 74 95 50 95 C26 95 14 72 28 50 C36 34 34 14 50 14Z", Color(0xFFC6CF4A))
        glint("M29 68 C28 61 31 56 34 51")
    },
    "chicken" to {
        turn(42) {
            line("M50 62 V90", Milk, 11f)
            solid(oval(43, 91, 8, 8), Milk, MilkShade); solid(oval(57, 91, 8, 8), Milk, MilkShade)
            solid("M50 4 C74 4 84 26 78 46 C74 60 60 66 57 74 H43 C40 66 26 60 22 46 C16 26 26 4 50 4Z", Color(0xFFE39A56))
            glint("M31 34 C31 26 34 20 40 17")
        }
    },
    "minced beef" to {
        solid(box(6, 46, 88, 44, 10), Milk, MilkShade)
        for ((x, y) in listOf(20 to 60, 34 to 50, 50 to 44, 66 to 50, 80 to 60, 28 to 70, 44 to 62, 60 to 62, 72 to 72, 42 to 77, 57 to 77)) ball(x, y, 11, Color(0xFFC8433A))
        for ((x, y) in listOf(24 to 58, 40 to 50, 56 to 56, 70 to 60, 48 to 72)) line("M$x $y l5 3", Color(0xFFF0B5A6), 3f)
    },
    "beef" to steak(Color(0xFFC2352F), Color(0xFFF6DCCB)),
    "pork" to steak(Color(0xFFEF9C93), Color(0xFFFBEADF)),
    "ham" to {
        ball(50, 50, 40, Color(0xFFD9774F))
        dot(49, 49, 35, Color(0xFFF5A6A0))
        dot(46, 50, 7, Milk); line("M60 32 C66 36 70 42 70 50", Milk, 3f)
    },
    "bacon" to {
        for (y in listOf(0, 32)) {
            line("M10 ${32 + y} C24 ${18 + y} 34 ${46 + y} 50 ${32 + y} C66 ${18 + y} 76 ${46 + y} 90 ${32 + y}", Color(0xFFC5402F), 21f)
            line("M10 ${29 + y} C24 ${15 + y} 34 ${43 + y} 50 ${29 + y} C66 ${15 + y} 76 ${43 + y} 90 ${29 + y}", Color(0xFFF7CDB8), 5f)
        }
    },
    "sausages" to {
        for ((d, g) in listOf("M16 36 C36 20 64 20 84 36" to "M26 27 C36 21 46 19 54 19", "M16 72 C36 56 64 56 84 72" to "M26 63 C36 57 46 55 54 55")) {
            line(d, Color(0xFFB4532E).deeper(), 23f); line(d, Color(0xFFC96538), 19f); glint(g)
        }
        line("M88 38 C96 48 96 60 88 70", Color(0xFFB4532E).deeper(), 4f)
    },
    "salmon" to {
        solid("M8 56 C14 28 52 14 88 30 C96 34 96 44 92 52 C80 78 40 88 18 78 C10 74 6 66 8 56Z", Color(0xFFF58A66))
        line("M30 34 C36 48 36 64 30 78 M48 27 C55 42 55 62 48 78 M66 26 C73 40 73 56 67 70", Color(0xFFFCC9B2), 4f)
        line("M12 68 C20 82 50 84 74 72 C84 66 90 58 93 48", Color(0xFF6F7E93), 5f)
    },
    "white fish" to {
        solid("M4 50 C18 26 52 22 74 44 L96 26 C92 42 92 58 96 74 L74 56 C52 78 18 74 4 50Z", Color(0xFF8FB2C9))
        fill("M8 54 C24 66 50 66 72 54 C50 78 20 72 8 54Z", Milk)
        dot(20, 46, 4, Color(0xFF2B1730)); line("M32 38 C36 46 36 54 32 60", Color(0xFF8FB2C9).deeper(), 3f)
    },
    "prawns" to {
        line("M72 28 C40 12 16 34 20 58 C24 80 48 88 66 78", Color(0xFFF07F5A), 22f)
        for (d in listOf("M56 14 L52 32", "M34 20 L40 36", "M16 38 L32 46", "M12 60 L31 58", "M22 80 L36 68")) line(d, Color(0xFFFBC4AC), 3.5f)
        solid("M66 78 L88 66 L84 78 L92 88Z", Color(0xFFE05F3C)); dot(72, 25, 3, Color(0xFF2B1730))
        line("M80 24 C88 20 92 14 94 6 M80 30 C90 30 95 28 98 24", Color(0xFFE05F3C), 2.5f)
    },
    "tinned tuna" to {
        solid("M8 42 V66 C8 90 92 90 92 66 V42Z", Blue)
        fill(oval(50, 42, 42, 18), Color(0xFFE4E7EC)); fill(oval(50, 42, 34, 13), Steel)
        fill("M32 42 C40 34 54 34 60 42 L68 37 V47 L60 42 C54 50 40 50 32 42Z", Milk)
    },
    "eggs" to {
        solid("M66 24 C82 24 94 48 94 64 C94 80 82 90 66 90 C50 90 40 80 40 64 C40 48 50 24 66 24Z", Milk, MilkShade)
        solid("M36 20 C52 20 64 46 64 62 C64 79 52 90 36 90 C20 90 7 79 7 62 C7 46 20 20 36 20Z", Color(0xFFE2A56E))
        glint("M18 56 C19 48 22 42 26 38")
    },
    "milk" to carton(Blue),
    "cream" to carton(Color(0xFFE58FA9)),
    "coconut milk" to tin(DeepGreen) { ball(50, 50, 46, DarkBrown); dot(48, 48, 36, Milk) },
    "butter" to brick(Color(0xFFFFE07A), Color(0xFFF3F0F7)),
    "feta" to { brick(Milk, null)(); for ((x, y) in listOf(20 to 60, 36 to 68, 52 to 58, 82 to 52)) dot(x, y, 2.5, MilkShade.deeper()); ball(16, 88, 5, Milk); ball(78, 86, 6, Milk) },
    "tofu" to brick(Color(0xFFF8EBCB), null),
    "cheese" to wedge(Color(0xFFFFD04F), Color(0xFFE5862B), true),
    "parmesan" to wedge(Color(0xFFF8E2A0), Color(0xFFC99A3F), false),
    "mozzarella" to { solid(oval(46, 56, 36, 32), Milk, MilkShade); line("M22 50 C24 40 32 34 40 32", Color.White, 5f); leaf(74, 32, 0.42, 40, Green) },
    "yoghurt" to tub(Color(0xFF6FA8DC)),
    "sour cream" to tub(Color(0xFF7FB069)),
    "pasta" to {
        for ((i, x) in (18..82 step 8).withIndex()) line("M$x 8 L${50 + (x - 50) * 0.28f} 50 L${100 - x} 92", if (i % 2 == 0) Color(0xFFF6D36B) else Color(0xFFE8BA48), 5.5f)
        solid(box(32, 41, 36, 18, 5), Red)
    },
    "rice" to bowlOf(Color(0xFFFFFDF6), Blue),
    "red lentils" to bowlOf(Color(0xFFF08A48), Color(0xFF6FA88A)),
    "bread" to {
        solid("M12 44 C2 20 30 14 50 14 C70 14 98 20 88 44 V80 C88 88 84 90 78 90 H22 C16 90 12 88 12 80Z", Color(0xFFC57F3D))
        fill("M20 44 C12 26 34 22 50 22 C66 22 88 26 80 44 V78 C80 82 78 83 74 83 H26 C22 83 20 82 20 78Z", Color(0xFFF7DDAE))
        for ((x, y) in listOf(38 to 44, 58 to 38, 64 to 60, 42 to 66)) dot(x, y, 3, Color(0xFFE6BF83))
    },
    "tortillas" to {
        for (y in listOf(66, 57, 48)) solid(oval(50, y, 43, 22), Color(0xFFF2D59B))
        for ((x, y) in listOf(34 to 44, 52 to 38, 66 to 50, 46 to 56, 74 to 42)) fill(oval(x, y, 5, 2.6), Color(0xFFCF9A55))
    },
    "tinned tomatoes" to tin(Red) { dot(50, 50, 48, Milk); put(50, 52, 0.72) { solid(oval(50, 54, 42, 38), Red); leaf(50, 18, 0.4, 90, Green) } },
    "tomato paste" to {
        turn(24) {
            solid("M26 20 H74 L68 78 H32Z", Red); fill("M29 36 H71 L69.4 56 H30.6Z", Milk)
            fill(box(22, 6, 56, 14, 3), Steel); solid(box(38, 78, 24, 16, 4), Milk, MilkShade); ball(50, 46, 7, Red)
        }
    },
    "chickpeas" to tin(Color(0xFFE9B04A)) { for ((x, y) in listOf(28 to 40, 66 to 34, 50 to 70)) ball(x, y, 22, Color(0xFFFBE3AE)) },
    "beans" to tin(Color(0xFF3E8A83)) { for ((x, y, r) in listOf(Triple(32, 36, -30), Triple(68, 44, 40), Triple(44, 74, 10))) put(x, y, 0.5, r) { solid("M10 50 C10 20 90 20 90 50 C90 86 64 76 50 66 C36 76 10 86 10 50Z", Color(0xFFB5342E)) } },
    "stock" to {
        put(38, 58, 0.72, -8) { solid(box(12, 12, 76, 76, 10), Color(0xFFE2A33C)); line("M30 34 H70 M30 50 H60", Color(0xFFE2A33C).deeper(), 6f) }
        put(70, 40, 0.5, 14) { solid(box(12, 12, 76, 76, 10), Color(0xFFF0BD5C)); line("M30 40 H70 M30 58 H60", Color(0xFFE2A33C).deeper(), 7f) }
    },
    "flour" to sack(Color(0xFFD9BC93), Color(0xFFFFFFFF)),
    "sugar" to sack(Color(0xFFE79AB0), Color(0xFFFFFFFF)),
    "honey" to jar(Color(0xFFF0A021), Color(0xFFFFE08A)),
    "mustard" to jar(Color(0xFFE3B92E), Color(0xFF7A5A1E)),
    "curry powder" to jar(Color(0xFFE59A1E), DarkBrown),
    "cumin" to jar(Color(0xFFB07B3E), DeepGreen),
    "paprika" to jar(Color(0xFFCF3F22), DarkBrown),
    "soy sauce" to {
        solid("M40 26 H60 C60 38 74 42 74 56 V86 C74 92 70 94 66 94 H34 C30 94 26 92 26 86 V56 C26 42 40 38 40 26Z", Color(0xFF4A2A24))
        solid(box(38, 8, 24, 19, 4), Red); fill(box(26, 58, 48, 24, 0), Milk); ball(50, 70, 7, Red)
        glint("M34 52 C35 47 38 44 41 42")
    },
    "oil" to {
        solid("M42 26 H58 C58 40 72 44 72 60 V86 C72 92 69 94 65 94 H35 C31 94 28 92 28 86 V60 C28 44 42 40 42 26Z", Color(0xFFD9C23B))
        solid(box(39, 8, 22, 18, 4), DeepGreen); fill(box(28, 62, 44, 20, 0), Milk); fill(oval(50, 72, 6, 8), Color(0xFF8E9B3A)); glint("M36 58 C36 53 39 50 42 48")
    },
    "water" to {
        fill("M20 14 H80 L72 86 C72 93 28 93 28 86Z", Color(0xFFDCEBF6)); fill("M23 38 C36 32 60 44 77 38 L72 86 C72 93 28 93 28 86Z", Color(0xFF7DB9E3)); fill("M66 40 L77 38 L72 86 C71 89 67 90 62 91Z", Color(0xFF5A9BCB)); glint("M33 48 L36 72")
    },
    "salt" to shaker(Color(0xFF6FA8DC)),
    "black pepper" to shaker(Color(0xFF3A2F3F)),
    "olives" to cluster(Color(0xFF8E9B3A)) { x, y -> dot(x - 3, y - 3, 4.5, Red) },
    "peanuts" to {
        for ((x, y, r) in listOf(Triple(38, 40, -40), Triple(62, 64, 30))) put(x, y, 0.7, r) {
            solid("M50 4 C74 4 78 30 66 46 C62 52 62 54 66 60 C80 78 70 97 50 97 C30 97 20 78 34 60 C38 54 38 52 34 46 C22 30 26 4 50 4Z", Color(0xFFDDA860))
            line("M42 16 V40 M56 14 V42 M42 64 V88 M57 64 V88", Color(0xFFDDA860).deeper(), 3.5f)
        }
    },
    "parsley" to sprig(Green) { c -> frill(50, 24, 20f, c); frill(26, 46, 16f, c); frill(74, 46, 16f, c) },
    "coriander" to sprig(Color(0xFF6DB04A)) { c -> frill(50, 22, 18f, c); frill(28, 40, 15f, c); frill(72, 40, 15f, c); line("M50 70 L30 48 M50 70 L70 48", c.deeper(), 3f) },
    "basil" to sprig(Green) { c -> leaf(24, 52, 0.52, -70, c); leaf(76, 52, 0.52, 70, c); leaf(36, 28, 0.44, -28, c); leaf(64, 28, 0.44, 28, c) },
    "dill" to sprig(Green) { c ->
        for ((y, l) in listOf(24 to 14, 36 to 22, 48 to 28, 60 to 26)) for (s in listOf(-1, 1)) {
            line("M50 ${y + 8} L${50 + s * l} ${y - 8}", c, 3f)
            line("M${50 + s * l * 0.5f} $y l${s * 2} -11 M${50 + s * l * 0.75f} ${y - 4} l${s * 9} 1", c, 2.4f)
        }
        line("M50 24 V8 M50 18 l-7 -8 M50 18 l7 -8", c, 2.6f)
    },
    "thyme" to sprig(DeepGreen) { c -> for ((i, y) in (18..72 step 9).withIndex()) { val r = 9 - i * 0.4f; solid(oval(50 - r - 3, y, r, 4.8), c); solid(oval(50 + r + 3, y + 3, r, 4.8), c) }; ball(50, 12, 6, c) },
    "rosemary" to sprig(Color(0xFF5E8F6A)) { c -> for (y in 20..78 step 7) line("M50 $y L28 ${y - 13} M50 $y L72 ${y - 13}", c, 5f); line("M50 20 V6", c, 5f) },
)
