package dev.kevin.kevcargo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.kevin.kevcargo.presentation.AppController
import dev.kevin.kevcargo.presentation.navigation.AppNavigator
import dev.kevin.kevcargo.presentation.navigation.GameStartGuard
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.ui.components.LocalUiFeedback
import dev.kevin.kevcargo.ui.navigation.AppNavHost
import dev.kevin.kevcargo.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevcargo.ui.theme.KevcargoTheme
import dev.kevin.kit.ui.PlatformServices
import org.koin.compose.koinInject

/** Point d'entrée Compose partagé par Android, iOS et le bureau (tests). Koin est démarré par la plateforme. */
@Composable
fun App(
    services: PlatformServices = koinInject(),
    controller: AppController = koinInject(),
    navigator: AppNavigator = koinInject(),
    guard: GameStartGuard = koinInject(),
) {
    LaunchedEffect(Unit) {
        controller.loadSounds { path -> Res.readBytes(path) }
        controller.followMusic()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { controller.onBackground(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { controller.onBackground(false) }
    KevcargoTheme {
        CompositionLocalProvider(
            LocalUiFeedback provides controller::uiTap,
            LocalEdgeSwipeBack provides services.edgeSwipeBack,
        ) {
            AppNavHost(navigator, guard)
        }
    }
}
