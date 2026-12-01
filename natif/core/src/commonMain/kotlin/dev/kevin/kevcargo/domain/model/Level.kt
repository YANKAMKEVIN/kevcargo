package dev.kevin.kevcargo.domain.model

enum class CrateKind(
    val code: Char,
) {
    BOIS('b'),
    GLACE('g'),
}

/** Position de départ d'une caisse. */
data class CrateStart(
    val pos: Int,
    val kind: CrateKind,
)

/**
 * Un quai : grille immuable. Les cases sont numérotées ligne par ligne (`y * w + x`).
 * Les tableaux ne sont jamais modifiés après la lecture du quai.
 */
@Suppress("LongParameterList") // Valeur produite par LevelParser : une grille par nature de case.
class Level(
    val w: Int,
    val h: Int,
    /** Murs et vide extérieur (infranchissables). */
    val wall: BooleanArray,
    /** Cases hors du quai (dessinées comme de la mer lointaine). */
    val outside: BooleanArray,
    val goal: BooleanArray,
    /** Index de case d'eau vers le bit du masque des pontons ; -1 sinon. */
    val waterBit: IntArray,
    val waterCells: List<Int>,
    val plate: BooleanArray,
    val plates: List<Int>,
    val gate: BooleanArray,
    val goals: List<Int>,
    val startPlayer: Int,
    val startCrates: List<CrateStart>,
) {
    val size: Int get() = w * h

    fun x(cell: Int): Int = cell % w

    fun y(cell: Int): Int = cell / w

    /** Case voisine dans une direction, ou -1 hors du quai. */
    fun neighbor(
        pos: Int,
        dir: Dir,
    ): Int {
        val nx = pos % w + dir.dx
        val ny = pos / w + dir.dy
        return if (nx < 0 || ny < 0 || nx >= w || ny >= h) -1 else ny * w + nx
    }

    /** Mur, vide extérieur ou hors de la grille. */
    fun blocked(pos: Int): Boolean = pos < 0 || wall[pos]
}
