package dev.kevin.kevcargo.presentation.game

import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.game.Session
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.progress.DayClock
import dev.kevin.kevcargo.domain.progress.Port
import dev.kevin.kevcargo.domain.usecase.GetHintUseCase
import dev.kevin.kevcargo.domain.usecase.MarkCargosSeenUseCase
import dev.kevin.kevcargo.domain.usecase.MarkIntroSeenUseCase
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.domain.usecase.OpenLevelUseCase
import dev.kevin.kevcargo.domain.usecase.RecordWinUseCase
import dev.kevin.kevcargo.domain.usecase.SaveSessionUseCase
import dev.kevin.kevcargo.presentation.AppConfig
import dev.kevin.kevcargo.presentation.FakeProgressRepository
import dev.kevin.kevcargo.presentation.RecordingHaptics
import dev.kevin.kevcargo.presentation.RecordingSounds
import dev.kevin.kevcargo.presentation.feedback.Sounds
import dev.kevin.kevcargo.presentation.feedbackFor
import dev.kevin.kevcargo.presentation.navigation.AppNavigator
import dev.kevin.kevcargo.presentation.navigation.Route
import dev.kevin.kevcargo.presentation.progressWithFirst
import dev.kevin.kevcargo.presentation.withMain
import kotlinx.coroutines.Dispatchers
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameViewModelTest {
    private var repo = FakeProgressRepository()
    private val sounds = RecordingSounds()
    private val haptics = RecordingHaptics()
    private val nav = AppNavigator()
    private val second = Levels.ALL[1]

    /** Mode rapide : aucun délai, l'indice est calculé sur le fil du test. */
    private fun vm(id: String): GameViewModel {
        val cases =
            GameUseCases(
                observeProgress = ObserveProgressUseCase(repo),
                openLevel = OpenLevelUseCase(repo),
                saveSession = SaveSessionUseCase(repo),
                recordWin = RecordWinUseCase(repo, DayClock { 20_000L }),
                getHint = GetHintUseCase(Dispatchers.Main),
                markIntroSeen = MarkIntroSeenUseCase(repo),
                markCargosSeen = MarkCargosSeenUseCase(repo),
            )
        val deps = GameDeps(cases, feedbackFor(repo, sounds, haptics), nav, AppConfig(fast = true))
        return GameViewModel(id, deps)
    }

    private fun GameViewModel.swipe(dirs: List<Dir>) = dirs.forEach { onEvent(GameEvent.Swiped(it)) }

    @Test
    fun `le tout premier quai se gagne en un geste guide par la main fantome`() =
        withMain {
            nav.open(Route.Game(Levels.FIRST.id))
            val vm = vm(Levels.FIRST.id)
            val start = vm.state.value
            assertEquals(1, Levels.FIRST.optimal.size)
            assertEquals(Levels.FIRST.optimal.first(), start.coach)
            assertEquals(1, start.tip)
            assertNull(start.intro)
            vm.swipe(Levels.FIRST.optimal)
            val s = vm.state.value
            val win = assertNotNull(s.win)
            assertTrue(s.board.cheering)
            assertNull(s.coach)
            assertEquals(3, win.stars)
            assertEquals(Performance.PERFECT, win.performance)
            assertTrue(win.isFirst)
            assertFalse(win.isRecord)
            assertEquals(1, win.port.onDeck)
            assertEquals(2, win.nextNumber)
            assertTrue(win.titleVariant in 0 until WIN_TITLES)
            assertTrue(sounds.played.containsAll(listOf(Sounds.PUSH, "lanterne_0", Sounds.VICTORY)))
            assertTrue("success" in haptics.calls)
            assertNull(repo.progress.value.current)
            assertTrue(repo.progress.value.coachDone)
            assertEquals(1L, repo.progress.value.stats.moves)
            vm.onEvent(GameEvent.StarShown(2))
            assertEquals("etoile_2", sounds.played.last())
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Game(second.id), nav.current)
        }

    @Test
    fun `un pas contre un mur est refuse avec un tressaillement`() =
        withMain {
            val vm = vm(Levels.FIRST.id)
            val blocked = Dir.entries.first { Session(Levels.FIRST).move(it) == null }
            vm.onEvent(GameEvent.Swiped(blocked))
            assertEquals(0, vm.state.value.moves)
            assertEquals(1L, vm.state.value.board.bumpSeq)
            assertEquals(Sounds.BLOCKED, sounds.played.last())
            assertFalse(vm.state.value.canUndo)
        }

    @Test
    fun `toute la nuit se range quai apres quai jusqu'a l'aube`() =
        withMain {
            var id = Levels.FIRST.id
            nav.open(Route.Game(id))
            var won = 0
            var departures = 0
            var intros = 0
            while (true) {
                val def = assertNotNull(Levels.byId(id))
                val vm = vm(id)
                if (vm.state.value.intro != null) {
                    intros++
                    vm.onEvent(GameEvent.Swiped(def.optimal.first()))
                    assertEquals(0, vm.state.value.moves, "la carte d'introduction bloque le jeu")
                    vm.onEvent(GameEvent.IntroDismissed)
                }
                vm.swipe(def.optimal)
                val win = assertNotNull(vm.state.value.win, "quai $id")
                assertEquals(3, win.stars, "quai $id")
                assertEquals(def.goals(), vm.state.value.covered)
                won++
                if (win.departureCargo != null) {
                    departures++
                    vm.onEvent(GameEvent.DepartureShown)
                    assertEquals(Sounds.DEPARTURE, sounds.played.last())
                }
                vm.onEvent(GameEvent.NextClicked)
                val route = nav.current
                if (route !is Route.Game) {
                    assertTrue(win.isEnding)
                    break
                }
                id = route.levelId
            }
            assertEquals(Levels.ALL.size, won)
            assertEquals(Port.CARGOS.size, departures)
            assertEquals(Port.CARGOS.size, repo.progress.value.cargosSeen)
            assertEquals(5, intros)
            assertEquals(Route.Ending, nav.current)
            assertEquals(Levels.ALL.size, repo.progress.value.quais.size)
        }

    private fun LevelDef.goals() = level.goals.size

    @Test
    fun `annuler est gratuit et illimite puis recommencer remet le quai a zero`() =
        withMain {
            val vm = vm(second.id)
            vm.swipe(second.optimal.dropLast(1))
            val moves = vm.state.value.moves
            assertTrue(moves > 0)
            assertTrue(vm.state.value.canUndo)
            vm.onEvent(GameEvent.UndoClicked)
            assertEquals(moves - 1, vm.state.value.moves)
            assertNull(vm.state.value.board.move)
            assertEquals(Sounds.UNDO, sounds.played.last())
            repeat(moves + 3) { vm.onEvent(GameEvent.UndoClicked) }
            assertEquals(0, vm.state.value.moves)
            assertFalse(vm.state.value.canUndo)
            vm.swipe(second.optimal.take(1))
            vm.onEvent(GameEvent.MenuClicked)
            vm.onEvent(GameEvent.RestartClicked)
            assertEquals(0, vm.state.value.moves)
            assertFalse(vm.state.value.isPaused)
            assertEquals(moves.toLong(), repo.progress.value.stats.undos)
        }

    @Test
    fun `une caisse coincee est signalee tout de suite et l'annulation la libere`() =
        withMain {
            val (def, path) = deadlockPath()
            repo = FakeProgressRepository(progressWithFirst(def.number - 1))
            val vm = vm(def.id)
            if (vm.state.value.intro != null) vm.onEvent(GameEvent.IntroDismissed)
            vm.swipe(path)
            val dead = assertNotNull(vm.state.value.deadlock)
            assertTrue(dead.crateCell >= 0)
            if (dead.kind == DeadlockKind.CORNER) assertEquals(2, dead.walls.size)
            assertEquals(Sounds.DEADLOCK, sounds.played.last())
            assertTrue("failure" in haptics.calls)
            vm.onEvent(GameEvent.UndoClicked)
            assertNull(vm.state.value.deadlock)
        }

    /** Cherche, par marches au hasard reproductibles, un quai et une suite de pas qui coincent une caisse. */
    private fun deadlockPath(): Pair<LevelDef, List<Dir>> {
        val random = Random(11)
        for (def in Levels.ALL.drop(10).take(12)) {
            repeat(200) {
                val session = Session(def)
                val path = ArrayList<Dir>()
                repeat(60) {
                    val d = Dir.entries[random.nextInt(Dir.entries.size)]
                    if (session.move(d) != null) {
                        path += d
                        if (session.deadlock != null) return def to path
                        if (session.solved) return@repeat
                    }
                }
            }
        }
        error("Aucune impasse trouvée")
    }

    @Test
    fun `l'indice montre les prochains pas et coute la troisieme etoile`() =
        withMain {
            val vm = vm(second.id)
            vm.onEvent(GameEvent.HintClicked)
            val s = vm.state.value
            assertEquals(ToastKind.HINT_COST, s.toast?.kind)
            assertFalse(s.isHintBusy)
            assertEquals(second.optimal.take(GameViewModel.HINT_STEPS), s.hint?.dirs)
            vm.swipe(second.optimal.take(1))
            assertNull(vm.state.value.hint)
            vm.swipe(second.optimal.drop(1))
            val win = assertNotNull(vm.state.value.win)
            assertEquals(Performance.HELPED, win.performance)
            assertEquals(2, win.stars)
        }

    @Test
    fun `l'indice hors de la solution connue passe par le solveur`() =
        withMain {
            val vm = vm(second.id)
            val detour = Dir.entries.first { d -> d != second.optimal.first() && Session(second).move(d)?.push == null }
            vm.onEvent(GameEvent.Swiped(detour))
            if (vm.state.value.moves == 1) {
                vm.onEvent(GameEvent.HintClicked)
                val s = vm.state.value
                assertFalse(s.isHintBusy)
                assertTrue(s.hint != null || s.toast?.kind == ToastKind.NO_HINT || s.toast?.kind == ToastKind.IMPASSE)
            }
        }

    @Test
    fun `la pause garde la partie et la reprise la retrouve`() =
        withMain {
            nav.open(Route.Game(second.id))
            val vm = vm(second.id)
            val played = second.optimal.dropLast(1)
            vm.swipe(played)
            vm.onEvent(GameEvent.BackPressed)
            assertTrue(vm.state.value.isPaused)
            vm.onEvent(GameEvent.Swiped(second.optimal.last()))
            assertEquals(played.size, vm.state.value.moves, "en pause, le plateau ne bouge pas")
            vm.onEvent(GameEvent.BackPressed)
            assertFalse(vm.state.value.isPaused)
            vm.onEvent(GameEvent.MenuClicked)
            vm.onEvent(GameEvent.QuitClicked)
            assertEquals(Route.Title, nav.current)
            val saved = assertNotNull(repo.progress.value.current)
            assertEquals(second.id, saved.levelId)
            assertEquals(played.size, saved.trail.length)
            val again = vm(second.id)
            assertEquals(played.size, again.state.value.moves)
            assertTrue(again.state.value.canUndo)
            again.onEvent(GameEvent.Swiped(second.optimal.last()))
            assertNotNull(again.state.value.win)
        }

    @Test
    fun `un nouveau monde se presente une seule fois`() =
        withMain {
            val def = Levels.ALL[10]
            repo = FakeProgressRepository(progressWithFirst(10))
            val vm = vm(def.id)
            val intro = assertNotNull(vm.state.value.intro)
            assertEquals(def.world, intro.world)
            assertTrue(intro.lines.isNotEmpty())
            vm.onEvent(GameEvent.BackPressed)
            assertNull(vm.state.value.intro)
            assertTrue(def.world in repo.progress.value.introsSeen)
            assertNull(vm(def.id).state.value.intro)
        }

    @Test
    fun `toucher une case voisine fait un pas et une case lointaine y mene`() =
        withMain {
            val vm = vm(second.id)
            val level = second.level
            val start = vm.state.value.board.state.player
            val free = Dir.entries.firstNotNullOfOrNull { d -> Session(second).move(d)?.takeIf { it.push == null } }
            if (free != null) {
                vm.onEvent(GameEvent.CellTapped(free.to))
                assertEquals(free.to, vm.state.value.board.state.player)
                vm.onEvent(GameEvent.CellTapped(start))
                assertEquals(start, vm.state.value.board.state.player)
            }
            val before = vm.state.value.moves
            vm.onEvent(GameEvent.CellTapped(-1))
            vm.onEvent(GameEvent.CellTapped(vm.state.value.board.state.player))
            assertEquals(before, vm.state.value.moves)
            val wall = (0 until level.size).first { level.wall[it] && Dir.entries.none { d -> level.neighbor(start, d) == it } }
            vm.onEvent(GameEvent.CellTapped(wall))
            assertEquals(before, vm.state.value.moves)
            assertEquals(Sounds.BLOCKED, sounds.played.last())
        }

    @Test
    fun `rejouer rouvre le meme quai et l'accueil y ramene`() =
        withMain {
            nav.open(Route.Game(Levels.FIRST.id))
            val vm = vm(Levels.FIRST.id)
            vm.swipe(Levels.FIRST.optimal)
            vm.onEvent(GameEvent.UndoClicked)
            vm.onEvent(GameEvent.RestartClicked)
            vm.onEvent(GameEvent.MenuClicked)
            assertNotNull(vm.state.value.win)
            assertFalse(vm.state.value.isPaused)
            val entry = nav.entries.value.last()
            vm.onEvent(GameEvent.ReplayClicked)
            assertEquals(Route.Game(Levels.FIRST.id), nav.current)
            assertTrue(
                nav.entries.value
                    .last()
                    .id != entry.id,
            )
            val replay = vm(Levels.FIRST.id)
            assertEquals(1, replay.state.value.best)
            replay.swipe(Levels.FIRST.optimal)
            val win = assertNotNull(replay.state.value.win)
            assertFalse(win.isFirst)
            assertFalse(win.isRecord)
            replay.onEvent(GameEvent.BackPressed)
            assertEquals(Route.Title, nav.current)
        }

    @Test
    fun `choisir un autre quai ouvre la liste du monde`() =
        withMain {
            nav.open(Route.Game(second.id))
            val vm = vm(second.id)
            vm.onEvent(GameEvent.MenuClicked)
            vm.onEvent(GameEvent.QuaisClicked)
            assertEquals(listOf(Route.Title, Route.Port, Route.Quais(second.world)), nav.entries.value.map { it.route })
            assertIs<Route.Quais>(nav.current)
        }

    @Test
    fun `un quai inconnu retombe sur le premier et les reglages du joueur sont suivis`() =
        withMain {
            repo.update { it.copy(settings = it.settings.copy(dpad = true, reducedMotion = true)) }
            val s = vm("nulle-part").state.value
            assertEquals(Levels.FIRST.id, s.def.id)
            assertTrue(s.showDpad)
            assertTrue(s.reducedMotion)
            assertTrue(s.fast)
        }
}
