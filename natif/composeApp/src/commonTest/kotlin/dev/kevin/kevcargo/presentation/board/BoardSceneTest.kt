package dev.kevin.kevcargo.presentation.board

import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.model.GameState
import dev.kevin.kevcargo.domain.model.MoveResult
import dev.kevin.kevcargo.domain.rules.Rules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoardSceneTest {
    private val first = Levels.FIRST

    private fun start(def: LevelDef): GameState = Rules.initialState(def.level)

    /** Joue toute la solution connue et rend chaque pas avec l'état d'avant. */
    private fun solution(def: LevelDef): List<Pair<GameState, MoveResult>> {
        val out = ArrayList<Pair<GameState, MoveResult>>()
        var s = start(def)
        for (d in def.optimal) {
            val r = checkNotNull(Rules.step(def.level, s, d))
            out += s to r
            s = r.state
        }
        return out
    }

    /** Une scène déjà alignée sur son état de départ, comme après la première image. */
    private fun scene(
        def: LevelDef,
        state: GameState,
    ): BoardScene = BoardScene(def.level, state).apply { sync(BoardSnapshot(state, 0), 0) }

    private fun BoardScene.run(
        from: Long,
        to: Long,
    ) {
        var t = from
        while (t <= to) {
            tick(t)
            t += FRAME
        }
    }

    @Test
    fun `un pas glisse de case en case puis se pose`() {
        val (before, r) = solution(first).first()
        val scene = scene(first, before)
        val x0 = scene.player.x(0)
        scene.sync(BoardSnapshot(r.state, 1, r), 1000)
        assertTrue(scene.isBusy(1010))
        val mid = scene.player.x(1000 + BoardScene.STEP_MS / 2)
        val x1 = scene.player.x(1000 + BoardScene.STEP_MS)
        assertTrue(mid > minOf(x0, x1) && mid < maxOf(x0, x1), "position intermédiaire")
        assertEquals(first.level.x(r.to).toFloat(), x1)
        assertEquals(r.dir, scene.face)
        assertEquals(r.state, scene.state)
    }

    @Test
    fun `pousser souleve de la poussiere et la lanterne couverte s'embrase`() {
        val (before, r) = solution(first).first()
        val push = checkNotNull(r.push)
        val scene = scene(first, before)
        assertTrue(scene.litSince.isEmpty())
        scene.sync(BoardSnapshot(r.state, 1, r), 0)
        assertTrue(scene.particles.any { it.kind == ParticleKind.DUST })
        assertTrue(scene.pushUntil > 0)
        scene.run(0, 400)
        assertTrue(scene.litSince.getValue(push.to) > 0)
        assertTrue(scene.particles.any { it.kind == ParticleKind.SPARK } || scene.rings.isNotEmpty())
        scene.run(400, 4000)
        assertTrue(scene.rings.isEmpty())
        assertTrue(scene.particles.isEmpty())
        assertFalse(scene.isBusy(4000))
    }

    @Test
    fun `une annulation replace tout sans animation ni eclat`() {
        val (before, r) = solution(first).first()
        val scene = scene(first, before)
        scene.sync(BoardSnapshot(r.state, 1, r), 0)
        scene.run(0, 300)
        scene.sync(BoardSnapshot(before, 3), 320)
        assertEquals(first.level.x(before.player).toFloat(), scene.player.x(320))
        assertTrue(scene.player.done(320))
        scene.tick(336)
        assertTrue(scene.litSince.isEmpty())
        assertTrue(scene.rings.isEmpty())
    }

    @Test
    fun `des lanternes deja couvertes sont allumees sans eclat a la reprise`() {
        val solved = solution(first).last().second.state
        val scene = scene(first, solved)
        assertEquals(first.level.goals.toSet(), scene.litSince.keys)
        scene.tick(0)
        assertTrue(scene.rings.isEmpty())
        assertTrue(scene.particles.isEmpty())
    }

    @Test
    fun `un pas refuse fait tressaillir le plateau sauf en animation reduite`() {
        val scene = scene(first, start(first))
        scene.sync(BoardSnapshot(start(first), 0, bumpSeq = 1), 500)
        assertEquals(500 + BoardScene.SHAKE_MS, scene.shakeUntil)
        val calm = scene(first, start(first)).apply { reducedMotion = true }
        calm.sync(BoardSnapshot(start(first), 0, bumpSeq = 1), 500)
        assertEquals(BoardScene.LONG_AGO, calm.shakeUntil)
    }

    @Test
    fun `la victoire fait jaillir des etincelles et leve l'aube une seule fois`() {
        val solved = solution(first).last().second.state
        val scene = scene(first, solved)
        scene.sync(BoardSnapshot(solved, 0, cheering = true), 100)
        assertEquals(100L, scene.cheerAt)
        val sparks = scene.particles.size
        assertTrue(sparks > 0)
        scene.sync(BoardSnapshot(solved, 0, cheering = true), 200)
        assertEquals(100L, scene.cheerAt)
        assertEquals(sparks, scene.particles.size)
        assertTrue(scene.isBusy(100 + Lighting.DAWN_MS - 1))
        scene.sync(BoardSnapshot(solved, 0), 300)
        assertEquals(BoardScene.NEVER, scene.cheerAt)
    }

    @Test
    fun `en animation reduite rien ne vole et tout se pose aussitot`() {
        val (before, r) = solution(first).first()
        val scene = scene(first, before).apply { reducedMotion = true }
        scene.sync(BoardSnapshot(r.state, 1, r), 0)
        scene.tick(2)
        assertTrue(scene.particles.isEmpty())
        assertTrue(scene.rings.isEmpty())
        assertTrue(scene.player.done(2))
        assertEquals(1, scene.litSince.size)
    }

    @Test
    fun `chaque quai de la nuit s'anime de bout en bout sans perdre une caisse`() {
        for (def in Levels.ALL) {
            val steps = solution(def)
            val scene = scene(def, start(def))
            var now = 0L
            var sank = 0
            steps.forEachIndexed { i, (_, r) ->
                scene.sync(BoardSnapshot(r.state, i + 1L, r), now)
                if (r.push?.sank == true) sank++
                scene.run(now, now + STEP_GAP)
                now += STEP_GAP
            }
            scene.run(now, now + SETTLE)
            val end = steps.last().second.state
            assertEquals(end.crates.size, scene.crates.size, "caisses restantes, quai ${def.id}")
            assertEquals(
                end.crates.map { it.pos }.toSet(),
                scene.crates.values
                    .map(scene::restCell)
                    .toSet(),
                "quai ${def.id}",
            )
            assertEquals(def.level.goals.toSet(), scene.litSince.keys, "lanternes, quai ${def.id}")
            assertEquals(sank, scene.pontoons.size, "pontons, quai ${def.id}")
            assertEquals(if (Rules.gatesOpen(def.level, end)) 1f else 0f, scene.gateOpen, 0.05f, "vannes, quai ${def.id}")
            assertFalse(scene.isBusy(now + SETTLE), "quai ${def.id}")
        }
    }

    @Test
    fun `les particules restent sous le plafond meme en rafale`() {
        val def = Levels.ALL.maxBy { it.level.goals.size }
        val solved = solution(def).last().second.state
        val scene = scene(def, solved)
        repeat(40) {
            scene.sync(BoardSnapshot(solved, 0, cheering = true), it * 10L)
            scene.sync(BoardSnapshot(solved, 0), it * 10L + 1)
        }
        assertTrue(scene.particles.size <= MAX_PARTICLES)
    }

    @Test
    fun `un geste rapide repart de la position en cours sans saut`() {
        val t = Tween(0f, 0f)
        t.retarget(0, 1f, 0f, 100)
        val mid = t.x(50)
        t.retarget(50, 2f, 0f, 100)
        assertEquals(mid, t.x(50))
        assertEquals(2f, t.x(150))
        assertFalse(t.done(149))
        assertTrue(t.done(150))
    }

    private companion object {
        const val FRAME = 16L
        const val STEP_GAP = 480L
        const val SETTLE = 3000L
        const val MAX_PARTICLES = 140
    }
}
