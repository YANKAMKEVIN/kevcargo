package dev.kevin.kevcargo.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import dev.kevin.kevcargo.domain.model.Level
import dev.kevin.kevcargo.presentation.board.BoardGeometry
import kotlin.math.ceil
import kotlin.math.max

/** Couches statiques du plateau, peintes une fois par taille : le sol, puis une image de murs par rangée. */
class BoardLayers(
    val floor: ImageBitmap,
    val rows: List<ImageBitmap?>,
)

private val CONTAINERS = listOf(Color(0xFFB8433A), Color(0xFF2F7F8F), Color(0xFFD08A2E), Color(0xFF3F5FA8), Color(0xFF5D8A4A))

/** Un mur n'est dessiné que s'il touche le quai (8 voisins) : la silhouette suit les quais, le reste est la mer. */
internal fun shown(
    level: Level,
    i: Int,
): Boolean {
    if (level.outside[i]) return false
    if (!level.wall[i]) return true
    val x0 = level.x(i)
    val y0 = level.y(i)
    for (dy in -1..1) {
        for (dx in -1..1) {
            val x1 = x0 + dx
            val y1 = y0 + dy
            if (x1 in 0 until level.w && y1 in 0 until level.h && !level.wall[y1 * level.w + x1]) return true
        }
    }
    return false
}

private fun shownAt(
    level: Level,
    x: Int,
    y: Int,
): Boolean = x in 0 until level.w && y in 0 until level.h && shown(level, y * level.w + x)

fun buildLayers(
    level: Level,
    world: Int,
    g: BoardGeometry,
    colors: WorldColors,
    density: Density,
): BoardLayers {
    val scope = CanvasDrawScope()
    val s = g.s
    val depth = g.depth

    fun render(
        w: Float,
        h: Float,
        block: DrawScope.() -> Unit,
    ): ImageBitmap {
        val bitmap = ImageBitmap(max(1, ceil(w).toInt()), max(1, ceil(h).toInt()))
        scope.draw(density, LayoutDirection.Ltr, Canvas(bitmap), Size(w, h), block)
        return bitmap
    }
    val floor = render(level.w * s + s * 0.2f, level.h * s + depth + s * 0.2f) { drawFloor(level, world, s, depth, colors) }
    val rows =
        (0 until level.h).map { y ->
            val cells = (0 until level.w).filter { x -> level.wall[y * level.w + x] && shown(level, y * level.w + x) }
            if (cells.isEmpty()) null else render(level.w * s, s + depth) { drawWallRow(level, world, y, cells, s, depth, colors) }
        }
    return BoardLayers(floor, rows)
}

/** Le sol : ombre portée du quai sur la mer, puis les planches. */
private fun DrawScope.drawFloor(
    level: Level,
    world: Int,
    s: Float,
    depth: Float,
    colors: WorldColors,
) {
    for (i in 0 until level.size) {
        if (!shown(level, i)) continue
        drawRect(Color(0x59050A19), Offset(level.x(i) * s + s * 0.12f, level.y(i) * s + depth + s * 0.18f), Size(s, s))
    }
    for (i in 0 until level.size) {
        if ((level.wall[i] && !shown(level, i)) || level.waterBit[i] >= 0 || level.outside[i]) continue
        drawPlanks(level.x(i) * s, level.y(i) * s + depth, s, colors, i + world * 1000)
    }
}

/** Une case de mur borde-t-elle le quai (bloc de pierre) ou est-elle à l'intérieur (conteneur) ? */
private fun isBorder(
    level: Level,
    x: Int,
    y: Int,
): Boolean {
    val edge = x == 0 || y == 0 || x == level.w - 1 || y == level.h - 1
    val open = !shownAt(level, x - 1, y) || !shownAt(level, x + 1, y) || !shownAt(level, x, y - 1) || !shownAt(level, x, y + 1)
    return edge || open
}

/** Les murs d'une rangée, dessinés une fois. */
private fun DrawScope.drawWallRow(
    level: Level,
    world: Int,
    y: Int,
    cells: List<Int>,
    s: Float,
    depth: Float,
    colors: WorldColors,
) {
    for (x in cells) {
        val i = y * level.w + x
        val front = !(shownAt(level, x, y + 1) && level.wall[(y + 1) * level.w + x])
        if (isBorder(level, x, y)) {
            drawWallBlock(x * s, depth, s, depth, colors, i * 7 + world, front)
        } else {
            drawContainer(x * s, depth, s, depth, i * 13 + world, front)
        }
    }
}

/** Planches de quai : trois lattes par case, teinte et veinage variables. */
private fun DrawScope.drawPlanks(
    x: Float,
    y: Float,
    s: Float,
    c: WorldColors,
    seed: Int,
) {
    val lath = s / 3
    val joint = max(1f, s * 0.02f)
    for (k in 0 until 3) {
        val t = hash(seed * 7 + k)
        drawRect(shade(c.plank, (t - 0.5f) * 0.18f), Offset(x, y + k * lath), Size(s, lath + 0.5f))
        val grain = Path()
        for (g in 0 until 2) {
            val gy = y + k * lath + lath * (0.3f + 0.4f * hash(seed * 13 + k * 3 + g))
            grain.moveTo(x + s * 0.05f, gy)
            grain.cubicTo(x + s * 0.35f, gy - s * 0.02f, x + s * 0.65f, gy + s * 0.02f, x + s * 0.95f, gy)
        }
        drawPath(grain, c.plankDark.copy(alpha = 0.35f), style = Stroke(max(1f, s * 0.012f)))
        drawRect(c.plankDark.copy(alpha = 0.7f), Offset(x, y + (k + 1) * lath - joint), Size(s, joint))
        val cut = x + s * (0.2f + 0.6f * hash(seed * 31 + k))
        drawRect(c.plankDark.copy(alpha = 0.7f), Offset(cut, y + k * lath), Size(max(1f, s * 0.018f), lath))
        val nail = Color(0x802A1D14)
        drawCircle(nail, s * 0.018f, Offset(cut - s * 0.05f, y + k * lath + lath / 2))
        drawCircle(nail, s * 0.018f, Offset(cut + s * 0.07f, y + k * lath + lath / 2))
    }
}

/** Bloc de quai en pierre vu de trois quarts : face avant et dessus. */
private fun DrawScope.drawWallBlock(
    x: Float,
    y: Float,
    s: Float,
    depth: Float,
    c: WorldColors,
    seed: Int,
    frontVisible: Boolean,
) {
    val line = max(1f, s * 0.015f)
    if (frontVisible) {
        drawRect(
            Brush.verticalGradient(listOf(shade(c.wall, -0.1f), shade(c.wall, -0.45f)), startY = y + s - depth, endY = y + s),
            Offset(x, y + s - depth),
            Size(s, depth),
        )
        val off = hash(seed) * s * 0.5f
        drawLine(Color(0x40000000), Offset(x + off + s * 0.25f, y + s - depth), Offset(x + off + s * 0.25f, y + s), line)
    }
    val top = y - depth
    drawRect(
        Brush.linearGradient(
            listOf(shade(c.wallTop, 0.12f + hash(seed * 3) * 0.06f), shade(c.wallTop, -0.12f)),
            Offset(x, top),
            Offset(x + s, top + s),
        ),
        Offset(x, top),
        Size(s, s),
    )
    val stone = Color(0x2E000000)
    val mid = top + s * (0.45f + hash(seed * 5) * 0.1f)
    drawLine(stone, Offset(x, mid), Offset(x + s, mid), line)
    val v1 = x + s * (0.3f + hash(seed * 7) * 0.4f)
    drawLine(stone, Offset(v1, top), Offset(v1, mid), line)
    val v2 = x + s * (0.2f + hash(seed * 11) * 0.6f)
    drawLine(stone, Offset(v2, mid), Offset(v2, top + s), line)
    drawRect(Color(0x0FFFFFFF), Offset(x, top), Size(s, s * 0.08f))
    if (hash(seed * 17) < 0.3f) {
        val mx = x + s * hash(seed * 19)
        drawOval(Color(0x597AA35A), Offset(mx - s * 0.18f, top + s * 0.83f), Size(s * 0.36f, s * 0.14f))
    }
}

/** Obstacle intérieur : conteneur métallique nervuré ou pile de tonneaux (distinct des caisses à pousser). */
private fun DrawScope.drawContainer(
    x: Float,
    y: Float,
    s: Float,
    depth: Float,
    seed: Int,
    frontVisible: Boolean,
) {
    if (hash(seed * 23) >= 0.7f) {
        drawBarrels(x, y, s, depth)
        return
    }
    val col = CONTAINERS[(hash(seed * 29) * CONTAINERS.size).toInt().coerceIn(0, CONTAINERS.size - 1)]
    val top = y - depth
    if (frontVisible) {
        drawRect(
            Brush.verticalGradient(listOf(shade(col, -0.25f), shade(col, -0.55f)), startY = y + s - depth, endY = y + s),
            Offset(x + s * 0.02f, y + s - depth),
            Size(s * 0.96f, depth),
        )
        for (k in 1 until 6) drawRect(Color(0x33000000), Offset(x + s * k / 6, y + s - depth), Size(max(1f, s * 0.02f), depth))
    }
    drawRect(
        Brush.linearGradient(listOf(shade(col, 0.15f), shade(col, -0.15f)), Offset(x, top), Offset(x + s, top + s)),
        Offset(x + s * 0.02f, top),
        Size(s * 0.96f, s),
    )
    for (k in 1 until 6) drawRect(Color(0x29000000), Offset(x + s * 0.02f, top + s * k / 6), Size(s * 0.96f, max(1f, s * 0.025f)))
    drawRect(Color(0x1FFFFFFF), Offset(x + s * 0.02f, top), Size(s * 0.96f, s * 0.05f))
    drawRect(shade(col, -0.45f), Offset(x + s * 0.04f, top + s * 0.02f), Size(s * 0.92f, s * 0.96f), style = Stroke(max(1f, s * 0.03f)))
}

private fun DrawScope.drawBarrels(
    x: Float,
    y: Float,
    s: Float,
    depth: Float,
) {
    drawOval(Color(0x800A0814), Offset(x - s * 0.05f, y + s * 0.4f), Size(s * 1.1f, s * 0.6f))
    for ((px, py) in listOf(0.28f to 0.3f, 0.72f to 0.3f, 0.5f to 0.68f)) {
        val cx = x + s * px
        val cy = y - depth * 0.6f + s * py
        drawRect(Color(0xFF4A2E1A), Offset(cx - s * 0.21f, cy), Size(s * 0.42f, depth * 0.9f))
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFA8744A), Color(0xFF5E3B22)), Offset(cx - s * 0.06f, cy - s * 0.06f), s * 0.26f),
            s * 0.21f,
            Offset(cx, cy),
        )
        drawCircle(Color(0xFF2D1C10), s * 0.21f, Offset(cx, cy), style = Stroke(s * 0.03f))
        drawCircle(Color(0xFF2D1C10), s * 0.12f, Offset(cx, cy), style = Stroke(s * 0.03f))
    }
}
