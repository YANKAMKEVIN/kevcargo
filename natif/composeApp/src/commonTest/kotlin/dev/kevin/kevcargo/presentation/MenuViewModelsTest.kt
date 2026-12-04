package dev.kevin.kevcargo.presentation

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.campaign.Worlds
import dev.kevin.kevcargo.domain.game.SavedSession
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.model.Stats
import dev.kevin.kevcargo.domain.progress.DailyQuai
import dev.kevin.kevcargo.domain.progress.DayClock
import dev.kevin.kevcargo.domain.progress.Port
import dev.kevin.kevcargo.domain.progress.ProgressRules
import dev.kevin.kevcargo.domain.usecase.LightLanternUseCase
import dev.kevin.kevcargo.domain.usecase.MarkEndingSeenUseCase
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.domain.usecase.ResetProgressUseCase
import dev.kevin.kevcargo.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevcargo.presentation.ending.EndingEvent
import dev.kevin.kevcargo.presentation.ending.EndingViewModel
import dev.kevin.kevcargo.presentation.feedback.Sounds
import dev.kevin.kevcargo.presentation.navigation.AppNavigator
import dev.kevin.kevcargo.presentation.navigation.GameStartGuard
import dev.kevin.kevcargo.presentation.navigation.Route
import dev.kevin.kevcargo.presentation.port.PortEvent
import dev.kevin.kevcargo.presentation.port.PortViewModel
import dev.kevin.kevcargo.presentation.quais.QuaisEvent
import dev.kevin.kevcargo.presentation.quais.QuaisViewModel
import dev.kevin.kevcargo.presentation.settings.SettingsEvent
import dev.kevin.kevcargo.presentation.settings.SettingsViewModel
import dev.kevin.kevcargo.presentation.title.TitleDeps
import dev.kevin.kevcargo.presentation.title.TitleEvent
import dev.kevin.kevcargo.presentation.title.TitleViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MenuViewModelsTest {
    private val sounds = RecordingSounds()
    private val nav = AppNavigator()
    private var today = 20_000L
    private val clock = DayClock { today }

    private fun title(repo: FakeProgressRepository): TitleViewModel {
        val observe = ObserveProgressUseCase(repo)
        val deps =
            TitleDeps(
                observeProgress = observe,
                lightLantern = LightLanternUseCase(repo, clock),
                clock = clock,
                navigator = nav,
                guard = GameStartGuard(observe, nav),
                feedback = feedbackFor(repo, sounds),
                config = AppConfig(version = "1.2.0"),
            )
        return TitleViewModel(deps)
    }

    @Test
    fun `au premier lancement le titre ne propose que de jouer le premier quai`() =
        withMain {
            val vm = title(FakeProgressRepository())
            val s = vm.state.value
            assertTrue(s.isFirstLaunch)
            assertFalse(s.canLight)
            assertEquals(1, s.quaiNumber)
            assertEquals("1.2.0", s.version)
            assertEquals(Port.CARGO_SIZE, s.port.toNext)
            vm.onEvent(TitleEvent.PlayClicked)
            assertEquals(Route.Game(Levels.FIRST.id), nav.current)
        }

    @Test
    fun `le gros bouton lance le prochain quai et dit quand il le reprend`() =
        withMain {
            val fourth = Levels.ALL[3]
            val repo = FakeProgressRepository(progressWithFirst(3))
            val vm = title(repo)
            assertEquals(4, vm.state.value.quaiNumber)
            assertFalse(vm.state.value.isResuming)
            assertEquals(3, vm.state.value.port.onDeck)
            assertEquals(9, vm.state.value.stars)
            repo.update { it.copy(current = SavedSession(fourth.id, "R", 0), last = fourth.id) }
            assertTrue(vm.state.value.isResuming)
            assertEquals(fourth.name, vm.state.value.quaiName)
        }

    @Test
    fun `allumer la lanterne du jour prolonge la serie une seule fois par jour`() =
        withMain {
            val repo = FakeProgressRepository(progressWithFirst(2))
            val vm = title(repo)
            assertTrue(vm.state.value.canLight)
            vm.onEvent(TitleEvent.LanternClicked)
            assertEquals(1, vm.state.value.streak)
            assertFalse(vm.state.value.canLight)
            assertTrue(vm.state.value.justLit)
            assertEquals(Sounds.RITUAL, sounds.played.last())
            vm.onEvent(TitleEvent.LanternClicked)
            assertEquals(1, sounds.played.count { it == Sounds.RITUAL })
            assertEquals(1, repo.progress.value.streak.count)
        }

    @Test
    fun `la serie continue le lendemain et retombe apres un jour manque`() =
        withMain {
            val repo = FakeProgressRepository(progressWithFirst(2))
            title(repo).onEvent(TitleEvent.LanternClicked)
            today += 1
            val next = title(repo)
            assertTrue(next.state.value.canLight)
            assertEquals(1, next.state.value.streak)
            next.onEvent(TitleEvent.LanternClicked)
            assertEquals(2, next.state.value.streak)
            today += 2
            assertEquals(0, title(repo).state.value.streak)
        }

    @Test
    fun `le titre mene au port aux reglages et au quai du jour`() =
        withMain {
            val repo = FakeProgressRepository(progressWithFirst(5))
            val vm = title(repo)
            vm.onEvent(TitleEvent.PortClicked)
            assertEquals(Route.Port, nav.current)
            nav.home()
            vm.onEvent(TitleEvent.SettingsClicked)
            assertEquals(Route.Settings, nav.current)
            nav.home()
            val daily = DailyQuai.of(repo.progress.value, today)
            assertEquals(daily.number, vm.state.value.dailyNumber)
            assertFalse(vm.state.value.isDailyDone)
            vm.onEvent(TitleEvent.DailyClicked)
            assertEquals(Route.Game(daily.id), nav.current)
        }

    @Test
    fun `le port montre le cargo les tampons et les mondes encore fermes`() =
        withMain {
            val repo = FakeProgressRepository(progressWithFirst(10))
            val vm = PortViewModel(ObserveProgressUseCase(repo), nav)
            val s = vm.state.value
            assertEquals(Worlds.ALL.size, s.worlds.size)
            assertEquals(Port.CARGOS.size, s.stamps.size)
            assertEquals(listOf(true, false), s.stamps.take(2).map { it.isEarned })
            assertEquals(1, s.port.departed)
            assertEquals(ProgressRules.MAX_STARS, s.maxStars)
            assertTrue(s.worlds[1].isUnlocked)
            assertFalse(s.worlds[2].isUnlocked)
            assertEquals(ProgressRules.WORLD_UNLOCK, s.worlds[2].toUnlock)
            assertNull(s.worlds[2].afterWorld, "le chapitre 3 compte les quais du chapitre 2, déjà ouvert")
            assertEquals(Worlds.ALL[2].name, s.worlds[3].afterWorld, "le chapitre 4 attend que le 3 s'ouvre")
            assertEquals(Worlds.ALL[3].name, s.worlds[4].afterWorld)
            vm.onEvent(PortEvent.WorldClicked(s.worlds[2].id))
            assertEquals(Route.Title, nav.current)
            vm.onEvent(PortEvent.WorldClicked(s.worlds[1].id))
            assertEquals(Route.Quais(s.worlds[1].id), nav.current)
            vm.onEvent(PortEvent.BackClicked)
            assertEquals(Route.Title, nav.current)
        }

    @Test
    fun `les quais d'un monde s'ouvrent trois par trois et le prochain est mis en avant`() =
        withMain {
            val repo = FakeProgressRepository(progressWithFirst(2))
            val observe = ObserveProgressUseCase(repo)
            val world = Worlds.FIRST.id
            val vm = QuaisViewModel(world, observe, nav, GameStartGuard(observe, nav))
            val tiles = vm.state.value.tiles
            assertEquals(Levels.ofWorld(world).size, tiles.size)
            assertEquals(2, vm.state.value.done)
            assertEquals(listOf(true, true, false), tiles.take(3).map { it.isDone })
            assertTrue(tiles[2].isNext)
            assertEquals(3, tiles[0].stars)
            val firstLocked = tiles.first { !it.isUnlocked }
            assertEquals(2 + ProgressRules.LOOKAHEAD + 1, firstLocked.number)
            nav.open(Route.Quais(world))
            vm.onEvent(QuaisEvent.QuaiClicked(firstLocked.id))
            vm.onEvent(QuaisEvent.QuaiClicked("inconnu"))
            assertEquals(Route.Quais(world), nav.current)
            vm.onEvent(QuaisEvent.QuaiClicked(tiles[2].id))
            assertEquals(Route.Game(tiles[2].id), nav.current)
            nav.back()
            vm.onEvent(QuaisEvent.BackClicked)
            assertEquals(Route.Title, nav.current)
        }

    @Test
    fun `les reglages s'enregistrent et l'effacement demande deux appuis`() =
        withMain {
            val repo = FakeProgressRepository(progressWithFirst(4))
            val vm =
                SettingsViewModel(
                    ObserveProgressUseCase(repo),
                    UpdateSettingsUseCase(repo),
                    ResetProgressUseCase(repo),
                    nav,
                    AppConfig(version = "9"),
                )
            nav.open(Route.Settings)
            vm.onEvent(SettingsEvent.MusicChanged(2f))
            vm.onEvent(SettingsEvent.SfxChanged(0.25f))
            vm.onEvent(SettingsEvent.HapticsToggled)
            vm.onEvent(SettingsEvent.DpadToggled)
            vm.onEvent(SettingsEvent.ReducedMotionToggled)
            val s = vm.state.value
            assertEquals(1f, s.music)
            assertEquals(0.25f, s.sfx)
            assertFalse(s.haptics)
            assertTrue(s.dpad)
            assertTrue(s.reducedMotion)
            assertEquals("9", s.version)
            assertTrue(repo.progress.value.settings.dpad)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertTrue(vm.state.value.isResetArmed)
            assertEquals(0, repo.resets)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertEquals(1, repo.resets)
            assertEquals(Route.Title, nav.current)
        }

    @Test
    fun `le retour des reglages revient a l'ecran precedent`() =
        withMain {
            val repo = FakeProgressRepository()
            val vm =
                SettingsViewModel(ObserveProgressUseCase(repo), UpdateSettingsUseCase(repo), ResetProgressUseCase(repo), nav, AppConfig())
            nav.open(Route.Settings)
            vm.onEvent(SettingsEvent.BackClicked)
            assertEquals(Route.Title, nav.current)
        }

    @Test
    fun `l'aube resume la nuit et ne se montre qu'une fois`() =
        withMain {
            val all = progressWithFirst(Levels.ALL.size).copy(stats = Stats(moves = 1234))
            val repo = FakeProgressRepository(all)
            nav.open(Route.Ending)
            val vm = EndingViewModel(ObserveProgressUseCase(repo), MarkEndingSeenUseCase(repo), nav)
            val s = vm.state.value
            assertEquals(Levels.ALL.size, s.quais)
            assertEquals(ProgressRules.MAX_STARS, s.stars)
            assertEquals(1234L, s.moves)
            assertTrue(repo.progress.value.endingSeen)
            vm.onEvent(EndingEvent.PortClicked)
            assertEquals(listOf(Route.Title, Route.Port), nav.entries.value.map { it.route })
            vm.onEvent(EndingEvent.HomeClicked)
            assertEquals(Route.Title, nav.current)
        }

    @Test
    fun `le resume du port annonce la prochaine destination puis plus rien`() {
        val p = TitleViewModel.portSummary(Port.state(progressWithFirst(13)))
        assertEquals(3, p.onDeck)
        assertEquals(7, p.toNext)
        assertNotNull(p.cargo)
        assertEquals(Port.CARGOS[1].destination, p.destination)
        val done = TitleViewModel.portSummary(Port.state(progressWithFirst(Levels.ALL.size)))
        assertNull(done.destination)
        assertEquals(Port.CARGOS.size, done.departed)
        assertEquals(0, Port.state(Progress()).departed)
    }
}
