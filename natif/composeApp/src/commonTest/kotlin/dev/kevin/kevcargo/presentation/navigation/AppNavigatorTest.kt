package dev.kevin.kevcargo.presentation.navigation

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.game.SavedSession
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.presentation.FakeProgressRepository
import dev.kevin.kevcargo.presentation.progressWithFirst
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppNavigatorTest {
    @Test
    fun `le titre est la racine et le retour n'y fait rien`() {
        val nav = AppNavigator()
        assertEquals(Route.Title, nav.current)
        assertFalse(nav.canGoBack)
        assertFalse(nav.back())
    }

    @Test
    fun `ouvrir empile et revenir depile`() {
        val nav = AppNavigator()
        nav.open(Route.Port)
        nav.open(Route.Quais(1))
        assertEquals(Route.Quais(1), nav.current)
        assertTrue(nav.back())
        assertTrue(nav.lastWasPop)
        assertEquals(Route.Port, nav.current)
    }

    @Test
    fun `le quai suivant remplace le precedent avec une nouvelle entree`() {
        val nav = AppNavigator()
        nav.open(Route.Game("0-1"))
        val before = nav.entries.value.last()
        nav.replace(Route.Game("0-2"))
        val after = nav.entries.value.last()
        assertEquals(2, nav.entries.value.size)
        assertEquals(Route.Game("0-2"), after.route)
        assertTrue(after.id != before.id)
    }

    @Test
    fun `rentrer au titre peut rouvrir le port et les quais`() {
        val nav = AppNavigator()
        nav.open(Route.Game("1-3"))
        nav.home(Route.Port, Route.Quais(1))
        assertEquals(listOf(Route.Title, Route.Port, Route.Quais(1)), nav.entries.value.map { it.route })
        nav.home()
        assertEquals(listOf<Route>(Route.Title), nav.entries.value.map { it.route })
    }
}

class GameStartGuardTest {
    private val fourth = Levels.ALL[3]
    private val fifth = Levels.ALL[4]
    private val repo = FakeProgressRepository(progressWithFirst(3).copy(current = SavedSession(fourth.id, "R", 0)))
    private val nav = AppNavigator()
    private val guard = GameStartGuard(ObserveProgressUseCase(repo), nav)

    @Test
    fun `rouvrir le quai entame le reprend sans rien demander`() {
        guard.request(fourth)
        assertNull(guard.pending.value)
        assertEquals(Route.Game(fourth.id), nav.current)
    }

    @Test
    fun `ouvrir un autre quai demande avant d'abandonner la partie`() {
        guard.request(fifth)
        val asked = assertNotNull(guard.pending.value)
        assertEquals(fourth.id, asked.inProgress.id)
        assertEquals(Route.Title, nav.current)
        guard.confirm()
        assertNull(guard.pending.value)
        assertEquals(Route.Game(fifth.id), nav.current)
    }

    @Test
    fun `le joueur peut preferer reprendre ou renoncer`() {
        guard.request(fifth)
        guard.dismiss()
        assertNull(guard.pending.value)
        assertEquals(Route.Title, nav.current)
        guard.request(fifth)
        guard.resumeInstead()
        assertEquals(Route.Game(fourth.id), nav.current)
    }

    @Test
    fun `une partie sans aucun pas ne bloque rien`() {
        repo.update { it.copy(current = SavedSession(fourth.id, "", 0)) }
        nav.open(Route.Game(fourth.id))
        guard.request(fifth, replaceTop = true)
        assertNull(guard.pending.value)
        assertEquals(listOf(Route.Title, Route.Game(fifth.id)), nav.entries.value.map { it.route })
    }

    @Test
    fun `confirmer sans demande ne fait rien`() {
        guard.confirm()
        guard.resumeInstead()
        assertEquals(Route.Title, nav.current)
    }
}
