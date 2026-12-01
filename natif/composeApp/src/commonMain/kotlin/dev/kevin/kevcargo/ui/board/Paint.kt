package dev.kevin.kevcargo.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import dev.kevin.kevcargo.domain.campaign.Palette
import dev.kevin.kevcargo.presentation.board.Lighting

/** Bruit déterministe 0..1 (le même que le jeu web : mêmes planches, mêmes pierres). */
internal fun hash(n: Int): Float {
    var x = n xor -0x61c88647
    x = (x xor (x ushr 16)) * -0x7a143595
    x = (x xor (x ushr 13)) * -0x3d4d51cb
    return ((x xor (x ushr 16)).toLong() and 0xFFFFFFFFL) / 4_294_967_296f
}

/** Éclaircit (amt > 0) ou assombrit (amt < 0) une couleur. */
internal fun shade(
    c: Color,
    amt: Float,
): Color {
    fun f(v: Float) = (if (amt >= 0) v + (1 - v) * amt else v * (1 + amt)).coerceIn(0f, 1f)
    return Color(f(c.red), f(c.green), f(c.blue), c.alpha)
}

/** Couleurs d'un monde, prêtes à dessiner. */
class WorldColors(
    p: Palette,
) {
    val sea = Color(p.sea)
    val plank = Color(p.plank)
    val plankDark = Color(p.plankDark)
    val wall = Color(p.wall)
    val wallTop = Color(p.wallTop)
    val accent = Color(p.accent)
    val glow = Color(p.glow)
    val skyTop = Color(p.skyTop)
    val skyBottom = Color(p.skyBottom)
}

/**
 * Pinceaux et tracés du plateau, créés une fois par taille de case : rien n'est alloué pendant une image.
 * Les dégradés sont exprimés dans le repère d'une case (origine en haut à gauche), et dessinés après translation.
 */
class BoardBrushes(
    val s: Float,
    val depth: Float,
    val colors: WorldColors,
    width: Float,
    height: Float,
) {
    private val m = s * 0.08f
    private val w = s - 2 * m
    private val top = -depth + m

    val woodFront = Brush.verticalGradient(listOf(Color(0xFF8A5A30), Color(0xFF5B3A1E)), startY = top + w, endY = top + w + depth)
    val woodTop = Brush.linearGradient(listOf(Color(0xFFE2A96A), Color(0xFFB07440)), Offset(0f, top), Offset(w, top + w))
    val iceTop =
        Brush.linearGradient(
            listOf(Color(0xF2EBFCFF), Color(0xE6A0DCF5), Color(0xE65FAAD7)),
            Offset(0f, top),
            Offset(w, top + w),
        )
    val water = Brush.verticalGradient(listOf(shade(colors.sea, -0.05f), shade(colors.sea, 0.3f)), startY = 0f, endY = s)
    val goalGlow = Brush.radialGradient(listOf(colors.glow, colors.glow.copy(alpha = 0f)), Offset(s / 2, s / 2), s * 0.5f)
    val goalDash: PathEffect = PathEffect.dashPathEffect(floatArrayOf(s * 0.09f, s * 0.06f))
    val plateUp = Brush.linearGradient(listOf(Color(0xFFF4D27A), Color(0xFFA87A2C)), Offset.Zero, Offset(s, s))
    val plateDown = Brush.linearGradient(listOf(Color(0xFFC99A3E), Color(0xFF7A5A1E)), Offset.Zero, Offset(s, s))
    val gateMetal = Brush.horizontalGradient(listOf(Color(0xFF5D6B78), Color(0xFF9AA9B6), Color(0xFF4A5662)), startX = 0f, endX = s)
    val dockerBody = Brush.linearGradient(listOf(Color(0xFFFFD860), Color(0xFFE09A22)), Offset(-s * 0.3f, -s * 0.6f), Offset(s * 0.3f, 0f))

    /** Le ciré de Kev, autour de ses pieds (origine). */
    val dockerCoat: Path =
        Path().apply {
            moveTo(-s * 0.26f, -s * 0.04f)
            quadraticTo(-s * 0.3f, -s * 0.5f, 0f, -s * 0.55f)
            quadraticTo(s * 0.3f, -s * 0.5f, s * 0.26f, -s * 0.04f)
            close()
        }

    /** Flèche d'indice, pointant vers la droite, autour de l'origine. */
    val arrow: Path =
        Path().apply {
            moveTo(s * 0.22f, 0f)
            lineTo(-s * 0.14f, -s * 0.18f)
            lineTo(-s * 0.06f, 0f)
            lineTo(-s * 0.14f, s * 0.18f)
            close()
        }

    /** Tracé réutilisé pour les rides de l'eau. */
    val scratch = Path()

    /** Lumière qui perce le voile : dégradé de rayon [LIGHT_UNIT] autour de l'origine, mis à l'échelle au dessin. */
    val light: Brush =
        Brush.radialGradient(
            *Lighting.FALLOFF_STOPS.map { (d, k) -> d to Color.Black.copy(alpha = k) }.toTypedArray(),
            center = Offset.Zero,
            radius = LIGHT_UNIT,
        )
    val warm: Brush = Brush.radialGradient(listOf(colors.glow, colors.glow.copy(alpha = 0f)), Offset.Zero, LIGHT_UNIT)

    /** Le voile de nuit : plein sur le plateau, fondu en ellipse vers les bords de la zone de jeu. */
    val veil: Brush =
        Brush.radialGradient(
            0f to NIGHT,
            EDGE_FULL to NIGHT,
            EDGE_SOFT to NIGHT.copy(alpha = EDGE_SOFT_ALPHA),
            1f to NIGHT.copy(alpha = 0f),
            center = Offset(width / 2, height / 2),
            radius = width / 2,
        )
    val veilSquash = if (width > 0) height / width else 1f

    companion object {
        const val LIGHT_UNIT = 100f
        val NIGHT = Color(0xFF080C26)
        private const val EDGE_FULL = 0.62f
        private const val EDGE_SOFT = 0.9f
        private const val EDGE_SOFT_ALPHA = 0.35f
    }
}

internal fun DrawScope.roundRect(
    brush: Brush,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    r: Float,
) = drawRoundRect(brush, Offset(x, y), Size(w, h), CornerRadius(r))

internal fun DrawScope.roundRect(
    color: Color,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    r: Float,
) = drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r))
