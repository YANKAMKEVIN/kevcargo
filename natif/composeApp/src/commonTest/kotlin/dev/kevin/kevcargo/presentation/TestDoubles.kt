package dev.kevin.kevcargo.presentation

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.model.QuaiRecord
import dev.kevin.kevcargo.domain.repository.ProgressRepository
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.presentation.feedback.GameFeedback
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** Dépôt de progression en mémoire (faux écrit à la main). */
class FakeProgressRepository(
    initial: Progress = Progress(),
) : ProgressRepository {
    private val state = MutableStateFlow(initial)
    var resets = 0

    override val progress: StateFlow<Progress> = state
    override val restoredFromBackup: Boolean = false

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.update(transform)
        return true
    }

    override fun reset() {
        resets++
        state.value = Progress()
    }
}

/** Progression où les `n` premiers quais de la nuit sont rangés, trois étoiles chacun. */
fun progressWithFirst(n: Int): Progress =
    Progress(quais = Levels.ALL.take(n).associate { it.id to QuaiRecord(it.optimal.size, it.optimalPushes, 3, 0) })

class RecordingSounds : SoundPlayer {
    val played = mutableListOf<String>()
    val loaded = mutableMapOf<String, ByteArray>()
    var looping: Pair<String, Float>? = null
    var suspended = false

    override suspend fun load(sounds: Map<String, ByteArray>) {
        loaded += sounds
    }

    override fun play(
        name: String,
        volume: Float,
    ) {
        played += name
    }

    override fun loop(
        name: String,
        volume: Float,
    ) {
        looping = name to volume
    }

    override fun stopLoop() {
        looping = null
    }

    override fun suspendAll(suspended: Boolean) {
        this.suspended = suspended
    }
}

class RecordingHaptics : Haptics {
    val calls = mutableListOf<String>()

    override fun tick() {
        calls += "tick"
    }

    override fun click() {
        calls += "click"
    }

    override fun thud(strength: Float) {
        calls += "thud"
    }

    override fun success() {
        calls += "success"
    }

    override fun failure() {
        calls += "failure"
    }
}

fun feedbackFor(
    repo: ProgressRepository,
    sounds: RecordingSounds = RecordingSounds(),
    haptics: RecordingHaptics = RecordingHaptics(),
): GameFeedback {
    val observe = ObserveProgressUseCase(repo)
    return GameFeedback(sounds, haptics) { observe().value.settings }
}

/** Exécute un test avec un fil principal de test (les ViewModels lancent leurs tâches sur Dispatchers.Main). */
@OptIn(ExperimentalCoroutinesApi::class)
fun withMain(block: () -> Unit) {
    Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
        block()
    } finally {
        Dispatchers.resetMain()
    }
}
