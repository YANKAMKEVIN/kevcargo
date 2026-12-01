package dev.kevin.kevcargo.presentation

import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.presentation.feedback.Sounds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppControllerTest {
    private val repo = FakeProgressRepository()
    private val sounds = RecordingSounds()
    private val haptics = RecordingHaptics()
    private val feedback = feedbackFor(repo, sounds, haptics)
    private val controller = AppController(ObserveProgressUseCase(repo), feedback, sounds)

    @Test
    fun `charge toute la banque de sons et un fichier manquant n'empeche rien`() =
        runTest {
            controller.loadSounds { path ->
                if (path.endsWith("${Sounds.VICTORY}.wav")) error("absent") else path.encodeToByteArray()
            }
            assertTrue(controller.isLoaded)
            assertEquals(Sounds.ALL.size - 1, sounds.loaded.size)
            assertEquals("files/sons/pas.wav", sounds.loaded[Sounds.STEP]?.decodeToString())
        }

    @Test
    fun `la banque nomme cinq notes de lanterne et trois etoiles`() {
        assertEquals(Sounds.ALL.size, Sounds.ALL.toSet().size)
        assertEquals("lanterne_0", Sounds.lantern(5))
        assertEquals("etoile_2", Sounds.star(9))
        assertTrue(Sounds.ALL.containsAll(listOf("lanterne_4", "etoile_0", "depart", "rituel", "impasse")))
    }

    @Test
    fun `la musique suit le reglage de volume et se coupe a zero`() =
        runTest(UnconfinedTestDispatcher()) {
            val job = launch { controller.followMusic() }
            assertEquals(Sounds.MUSIC, sounds.looping?.first)
            repo.update { it.copy(settings = it.settings.copy(music = 0.0)) }
            assertNull(sounds.looping)
            repo.update { it.copy(settings = it.settings.copy(music = 0.3)) }
            assertEquals(0.3f, sounds.looping?.second)
            job.cancel()
        }

    @Test
    fun `l'arriere-plan suspend le son`() {
        controller.onBackground(true)
        assertTrue(sounds.suspended)
        controller.onBackground(false)
        assertFalse(sounds.suspended)
        controller.uiTap()
        assertEquals(Sounds.UI, sounds.played.last())
    }

    @Test
    fun `chaque geste a son bruit et sa vibration`() {
        feedback.step()
        feedback.push()
        feedback.slide()
        feedback.splash()
        feedback.gate()
        feedback.lantern(2)
        feedback.blocked()
        feedback.undo()
        feedback.deadlock()
        feedback.victory()
        feedback.star(1)
        feedback.departure()
        feedback.ritual()
        assertEquals(
            listOf(
                "pas",
                "pousse",
                "glisse",
                "plouf",
                "vanne",
                "lanterne_1",
                "bloque",
                "annule",
                "impasse",
                "victoire",
                "etoile_1",
                "depart",
                "rituel",
            ),
            sounds.played,
        )
        assertTrue(haptics.calls.containsAll(listOf("tick", "click", "thud", "success", "failure")))
    }

    @Test
    fun `sans vibrations le jeu reste sonore mais ne vibre plus`() {
        repo.update { it.copy(settings = it.settings.copy(haptics = false)) }
        feedback.push()
        feedback.victory()
        assertEquals(2, sounds.played.size)
        assertTrue(haptics.calls.isEmpty())
    }
}
