package dev.kevin.kevcargo.android

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.Levels
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android : premier lancement, premier quai gagné d'un vrai glissé du
 * doigt, embauche rangée jusqu'au départ du premier cargo, pause par le retour système, titre complet,
 * rituel de la lanterne, port et quais. Captures d'écran à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevcargo", 0)
            .edit()
            .clear()
            .commit()
        val intent = Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true)
        scenario = ActivityScenario.launch(intent)
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.count(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { count(tag) == 1 }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { count(tag) == 0 }

    /** Appui par l'action d'accessibilité : marche aussi pour un élément plus bas dans une liste. */
    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    /** Vrai toucher à l'écran. */
    private fun ComposeTestRule.touch(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun ComposeTestRule.solve(def: LevelDef) {
        waitGone("victoire")
        waitTag("plateau")
        for (d in def.optimal) {
            waitTag("pas-${d.code}")
            onNodeWithTag("pas-${d.code}").performSemanticsAction(SemanticsActions.OnClick)
        }
        waitTag("victoire")
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    @Test
    fun embaucheJusquAuPremierCargo() {
        rule.waitTag("ecran-titre")
        capture("01-premier-lancement")
        assertEquals(0, rule.count("port"))
        rule.touch("jouer")
        rule.waitTag("ecran-partie")
        capture("02-premier-quai")

        // Un vrai glissé du doigt sur le plateau : le premier quai est gagné en un geste.
        rule.onNodeWithTag("plateau").performTouchInput { swipeRight() }
        rule.waitTag("victoire")
        capture("03-victoire")
        rule.touch("suivant")

        val hiring = Levels.ALL.take(HIRING)
        for (def in hiring.drop(1)) {
            rule.solve(def)
            if (def.number == MID) capture("04-quai-$MID")
            if (def != hiring.last()) rule.tap("suivant")
        }
        rule.waitTag("depart")
        capture("05-depart-du-cargo")
        rule.tap("suivant")
        rule.waitTag("intro")
        capture("06-nouveau-monde")
        rule.tap("intro-ok")
        rule.waitGone("intro")
        rule.waitGone("victoire")
        capture("07-quai-des-lanternes")

        // Retour système : la pause s'ouvre ; on rentre à l'accueil.
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("continuer")
        capture("08-pause")
        rule.tap("quitter")
        rule.waitTag("ecran-titre")
        capture("09-titre-complet")
        rule.tap("lanterne")
        capture("10-lanterne-allumee")
        rule.tap("port")
        rule.waitTag("ecran-port")
        capture("11-port")
        rule.tap("monde-${Levels.ALL[HIRING].world}")
        rule.waitTag("ecran-quais")
        capture("12-quais")
        rule.tap("retour")
        rule.waitTag("ecran-port")
        rule.tap("retour")
        rule.waitTag("ecran-titre")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("13-reglages")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val HIRING = 10
        const val MID = 6
        const val PNG_QUALITY = 100
    }
}
