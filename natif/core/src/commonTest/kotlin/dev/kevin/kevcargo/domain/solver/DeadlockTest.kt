package dev.kevin.kevcargo.domain.solver

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.rules.LevelParser
import dev.kevin.kevcargo.domain.rules.Rules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class DeadlockTest {
    private fun level(vararg rows: String) = LevelParser.parse(rows.toList())

    @Test
    fun `une caisse poussée dans un coin est une impasse - avec les deux murs en cause`() {
        val l = level("#####", "#  .#", "# $ #", "#@  #", "#####")
        val d = DeadlockDetector(l)
        assertNull(d.find(Rules.initialState(l)))
        // Poussée à gauche puis en haut : coin haut-gauche.
        val s = Rules.replay(l, Rules.initialState(l), Dir.parse("RRULDLU"))!!
        assertEquals(6, s.crates.single().pos)
        val lock = assertIs<Deadlock.Corner>(d.find(s))
        assertEquals(6, lock.cell)
        assertEquals(listOf(5, 1), lock.walls)
    }

    @Test
    fun `une caisse le long d'un mur sans lanterne est une impasse`() {
        val l = level("######", "#    #", "# $ .#", "#@   #", "######")
        val s = Rules.replay(l, Rules.initialState(l), Dir.parse("RU"))!!
        val lock = assertIs<Deadlock.NoLantern>(DeadlockDetector(l).find(s))
        assertEquals(8, lock.cell)
    }

    @Test
    fun `une caisse de trop coincée n'est pas une impasse`() {
        // Deux caisses pour une lanterne, de l'eau : la caisse du coin peut rester là.
        val l = level("#######", "#\$   .#", "#@ $ ~#", "#######")
        assertNull(DeadlockDetector(l).find(Rules.initialState(l)))
    }

    @Test
    fun `une caisse sur sa lanterne dans un coin n'est pas une impasse`() {
        val l = level("#####", "#*  #", "# $.#", "#@  #", "#####")
        assertNull(DeadlockDetector(l).find(Rules.initialState(l)))
    }

    @Test
    fun `aucune fausse alerte le long des solutions des 70 quais`() {
        for (def in Levels.ALL) {
            val d = DeadlockDetector(def.level)
            var s = Rules.initialState(def.level)
            assertNull(d.find(s), "départ du quai ${def.id}")
            for ((n, dir) in def.optimal.withIndex()) {
                s = Rules.step(def.level, s, dir)!!.state
                if (!Rules.isSolved(def.level, s)) assertNull(d.find(s), "quai ${def.id}, pas $n")
            }
        }
    }
}
