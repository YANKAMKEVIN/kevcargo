package dev.kevin.kevcargo.conformance

import dev.kevin.kevcargo.data.save.ProgressFormat
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.progress.ProgressRules
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.VersionedSave
import dev.kevin.kit.save.fnv1a
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Une sauvegarde du jeu web (v1 ou v2) se charge dans la version native avec le même nettoyage. */
class SaveConformanceTest {
    private val save = VersionedSave(MemoryStore(), ProgressFormat, "t")

    @Test
    fun `la somme de contrôle est celle du jeu web`() {
        for (c in Fixtures.load("sauvegarde")["sommes"]!!.arr) assertEquals(c.arr[1].s, fnv1a(c.arr[0].s))
    }

    @Test
    fun `les sauvegardes web se chargent et se nettoient à l'identique`() {
        for (c in Fixtures.load("sauvegarde")["cas"]!!.arr) {
            val name = c.obj["nom"]!!.s
            val got = save.decode(c.obj["texte"]!!.s)
            val want = c.obj["attendu"]
            if (want.isNull) {
                assertNull(got, name)
                continue
            }
            assertNotNull(got, name)
            val w = want!!.obj
            assertEquals(w["quais"]!!.obj.keys, got.quais.keys, name)
            for ((id, r) in w["quais"]!!.obj) {
                val rec = got.quais.getValue(id)
                assertEquals(
                    listOf(r.obj["bestMoves"]!!.i, r.obj["bestPushes"]!!.i, r.obj["stars"]!!.i, r.obj["hints"]!!.i),
                    listOf(rec.bestMoves, rec.bestPushes, rec.stars, rec.hints),
                    "$name, quai $id",
                )
            }
            val s = w["settings"]!!.obj
            assertEquals(s["music"]!!.d, got.settings.music, name)
            assertEquals(s["sfx"]!!.d, got.settings.sfx, name)
            assertEquals(s["haptics"]!!.b, got.settings.haptics, name)
            assertEquals(s["reducedMotion"]!!.b, got.settings.reducedMotion, name)
            assertEquals(s["dpad"]!!.b, got.settings.dpad, name)
            val st = w["stats"]!!.obj
            assertEquals(
                listOf(st["moves"]!!.l, st["pushes"]!!.l, st["undos"]!!.l, st["sunk"]!!.l),
                listOf(got.stats.moves, got.stats.pushes, got.stats.undos, got.stats.sunk),
                name,
            )
            assertEquals(w["introsSeen"]!!.arr.map { it.i }, got.introsSeen, name)
            assertEquals(if (w["last"].isNull) null else w["last"]!!.s, got.last, name)
            assertEquals(w["endingSeen"]!!.b, got.endingSeen, name)
            assertEquals(w["writes"]!!.l, got.writes, name)
        }
    }

    @Test
    fun `étoiles et records suivent les règles du jeu web`() {
        val fx = Fixtures.load("progression")
        for (c in fx["etoiles"]!!.arr) assertEquals(c.arr[2].i, ProgressRules.starsFor(c.arr[0].i, c.arr[1].i), "$c")
        var p = Progress()
        for (v in fx["victoires"]!!.arr) {
            val o = v.obj
            val r = ProgressRules.recordWin(p, o["id"]!!.s, o["moves"]!!.i, o["pushes"]!!.i, o["optimal"]!!.i, o["hints"]!!.i)
            p = r.progress
            val rec = o["record"]!!.obj
            assertEquals(
                listOf(rec["bestMoves"]!!.i, rec["bestPushes"]!!.i, rec["stars"]!!.i, rec["hints"]!!.i),
                listOf(r.record.bestMoves, r.record.bestPushes, r.record.stars, r.record.hints),
                "$o",
            )
            assertEquals(o["improved"]!!.b, r.improved, "$o")
            assertEquals(o["first"]!!.b, r.first, "$o")
        }
    }
}
