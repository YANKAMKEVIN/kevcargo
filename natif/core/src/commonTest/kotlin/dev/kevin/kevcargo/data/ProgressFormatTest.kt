package dev.kevin.kevcargo.data

import dev.kevin.kevcargo.data.repository.ProgressRepositoryImpl
import dev.kevin.kevcargo.data.repository.SAVE_KEY
import dev.kevin.kevcargo.data.save.ProgressFormat
import dev.kevin.kevcargo.domain.game.SavedSession
import dev.kevin.kevcargo.domain.model.Daily
import dev.kevin.kevcargo.domain.model.GameSettings
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.model.QuaiRecord
import dev.kevin.kevcargo.domain.model.Stats
import dev.kevin.kevcargo.domain.model.Streak
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.VersionedSave
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProgressFormatTest {
    private val full =
        Progress(
            quais = mapOf("0-1" to QuaiRecord(1, 1, 3, 0), "2-4" to QuaiRecord(40, 12, 2, 1)),
            settings = GameSettings(0.25, 1.0, haptics = false, reducedMotion = true, dpad = true),
            stats = Stats(1200, 300, 40, 5),
            introsSeen = listOf(0, 1, 2),
            last = "2-5",
            endingSeen = true,
            writes = 9,
            streak = Streak(20_000, 4, 6),
            daily = Daily(20_000, 3),
            cargosSeen = 2,
            coachDone = true,
            current = SavedSession("0-7", "DLU", 1),
        )

    private fun decode(json: String): Progress? = VersionedSave(MemoryStore(), ProgressFormat, "t").decode(VersionedSave.envelope(json))

    @Test
    fun `une progression complète fait l'aller-retour sans perte`() {
        assertEquals(full, decode(ProgressFormat.encode(full)))
        assertEquals(Progress(), decode(ProgressFormat.encode(Progress())))
    }

    @Test
    fun `les champs de la v3 abîmés reprennent leurs valeurs par défaut`() {
        val p =
            decode(
                """{"version":3,"streak":{"day":-5,"count":3,"best":1},"daily":{"day":"x","done":-2},"cargosSeen":99,
                |"coachDone":"oui","current":{"id":"0-1","trail":"LLLL","hints":0}}
                """.trimMargin(),
            )!!
        assertEquals(Streak(), p.streak)
        assertEquals(Daily(), p.daily)
        assertEquals(7, p.cargosSeen)
        assertFalse(p.coachDone)
        assertNull(p.current, "des pas impossibles : partie oubliée")
        assertEquals(Streak(10, 5, 5), decode("""{"version":3,"streak":{"day":10,"count":5,"best":2}}""")!!.streak)
        assertNull(decode("""{"version":3,"current":{"id":"9-9","trail":""}}""")!!.current)
        assertNull(decode("""{"version":3,"current":{"id":"0-2"}}""")!!.current)
        assertNull(decode("""{"version":3,"current":{"id":"0-2","trail":"${"L".repeat(5000)}"}}""")!!.current)
    }

    @Test
    fun `une sauvegarde plus récente que le jeu est refusée`() {
        assertNull(decode("""{"version":4}"""))
    }

    @Test
    fun `le dépôt écrit à chaque changement - garde une copie de secours et s'en sert`() {
        val store = MemoryStore()
        val repo = ProgressRepositoryImpl(store)
        assertFalse(repo.restoredFromBackup)
        assertTrue(repo.update { it.copy(last = "0-3") })
        assertTrue(repo.update { it.copy(last = "0-4") })
        assertEquals(2, repo.progress.value.writes)
        // La sauvegarde principale est abîmée : la copie de secours (l'écriture d'avant) prend le relais.
        store.write(SAVE_KEY, "abîmée")
        val back = ProgressRepositoryImpl(store)
        assertTrue(back.restoredFromBackup)
        assertEquals("0-3", back.progress.value.last)
    }

    @Test
    fun `la remise à zéro garde les réglages et survit au redémarrage`() {
        val store = MemoryStore()
        val repo = ProgressRepositoryImpl(store)
        repo.update { full }
        repo.reset()
        assertEquals(Progress(settings = full.settings), repo.progress.value)
        assertEquals(Progress(settings = full.settings), ProgressRepositoryImpl(store).progress.value)
    }
}
