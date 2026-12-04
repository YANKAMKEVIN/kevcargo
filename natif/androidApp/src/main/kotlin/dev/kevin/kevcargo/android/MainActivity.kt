package dev.kevin.kevcargo.android

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.kevin.kevcargo.App
import dev.kevin.kevcargo.di.appModules
import dev.kevin.kevcargo.presentation.AppConfig
import dev.kevin.kit.ui.AndroidHaptics
import dev.kevin.kit.ui.AndroidSounds
import dev.kevin.kit.ui.AndroidStore
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/** Coquille Android : écran de démarrage du système, bord à bord, puis le jeu partagé. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        // Barres système transparentes à icônes claires sur tous les écrans, quel que soit le thème du téléphone :
        // le jeu est toujours de nuit, et rien ne change d'un écran à l'autre (le plateau ne saute plus).
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        startGame(applicationContext, configFrom(intent))
        setContent { App() }
    }

    companion object {
        /** Mode rapide pour les parcours automatisés (animations instantanées). */
        const val EXTRA_FAST = "rapide"

        private const val STORE = "kevcargo"

        fun configFrom(intent: Intent?): AppConfig =
            AppConfig(
                fast = intent?.getBooleanExtra(EXTRA_FAST, false) ?: false,
                version = BuildConfig.VERSION_NAME,
            )

        /** Démarre Koin une seule fois par processus (l'activité peut être recréée). */
        fun startGame(
            context: Context,
            config: AppConfig,
        ) {
            if (GlobalContext.getOrNull() != null) return
            val services =
                PlatformServices(AndroidStore(context, STORE), AndroidHaptics(context), AndroidSounds(context), edgeSwipeBack = false)
            startKoin { modules(appModules(services, config)) }
        }
    }
}
