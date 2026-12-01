package dev.kevin.kevcargo.ui.components

import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.monde1
import dev.kevin.kevcargo.resources.monde2
import dev.kevin.kevcargo.resources.monde3
import dev.kevin.kevcargo.resources.monde4
import dev.kevin.kevcargo.resources.monde5
import dev.kevin.kevcargo.resources.titre
import org.jetbrains.compose.resources.DrawableResource

/** La toile peinte d'un monde (l'embauche se passe sous la toile du titre). */
fun worldArt(world: Int): DrawableResource =
    when (world) {
        1 -> Res.drawable.monde1
        2 -> Res.drawable.monde2
        3 -> Res.drawable.monde3
        4 -> Res.drawable.monde4
        5 -> Res.drawable.monde5
        else -> Res.drawable.titre
    }
