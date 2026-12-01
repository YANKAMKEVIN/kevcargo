package dev.kevin.kevcargo.domain.rules

import dev.kevin.kevcargo.domain.model.CrateKind
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.asMoves
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    private fun level(vararg rows: String) = LevelParser.parse(rows.toList())

    @Test
    fun `le docker avance et pousse une caisse de bois d'une case`() {
        val l = level("######", "#@$ .#", "######")
        val s0 = Rules.initialState(l)
        val r = assertNotNull(Rules.step(l, s0, Dir.R))
        assertEquals(8, r.state.player)
        assertEquals(
            9,
            r.state.crates
                .single()
                .pos,
        )
        assertEquals(1, r.push?.distance)
        assertFalse(Rules.isSolved(l, r.state))
        val end = assertNotNull(Rules.step(l, r.state, Dir.R))
        assertTrue(Rules.isSolved(l, end.state))
        assertEquals(1, Rules.goalsCovered(l, end.state))
    }

    @Test
    fun `on ne traverse ni mur ni deux caisses - et on ne tire jamais`() {
        val l = level("######", "#@$$.#", "######")
        val s0 = Rules.initialState(l)
        assertNull(Rules.step(l, s0, Dir.R))
        assertNull(Rules.step(l, s0, Dir.L))
        assertNull(Rules.step(l, s0, Dir.U))
        assertNull(Rules.replay(l, s0, Dir.parse("RR")))
    }

    @Test
    fun `la glace glisse jusqu'au premier obstacle`() {
        val l = level("########", "#@i   .#", "########")
        val r = assertNotNull(Rules.step(l, Rules.initialState(l), Dir.R))
        assertEquals(CrateKind.GLACE, r.push?.kind)
        assertEquals(4, r.push?.distance)
        assertEquals(14, r.push?.to)
        assertTrue(Rules.isSolved(l, r.state))
    }

    @Test
    fun `une caisse poussée dans l'eau coule et devient un ponton`() {
        val l = level("########", "#@$~ $.#", "########")
        val s0 = Rules.initialState(l)
        val r = assertNotNull(Rules.step(l, s0, Dir.R))
        assertTrue(r.push!!.sank)
        assertEquals(1, r.state.crates.size)
        assertEquals(1, r.state.filled)
        assertTrue(Rules.isWaterOpen(l, s0, 11))
        assertFalse(Rules.isWaterOpen(l, r.state, 11))
        val end = assertNotNull(Rules.replay(l, r.state, Dir.parse("RRR")))
        assertTrue(Rules.isSolved(l, end))
    }

    @Test
    fun `le docker ne nage pas`() {
        val l = level("######", "#@~$.#", "######")
        assertNull(Rules.step(l, Rules.initialState(l), Dir.R))
    }

    @Test
    fun `la vanne s'ouvre tant que la plaque est pressée`() {
        val l = level("########", "#@ _|$.#", "########")
        var s = Rules.initialState(l)
        assertFalse(Rules.gatesOpen(l, s))
        s = Rules.replay(l, s, Dir.parse("RR"))!!
        assertTrue(Rules.gatesOpen(l, s))
        // En quittant la plaque pour entrer dans la vanne, celle-ci est encore ouverte (évaluée avant le pas).
        s = assertNotNull(Rules.step(l, s, Dir.R)).state
        assertFalse(Rules.gatesOpen(l, s))
    }

    @Test
    fun `une glace s'arrête devant une vanne fermée`() {
        val l = level("#########", "#@i  | .#", "#   _   #", "#########")
        val r = assertNotNull(Rules.step(l, Rules.initialState(l), Dir.R))
        assertEquals(2, r.push?.distance)
    }

    @Test
    fun `la clé d'état ignore l'identité des caisses`() {
        val l = level("#######", "#@$ $.#", "#   . #", "#######")
        val s = Rules.initialState(l)
        val swapped = s.copy(crates = listOf(s.crates[0].copy(pos = s.crates[1].pos), s.crates[1].copy(pos = s.crates[0].pos)))
        assertEquals(Rules.stateKey(s), Rules.stateKey(swapped))
        assertTrue(Rules.stateKey(s) != Rules.stateKey(s.copy(player = 9)))
    }

    @Test
    fun `un quai se relit après écriture`() {
        val rows = listOf(",#######", "##  .  #", "#  \$#i #", "# @~_| #", "#  + *I#".replace('+', '.'), "########")
        val l = LevelParser.parse(rows)
        assertEquals(rows, LevelParser.serialize(l, Rules.initialState(l)))
        val plus = level("#####", "#+$ #", "# $.#", "#####")
        assertEquals(listOf("#####", "#+$ #", "# $.#", "#####"), LevelParser.serialize(plus, Rules.initialState(plus)))
    }

    @Test
    fun `un ponton s'écrit comme du sol`() {
        val l = level("######", "#@$~.#", "#  $ #", "######")
        val s = Rules.step(l, Rules.initialState(l), Dir.R)!!.state
        assertEquals("# @-.#", LevelParser.serialize(l, s)[1])
    }

    @Test
    fun `les quais mal formés sont refusés`() {
        assertFailsWith<LevelFormatException> { level("##", "##") }
        assertFailsWith<LevelFormatException> { level("#####", "# $.#", "#####") }
        assertFailsWith<LevelFormatException> { level("#####", "#@@.#", "#####") }
        assertFailsWith<LevelFormatException> { level("#####", "#@$ #", "#####") }
        assertFailsWith<LevelFormatException> { level("#####", "#@ .#", "#####") }
        assertFailsWith<LevelFormatException> { level("#####", "#@$|#", "#. ##", "#####") }
        assertFailsWith<LevelFormatException> { level("#####", "#@$?#", "#####") }
        assertFailsWith<LevelFormatException> { level("#" + "~".repeat(31) + "#", "#@$." + " ".repeat(28) + "#", "#".repeat(33)) }
    }

    @Test
    fun `les directions se lisent et s'écrivent`() {
        assertEquals("UDLR", Dir.parse("U?DxLR").asMoves())
        assertEquals(Dir.U, Dir.D.opposite)
        assertEquals(Dir.L, Dir.R.opposite)
        assertEquals(Dir.D, Dir.U.opposite)
        assertEquals(Dir.R, Dir.L.opposite)
    }
}
