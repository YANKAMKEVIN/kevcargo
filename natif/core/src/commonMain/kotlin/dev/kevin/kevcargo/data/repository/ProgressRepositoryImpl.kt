package dev.kevin.kevcargo.data.repository

import dev.kevin.kevcargo.data.save.ProgressFormat
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.repository.ProgressRepository
import dev.kevin.kit.save.KeyValueStore
import dev.kevin.kit.save.SaveSource
import dev.kevin.kit.save.VersionedSave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** Même clé que le jeu web : `kevcargo.save` (et `kevcargo.save.bak` pour la copie de secours). */
const val SAVE_KEY = "kevcargo.save"

class ProgressRepositoryImpl(
    store: KeyValueStore,
) : ProgressRepository {
    private val save = VersionedSave(store, ProgressFormat, SAVE_KEY)
    private val loaded = save.load()
    private val state = MutableStateFlow(loaded.data)

    override val restoredFromBackup: Boolean = loaded.source == SaveSource.BACKUP

    override val progress: StateFlow<Progress> = state.asStateFlow()

    override fun update(transform: (Progress) -> Progress): Boolean {
        val next = state.updateAndGet { transform(it).let { p -> p.copy(writes = p.writes + 1) } }
        return save.write(next)
    }

    override fun reset() {
        val settings = state.value.settings
        save.erase()
        state.value = Progress(settings = settings)
        save.write(state.value)
    }
}
