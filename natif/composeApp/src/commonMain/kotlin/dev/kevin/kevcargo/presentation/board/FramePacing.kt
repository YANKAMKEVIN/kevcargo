package dev.kevin.kevcargo.presentation.board

/**
 * Cadence d'affichage du plateau. Pendant un mouvement : chaque image de l'écran. Au repos, l'eau et les
 * lanternes vivent encore, mais à cadence réduite pour ménager la batterie. Animations réduites et rien ne
 * bouge : on n'affiche plus rien jusqu'au prochain changement du quai.
 */
object FramePacing {
    /** Image toutes les 33 ms au repos (environ 30 i/s au lieu de 60). */
    const val AMBIENT_FRAME_MS = 33L

    /** Pause à observer après une image, ou `null` pour attendre le prochain changement du quai. */
    fun pauseAfterFrame(
        busy: Boolean,
        reducedMotion: Boolean,
    ): Long? =
        when {
            busy -> 0L
            reducedMotion -> null
            else -> AMBIENT_FRAME_MS
        }
}
