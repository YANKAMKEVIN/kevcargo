package dev.kevin.kevcargo.di

import dev.kevin.kevcargo.data.repository.ProgressRepositoryImpl
import dev.kevin.kevcargo.domain.progress.DayClock
import dev.kevin.kevcargo.domain.repository.ProgressRepository
import dev.kevin.kevcargo.domain.usecase.GetHintUseCase
import dev.kevin.kevcargo.domain.usecase.LightLanternUseCase
import dev.kevin.kevcargo.domain.usecase.MarkCargosSeenUseCase
import dev.kevin.kevcargo.domain.usecase.MarkEndingSeenUseCase
import dev.kevin.kevcargo.domain.usecase.MarkIntroSeenUseCase
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.domain.usecase.OpenLevelUseCase
import dev.kevin.kevcargo.domain.usecase.RecordWinUseCase
import dev.kevin.kevcargo.domain.usecase.ResetProgressUseCase
import dev.kevin.kevcargo.domain.usecase.SaveSessionUseCase
import dev.kevin.kevcargo.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevcargo.presentation.AppConfig
import dev.kevin.kevcargo.presentation.AppController
import dev.kevin.kevcargo.presentation.ending.EndingViewModel
import dev.kevin.kevcargo.presentation.feedback.GameFeedback
import dev.kevin.kevcargo.presentation.game.GameDeps
import dev.kevin.kevcargo.presentation.game.GameUseCases
import dev.kevin.kevcargo.presentation.game.GameViewModel
import dev.kevin.kevcargo.presentation.navigation.AppNavigator
import dev.kevin.kevcargo.presentation.navigation.GameStartGuard
import dev.kevin.kevcargo.presentation.port.PortViewModel
import dev.kevin.kevcargo.presentation.quais.QuaisViewModel
import dev.kevin.kevcargo.presentation.settings.SettingsViewModel
import dev.kevin.kevcargo.presentation.title.TitleDeps
import dev.kevin.kevcargo.presentation.title.TitleViewModel
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Services du système fournis par la plateforme (stockage, vibrations, sons, date) et réglages de lancement. */
fun platformModule(
    services: PlatformServices,
    config: AppConfig,
    clock: DayClock,
): Module =
    module {
        single { services }
        single { services.store }
        single { services.haptics }
        single { services.sounds }
        single { config }
        single { clock }
    }

val dataModule: Module =
    module {
        single<ProgressRepository> { ProgressRepositoryImpl(get()) }
    }

val domainModule: Module =
    module {
        factory { ObserveProgressUseCase(get()) }
        factory { OpenLevelUseCase(get()) }
        factory { SaveSessionUseCase(get()) }
        factory { RecordWinUseCase(get(), get()) }
        factory { UpdateSettingsUseCase(get()) }
        factory { MarkIntroSeenUseCase(get()) }
        factory { MarkEndingSeenUseCase(get()) }
        factory { MarkCargosSeenUseCase(get()) }
        factory { LightLanternUseCase(get(), get()) }
        factory { ResetProgressUseCase(get()) }
        factory { GetHintUseCase() }
    }

val presentationModule: Module =
    module {
        single { AppNavigator() }
        single { GameStartGuard(get(), get()) }
        single {
            val progress = get<ObserveProgressUseCase>()
            GameFeedback(get(), get()) { progress().value.settings }
        }
        single { AppController(get(), get(), get()) }
        factory { TitleDeps(get(), get(), get(), get(), get(), get(), get()) }
        factory { GameUseCases(get(), get(), get(), get(), get(), get(), get()) }
        factory { GameDeps(get(), get(), get(), get()) }
        viewModel { TitleViewModel(get()) }
        viewModel { PortViewModel(get(), get()) }
        viewModel { (world: Int) -> QuaisViewModel(world, get(), get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }
        viewModel { EndingViewModel(get(), get(), get()) }
        viewModel { (levelId: String) -> GameViewModel(levelId, get()) }
    }

/** Tous les modules de l'appli. */
fun appModules(
    services: PlatformServices,
    config: AppConfig,
    clock: DayClock = DayClock { currentEpochDay() },
): List<Module> = listOf(platformModule(services, config, clock), dataModule, domainModule, presentationModule)
