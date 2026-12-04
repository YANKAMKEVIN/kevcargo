package dev.kevin.kevcargo.presentation.board

import dev.kevin.kevcargo.domain.model.CrateKind
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.GameState
import dev.kevin.kevcargo.domain.model.Level
import dev.kevin.kevcargo.domain.model.MoveResult
import dev.kevin.kevcargo.domain.rules.Rules
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Déplacement interpolé d'une entité, en cases. */
class Tween(
    var fx: Float,
    var fy: Float,
    var tx: Float = fx,
    var ty: Float = fy,
    var t0: Long = BoardScene.LONG_AGO,
    var dur: Long = 1,
) {
    private fun k(now: Long): Float {
        val t = ((now - t0).toFloat() / dur).coerceIn(0f, 1f)
        val u = 1 - t
        return 1 - u * u * u
    }

    fun x(now: Long): Float = fx + (tx - fx) * k(now)

    fun y(now: Long): Float = fy + (ty - fy) * k(now)

    fun done(now: Long): Boolean = now >= t0 + dur

    /** Repart de la position actuelle vers une nouvelle cible (les gestes rapides s'enchaînent sans saut). */
    fun retarget(
        now: Long,
        x: Float,
        y: Float,
        duration: Long,
    ) {
        val cx = x(now)
        val cy = y(now)
        fx = cx
        fy = cy
        tx = x
        ty = y
        t0 = now
        dur = duration
    }
}

class CrateSprite(
    val id: Int,
    val kind: CrateKind,
    val tween: Tween,
    /** Instant où la caisse disparaît sous l'eau, ou [BoardScene.NEVER]. */
    var sinkAt: Long = BoardScene.NEVER,
)

enum class ParticleKind { DUST, SPARK, DROP }

/** Particule, en cases (indépendante de la taille d'écran). */
class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val max: Float,
    val size: Float,
    val color: Long,
    val kind: ParticleKind,
)

/** Onde lumineuse autour d'une lanterne qui vient de s'allumer. */
data class Ring(
    val cell: Int,
    val at: Long,
)

/** Ce que l'écran de jeu demande au plateau d'afficher. */
data class BoardSnapshot(
    val state: GameState,
    /** Augmente à chaque changement d'état. */
    val seq: Long = 0,
    /** Le pas qui a mené à cet état (animé), ou null (départ, annulation : placement immédiat). */
    val move: MoveResult? = null,
    /** Le quai est rangé : Kev saute de joie, l'aube se lève. */
    val cheering: Boolean = false,
    /** Augmente à chaque pas refusé (le plateau tressaille). */
    val bumpSeq: Long = 0,
)

/**
 * La scène du plateau, en Kotlin pur : positions interpolées de Kev et des caisses, pontons, vannes,
 * lanternes allumées, particules. L'interface la dessine telle quelle à chaque image ; les tests la
 * font avancer à la main.
 */
class BoardScene(
    val level: Level,
    first: GameState,
    private val random: Random = Random(7),
) {
    var reducedMotion: Boolean = false
    var state: GameState = first
        private set
    val player = Tween(level.x(first.player).toFloat(), level.y(first.player).toFloat())
    var face: Dir = Dir.D
        private set
    var pushUntil: Long = LONG_AGO
        private set
    val crates = LinkedHashMap<Int, CrateSprite>()

    /** Case d'eau comblée vers l'instant où le ponton est apparu. */
    val pontoons = HashMap<Int, Long>()

    /** Ouverture des vannes, de 0 (fermées) à 1 (ouvertes), animée. */
    var gateOpen: Float = 0f
        private set
    var cheerAt: Long = NEVER
        private set
    var shakeUntil: Long = LONG_AGO
        private set

    /** Lanternes allumées (case vers l'instant où la caisse s'y est posée). */
    val litSince = HashMap<Int, Long>()
    val rings = ArrayList<Ring>()
    val particles = ArrayList<Particle>()

    private var seq = Long.MIN_VALUE
    private var bumpSeq = 0L
    private var lastTick = NEVER

    init {
        snap(first)
    }

    /** Aligne la scène sur ce que demande l'écran : anime le pas s'il suit le précédent, sinon place tout. */
    fun sync(
        board: BoardSnapshot,
        now: Long,
    ) {
        if (board.seq != seq) {
            val move = board.move
            if (move != null && board.seq == seq + 1) onMove(move, now) else snap(board.state)
            seq = board.seq
        }
        if (board.bumpSeq != bumpSeq) {
            bumpSeq = board.bumpSeq
            if (!reducedMotion) shakeUntil = now + SHAKE_MS
        }
        if (board.cheering && cheerAt == NEVER) {
            cheerAt = now
            level.goals.forEach { burst(it, SPARK_COLOR, CHEER_SPARKS, ParticleKind.SPARK) }
        } else if (!board.cheering) {
            cheerAt = NEVER
        }
    }

    /** Place toutes les entités sans animation (départ, annulation, recommencer). */
    fun snap(s: GameState) {
        state = s
        val px = level.x(s.player).toFloat()
        val py = level.y(s.player).toFloat()
        player.fx = px
        player.fy = py
        player.tx = px
        player.ty = py
        player.t0 = LONG_AGO
        player.dur = 1
        crates.clear()
        for (c in s.crates) {
            crates[c.id] = CrateSprite(c.id, c.kind, Tween(level.x(c.pos).toFloat(), level.y(c.pos).toFloat()))
        }
        pontoons.clear()
        for (cell in level.waterCells) if (s.filled and (1 shl level.waterBit[cell]) != 0) pontoons[cell] = LONG_AGO
        gateOpen = if (Rules.gatesOpen(level, s)) 1f else 0f
        // Lanternes déjà couvertes : allumées sans éclat.
        litSince.clear()
        rings.clear()
        for (c in s.crates) if (level.goal[c.pos]) litSince[c.pos] = LONG_AGO
    }

    private fun onMove(
        r: MoveResult,
        now: Long,
    ) {
        val step = if (reducedMotion) 1L else STEP_MS
        player.retarget(now, level.x(r.to).toFloat(), level.y(r.to).toFloat(), step)
        face = r.dir
        val push = r.push
        if (push != null) {
            pushUntil = now + PUSH_MS
            val sprite = crates[push.id]
            if (sprite != null) {
                val slide = if (push.kind == CrateKind.GLACE) STEP_MS + SLIDE_MS_PER_CELL * (push.distance - 1) else STEP_MS
                val dur = if (reducedMotion) 1L else slide
                sprite.tween.retarget(now, level.x(push.to).toFloat(), level.y(push.to).toFloat(), dur)
                if (push.sank) {
                    sprite.sinkAt = now + dur
                    pontoons[push.to] = now + dur
                }
                burst(push.from, if (push.kind == CrateKind.GLACE) ICE_DUST else WOOD_DUST, PUSH_DUST, ParticleKind.DUST)
            }
        }
        state = r.state
    }

    /** Fait avancer la scène jusqu'à `now` (ms) : vannes, caisses coulées, lanternes, particules. */
    fun tick(now: Long) {
        val dt = if (lastTick == NEVER) 0f else ((now - lastTick) / MS).coerceIn(0f, MAX_DT)
        lastTick = now
        val target = if (Rules.gatesOpen(level, state)) 1f else 0f
        gateOpen += (target - gateOpen) * min(1f, dt * if (reducedMotion) GATE_SNAP else GATE_SPEED)
        if (abs(target - gateOpen) < GATE_SETTLED) gateOpen = target
        sinkCrates(now)
        lightLanterns(now)
        rings.removeAll { now - it.at >= Lighting.RING_MS }
        updateParticles(dt)
    }

    private fun sinkCrates(now: Long) {
        val it = crates.values.iterator()
        while (it.hasNext()) {
            val c = it.next()
            if (c.sinkAt != NEVER && now >= c.sinkAt) {
                it.remove()
                burst(restCell(c), SPLASH_COLOR, SPLASH_DROPS, ParticleKind.DROP)
            }
        }
    }

    private fun lightLanterns(now: Long) {
        val resting = HashSet<Int>()
        for (c in crates.values) if (c.tween.done(now)) resting.add(restCell(c))
        for (g in level.goals) {
            if (g in resting) {
                if (g !in litSince) {
                    litSince[g] = now
                    if (!reducedMotion) rings.add(Ring(g, now))
                    burst(g, SPARK_COLOR, LIT_SPARKS, ParticleKind.SPARK)
                }
            } else {
                litSince.remove(g)
            }
        }
    }

    fun restCell(c: CrateSprite): Int = c.tween.ty.roundToInt() * level.w + c.tween.tx.roundToInt()

    /** Quelque chose bouge encore (pas, glissade, particules, onde, aube) ? */
    fun isBusy(now: Long): Boolean =
        !player.done(now) || crates.values.any { !it.tween.done(now) } || particles.isNotEmpty() || rings.isNotEmpty() ||
            (cheerAt != NEVER && now - cheerAt < Lighting.DAWN_MS) || gateOpen != (if (Rules.gatesOpen(level, state)) 1f else 0f)

    private fun burst(
        cell: Int,
        color: Long,
        n: Int,
        kind: ParticleKind,
    ) {
        if (reducedMotion) return
        val x = level.x(cell) + 0.5f
        val y = level.y(cell) + 0.75f
        repeat(n) {
            if (particles.size >= BUDGET) return
            val a = random.nextFloat() * 2 * PI.toFloat()
            val v = SPEED * (0.4f + random.nextFloat() * 0.6f)
            val max = 0.4f + random.nextFloat() * 0.5f
            val up = if (kind == ParticleKind.DROP) SPEED * 0.8f else 0f
            particles.add(Particle(x, y, cos(a) * v, sin(a) * v - up, max, max, SIZE * (0.6f + random.nextFloat() * 0.6f), color, kind))
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0) {
                it.remove()
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.kind == ParticleKind.DROP) {
                p.vy += GRAVITY * dt
            } else {
                p.vx *= DRAG
                p.vy *= DRAG
            }
        }
    }

    companion object {
        const val STEP_MS = 115L
        const val SLIDE_MS_PER_CELL = 55L
        const val PUSH_MS = 200L
        const val SHAKE_MS = 140L
        const val CHEER_MS = 1200L
        const val NEVER = Long.MIN_VALUE
        const val LONG_AGO = -1_000_000_000L
        const val SPARK_COLOR = 0xFFFFE08A
        private const val WOOD_DUST = 0xFFE9C99A
        private const val ICE_DUST = 0xFFDFF6FF
        private const val SPLASH_COLOR = 0xFFCDEFFD
        private const val PUSH_DUST = 5
        private const val LIT_SPARKS = 12
        private const val CHEER_SPARKS = 10
        private const val SPLASH_DROPS = 14
        private const val BUDGET = 140
        private const val SPEED = 2.2f
        private const val SIZE = 0.05f
        private const val GRAVITY = 12f
        private const val DRAG = 0.92f
        private const val MS = 1000f
        private const val MAX_DT = 0.05f
        private const val GATE_SPEED = 12f
        private const val GATE_SNAP = 60f
        private const val GATE_SETTLED = 0.002f
    }
}
