package dev.kevin.kevcargo

import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Dépôt de progression en mémoire (les faux sont écrits à la main, sans bibliothèque de simulacres). */
class FakeProgressRepository(
    initial: Progress = Progress(),
    override val restoredFromBackup: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(initial)
    var writes = 0
        private set

    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value)
        writes++
        return true
    }

    override fun reset() {
        state.value = Progress(settings = state.value.settings)
    }
}

/** Progression où les `n` premiers quais de la nuit sont rangés. */
fun progressWithFirst(n: Int): Progress =
    Progress(
        quais =
            dev.kevin.kevcargo.domain.campaign.Levels.ALL
                .take(n)
                .associate {
                    it.id to
                        dev.kevin.kevcargo.domain.model
                            .QuaiRecord(it.optimal.size, it.optimalPushes, 3, 0)
                },
    )
