package dev.kevin.kevcargo.conformance

import dev.kevin.kevcargo.data.levels.QuaisData
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.asMoves
import dev.kevin.kevcargo.domain.rules.Rules
import dev.kevin.kevcargo.domain.solver.Hints
import dev.kevin.kevcargo.domain.solver.PathFinder
import dev.kevin.kevcargo.domain.solver.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Le jeu web est la spécification : mêmes quais, mêmes pas, mêmes chemins, même solveur. */
class RulesConformanceTest {
    @Test
    fun `les quais embarqués sont ceux du jeu web et de l'embauche`() {
        val quais = Fixtures.load("quais")["quais"]!!.arr
        assertEquals(quais.size, Levels.ALL.size)
        assertEquals(70, Levels.ALL.size)
        quais.forEachIndexed { n, q ->
            val def = Levels.ALL[n]
            val raw = QuaisData.ALL[n]
            assertEquals(q.obj["id"]!!.s, def.id)
            assertEquals(q.obj["world"]!!.i, def.world)
            assertEquals(q.obj["rows"]!!.arr.map { it.s }, raw.rows)
            assertEquals(q.obj["optimal"]!!.s, def.optimal.asMoves())
            assertEquals(q.obj["pushes"]!!.i, def.optimalPushes)
            assertEquals(n + 1, def.number)
        }
    }

    @Test
    fun `chaque pas donne le même résultat que le jeu web`() {
        var steps = 0
        for (p in Fixtures.load("regles")["parcours"]!!.arr) {
            val def = Levels.byId(p.obj["id"]!!.s)!!
            var s = Rules.initialState(def.level)
            val expected = p.obj["steps"]!!.arr
            Dir.parse(p.obj["moves"]!!.s).forEachIndexed { n, d ->
                val r = Rules.step(def.level, s, d)
                assertEquals(expected[n].s, stepText(r), "quai ${def.id}, pas $n")
                if (r != null) s = r.state
                steps++
            }
        }
        assertTrue(steps > 8000, "seulement $steps pas vérifiés")
    }

    @Test
    fun `la solution enregistrée range chaque quai`() {
        for (def in Levels.ALL) {
            val end = Rules.replay(def.level, Rules.initialState(def.level), def.optimal)
            assertTrue(end != null && Rules.isSolved(def.level, end), "quai ${def.id}")
            var pushes = 0
            var s = Rules.initialState(def.level)
            for (d in def.optimal) {
                val r = Rules.step(def.level, s, d)!!
                if (r.push != null) pushes++
                s = r.state
            }
            assertEquals(def.optimalPushes, pushes, "poussées du quai ${def.id}")
        }
    }

    @Test
    fun `le solveur explore dans le même ordre que le jeu web`() {
        val fx = Fixtures.load("solveur")
        val limit = fx["limite"]!!.i
        for (q in fx["quais"]!!.arr) {
            val def = Levels.byId(q.obj["id"]!!.s)!!
            val r = Solver.solve(def.level, Rules.initialState(def.level), limit)
            val moves = q.obj["moves"]
            assertEquals(if (moves.isNull) null else moves!!.s, r.moves, "solution du quai ${def.id}")
            assertEquals(q.obj["pushes"]!!.i, r.pushes, "poussées du quai ${def.id}")
            assertEquals(q.obj["explored"]!!.i, r.explored, "états explorés du quai ${def.id}")
            assertEquals(q.obj["truncated"]!!.b, r.truncated, "coupure du quai ${def.id}")
            val dead = Solver.deadSquares(def.level).joinToString("") { if (it) "1" else "0" }
            assertEquals(q.obj["dead"]!!.s, dead, "cases mortes du quai ${def.id}")
        }
    }

    @Test
    fun `les chemins de marche sont ceux du jeu web`() {
        for (q in Fixtures.load("chemins")["quais"]!!.arr) {
            val def = Levels.byId(q.obj["id"]!!.s)!!
            val start = Rules.initialState(def.level)
            val mid = Rules.replay(def.level, start, def.optimal.take(q.obj["avance"]!!.i))!!
            for ((key, state) in listOf("depart" to start, "milieu" to mid)) {
                q.obj[key]!!.arr.forEachIndexed { cell, expected ->
                    val path = PathFinder.find(def.level, state, cell)?.asMoves() ?: "x"
                    assertEquals(expected.s, path, "quai ${def.id}, $key, case $cell")
                }
            }
        }
    }

    @Test
    fun `l'indice suit la solution enregistrée comme le jeu web`() {
        for (q in Fixtures.load("indices")["quais"]!!.arr) {
            val def = Levels.byId(q.obj["id"]!!.s)!!
            for (c in q.obj["cas"]!!.arr) {
                var s = Rules.initialState(def.level)
                for (d in Dir.parse(c.obj["moves"]!!.s)) s = Rules.step(def.level, s, d)?.state ?: s
                val suite = c.obj["suite"]
                assertEquals(if (suite.isNull) null else suite!!.s, Hints.fromSolution(def, s)?.asMoves(), "quai ${def.id}")
            }
        }
    }
}
