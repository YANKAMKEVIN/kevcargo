package dev.kevin.kevcargo.domain.progress

import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.campaign.Worlds
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.model.QuaiRecord
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Résultat de l'enregistrement d'une réussite. */
data class WinRecord(
    val progress: Progress,
    val record: QuaiRecord,
    /** Nouveau record de pas ou d'étoiles. */
    val improved: Boolean,
    /** Première fois que ce quai est rangé. */
    val first: Boolean,
)

/** Étoiles, déblocages et records (mêmes règles que le jeu web). */
object ProgressRules {
    /** Nombre de quais à finir dans un monde pour ouvrir le suivant. */
    const val WORLD_UNLOCK = 8

    /** Quais ouverts d'avance au-delà du dernier réussi. */
    const val LOOKAHEAD = 3

    const val MAX_STARS_PER_LEVEL = 3

    val MAX_STARS: Int = Levels.ALL.size * MAX_STARS_PER_LEVEL

    fun starsFor(
        moves: Int,
        optimal: Int,
    ): Int =
        when {
            moves <= optimal -> 3
            moves <= ceil(optimal * 1.3).toInt() + 4 -> 2
            else -> 1
        }

    /** Pas à ne pas dépasser pour deux étoiles. */
    fun twoStarLimit(optimal: Int): Int = ceil(optimal * 1.3).toInt() + 4

    fun completedIn(
        p: Progress,
        world: Int,
    ): Int = Levels.ofWorld(world).count { it.id in p.quais }

    fun starsIn(
        p: Progress,
        world: Int,
    ): Int = Levels.ofWorld(world).sumOf { p.quais[it.id]?.stars ?: 0 }

    fun worldUnlocked(
        p: Progress,
        world: Int,
    ): Boolean {
        val first = Worlds.FIRST.id
        if (world <= first) return true
        return (first until world).all { completedIn(p, it) >= min(WORLD_UNLOCK, Levels.ofWorld(it).size) }
    }

    fun levelUnlocked(
        p: Progress,
        def: LevelDef,
    ): Boolean {
        if (!worldUnlocked(p, def.world)) return false
        if (def.id in p.quais) return true
        return def.index <= completedIn(p, def.world) + LOOKAHEAD
    }

    fun totalStars(p: Progress): Int = p.quais.values.sumOf { it.stars }

    fun allDone(p: Progress): Boolean = Levels.ALL.all { it.id in p.quais }

    /** Enregistre une réussite : record mis à jour, deux étoiles au plus si un indice a servi. */
    fun recordWin(
        p: Progress,
        id: String,
        moves: Int,
        pushes: Int,
        optimal: Int,
        hints: Int,
    ): WinRecord {
        val earned = starsFor(moves, optimal).let { if (hints > 0) min(2, it) else it }
        val prev = p.quais[id]
        if (prev == null) {
            val record = QuaiRecord(moves, pushes, earned, hints)
            return WinRecord(p.copy(quais = p.quais + (id to record)), record, improved = true, first = true)
        }
        val better = moves < prev.bestMoves || prev.bestMoves == 0
        val record =
            QuaiRecord(
                bestMoves = if (better) moves else prev.bestMoves,
                bestPushes = if (prev.bestPushes == 0) pushes else min(prev.bestPushes, pushes),
                stars = max(prev.stars, earned),
                hints = if (better) hints else prev.hints,
            )
        return WinRecord(p.copy(quais = p.quais + (id to record)), record, better || earned > prev.stars, first = false)
    }

    /** Prochain quai conseillé : le premier ouvert et pas encore réussi. */
    fun suggested(p: Progress): LevelDef {
        for (w in Worlds.ALL) {
            if (!worldUnlocked(p, w.id)) break
            Levels.ofWorld(w.id).firstOrNull { it.id !in p.quais && levelUnlocked(p, it) }?.let { return it }
        }
        return Levels.FIRST
    }

    /** Quai que lance le gros bouton du titre : le dernier ouvert s'il n'est pas fini, sinon le conseillé. */
    fun nextToPlay(p: Progress): LevelDef {
        val last = p.last?.let(Levels::byId)
        return if (last != null && last.id !in p.quais && levelUnlocked(p, last)) last else suggested(p)
    }
}
