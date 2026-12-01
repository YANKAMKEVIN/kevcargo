package dev.kevin.kevcargo.domain.usecase

import dev.kevin.kevcargo.FakeProgressRepository
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.game.SavedSession
import dev.kevin.kevcargo.domain.game.Session
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.model.Stats
import dev.kevin.kevcargo.domain.progress.DailyQuai
import dev.kevin.kevcargo.progressWithFirst
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UseCasesTest {
    private fun solved(id: String): Session = Session(Levels.byId(id)!!).apply { def.optimal.forEach { move(it) } }

    @Test
    fun `ranger un quai charge un conteneur et annonce le prochain départ`() {
        val repo = FakeProgressRepository()
        val win = RecordWinUseCase(repo) { 500 }(solved("0-1"), Stats(moves = 1, pushes = 1))
        assertTrue(win.first)
        assertEquals(3, win.stars)
        assertEquals(1, win.port.onDeck)
        assertEquals(9, win.port.toNext)
        assertNull(win.departure)
        assertEquals("0-2", win.next?.id)
        assertFalse(win.ending)
        val p = repo.progress.value
        assertEquals(1, p.stats.moves)
        assertTrue(p.coachDone)
        assertNull(p.current)
        assertEquals(setOf("0-1"), p.quais.keys)
    }

    @Test
    fun `le dixième quai fait partir le cargo`() {
        val repo = FakeProgressRepository(progressWithFirst(9))
        val win = RecordWinUseCase(repo) { 500 }(solved("0-10"))
        assertEquals("La Mouette", win.departure?.name)
        assertEquals(1, win.port.departed)
        assertEquals("L’Étoile du Wouri", win.port.docked?.name)
        MarkCargosSeenUseCase(repo)()
        assertEquals(1, repo.progress.value.cargosSeen)
        // Rejouer un quai déjà rangé ne charge rien de plus.
        val again = RecordWinUseCase(repo) { 500 }(solved("0-10"))
        assertNull(again.departure)
        assertFalse(again.first)
    }

    @Test
    fun `le dernier quai déclenche la fin - une seule fois`() {
        val repo = FakeProgressRepository(progressWithFirst(69))
        assertTrue(RecordWinUseCase(repo) { 1 }(solved("5-12")).ending)
        MarkEndingSeenUseCase(repo)()
        assertFalse(RecordWinUseCase(repo) { 1 }(solved("5-12")).ending)
    }

    @Test
    fun `le quai du jour compte une fois par jour`() {
        val repo = FakeProgressRepository(progressWithFirst(12))
        val today = 20_123L
        val daily = DailyQuai.of(repo.progress.value, today)
        val record = RecordWinUseCase(repo) { today }
        assertTrue(record(solved(daily.id)).dailyDone)
        assertEquals(1, repo.progress.value.daily.done)
        assertTrue(DailyQuai.doneToday(repo.progress.value, today))
        assertFalse(record(solved(daily.id)).dailyDone)
        assertEquals(1, repo.progress.value.daily.done)
    }

    @Test
    fun `ouvrir un quai reprend la partie enregistrée sur ce quai seulement`() {
        val def = Levels.byId("0-7")!!
        val trail = def.optimal.take(5)
        val repo = FakeProgressRepository(Progress(current = SavedSession("0-7", trail.joinToString("") { it.code.toString() }, 1)))
        val open = OpenLevelUseCase(repo)
        val resumed = open(def)
        assertEquals(5, resumed.moves)
        assertEquals(1, resumed.hints)
        assertEquals("0-7", repo.progress.value.last)
        assertNotNull(repo.progress.value.current)
        val other = open(Levels.byId("0-2")!!)
        assertEquals(0, other.moves)
        assertNull(repo.progress.value.current, "une partie neuve sans pas n'est pas enregistrée")
    }

    @Test
    fun `la partie en cours et ses compteurs sont gardés en quittant`() {
        val repo = FakeProgressRepository()
        val s = Session(Levels.byId("0-2")!!)
        val save = SaveSessionUseCase(repo)
        save(s)
        assertNull(repo.progress.value.current)
        s.move(Dir.L)
        save(s, Stats(moves = 1, undos = 2))
        assertEquals(SavedSession("0-2", "L", 0), repo.progress.value.current)
        assertEquals(Stats(1, 0, 2, 0), repo.progress.value.stats)
        save(solved("0-1"))
        assertNull(repo.progress.value.current, "un quai rangé n'est plus en cours")
    }

    @Test
    fun `réglages - leçons vues - lanterne du jour et remise à zéro`() {
        val repo = FakeProgressRepository()
        UpdateSettingsUseCase(repo)() { it.copy(music = 0.0, dpad = true) }
        assertEquals(0.0, repo.progress.value.settings.music)
        val intro = MarkIntroSeenUseCase(repo)
        intro(2)
        intro(2)
        assertEquals(listOf(2), repo.progress.value.introsSeen)
        val light = LightLanternUseCase(repo) { 77 }
        assertTrue(light())
        assertFalse(light(), "déjà allumée aujourd'hui")
        assertEquals(1, repo.progress.value.streak.count)
        assertEquals(repo.progress.value, ObserveProgressUseCase(repo)().value)
        ResetProgressUseCase(repo)()
        assertEquals(Progress(settings = repo.progress.value.settings), repo.progress.value)
        assertTrue(repo.progress.value.settings.dpad, "les réglages survivent à la remise à zéro")
    }
}
