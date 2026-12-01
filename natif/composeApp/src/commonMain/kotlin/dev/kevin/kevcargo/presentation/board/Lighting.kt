package dev.kevin.kevcargo.presentation.board

import kotlin.math.exp

/**
 * La nuit sur le quai, en fonctions pures (mêmes courbes que le jeu web) : un voile bleu nuit couvre le
 * plateau, percé par la lanterne de Kev et celles du quai. Une lanterne couverte s'embrase ; quand le
 * quai est rangé, le voile se lève comme une aube.
 */
object Lighting {
    const val RING_MS = 600L
    const val DAWN_MS = 1400L
    private const val BLOOM_RISE_MS = 220f
    private const val BLOOM_SETTLE_MS = 160f
    private const val BLOOM_PEAK = 1.35f
    private const val DAWN_LEFT = 0.15f
    private const val FALLOFF_KNEE = 0.55f
    private const val FALLOFF_MID = 0.6f

    /** Rayon d'une lanterne qui s'embrase (multiplicateur) : jaillit, dépasse, puis se pose à 1. */
    fun bloom(
        ageMs: Long,
        reduced: Boolean = false,
    ): Float {
        if (reduced) return 1f
        if (ageMs <= 0) return 0f
        if (ageMs < BLOOM_RISE_MS) {
            val k = ageMs / BLOOM_RISE_MS
            return BLOOM_PEAK * (1 - (1 - k) * (1 - k))
        }
        return 1 + (BLOOM_PEAK - 1) * exp(-(ageMs - BLOOM_RISE_MS) / BLOOM_SETTLE_MS)
    }

    /** Voile restant après la victoire (1 = nuit entière, 0,15 = petit matin) sur 1,4 s. */
    fun dawnLift(ageMs: Long): Float {
        val k = (ageMs.toFloat() / DAWN_MS).coerceIn(0f, 1f)
        return 1 - (1 - DAWN_LEFT) * (k * k * (3 - 2 * k))
    }

    /** Atténuation d'une lumière à la distance relative d (0 au centre, 1 au bord) : 1, 0,6 à mi-chemin, puis 0. */
    fun falloff(d: Float): Float =
        when {
            d >= 1f -> 0f
            d <= FALLOFF_KNEE -> 1 - (1 - FALLOFF_MID) * (d / FALLOFF_KNEE)
            else -> FALLOFF_MID * (1 - (d - FALLOFF_KNEE) / (1 - FALLOFF_KNEE))
        }

    /** Les trois points de la courbe d'atténuation, pour un dégradé radial : (distance, part de lumière). */
    val FALLOFF_STOPS: List<Pair<Float, Float>> = listOf(0f to 1f, FALLOFF_KNEE to FALLOFF_MID, 1f to 0f)
}
