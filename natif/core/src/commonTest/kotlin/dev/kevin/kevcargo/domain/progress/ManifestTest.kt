package dev.kevin.kevcargo.domain.progress

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.campaign.Worlds
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.model.QuaiRecord
import dev.kevin.kevcargo.progressWithFirst
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ManifestTest {
    @Test
    fun `au tout premier soir la porte propose de charger le premier quai`() {
        val m = Manifests.of(Progress())
        assertFalse(m.started)
        assertEquals(Levels.FIRST.number, m.quaiNumber)
        assertEquals(Levels.FIRST.name, m.quaiName)
        assertEquals(Worlds.FIRST.hour, m.hour)
        assertEquals(Worlds.FIRST.name, m.world)
        assertEquals(0, m.stowed)
        assertEquals(Levels.ALL.size, m.total)
        assertEquals(0, m.stars)
        assertEquals(ProgressRules.MAX_STARS, m.maxStars)
    }

    @Test
    fun `apres l'embauche l'heure et le monde suivent le prochain quai`() {
        val p = progressWithFirst(Levels.ofWorld(0).size)
        val m = Manifests.of(p)
        val next = Levels.ofWorld(1).first()
        assertTrue(m.started)
        assertEquals(next.number, m.quaiNumber)
        assertEquals(next.name, m.quaiName)
        assertEquals(Worlds.byId(1)?.hour, m.hour)
        assertEquals(Worlds.byId(1)?.name, m.world)
        assertEquals(10, m.stowed)
        assertEquals(30, m.stars)
    }

    @Test
    fun `le dernier quai ouvert et pas fini passe avant le conseille`() {
        val p = progressWithFirst(3).copy(last = "0-2")
        assertEquals(4, Manifests.of(p).quaiNumber, "0-2 est déjà rangé : on garde le conseillé")
        val open = progressWithFirst(3).copy(last = "0-4")
        assertEquals(ProgressRules.nextToPlay(open).number, Manifests.of(open).quaiNumber)
    }

    @Test
    fun `un quai inconnu dans la sauvegarde ne compte pas comme range`() {
        val p = Progress(quais = mapOf("9-9" to QuaiRecord(1, 1, 3, 0)))
        val m = Manifests.of(p)
        assertEquals(0, m.stowed)
        assertFalse(m.started)
    }

    @Test
    fun `les etoiles sont celles de la sauvegarde`() {
        val p = progressWithFirst(2).let { it.copy(quais = it.quais + ("0-3" to QuaiRecord(9, 9, 1, 2))) }
        val m = Manifests.of(p)
        assertEquals(7, m.stars)
        assertEquals(3, m.stowed)
    }
}
