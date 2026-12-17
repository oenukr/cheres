// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.app

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.appstate.statestore.StateStore
import io.github.oenukr.cheres.BuildConfig
import io.github.oenukr.cheres.activity.MonthlyViewViewModel
import io.github.oenukr.cheres.activity.PlannerViewModel
import io.github.oenukr.cheres.appfunctions.AppFunctionDatabase
import io.github.oenukr.cheres.appstate.AiDraftSessionKey
import io.github.oenukr.cheres.appstate.AppStateSyncController
import io.github.oenukr.cheres.bus.MainTabEventBus
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.db.DatabaseHelper
import io.github.oenukr.cheres.export.drive.GoogleDriveClient
import io.github.oenukr.cheres.http.HttpClientWrapper
import io.github.oenukr.cheres.persistance.PreferencesStore
import io.github.oenukr.cheres.rates.FreeCurrencyRateDownloader
import io.github.oenukr.cheres.rates.OpenExchangeRatesDownloader
import io.github.oenukr.cheres.rates.WebserviceXConversionRateDownloader
import io.github.oenukr.cheres.reports.reportsAppStateModule
import io.github.oenukr.cheres.transaction.FinancistoDraftSessionStore
import io.github.oenukr.cheres.transaction.FinancistoExchangeRatePort
import io.github.oenukr.cheres.transaction.FinancistoReceiptMediaPort
import io.github.oenukr.cheres.transaction.FinancistoTransactionPreferencesPort
import io.github.oenukr.cheres.transaction.FinancistoTransactionRepository
import io.github.oenukr.cheres.transaction.di.transactionModule
import io.github.oenukr.cheres.transaction.port.DraftSessionStore
import io.github.oenukr.cheres.transaction.port.ExchangeRatePort
import io.github.oenukr.cheres.transaction.port.ReceiptMediaPort
import io.github.oenukr.cheres.transaction.port.TransactionPreferencesPort
import io.github.oenukr.cheres.transaction.port.TransactionRepository
import io.github.oenukr.cheres.ui.uiAppStateModule
import io.github.oenukr.cheres.utils.Logger
import io.github.oenukr.cheres.utils.TimberLogger
import io.github.oenukr.cheres.utils.TimberTree
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.Json
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose
import timber.log.Timber
import kotlin.time.Clock as KotlinXClock

@Suppress("TopLevelPropertyNaming")
const val TRANSFORM_DISPATCHER_NAME = "transformDispatcher"

@Suppress("TopLevelPropertyNaming")
val TRANSFORM_DISPATCHER = named(TRANSFORM_DISPATCHER_NAME)

// A module with Kotlin and Java components
val storage = module {
    single<SharedPreferences> {
        androidContext().getSharedPreferences("${androidContext().packageName}_preferences", Context.MODE_PRIVATE)
    }
    single { PreferencesStore(androidContext(), get(), get()) }
}

val appEvents = module {
    singleOf(::MainTabEventBus) { bind<MainTabEventBus>() }
}

val remoteStorage = module {
    singleOf(::GoogleDriveClient) { bind<GoogleDriveClient>() }
}

val database = module {
    singleOf(::DatabaseAdapter) { bind<DatabaseAdapter>() }
    singleOf(::DatabaseHelper) { bind<DatabaseHelper>() }
    singleOf(::AppFunctionDatabaseImpl) { bind<AppFunctionDatabase>() }
}

val logger = module {
    // Add the Logger definition to the module
    singleOf(::TimberLogger) { bind<Logger>() }
}

val timeModule = module {
    single<KotlinXClock> { KotlinXClock.System }
}

val httpClient = module {
    single<HttpClientEngine> { CIO.create() } onClose { it?.close() }
    single<HttpClient> {
        HttpClient(get()) {
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                    }
                )
            }
        }
    } onClose { it?.close() }
    singleOf(::HttpClientWrapper) { bind<HttpClientWrapper>() }
}

val exchangeRates = module {
    factory<FreeCurrencyRateDownloader> {
        FreeCurrencyRateDownloader(get(), get(), get<KotlinXClock>())
    }
    factory<WebserviceXConversionRateDownloader> {
        WebserviceXConversionRateDownloader(get(), get(), get<KotlinXClock>())
    }
    factory<OpenExchangeRatesDownloader> {
        OpenExchangeRatesDownloader(get(), get(), get(), get<KotlinXClock>())
    }
}

@Suppress("InjectDispatcher")
val coroutineModule = module {
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) } onClose { it?.cancel() }
    single<CoroutineDispatcher> { Dispatchers.IO }
    single<CoroutineDispatcher>(TRANSFORM_DISPATCHER) { Dispatchers.Default }
}

val appStateModule = module {
    single { StateStore() }
    single { AppStateSyncController(androidContext(), get(), get(), get()) }
}

val viewModelModule = module {
    viewModelOf(::PlannerViewModel)
    viewModelOf(::MonthlyViewViewModel)
}

val transactionPortsModule = module {
    singleOf(::FinancistoTransactionRepository) { bind<TransactionRepository>() }
    singleOf(::FinancistoTransactionPreferencesPort) { bind<TransactionPreferencesPort>() }
    single<FinancistoDraftSessionStore> {
        val syncController: AppStateSyncController = get()
        FinancistoDraftSessionStore(
            context = androidContext(),
            stateStore = get(),
            ioDispatcher = get(),
            persistSessionState = { state -> syncController.persistKey(AiDraftSessionKey, state) },
            awaitSessionRestore = { syncController.ensureKeyRestored(AiDraftSessionKey) },
        )
    } bind DraftSessionStore::class
    singleOf(::FinancistoExchangeRatePort) { bind<ExchangeRatePort>() }
    singleOf(::FinancistoReceiptMediaPort) { bind<ReceiptMediaPort>() }
}

val modules = listOf(
    storage,
    appEvents,
    remoteStorage,
    database,
    logger,
    timeModule,
    httpClient,
    exchangeRates,
    coroutineModule,
    appStateModule,
    reportsAppStateModule,
    uiAppStateModule,
    viewModelModule,
    transactionPortsModule,
    transactionModule,
)

// Start
fun start(myApplication: Application) {
    // Start Koin with given Application instance
    startKoin {
        // Log Koin into Android logger
        androidLogger()
        // Reference Android context
        androidContext(myApplication)
        // Load modules
        modules(modules)
    }

    // Plant Timber tree only once when start Koin.
    if (BuildConfig.DEBUG) {
        Timber.plant(TimberTree())
    }
}

// Dependency holder
class DependenciesHolder : KoinComponent {
    val preferencesStore: PreferencesStore by inject()
    val mainTabEventBus: MainTabEventBus by inject()
    val googleDriveClient: GoogleDriveClient by inject()
    val ioDispatcher: CoroutineDispatcher by inject()
    val databaseAdapter: DatabaseAdapter by inject()
    val databaseHelper: DatabaseHelper by inject()
    val httpClientWrapper: HttpClientWrapper by inject()

    // Inject the logger
    val logger: Logger by inject()
    val applicationScope: CoroutineScope by inject()
    val appStateSyncController: AppStateSyncController by inject()
    val stateStore: StateStore by inject()
}
