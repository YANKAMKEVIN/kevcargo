package dev.kevin.kevcargo.presentation.board

import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Géométrie du plateau à l'écran (pixels) : taille des cases, hauteur des blocs, origine. Le quai est
 * centré dans la zone disponible, avec la marge qu'il faut pour le relief des murs du haut.
 */
data class BoardGeometry(
    val w: Int,
    val h: Int,
    /** Côté d'une case. */
    val s: Float,
    /** Hauteur du relief (murs, caisses) : vue de trois quarts. */
    val depth: Float,
    val ox: Float,
    val oy: Float,
    val width: Float,
    val height: Float,
) {
    /** Case sous un point de la zone de jeu, ou -1. */
    fun cellAt(
        x: Float,
        y: Float,
    ): Int {
        val cx = floor((x - ox) / s).toInt()
        val cy = floor((y - oy) / s).toInt()
        return if (cx < 0 || cy < 0 || cx >= w || cy >= h) -1 else cy * w + cx
    }

    /** Centre d'une case (ou d'une position fractionnaire pendant un déplacement). */
    fun centerX(cx: Float): Float = ox + (cx + HALF) * s

    fun centerY(cy: Float): Float = oy + (cy + HALF) * s

    companion object {
        private const val HALF = 0.5f
        private const val DEPTH_RATIO = 0.3f
        private const val ROW_EXTRA = 0.35f
        private const val MARGIN = 8f

        fun compute(
            w: Int,
            h: Int,
            width: Float,
            height: Float,
            minCell: Float,
            maxCell: Float,
        ): BoardGeometry {
            val fit = min(width / w, (height - MARGIN) / (h + ROW_EXTRA))
            val s = floor(fit.coerceIn(minCell, maxCell))
            val depth = (s * DEPTH_RATIO).roundToInt().toFloat()
            val ox = ((width - w * s) / 2).roundToInt().toFloat()
            val oy = ((height - h * s + depth) / 2).roundToInt().toFloat()
            return BoardGeometry(w, h, s, depth, ox, oy, width, height)
        }
    }
}
