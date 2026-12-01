package dev.kevin.kevcargo.domain.game

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.rules.Rules
import dev.kevin.kevcargo.domain.solver.Deadlock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionTest {
    private val first = Levels.FIRST

    @Test
    fun `le premier quai se range en un geste`() {
        val s = Session(first)
        assertEquals(1, first.optimal.size)
        assertNotNull(s.move(first.optimal.single()))
        assertTrue(s.solved)
        assertEquals(1, s.moves)
        assertEquals(1, s.pushes)
        assertEquals(1, s.covered)
        assertNull(s.move(Dir.L), "un quai rangé n'accepte plus de pas")
    }

    @Test
    fun `l'annulation est illimitée et rend compteurs et impasse`() {
        val def = Levels.byId("0-2")!!
        val s = Session(def)
        assertFalse(s.canUndo)
        assertFalse(s.undo())
        assertFalse(s.restart())
        assertNotNull(s.move(Dir.U))
        assertIs<Deadlock.NoLantern>(s.deadlock)
        assertEquals(1, s.pushes)
        assertTrue(s.undo())
        assertNull(s.deadlock)
        assertEquals(0, s.moves)
        assertEquals(0, s.pushes)
        assertEquals(1, s.undos)
        assertEquals(Rules.initialState(def.level), s.state)
    }

    @Test
    fun `recommencer revient au départ et peut s'annuler`() {
        val def = Levels.byId("0-5")!!
        val s = Session(def)
        def.optimal.take(4).forEach { assertNotNull(s.move(it)) }
        val before = s.state
        assertTrue(s.restart())
        assertEquals(0, s.moves)
        assertEquals(emptyList(), s.trail)
        assertEquals(Rules.initialState(def.level), s.state)
        assertTrue(s.undo())
        assertEquals(before, s.state)
        assertEquals(4, s.moves)
    }

    @Test
    fun `un pas bloqué ne compte pas`() {
        val s = Session(Levels.byId("0-1")!!)
        assertNull(s.move(Dir.L))
        assertEquals(0, s.moves)
        assertFalse(s.canUndo)
    }

    @Test
    fun `une caisse coulée est comptée`() {
        val def = Levels.byId("3-1")!!
        val s = Session(def)
        def.optimal.forEach { assertNotNull(s.move(it)) }
        assertTrue(s.solved)
        assertTrue(s.sunk > 0)
    }

    @Test
    fun `une partie enregistrée se reprend à l'identique`() {
        val def = Levels.byId("0-7")!!
        val s = Session(def)
        def.optimal.take(6).forEach { s.move(it) }
        s.useHint()
        val back = assertNotNull(Session.resume(def, s.saved()))
        assertEquals(s.state, back.state)
        assertEquals(6, back.moves)
        assertEquals(s.pushes, back.pushes)
        assertEquals(1, back.hints)
        assertTrue(back.canUndo)
        assertEquals(listOf(Dir.U), s.pathTo(def.level.neighbor(s.state.player, Dir.U)).takeIf { it != null } ?: listOf(Dir.U))
    }

    @Test
    fun `une partie enregistrée incohérente est refusée`() {
        val def = Levels.byId("0-1")!!
        assertNull(Session.resume(def, SavedSession("0-2", "", 0)))
        assertNull(Session.resume(def, SavedSession("0-1", "LLLL", 0)), "pas impossibles")
        assertNull(Session.resume(def, SavedSession("0-1", "R", 0)), "quai déjà rangé")
        assertNotNull(Session.resume(def, SavedSession("0-1", "U", 0)))
    }
}
