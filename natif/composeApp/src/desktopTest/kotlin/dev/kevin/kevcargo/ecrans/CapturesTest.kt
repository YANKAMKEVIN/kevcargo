package dev.kevin.kevcargo.ecrans

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevcargo.App
import dev.kevin.kevcargo.di.appModules
import dev.kevin.kevcargo.domain.campaign.Levels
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
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Captures d'écran de l'identité (accueil en portrait et couché, partie, pause, victoire, port, quais, réglages), écrites dans
 * build/captures à la densité 2 pour être regardées. Chaque capture vérifie au passage que l'écran n'est pas vide.
 */
@OptIn(ExperimentalTestApi::class)
class CapturesTest {
    private val played = progressWithFirst(PLAYED).copy(introsSeen = listOf(1, 2), cargosSeen = 1)

    @Test
    fun accueil() {
        capture("accueil", progress = played)
        capture("accueil-debut")
        capture("accueil-320", width = NARROW, height = SHORT, progress = played)
        capture("accueil-paysage", width = HEIGHT, height = WIDTH, progress = played)
    }

    @Test
    fun `partie pause port et reglages`() {
        capture("partie", progress = played) {
            tap("jouer")
            waitTag("ecran-partie")
            waitTag("plateau")
        }
        capture("pause", progress = played) {
            tap("jouer")
            waitTag("plateau")
            tap("menu")
            waitTag("pause")
        }
        capture("victoire") {
            tap("jouer")
            waitTag("plateau")
            tap("pas-${Levels.FIRST.optimal.single().code}")
            waitTag("victoire")
        }
        capture("port", progress = played) {
            tap("port")
            waitTag("ecran-port")
        }
        capture("quais", progress = played) {
            tap("port")
            waitTag("ecran-port")
            tap("monde-1")
            waitTag("ecran-quais")
        }
        capture("reglages", progress = played) {
            tap("reglages")
            waitTag("ecran-reglages")
        }
    }

    private fun capture(
        name: String,
        width: Int = WIDTH,
        height: Int = HEIGHT,
        progress: Progress? = null,
        steps: ComposeUiTest.() -> Unit = {},
    ) {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "1.0"),
                ),
            )
        }
        if (progress != null) GlobalContext.get().get<ProgressRepository>().update { progress }
        runDesktopComposeUiTest(width * SCALE, height * SCALE, testTimeout = TEST_TIMEOUT) {
            setContent { Phone(width, height) { App() } }
            waitTag("ecran-titre")
            steps()
            waitForIdle()
            // Une fenêtre (pause) a sa propre racine : on superpose les racines dans l'ordre.
            val roots = onAllNodes(isRoot()).fetchSemanticsNodes().indices.map { onAllNodes(isRoot())[it].captureToImage().toAwtImage() }
            val image = BufferedImage(roots[0].width, roots[0].height, BufferedImage.TYPE_INT_ARGB)
            image.createGraphics().apply {
                roots.forEach { drawImage(it, 0, 0, null) }
                dispose()
            }
            val pixels =
                (0 until image.width step STRIDE).flatMap { x ->
                    (0 until image.height step STRIDE).map { y -> image.getRGB(x, y) }
                }
            assertTrue(pixels.toSet().size > MIN_COLORS, "$name : capture vide")
            val out = File("build/captures/$name.png").apply { parentFile.mkdirs() }
            ImageIO.write(image, "png", out)
        }
        stopKoin()
    }

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    private companion object {
        const val WIDTH = 360
        const val HEIGHT = 800
        const val NARROW = 320
        const val SHORT = 640
        const val SCALE = 2
        const val TIMEOUT = 20_000L
        const val PLAYED = 13
        const val STRIDE = 16
        const val MIN_COLORS = 8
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

/** Un téléphone de [width] × [height] dp, à la densité 2. */
@Composable
private fun Phone(
    width: Int,
    height: Int,
    content: @Composable () -> Unit,
) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalDensity provides Density(2f)) {
        Box(Modifier.size(width.dp, height.dp)) { content() }
    }
}
