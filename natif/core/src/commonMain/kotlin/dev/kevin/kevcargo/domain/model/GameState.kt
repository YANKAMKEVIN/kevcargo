package dev.kevin.kevcargo.domain.model

data class Crate(
    /** Identifiant stable (ordre d'origine), utile pour animer. */
    val id: Int,
    val pos: Int,
    val kind: CrateKind,
)

/** État immuable d'une partie sur un quai. */
data class GameState(
    val player: Int,
    val crates: List<Crate>,
    /** Masque des cases d'eau comblées par une caisse coulée (ponton). */
    val filled: Int,
) {
    fun crateAt(pos: Int): Crate? = crates.firstOrNull { it.pos == pos }

    fun hasCrateAt(pos: Int): Boolean = crates.any { it.pos == pos }
}

data class PushEvent(
    val id: Int,
    val kind: CrateKind,
    val from: Int,
    val to: Int,
    /** Nombre de cases parcourues (1 pour le bois, 1 ou plus pour la glace). */
    val distance: Int,
    /** La caisse a coulé dans l'eau et forme maintenant un ponton en [to]. */
    val sank: Boolean,
)

data class MoveResult(
    val state: GameState,
    val dir: Dir,
    val from: Int,
    val to: Int,
    val push: PushEvent?,
)
