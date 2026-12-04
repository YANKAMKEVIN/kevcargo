package dev.kevin.kevcargo.presentation.board

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Au repos, le plateau ne dessine plus 60 images par seconde (la QA sur téléphone l'avait mesuré). */
class FramePacingTest {
    @Test
    fun `pendant un mouvement chaque image est dessinee`() {
        assertEquals(0L, FramePacing.pauseAfterFrame(busy = true, reducedMotion = false))
        assertEquals(0L, FramePacing.pauseAfterFrame(busy = true, reducedMotion = true))
    }

    @Test
    fun `au repos la cadence tombe vers 30 images par seconde`() {
        val pause = FramePacing.pauseAfterFrame(busy = false, reducedMotion = false)
        assertEquals(FramePacing.AMBIENT_FRAME_MS, pause)
        assertTrue(1000 / FramePacing.AMBIENT_FRAME_MS <= 30)
    }

    @Test
    fun `animations reduites et rien ne bouge - plus aucune image`() {
        assertNull(FramePacing.pauseAfterFrame(busy = false, reducedMotion = true))
    }
}
