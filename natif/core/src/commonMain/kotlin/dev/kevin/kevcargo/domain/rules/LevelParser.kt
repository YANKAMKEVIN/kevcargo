package dev.kevin.kevcargo.domain.rules

import dev.kevin.kevcargo.domain.model.Crate
import dev.kevin.kevcargo.domain.model.CrateKind
import dev.kevin.kevcargo.domain.model.CrateStart
import dev.kevin.kevcargo.domain.model.GameState
import dev.kevin.kevcargo.domain.model.Level

class LevelFormatException(
    message: String,
) : IllegalArgumentException(message)

/**
 * Format texte d'un quai (identique au jeu web) :
 *   #  mur            (espace) ou -  sol
 *   .  marque (lanterne)  @  docker       +  docker sur marque
 *   $  caisse de bois *  caisse sur marque
 *   i  caisse de glace I  glace sur marque
 *   ~  eau (une caisse qui y tombe coule et devient un ponton)
 *   _  plaque de pression   |  vanne (ouverte tant que toutes les plaques sont pressées)
 *   ,  vide extérieur (décor, infranchissable)
 */
object LevelParser {
    const val MAX_WATER = 30

    @Suppress("CyclomaticComplexMethod", "LongMethod")
    fun parse(rows: List<String>): Level {
        val h = rows.size
        val w = rows.maxOfOrNull { it.length } ?: 0
        if (h < 3 || w < 3) throw LevelFormatException("Quai trop petit")
        val n = w * h
        val wall = BooleanArray(n)
        val outside = BooleanArray(n)
        val goal = BooleanArray(n)
        val plate = BooleanArray(n)
        val gate = BooleanArray(n)
        val waterBit = IntArray(n) { -1 }
        val waterCells = ArrayList<Int>()
        val crates = ArrayList<CrateStart>()
        var player = -1
        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = rows[y].getOrElse(x) { ',' }
                val i = y * w + x
                when (c) {
                    '#' -> wall[i] = true
                    ',' -> {
                        wall[i] = true
                        outside[i] = true
                    }
                    ' ', '-' -> Unit
                    '.' -> goal[i] = true
                    '@', '+' -> {
                        if (player >= 0) throw LevelFormatException("Deux dockers")
                        player = i
                        goal[i] = c == '+'
                    }
                    '$', '*' -> {
                        crates.add(CrateStart(i, CrateKind.BOIS))
                        goal[i] = c == '*'
                    }
                    'i', 'I' -> {
                        crates.add(CrateStart(i, CrateKind.GLACE))
                        goal[i] = c == 'I'
                    }
                    '~' -> {
                        waterBit[i] = waterCells.size
                        waterCells.add(i)
                    }
                    '_' -> plate[i] = true
                    '|' -> gate[i] = true
                    else -> throw LevelFormatException("Caractère inconnu « $c » en $x,$y")
                }
            }
        }
        if (player < 0) throw LevelFormatException("Pas de docker (@)")
        if (waterCells.size > MAX_WATER) throw LevelFormatException("Trop de cases d’eau ($MAX_WATER max)")
        val goals = (0 until n).filter { goal[it] }
        if (goals.isEmpty()) throw LevelFormatException("Aucune marque")
        if (crates.size < goals.size) throw LevelFormatException("Moins de caisses que de marques")
        val plates = (0 until n).filter { plate[it] }
        if (gate.any { it } && plates.isEmpty()) throw LevelFormatException("Vanne sans plaque")
        return Level(w, h, wall, outside, goal, waterBit, waterCells, plate, plates, gate, goals, player, crates)
    }

    /** Ré-écrit un quai et un état sous forme texte (tests, diagnostic). */
    fun serialize(
        level: Level,
        state: GameState,
    ): List<String> {
        val at: Map<Int, Crate> = state.crates.associateBy { it.pos }
        return (0 until level.h).map { y ->
            val row = StringBuilder()
            for (x in 0 until level.w) row.append(cellChar(level, state, at, y * level.w + x))
            row.toString().trimEnd(',')
        }
    }

    @Suppress("CyclomaticComplexMethod")
    private fun cellChar(
        level: Level,
        state: GameState,
        at: Map<Int, Crate>,
        i: Int,
    ): Char {
        val g = level.goal[i]
        val wb = level.waterBit[i]
        return when {
            level.outside[i] -> ','
            level.wall[i] -> '#'
            i == state.player -> if (g) '+' else '@'
            at[i]?.kind == CrateKind.BOIS -> if (g) '*' else '$'
            at[i]?.kind == CrateKind.GLACE -> if (g) 'I' else 'i'
            wb >= 0 -> if (state.filled and (1 shl wb) != 0) '-' else '~'
            level.plate[i] -> '_'
            level.gate[i] -> '|'
            else -> if (g) '.' else ' '
        }
    }
}
