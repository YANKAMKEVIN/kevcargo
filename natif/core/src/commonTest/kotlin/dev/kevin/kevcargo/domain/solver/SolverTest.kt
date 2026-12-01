package dev.kevin.kevcargo.domain.solver

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.asMoves
import dev.kevin.kevcargo.domain.rules.LevelParser
import dev.kevin.kevcargo.domain.rules.Rules
import dev.kevin.kevcargo.domain.usecase.GetHintUseCase
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolverTest {
    private fun level(vararg rows: String) = LevelParser.parse(rows.toList())

    @Test
    fun `trouve la solution optimale d'un quai simple`() {
        val l = level("#######", "#@ $ .#", "#######")
        val r = Solver.solve(l, Rules.initialState(l))
        assertEquals("RRR", r.moves)
        assertEquals(2, r.pushes)
    }

    @Test
    fun `rend une solution vide si le quai est déjà rangé`() {
        val l = level("#####", "#@* #", "#####")
        assertEquals("", Solver.solve(l, Rules.initialState(l)).moves)
    }

    @Test
    fun `détecte un quai insoluble - respecte la limite et l'annulation`() {
        val stuck = level("######", "#$   #", "#@  .#", "######")
        val r = Solver.solve(stuck, Rules.initialState(stuck))
        assertNull(r.moves)
        assertTrue(!r.truncated)
        val wide = level("#########", "#@      #", "# $ $ $ #", "#       #", "# . . . #", "#########")
        assertTrue(Solver.solve(wide, Rules.initialState(wide), maxStates = 50).truncated)
        assertTrue(Solver.solve(wide, Rules.initialState(wide)) { true }.truncated)
    }

    @Test
    fun `résout avec glace - eau et vannes`() {
        val l = level("###########", "#    #    #", "#@ i~|  $.#", "# $ _#    #", "###########")
        val r = Solver.solve(l, Rules.initialState(l))
        val end = Rules.replay(l, Rules.initialState(l), Dir.parse(r.moves!!))
        assertTrue(end != null && Rules.isSolved(l, end))
    }

    @Test
    fun `les coins sans marque sont des cases mortes`() {
        val l = level("#####", "#@$ #", "#  .#", "#####")
        val dead = Solver.deadSquares(l)
        assertTrue(dead[6])
        assertTrue(!dead[13])
    }

    @Test
    fun `le chemin de marche contourne les caisses et renonce quand c'est muré`() {
        val l = level("#######", "#@$  .#", "#     #", "###.###", "#   $ #", "#######")
        val s = Rules.initialState(l)
        assertEquals("", PathFinder.find(l, s, s.player)?.asMoves())
        assertEquals("DRRU", PathFinder.find(l, s, 10)?.asMoves())
        assertNull(PathFinder.find(l, s, 9))
        assertNull(PathFinder.find(l, s, 0))
    }

    @Test
    fun `l'indice suit la solution - puis demande au solveur`() {
        val def = Levels.byId("0-5")!!
        val start = Rules.initialState(def.level)
        assertEquals(def.optimal, Hints.fromSolution(def, start))
        val after = Rules.replay(def.level, start, def.optimal.take(3))!!
        assertEquals(def.optimal.drop(3), Hints.fromSolution(def, after))
        // Hors de la solution enregistrée : le solveur prend le relais.
        val off = Rules.replay(def.level, start, Dir.parse("L"))!!
        assertNull(Hints.fromSolution(def, off))
        val path = assertIs<HintResult.Path>(Hints.search(def, off))
        assertTrue(Rules.isSolved(def.level, Rules.replay(def.level, off, path.dirs)!!))
        assertIs<HintResult.Unknown>(Hints.search(def, off, maxStates = 2))
    }

    @Test
    fun `l'indice annonce l'impasse`() {
        val def = Levels.byId("0-2")!!
        // La caisse poussée contre le mur du haut ne redescendra plus.
        val stuck = Rules.replay(def.level, Rules.initialState(def.level), Dir.parse("U"))!!
        assertIs<HintResult.Impasse>(Hints.search(def, stuck))
    }

    @Test
    fun `le cas d'usage rend la suite connue tout de suite et cherche hors du fil d'interface`() =
        runTest {
            val def = Levels.byId("0-5")!!
            val hint = GetHintUseCase(StandardTestDispatcher(testScheduler))
            val start = Rules.initialState(def.level)
            assertEquals(HintResult.Path(def.optimal), hint(def, start))
            val off = Rules.replay(def.level, start, Dir.parse("L"))!!
            assertIs<HintResult.Path>(hint(def, off))
        }
}
