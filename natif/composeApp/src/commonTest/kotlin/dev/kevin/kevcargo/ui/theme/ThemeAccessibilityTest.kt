package dev.kevin.kevcargo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * La grille d'audit, mesurée : contraste des textes (WCAG), couleurs d'état encore distinctes pour un
 * œil daltonien, tailles minimales des cibles tactiles et du gros bouton.
 */
class ThemeAccessibilityTest {
    private fun contrast(
        text: Color,
        background: Color,
    ): Float {
        val a = text.compositeOver(background).luminance()
        val b = background.luminance()
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }

    @Test
    fun `les textes sont lisibles sur tous les fonds du jeu`() {
        val backgrounds = listOf(KevColors.Deep, KevColors.Night, KevColors.Night2, KevColors.Panel)
        for (bg in backgrounds) {
            assertTrue(contrast(KevColors.Foam, bg) >= AAA, "texte principal sur $bg")
            assertTrue(contrast(KevColors.FoamDim, bg) >= AAA, "texte secondaire sur $bg")
            assertTrue(contrast(KevColors.FoamFaint, bg) >= AA, "légende sur $bg")
            assertTrue(contrast(KevColors.Lantern, bg) >= AAA, "accent sur $bg")
            assertTrue(contrast(KevColors.Coral, bg) >= AA, "alerte sur $bg")
        }
        assertTrue(contrast(KevColors.Foam, KevColors.PanelLight) >= AAA)
    }

    @Test
    fun `le gros bouton jaune porte un texte sombre tres contraste`() {
        for (yellow in listOf(KevColors.LanternLight, KevColors.Lantern, KevColors.LanternDeep)) {
            assertTrue(contrast(KevColors.Ink, yellow) >= AA_LARGE_STRICT, "encre sur $yellow")
        }
        assertTrue(contrast(KevColors.Ink, KevColors.Lantern) >= AAA)
    }

    /** Simulation de daltonisme (Machado 2009, sévérité maximale), en RVB linéaire. */
    private fun simulate(
        c: Color,
        m: FloatArray,
    ): FloatArray {
        val l = floatArrayOf(linear(c.red), linear(c.green), linear(c.blue))
        return FloatArray(3) { i -> (m[i * 3] * l[0] + m[i * 3 + 1] * l[1] + m[i * 3 + 2] * l[2]).coerceIn(0f, 1f) }
    }

    private fun linear(v: Float): Float = if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)

    private fun distance(
        a: FloatArray,
        b: FloatArray,
    ): Float = sqrt((0..2).sumOf { ((a[it] - b[it]) * (a[it] - b[it])).toDouble() }).toFloat()

    @Test
    fun `les couleurs d'etat restent distinctes pour un oeil daltonien`() {
        val states = listOf(KevColors.Lantern, KevColors.Teal, KevColors.Coral, KevColors.Night)
        for ((name, matrix) in VISIONS) {
            for (i in states.indices) {
                for (j in i + 1 until states.size) {
                    val d = distance(simulate(states[i], matrix), simulate(states[j], matrix))
                    assertTrue(d >= DISTINCT, "$name : ${states[i]} et ${states[j]} trop proches ($d)")
                }
            }
        }
    }

    @Test
    fun `les cibles tactiles et le gros bouton ont la taille du pouce`() {
        assertTrue(Dimens.touchTarget >= 48.dp)
        assertTrue(Dimens.iconButton >= 48.dp)
        assertTrue(Dimens.buttonHeight >= 48.dp)
        assertTrue(Dimens.dpadKey >= 48.dp)
        assertTrue(Dimens.quaiTile >= 48.dp)
        assertTrue(Dimens.heroButtonHeight >= 64.dp)
        assertTrue(Dimens.heroButtonMinWidth >= 240.dp)
    }

    private companion object {
        const val AA = 4.5f
        const val AAA = 7f
        const val AA_LARGE_STRICT = 6.5f
        const val DISTINCT = 0.25f
        val VISIONS =
            listOf(
                "deutéranopie" to
                    floatArrayOf(0.367322f, 0.860646f, -0.227968f, 0.280085f, 0.672501f, 0.047413f, -0.011820f, 0.042940f, 0.968881f),
                "protanopie" to
                    floatArrayOf(0.152286f, 1.052583f, -0.204868f, 0.114503f, 0.786281f, 0.099216f, -0.003882f, -0.048116f, 1.051998f),
                "tritanopie" to
                    floatArrayOf(1.255528f, -0.076749f, -0.178779f, -0.078411f, 0.930809f, 0.147602f, 0.004733f, 0.691367f, 0.303900f),
            )
    }
}
