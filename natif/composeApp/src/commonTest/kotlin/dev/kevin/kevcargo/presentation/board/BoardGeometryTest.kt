package dev.kevin.kevcargo.presentation.board

import dev.kevin.kevcargo.domain.campaign.Levels
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardGeometryTest {
    @Test
    fun `le quai est centre et tient dans la zone de jeu`() {
        val g = BoardGeometry.compute(7, 9, 1080f, 1500f, 40f, 240f)
        assertTrue(g.s in 40f..240f)
        assertTrue(g.ox >= 0f && g.ox + g.w * g.s <= 1080f)
        assertTrue(g.oy - g.depth >= 0f && g.oy + g.h * g.s <= 1500f)
        assertEquals(g.ox, 1080f - (g.ox + g.w * g.s), 1f)
    }

    @Test
    fun `chaque quai de la nuit tient sur un petit telephone avec des cases touchables`() {
        // Zone de jeu d'un téléphone de 360 x 640 dp, en dp : barre du haut et barre d'actions retirées.
        for (def in Levels.ALL) {
            val g = BoardGeometry.compute(def.level.w, def.level.h, 360f, 440f, MIN_CELL, MAX_CELL)
            assertTrue(g.w * g.s <= 360f, "largeur du quai ${def.id}")
            assertTrue(g.oy - g.depth >= 0f && g.oy + g.h * g.s <= 440f, "hauteur du quai ${def.id}")
            assertTrue(g.s >= MIN_COMFORT, "cases de ${g.s} dp au quai ${def.id}")
        }
    }

    @Test
    fun `un point de l'ecran retrouve sa case et son centre`() {
        val g = BoardGeometry.compute(5, 4, 500f, 600f, 10f, 100f)
        for (cell in 0 until 20) {
            val x = g.centerX((cell % 5).toFloat())
            val y = g.centerY((cell / 5).toFloat())
            assertEquals(cell, g.cellAt(x, y))
        }
        assertEquals(-1, g.cellAt(g.ox - 1, g.oy + 1))
        assertEquals(-1, g.cellAt(g.ox + 1, g.oy - 1))
        assertEquals(-1, g.cellAt(g.ox + 5 * g.s + 1, g.oy + 1))
        assertEquals(-1, g.cellAt(g.ox + 1, g.oy + 4 * g.s + 1))
    }

    @Test
    fun `la taille des cases est bornee`() {
        assertEquals(84f, BoardGeometry.compute(3, 3, 2000f, 2000f, 18f, 84f).s)
        assertEquals(18f, BoardGeometry.compute(30, 30, 200f, 200f, 18f, 84f).s)
    }

    private companion object {
        const val MIN_CELL = 18f
        const val MAX_CELL = 84f

        /** En dessous, on ne vise plus une case au doigt (le glisser reste possible partout). */
        const val MIN_COMFORT = 28f
    }
}

class LightingTest {
    @Test
    fun `une lanterne jaillit depasse puis se pose`() {
        assertEquals(0f, Lighting.bloom(0))
        assertEquals(0f, Lighting.bloom(-5))
        assertTrue(Lighting.bloom(110) > 0.9f)
        assertTrue(Lighting.bloom(220) > 1.3f)
        assertEquals(1f, Lighting.bloom(3000), 0.01f)
        assertEquals(1f, Lighting.bloom(1, reduced = true))
        var last = Lighting.bloom(220)
        for (t in 240L..1200L step 40) {
            val b = Lighting.bloom(t)
            assertTrue(b <= last + 1e-4f && b >= 1f)
            last = b
        }
    }

    @Test
    fun `l'aube leve le voile en douceur sans jamais l'effacer`() {
        assertEquals(1f, Lighting.dawnLift(0))
        assertEquals(0.15f, Lighting.dawnLift(Lighting.DAWN_MS), 0.001f)
        assertEquals(0.15f, Lighting.dawnLift(Lighting.DAWN_MS * 4), 0.001f)
        assertEquals(0.575f, Lighting.dawnLift(Lighting.DAWN_MS / 2), 0.001f)
        var last = 1f
        for (t in 0L..Lighting.DAWN_MS step 50) {
            val v = Lighting.dawnLift(t)
            assertTrue(v <= last)
            last = v
        }
    }

    @Test
    fun `la lumiere decroit du centre au bord`() {
        assertEquals(1f, Lighting.falloff(0f))
        assertEquals(0.6f, Lighting.falloff(0.55f), 0.001f)
        assertEquals(0f, Lighting.falloff(1f))
        assertEquals(0f, Lighting.falloff(2f))
        for ((d, light) in Lighting.FALLOFF_STOPS) assertEquals(light, Lighting.falloff(d), 0.001f)
        var last = 1f
        for (i in 0..20) {
            val v = Lighting.falloff(i / 20f)
            assertTrue(v <= last)
            last = v
        }
    }
}
