package dev.kevin.kevcargo.domain.model

/** Directions de déplacement, dans l'ordre du codage des solutions (U, D, L, R). */
enum class Dir(
    val code: Char,
    val dx: Int,
    val dy: Int,
) {
    U('U', 0, -1),
    D('D', 0, 1),
    L('L', -1, 0),
    R('R', 1, 0),
    ;

    val opposite: Dir
        get() =
            when (this) {
                U -> D
                D -> U
                L -> R
                R -> L
            }

    companion object {
        fun of(code: Char): Dir? = entries.firstOrNull { it.code == code }

        /** Lit une suite de pas (« RRUL ») ; les caractères inconnus sont ignorés. */
        fun parse(moves: String): List<Dir> = moves.mapNotNull(::of)
    }
}

/** Écrit une suite de pas sous forme de lettres. */
fun List<Dir>.asMoves(): String = joinToString("") { it.code.toString() }
