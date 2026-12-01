package dev.kevin.kevcargo.domain.repository

import dev.kevin.kevcargo.domain.model.Progress
import kotlinx.coroutines.flow.StateFlow

/** Progression du joueur, chargée au démarrage et écrite à chaque changement. */
interface ProgressRepository {
    val progress: StateFlow<Progress>

    /** Vrai si la progression vient de la copie de secours (la sauvegarde principale était abîmée). */
    val restoredFromBackup: Boolean

    /** Remplace la progression et l'écrit durablement ; renvoie faux si l'écriture a échoué. */
    fun update(transform: (Progress) -> Progress): Boolean

    /** Efface toute la progression (les réglages sont gardés). */
    fun reset()
}
