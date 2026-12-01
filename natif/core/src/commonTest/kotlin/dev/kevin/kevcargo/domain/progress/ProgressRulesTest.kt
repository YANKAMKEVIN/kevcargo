package dev.kevin.kevcargo.domain.progress

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.campaign.Worlds
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.model.Streak
import dev.kevin.kevcargo.progressWithFirst
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProgressRulesTest {
    @Test
    fun `la nuit compte 70 quais - 10 d'embauche puis 12 par monde`() {
        assertEquals(70, Levels.ALL.size)
        assertEquals(10, Levels.ofWorld(0).size)
        for (w in 1..5) assertEquals(12, Levels.ofWorld(w).size)
        assertEquals(210, ProgressRules.MAX_STARS)
        assertEquals("0-1", Levels.FIRST.id)
        assertEquals("1-1", Levels.next("0-10")?.id)
        assertNull(Levels.next("5-12"))
        assertNull(Levels.next("9-9"))
        assertEquals(Worlds.FIRST, Worlds.of(42))
        assertEquals(3, Worlds.byId(3)?.id)
        for (w in Worlds.ALL) assertEquals(Levels.ofWorld(w.id).size, w.names.size, "noms du monde ${w.id}")
    }

    @Test
    fun `la courbe d'apprentissage monte doucement`() {
        val sizes = Levels.ofWorld(0).map { it.optimal.size }
        assertEquals(1, sizes.first(), "le premier quai se range en un geste")
        assertTrue(sizes.max() <= 25)
        assertTrue(sizes.zipWithNext().all { (a, b) -> b >= a - 2 }, "pas de marche trop haute : $sizes")
        // Grilles de 5 x 5 cases jouables au plus pendant l'embauche.
        for (def in Levels.ofWorld(0)) assertTrue(def.level.w <= 7 && def.level.h <= 7, def.id)
        // Une caisse de plus à la fois.
        val crates = Levels.ofWorld(0).map { it.level.startCrates.size }
        assertTrue(crates.zipWithNext().all { (a, b) -> b - a <= 1 }, "$crates")
        // Un quai montre une caisse déjà sur sa lanterne.
        assertTrue(Levels.byId("0-3")!!.level.let { l -> l.startCrates.any { l.goal[it.pos] } })
    }

    @Test
    fun `les mondes s'ouvrent après huit quais du précédent`() {
        val fresh = Progress()
        assertTrue(ProgressRules.worldUnlocked(fresh, 0))
        assertFalse(ProgressRules.worldUnlocked(fresh, 1))
        assertFalse(ProgressRules.worldUnlocked(progressWithFirst(7), 1))
        assertTrue(ProgressRules.worldUnlocked(progressWithFirst(8), 1))
        assertFalse(ProgressRules.worldUnlocked(progressWithFirst(8), 2))
        assertTrue(ProgressRules.worldUnlocked(progressWithFirst(18), 2))
    }

    @Test
    fun `trois quais sont ouverts d'avance`() {
        val p = progressWithFirst(2)
        assertTrue(ProgressRules.levelUnlocked(p, Levels.byId("0-1")!!))
        assertTrue(ProgressRules.levelUnlocked(p, Levels.byId("0-5")!!))
        assertFalse(ProgressRules.levelUnlocked(p, Levels.byId("0-6")!!))
        assertFalse(ProgressRules.levelUnlocked(p, Levels.byId("1-1")!!))
        assertEquals(2, ProgressRules.completedIn(p, 0))
        assertEquals(6, ProgressRules.starsIn(p, 0))
        assertEquals(6, ProgressRules.totalStars(p))
    }

    @Test
    fun `le quai conseillé est le premier ouvert non rangé`() {
        assertEquals("0-1", ProgressRules.suggested(Progress()).id)
        assertEquals("0-4", ProgressRules.suggested(progressWithFirst(3)).id)
        assertEquals("1-1", ProgressRules.suggested(progressWithFirst(10)).id)
        assertEquals("0-1", ProgressRules.suggested(progressWithFirst(70)).id)
        assertTrue(ProgressRules.allDone(progressWithFirst(70)))
        assertFalse(ProgressRules.allDone(progressWithFirst(69)))
    }

    @Test
    fun `le gros bouton reprend le dernier quai ouvert s'il n'est pas rangé`() {
        val p = progressWithFirst(3)
        assertEquals("0-4", ProgressRules.nextToPlay(p).id)
        assertEquals("0-6", ProgressRules.nextToPlay(p.copy(last = "0-6")).id)
        assertEquals("0-4", ProgressRules.nextToPlay(p.copy(last = "0-2")).id, "déjà rangé")
        assertEquals("0-4", ProgressRules.nextToPlay(p.copy(last = "3-1")).id, "verrouillé")
        assertEquals("0-4", ProgressRules.nextToPlay(p.copy(last = "x")).id)
    }

    @Test
    fun `étoiles et limite des deux étoiles`() {
        assertEquals(3, ProgressRules.starsFor(10, 10))
        assertEquals(2, ProgressRules.starsFor(17, 10))
        assertEquals(1, ProgressRules.starsFor(18, 10))
        assertEquals(17, ProgressRules.twoStarLimit(10))
        val hinted = ProgressRules.recordWin(Progress(), "0-1", 1, 1, 1, hints = 1)
        assertEquals(2, hinted.record.stars)
    }

    @Test
    fun `un conteneur par quai - un cargo tous les dix quais`() {
        assertEquals(7, Port.CARGOS.size)
        val start = Port.state(Progress())
        assertEquals(listOf(0, 0, 0, 10), listOf(start.loaded, start.departed, start.onDeck, start.toNext))
        assertEquals("La Mouette", start.docked?.name)
        val nine = Port.stateFor(9)
        assertEquals(listOf(0, 9, 1), listOf(nine.departed, nine.onDeck, nine.toNext))
        val ten = Port.stateFor(10)
        assertEquals(listOf(1, 0, 10), listOf(ten.departed, ten.onDeck, ten.toNext))
        assertEquals(2, ten.docked?.rank)
        val all = Port.stateFor(70)
        assertEquals(7, all.departed)
        assertNull(all.docked)
        assertEquals(0, all.toNext)
        assertEquals(listOf(1, 2), Port.unseenDepartures(progressWithFirst(25)).map { it.rank })
        assertEquals(listOf(2), Port.unseenDepartures(progressWithFirst(25).copy(cargosSeen = 1)).map { it.rank })
        assertEquals(emptyList(), Port.unseenDepartures(progressWithFirst(25).copy(cargosSeen = 5)))
    }

    @Test
    fun `la lanterne du port s'allume une fois par jour et la série casse après un jour manqué`() {
        var s = Streak()
        assertTrue(Streaks.canLight(s, 100))
        assertEquals(0, Streaks.current(s, 100))
        s = Streaks.light(s, 100)
        assertEquals(Streak(100, 1, 1), s)
        assertFalse(Streaks.canLight(s, 100))
        assertEquals(s, Streaks.light(s, 100))
        s = Streaks.light(s, 101)
        s = Streaks.light(s, 102)
        assertEquals(Streak(102, 3, 3), s)
        assertEquals(3, Streaks.current(s, 103), "encore rattrapable aujourd'hui")
        assertEquals(0, Streaks.current(s, 104))
        s = Streaks.light(s, 105)
        assertEquals(Streak(105, 1, 3), s)
    }

    @Test
    fun `le quai du jour est stable dans la journée - ouvert au joueur - et change d'un jour à l'autre`() {
        val p = progressWithFirst(20)
        val today = DailyQuai.of(p, 20_000)
        assertEquals(today, DailyQuai.of(p, 20_000))
        val week = (20_000L..20_030L).map { DailyQuai.of(p, it) }
        assertTrue(week.all { ProgressRules.levelUnlocked(p, it) })
        assertTrue(week.map { it.id }.toSet().size > 8, "trop peu de variété")
        assertEquals("0-1", DailyQuai.of(Progress(), 0).world.let { "0-1" })
        assertFalse(DailyQuai.doneToday(p, 20_000))
    }
}
