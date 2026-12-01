package dev.kevin.kevcargo.domain.solver

import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.GameState
import dev.kevin.kevcargo.domain.model.Level
import dev.kevin.kevcargo.domain.rules.Rules

object PathFinder {
    /**
     * Chemin le plus court pour marcher jusqu'à une case sans rien pousser.
     * Les vannes dépendent de la position du docker (plaques), d'où une recherche pas à pas avec les vraies règles.
     */
    fun find(
        level: Level,
        state: GameState,
        target: Int,
    ): List<Dir>? {
        if (target == state.player) return emptyList()
        val prevCell = HashMap<Int, Int>()
        val prevDir = HashMap<Int, Dir>()
        val queue = ArrayList<GameState>().apply { add(state) }
        val seen = HashSet<Int>().apply { add(state.player) }
        var head = 0
        while (head < queue.size) {
            val s = queue[head++]
            for (d in Dir.entries) {
                val r = Rules.step(level, s, d) ?: continue
                if (r.push != null || !seen.add(r.to)) continue
                prevCell[r.to] = s.player
                prevDir[r.to] = d
                if (r.to == target) return unwind(target, state.player, prevCell, prevDir)
                queue.add(r.state)
            }
        }
        return null
    }

    private fun unwind(
        target: Int,
        start: Int,
        prevCell: Map<Int, Int>,
        prevDir: Map<Int, Dir>,
    ): List<Dir> {
        val path = ArrayList<Dir>()
        var p = target
        while (p != start) {
            path.add(prevDir.getValue(p))
            p = prevCell.getValue(p)
        }
        path.reverse()
        return path
    }
}
