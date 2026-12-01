package dev.kevin.kevcargo.domain.rules

import dev.kevin.kevcargo.domain.model.Crate
import dev.kevin.kevcargo.domain.model.CrateKind
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.GameState
import dev.kevin.kevcargo.domain.model.Level
import dev.kevin.kevcargo.domain.model.MoveResult
import dev.kevin.kevcargo.domain.model.PushEvent

/** Règles du jeu, pures et immuables (identiques au jeu web, vérifiées par les fixtures de conformité). */
object Rules {
    fun initialState(level: Level): GameState =
        GameState(level.startPlayer, level.startCrates.mapIndexed { id, c -> Crate(id, c.pos, c.kind) }, 0)

    /** Les vannes sont ouvertes tant que chaque plaque porte une caisse ou le docker. */
    fun gatesOpen(
        level: Level,
        state: GameState,
    ): Boolean = level.plates.all { p -> state.player == p || state.hasCrateAt(p) }

    fun isWaterOpen(
        level: Level,
        state: GameState,
        pos: Int,
    ): Boolean {
        if (pos < 0) return false
        val b = level.waterBit[pos]
        return b >= 0 && state.filled and (1 shl b) == 0
    }

    fun isSolved(
        level: Level,
        state: GameState,
    ): Boolean = level.goals.all { state.hasCrateAt(it) }

    fun goalsCovered(
        level: Level,
        state: GameState,
    ): Int = level.goals.count { state.hasCrateAt(it) }

    /** Une case est-elle libre pour une caisse ? L'eau ouverte compte comme libre : la caisse y coule. */
    private fun freeForCrate(
        level: Level,
        state: GameState,
        pos: Int,
        open: Boolean,
    ): Boolean {
        if (level.blocked(pos)) return false
        if (level.gate[pos] && !open) return false
        return !state.hasCrateAt(pos)
    }

    /**
     * Applique un pas du docker. Règles :
     * - le docker avance d'une case ; il ne peut pas entrer dans l'eau ouverte ni dans une vanne fermée ;
     * - s'il pousse une caisse de bois, elle avance d'une case ;
     * - une caisse de glace glisse jusqu'au prochain obstacle (mur, caisse, vanne fermée) ;
     * - une caisse qui entre dans l'eau ouverte coule et la comble (ponton praticable) ;
     * - l'ouverture des vannes est évaluée sur l'état avant le pas.
     * Retourne null si le pas est impossible.
     */
    fun step(
        level: Level,
        state: GameState,
        dir: Dir,
    ): MoveResult? {
        val from = state.player
        val to = level.neighbor(from, dir)
        if (level.blocked(to)) return null
        val open = gatesOpen(level, state)
        if (level.gate[to] && !open) return null
        if (isWaterOpen(level, state, to)) return null
        val crate = state.crateAt(to) ?: return MoveResult(state.copy(player = to), dir, from, to, null)
        var dest = level.neighbor(to, dir)
        if (!freeForCrate(level, state, dest, open)) return null
        var distance = 1
        var sank = isWaterOpen(level, state, dest)
        if (crate.kind == CrateKind.GLACE) {
            while (!sank) {
                val next = level.neighbor(dest, dir)
                if (!freeForCrate(level, state, next, open)) break
                dest = next
                distance++
                sank = isWaterOpen(level, state, dest)
            }
        }
        val next =
            if (sank) {
                GameState(to, state.crates.filter { it.id != crate.id }, state.filled or (1 shl level.waterBit[dest]))
            } else {
                GameState(to, state.crates.map { if (it.id == crate.id) it.copy(pos = dest) else it }, state.filled)
            }
        return MoveResult(next, dir, from, to, PushEvent(crate.id, crate.kind, to, dest, distance, sank))
    }

    /** Rejoue une suite de directions ; retourne l'état final ou null si un pas est impossible. */
    fun replay(
        level: Level,
        state: GameState,
        moves: List<Dir>,
    ): GameState? {
        var s = state
        for (d in moves) s = step(level, s, d)?.state ?: return null
        return s
    }

    /** Clé canonique d'un état (les caisses d'un même type sont interchangeables). */
    fun stateKey(state: GameState): String {
        val wood = ArrayList<Int>(state.crates.size)
        val ice = ArrayList<Int>(state.crates.size)
        for (c in state.crates) (if (c.kind == CrateKind.BOIS) wood else ice).add(c.pos)
        wood.sort()
        ice.sort()
        val sb = StringBuilder(state.crates.size + 8)
        sb.append(state.player.toChar())
        for (p in wood) sb.append(p.toChar())
        sb.append('￿')
        for (p in ice) sb.append(p.toChar())
        sb.append('|').append(state.filled.toString(36))
        return sb.toString()
    }
}
