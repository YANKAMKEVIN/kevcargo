package dev.kevin.kevcargo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevcargo.di.appModules
import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.repository.ProgressRepository
import dev.kevin.kevcargo.presentation.AppConfig
import dev.kevin.kevcargo.presentation.progressWithFirst
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, mode rapide) sur un écran de petit téléphone : premier
 * lancement, embauche jouée au doigt jusqu'au départ du premier cargo, pause et reprise, port, rituel
 * de la lanterne, réglages, puis la fin de la nuit. Les mesures de la grille d'audit y sont vérifiées.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private val repo: ProgressRepository get() = GlobalContext.get().get()

    private val progress: Progress get() = repo.progress.value

    private fun ComposeUiTest.count(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    private fun ComposeUiTest.exists(tag: String) = count(tag) > 0

    /** Attend que l'élément soit là, une seule fois (la transition d'écran est finie). */
    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { count(tag) == 1 }

    private fun ComposeUiTest.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { count(tag) == 0 }

    private fun ComposeUiTest.click(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    private fun ComposeUiTest.bounds(tag: String): Rect = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun ComposeUiTest.steps(dirs: List<Dir>) = dirs.forEach { click("pas-${it.code}") }

    /** Range le quai affiché en suivant sa solution, un pas par appui, jusqu'à l'écran de victoire. */
    private fun ComposeUiTest.solve(def: LevelDef) {
        waitGone("victoire")
        waitTag("plateau")
        steps(def.optimal)
        waitTag("victoire")
        assertTrue(def.id in progress.quais, "quai ${def.id} enregistré")
    }

    /** Toute cible tactile affichée fait au moins 48 dp de côté. */
    private fun ComposeUiTest.assertTouchTargets(screen: String) {
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "aucune cible sur $screen")
        for (n in nodes) {
            // Taille de mise en page, pas la partie visible : une carte peut dépasser du bas d'une liste.
            val tag = n.config.getOrNull(SemanticsProperties.TestTag)
            assertTrue(n.size.width / density.density >= MIN_TARGET, "$screen : cible $tag large de ${n.size.width}")
            assertTrue(n.size.height / density.density >= MIN_TARGET, "$screen : cible $tag haute de ${n.size.height}")
        }
    }

    @Test
    fun `premier lancement - un seul gros bouton sous le pouce et le premier quai gagne en un geste`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-titre")
            // Une seule décision : jouer. Le reste du menu n'apparaît qu'après le premier quai.
            assertFalse(exists("port"))
            assertFalse(exists("quai-du-jour"))
            assertFalse(exists("lanterne"))
            val phone = bounds("telephone")
            val hero = bounds("jouer")
            val d = density.density
            assertTrue(hero.width / d >= HERO_WIDTH, "gros bouton large de ${hero.width}")
            assertTrue(hero.height / d >= HERO_HEIGHT, "gros bouton haut de ${hero.height}")
            val center = (hero.center.y - phone.top) / phone.height
            assertTrue(center in HERO_BAND, "gros bouton à ${center * 100} % de la hauteur")
            assertTouchTargets("titre")

            // Un écran, un toucher, et on joue : pas de carte d'introduction, pas de réglage à faire.
            click("jouer")
            waitTag("ecran-partie")
            assertFalse(exists("intro"))
            assertTouchTargets("partie")
            click("pas-${Levels.FIRST.optimal.single().code}")
            waitTag("victoire")
            assertTrue(exists("victoire-titre") && exists("victoire-etoiles") && exists("victoire-phrase"))
            val next = bounds("suivant")
            assertTrue(next.height / d >= HERO_HEIGHT)
            assertTrue(next.width / d >= HERO_WIDTH)
            assertTouchTargets("victoire")
            assertEquals(3, progress.quais[Levels.FIRST.id]?.stars)
        }

    @Test
    fun `de l'embauche au premier depart de cargo, puis pause, reprise, port, lanterne et reglages`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            click("jouer")
            waitTag("ecran-partie")
            val hiring = Levels.ALL.take(HIRING)
            for (def in hiring) {
                solve(def)
                if (def != hiring.last()) click("suivant")
            }
            // Dixième quai : le premier cargo largue les amarres.
            assertTrue(exists("depart"))
            assertEquals(1, progress.cargosSeen)
            click("suivant")

            // Nouveau monde : sa carte se présente une fois.
            val eleventh = Levels.ALL[HIRING]
            click("intro-ok")
            waitGone("intro")
            waitGone("victoire")
            steps(eleventh.optimal.take(2))

            // Pause : on quitte, la partie est gardée.
            click("menu")
            waitTag("pause")
            assertTouchTargets("pause")
            click("quitter")
            waitTag("ecran-titre")
            val saved = assertNotNull(progress.current)
            assertEquals(eleventh.id, saved.levelId)
            assertEquals(2, saved.trail.length)
            assertTouchTargets("titre complet")

            // Rituel du jour : la lanterne du port.
            click("lanterne")
            assertEquals(1, progress.streak.count)

            // Le port, puis un autre quai : le jeu demande avant d'abandonner la partie entamée.
            click("port")
            waitTag("ecran-port")
            assertTrue(exists("cargo") && exists("tampon-1"))
            assertTouchTargets("port")
            click("monde-${eleventh.world}")
            waitTag("ecran-quais")
            assertTouchTargets("quais")
            click("quai-${Levels.ALL[HIRING + 1].id}")
            waitTag("partie-en-cours")
            click("reprendre-en-cours")
            waitGone("partie-en-cours")
            waitTag("ecran-partie")
            steps(eleventh.optimal.drop(2))
            waitTag("victoire")
            assertNull(progress.current)
            click("accueil")
            waitTag("ecran-titre")

            // Réglages : les flèches à l'écran apparaissent en partie.
            click("reglages")
            waitTag("ecran-reglages")
            assertTouchTargets("réglages")
            click("interrupteur-fleches")
            assertTrue(progress.settings.dpad)
            click("retour")
            waitTag("ecran-titre")
            click("jouer")
            waitTag("ecran-partie")
            waitTag("fleche-R")
            assertTouchTargets("partie avec flèches")
            val twelfth = Levels.ALL[HIRING + 1]
            steps(twelfth.optimal.take(1))
            click("annuler")
            click("indice")
            steps(twelfth.optimal.take(1))
            click("recommencer")
            assertNull(progress.current)
        }

    @Test
    fun `le dernier quai de la nuit mene a l'aube`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            val last = Levels.ALL.last()
            repo.update { progressWithFirst(Levels.ALL.size - 1).copy(introsSeen = listOf(last.world)) }
            setContent { Phone { App() } }
            click("jouer")
            waitTag("ecran-partie")
            solve(last)
            assertTrue(exists("depart"))
            click("suivant")
            waitTag("ecran-fin")
            assertTrue(progress.endingSeen)
            assertTouchTargets("fin")
            click("fin-accueil")
            waitTag("ecran-titre")
            click("port")
            waitTag("ecran-port")
        }

    private companion object {
        const val TIMEOUT = 20_000L
        const val HIRING = 10
        const val MIN_TARGET = 47.5f
        const val HERO_WIDTH = 240f
        const val HERO_HEIGHT = 64f

        /** Le gros bouton est centré entre 72 et 79 % de la hauteur de l'écran. */
        val HERO_BAND = 0.72f..0.79f
        val TEST_TIMEOUT = 5.minutes
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** Un petit téléphone (360 x 740 dp) au premier plan. */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.requiredSize(360.dp, 740.dp).testTag("telephone")) { content() }
    }
}
