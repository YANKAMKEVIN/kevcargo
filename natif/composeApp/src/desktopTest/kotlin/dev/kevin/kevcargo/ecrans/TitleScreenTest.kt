package dev.kevin.kevcargo.ecrans

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.progress.Manifests
import dev.kevin.kevcargo.presentation.progressWithFirst
import dev.kevin.kevcargo.presentation.title.TitleEvent
import dev.kevin.kevcargo.presentation.title.TitleUiState
import dev.kevin.kevcargo.ui.theme.KevcargoTheme
import dev.kevin.kevcargo.ui.title.DockerFraming
import dev.kevin.kevcargo.ui.title.TitleScreenContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** La porte du conteneur : ce que disent les étiquettes, où elles mènent, et que tout tient, docker compris. */
@OptIn(ExperimentalTestApi::class)
class TitleScreenTest {
    private val played = progressWithFirst(PLAYED)

    private fun state(p: Progress) =
        TitleUiState(
            quaiNumber = Manifests.of(p).quaiNumber,
            isFirstLaunch = p.quais.isEmpty(),
            dailyNumber = DAILY,
            canLight = p.quais.isNotEmpty(),
            version = "test",
            manifest = Manifests.of(p),
            reducedMotion = true,
        )

    private fun show(
        progress: Progress,
        width: Int = 360,
        height: Int = 800,
        events: MutableList<TitleEvent> = mutableListOf(),
        check: ComposeUiTest.() -> Unit,
    ) = runDesktopComposeUiTest(width, height) {
        setContent {
            KevcargoTheme {
                Box(Modifier.size(width.dp, height.dp)) { TitleScreenContent(state(progress)) { events += it } }
            }
        }
        waitForIdle()
        check()
    }

    private fun ComposeUiTest.says(
        tag: String,
        text: String,
    ) = onAllNodes(hasTestTag(tag) and hasContentDescription(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `premier soir - charger le premier quai et rien d'autre a toucher que les reglages`() =
        show(Progress()) {
            assertTrue(says("jouer", "Charger, Quai 1 · ${Levels.FIRST.name}"))
            assertTrue(onAllNodes(hasTestTag("port")).fetchSemanticsNodes().isEmpty())
            assertTrue(onAllNodes(hasTestTag("quai-du-jour")).fetchSemanticsNodes().isEmpty())
            assertTrue(onAllNodes(hasTestTag("lanterne")).fetchSemanticsNodes().isEmpty())
            assertEquals(1, onAllNodes(isHeading() and hasContentDescription("Kevcargo")).fetchSemanticsNodes().size)
            assertEquals(2, onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
        }

    @Test
    fun `apres quelques quais - reprendre et la porte lit la sauvegarde`() =
        show(played) {
            val next = Levels.ALL[PLAYED]
            assertTrue(says("jouer", "Reprendre, Quai ${next.number} · ${next.name}"))
            assertTrue(says("port", "Les quais, $PLAYED sur ${Levels.ALL.size} rangés"))
            assertTrue(says("quai-du-jour", "Quai du jour, Quai $DAILY"))
            assertTrue(says("etoiles", "${PLAYED * 3} étoiles sur 210"))
            // La plaque du port donne l'heure et le monde du prochain quai.
            assertTrue(
                onAllNodes(
                    hasContentDescription("Il est 18 h 40 au port, Le Quai des Lanternes", substring = true),
                ).fetchSemanticsNodes().isNotEmpty(),
            )
        }

    @Test
    fun `un seul quai range - le singulier`() =
        show(progressWithFirst(1)) {
            assertTrue(says("port", "1 sur ${Levels.ALL.size} rangé"))
            assertTrue(!says("port", "rangés"))
        }

    @Test
    fun `chaque etiquette mene ou elle le dit`() {
        val events = mutableListOf<TitleEvent>()
        show(played, events = events) {
            for (tag in listOf("jouer", "port", "quai-du-jour", "lanterne", "reglages")) onNodeWithTag(tag).performClick()
        }
        assertEquals(
            listOf(
                TitleEvent.PlayClicked,
                TitleEvent.PortClicked,
                TitleEvent.DailyClicked,
                TitleEvent.LanternClicked,
                TitleEvent.SettingsClicked,
            ),
            events,
        )
    }

    @Test
    fun `tout tient a 320 dp et couche et le docker reste dans l'ouverture`() {
        for ((w, h) in SIZES) {
            show(played, w, h) {
                val targets = onAllNodes(hasClickAction()).fetchSemanticsNodes()
                assertEquals(5, targets.size, "$w × $h : cibles")
                for (node in targets) {
                    val b = node.boundsInRoot
                    val tag = node.config.getOrNull(SemanticsProperties.TestTag)
                    assertTrue(b.width >= MIN_TARGET && b.height >= MIN_TARGET, "$w × $h : $tag trop petit ($b)")
                    assertTrue(b.left >= 0f && b.right <= w && b.top >= 0f && b.bottom <= h, "$w × $h : $tag déborde ($b)")
                }
                val opening = onNodeWithTag("ouverture").fetchSemanticsNode().boundsInRoot
                assertTrue(opening.height >= MIN_OPENING, "$w × $h : ouverture trop basse ($opening)")
                val seen = DockerFraming.visible(opening.width, opening.height)
                val docker = DockerFraming.docker
                assertTrue(
                    seen.left <= docker.left && seen.right >= docker.right && seen.top <= docker.top && seen.bottom >= docker.bottom,
                    "$w × $h : le docker sort de l'ouverture ($seen)",
                )
            }
        }
    }

    @Test
    fun `le cadrage garde le docker d'une ouverture haute a une ouverture tres large`() {
        for ((w, h) in listOf(200f to 320f, 328f to 210f, 380f to 150f, 600f to 160f)) {
            val seen = DockerFraming.visible(w, h)
            val docker = DockerFraming.docker
            assertTrue(seen.left <= docker.left && seen.right >= docker.right, "$w × $h : $seen")
            assertTrue(seen.top <= docker.top && seen.bottom >= docker.bottom, "$w × $h : $seen")
        }
    }

    private companion object {
        const val PLAYED = 13
        const val DAILY = 9
        const val MIN_TARGET = 48f
        const val MIN_OPENING = 90f
        val SIZES = listOf(320 to 640, 360 to 740, 360 to 800, 412 to 915, 640 to 320, 800 to 360, 915 to 412)
    }
}
