package dev.kevin.kevcargo.ui.board

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.WorldDef
import dev.kevin.kevcargo.domain.model.CrateKind
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.presentation.board.BoardGeometry
import dev.kevin.kevcargo.presentation.board.BoardScene
import dev.kevin.kevcargo.presentation.board.BoardSnapshot
import dev.kevin.kevcargo.presentation.board.FramePacing
import dev.kevin.kevcargo.presentation.game.DeadlockUiState
import dev.kevin.kevcargo.presentation.game.HintUiState
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.board_description
import dev.kevin.kevcargo.resources.board_state
import dev.kevin.kevcargo.resources.dir_down
import dev.kevin.kevcargo.resources.dir_left
import dev.kevin.kevcargo.resources.dir_right
import dev.kevin.kevcargo.resources.dir_up
import dev.kevin.kevcargo.ui.theme.Dimens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sin

/** Ce que le plateau montre par-dessus le quai. */
data class BoardOverlays(
    val hint: HintUiState? = null,
    val deadlock: DeadlockUiState? = null,
    /** Direction de la main fantôme (premier quai), ou null. */
    val coach: Dir? = null,
)

/**
 * Le plateau : couches statiques en cache (sol, murs), entités interpolées redessinées à chaque image
 * sans recomposition, voile de nuit percé par les lanternes. On joue en glissant le doigt (un pas par
 * case parcourue) ou en touchant une case (Kev s'y rend, ou pousse la caisse voisine).
 */
@Composable
fun BoardView(
    def: LevelDef,
    world: WorldDef,
    board: BoardSnapshot,
    overlays: BoardOverlays,
    reducedMotion: Boolean,
    fast: Boolean,
    onSwipe: (Dir) -> Unit,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scene = remember(def.id) { BoardScene(def.level, board.state) }
    scene.reducedMotion = reducedMotion || fast
    val clock = remember { mutableLongStateOf(0L) }
    val colors = remember(world.id) { WorldColors(world.palette) }
    val layerPaint = remember { Paint() }
    val latestOverlays by rememberUpdatedState(overlays)
    val swipe by rememberUpdatedState(onSwipe)
    val tap by rememberUpdatedState(onTap)
    val density = LocalDensity.current
    SceneClock(scene, board, fast, clock)
    val covered = board.state.crates.count { def.level.goal[it.pos] }
    val description = stringResource(Res.string.board_description)
    val status = pluralStringResource(Res.plurals.board_state, covered, covered, def.level.goals.size)
    BoxWithConstraints(modifier) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val g =
            remember(def.id, w, h) {
                with(density) { BoardGeometry.compute(def.level.w, def.level.h, w, h, MIN_CELL.toPx(), Dimens.boardMaxCell.toPx()) }
            }
        val brushes = remember(g, colors) { BoardBrushes(g.s, g.depth, colors, w, h) }
        val layers = remember(g, colors) { buildLayers(def.level, world.id, g, colors, density) }
        val fingertip = with(density) { Dimens.ghostHand.toPx() }
        val firstStep = with(density) { FIRST_SWIPE.toPx() }
        Spacer(
            Modifier
                .fillMaxSize()
                .testTag("plateau")
                .semantics {
                    contentDescription = description
                    stateDescription = status
                }.pointerInput(g) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var origin = down.position
                        var moved = false
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!moved) tap(g.cellAt(down.position.x, down.position.y))
                                break
                            }
                            val d = change.position - origin
                            val threshold = if (moved) g.s * NEXT_SWIPE else firstStep
                            if (max(abs(d.x), abs(d.y)) >= threshold) {
                                swipe(dirOf(d))
                                moved = true
                                origin = change.position
                                change.consume()
                            }
                        }
                    }
                }.drawBehind {
                    val now = clock.longValue
                    drawBoard(scene, g, brushes, layers, now)
                    drawNight(brushes, g, scene, layerPaint, world.nightDepth, now)
                    drawParticles(g, scene)
                    val o = latestOverlays
                    o.hint?.let { drawHint(brushes, g, scene.state.player, it.dirs, now) }
                    o.deadlock?.let { drawDeadlock(g, it, now, scene.reducedMotion) }
                    o.coach?.let { if (!scene.reducedMotion) drawGhostHand(g, scene.state.player, it, now, fingertip) }
                },
        )
        StepNodes(onSwipe)
    }
}

private fun dirOf(d: Offset): Dir =
    if (abs(d.x) > abs(d.y)) {
        if (d.x > 0) Dir.R else Dir.L
    } else {
        if (d.y > 0) Dir.D else Dir.U
    }

/**
 * Horloge de la scène. En jeu : une image à la fois pendant un mouvement, cadence réduite au repos
 * (l'eau et les lanternes vivent encore), plus rien avec les animations réduites (voir [FramePacing]).
 * En mode rapide (parcours automatisés) : aucune boucle, recalage à chaque changement.
 */
@Composable
private fun SceneClock(
    scene: BoardScene,
    board: BoardSnapshot,
    fast: Boolean,
    clock: MutableLongState,
) {
    val latest by rememberUpdatedState(board)
    if (fast) {
        LaunchedEffect(scene, board) {
            val now = clock.longValue + FAST_STEP_MS
            scene.sync(board, now)
            scene.tick(now)
            scene.tick(now + FAST_STEP_MS)
            clock.longValue = now + FAST_STEP_MS
        }
        return
    }
    LaunchedEffect(scene) {
        while (true) {
            var busy = false
            withInfiniteAnimationFrameMillis { now ->
                scene.sync(latest, now)
                scene.tick(now)
                clock.longValue = now
                busy = scene.isBusy(now)
            }
            when (val pause = FramePacing.pauseAfterFrame(busy, scene.reducedMotion)) {
                null -> {
                    val shown = latest
                    snapshotFlow { latest }.first { it != shown }
                }
                0L -> Unit
                else -> delay(pause)
            }
        }
    }
}

/** Le quai et ses habitants, de l'arrière vers l'avant (les murs d'une rangée cachent ce qui est derrière). */
private fun DrawScope.drawBoard(
    scene: BoardScene,
    g: BoardGeometry,
    b: BoardBrushes,
    layers: BoardLayers,
    now: Long,
) {
    val s = g.s
    val t = if (scene.reducedMotion) 0f else (now % AMBIENT_WRAP_MS) / 1000f
    val shake = if (now < scene.shakeUntil) sin(now * 0.12f) * s * 0.04f else 0f
    translate(g.ox + shake, g.oy) {
        drawImage(layers.floor, Offset(0f, -g.depth))
        drawGround(scene, s, b, t, now)
        for (row in 0 until scene.level.h) {
            layers.rows[row]?.let { drawImage(it, Offset(0f, row * s - g.depth)) }
            drawRow(scene, row, s, b, t, now)
        }
    }
}

/** Ce qui est posé à plat sur le quai : eau et pontons, lanternes, plaques. */
private fun DrawScope.drawGround(
    scene: BoardScene,
    s: Float,
    b: BoardBrushes,
    t: Float,
    now: Long,
) {
    val level = scene.level
    val state = scene.state
    for (cell in level.waterCells) {
        val x = level.x(cell) * s
        val y = level.y(cell) * s
        val since = scene.pontoons[cell]
        if (since != null && now >= since) drawPontoon(x, y, b, t, (now - since) / 1000f, cell) else drawWater(x, y, b, t, cell)
    }
    for (cell in level.goals) drawGoal(level.x(cell) * s, level.y(cell) * s, b, t, cell in scene.litSince)
    for (cell in level.plates) {
        drawPlate(level.x(cell) * s, level.y(cell) * s, b, state.player == cell || state.hasCrateAt(cell))
    }
}

/** Ce qui se dresse sur une rangée : vannes, caisses, puis Kev s'il s'y trouve. */
private fun DrawScope.drawRow(
    scene: BoardScene,
    row: Int,
    s: Float,
    b: BoardBrushes,
    t: Float,
    now: Long,
) {
    val level = scene.level
    val state = scene.state
    for (x in 0 until level.w) {
        val cell = row * level.w + x
        if (!level.gate[cell]) continue
        val held = state.player == cell || state.hasCrateAt(cell)
        drawGate(x * s, row * s, b, if (held) 1f else scene.gateOpen)
    }
    for (c in scene.crates.values) {
        val cy = c.tween.y(now)
        if (ceil(cy - ROW_EPS).toInt() != row) continue
        val lit = scene.litSince.containsKey(scene.restCell(c)) && c.tween.done(now)
        if (c.kind == CrateKind.BOIS) {
            drawWoodCrate(c.tween.x(now) * s, cy * s, b, lit)
        } else {
            drawIceCrate(c.tween.x(now) * s, cy * s, b, lit, t)
        }
    }
    val py = scene.player.y(now)
    if (ceil(py + PLAYER_BIAS - ROW_EPS).toInt() != row) return
    val pushT = ((scene.pushUntil - now).toFloat() / BoardScene.PUSH_MS).coerceIn(0f, 1f)
    val cheerAge = if (scene.cheerAt == BoardScene.NEVER) -1f else (now - scene.cheerAt).toFloat() / BoardScene.CHEER_MS
    val cheer = if (cheerAge > 0f && cheerAge < 1f) cheerAge else 0f
    drawDocker(scene.player.x(now) * s, py * s, b, scene.face, t, pushT, cheer)
}

/** Quatre bandes invisibles (haut, bas, gauche, droite) : un pas par appui, pour le lecteur d'écran et les tests. */
@Composable
private fun StepNodes(onStep: (Dir) -> Unit) {
    val labels =
        mapOf(
            Dir.U to stringResource(Res.string.dir_up),
            Dir.D to stringResource(Res.string.dir_down),
            Dir.L to stringResource(Res.string.dir_left),
            Dir.R to stringResource(Res.string.dir_right),
        )
    Box(Modifier.fillMaxSize()) {
        for (d in Dir.entries) {
            val shape =
                when (d) {
                    Dir.U -> Modifier.align(Alignment.TopCenter).fillMaxWidth(BAND_SPAN).height(Dimens.touchTarget)
                    Dir.D -> Modifier.align(Alignment.BottomCenter).fillMaxWidth(BAND_SPAN).height(Dimens.touchTarget)
                    Dir.L -> Modifier.align(Alignment.CenterStart).fillMaxHeight(BAND_SPAN).width(Dimens.touchTarget)
                    Dir.R -> Modifier.align(Alignment.CenterEnd).fillMaxHeight(BAND_SPAN).width(Dimens.touchTarget)
                }
            Box(
                shape.testTag("pas-${d.code}").semantics {
                    contentDescription = labels.getValue(d)
                    role = Role.Button
                    onClick {
                        onStep(d)
                        true
                    }
                },
            )
        }
    }
}

private val MIN_CELL = Dimens.boardMinCell
private val FIRST_SWIPE = Dimens.swipeStart
private const val NEXT_SWIPE = 0.8f
private const val FAST_STEP_MS = 10_000L
private const val AMBIENT_WRAP_MS = 3_600_000L
private const val ROW_EPS = 0.001f
private const val PLAYER_BIAS = 0.01f
private const val BAND_SPAN = 0.6f
