package dev.kevin.kevcargo.domain.campaign

import dev.kevin.kevcargo.data.levels.QuaisData
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.Level
import dev.kevin.kevcargo.domain.rules.LevelParser

data class LevelDef(
    /** Identifiant stable « monde-numéro », ex. « 2-7 ». */
    val id: String,
    val world: Int,
    /** Numéro dans le monde, à partir de 1. */
    val index: Int,
    /** Rang dans toute la nuit, à partir de 1 (« Quai 14 »). */
    val number: Int,
    val name: String,
    /** Solution optimale (en pas) trouvée par le solveur. */
    val optimal: List<Dir>,
    val optimalPushes: Int,
    val level: Level,
)

/** Les quais de la nuit, dans l'ordre : l'embauche (apprentissage), puis les cinq mondes. */
object Levels {
    val ALL: List<LevelDef> = build()

    private val byId: Map<String, LevelDef> = ALL.associateBy { it.id }
    private val byWorld: Map<Int, List<LevelDef>> = ALL.groupBy { it.world }

    val FIRST: LevelDef = ALL.first()

    fun byId(id: String): LevelDef? = byId[id]

    fun ofWorld(world: Int): List<LevelDef> = byWorld[world].orEmpty()

    fun next(id: String): LevelDef? = byId[id]?.let { ALL.getOrNull(it.number) }

    private fun build(): List<LevelDef> {
        val out = ArrayList<LevelDef>()
        for (w in Worlds.ALL) {
            QuaisData.ALL.filter { it.world == w.id }.forEachIndexed { i, q ->
                out.add(
                    LevelDef(
                        id = "${w.id}-${i + 1}",
                        world = w.id,
                        index = i + 1,
                        number = out.size + 1,
                        name = w.names.getOrElse(i) { "Quai ${i + 1}" },
                        optimal = Dir.parse(q.optimal),
                        optimalPushes = q.pushes,
                        level = LevelParser.parse(q.rows),
                    ),
                )
            }
        }
        return out
    }
}
