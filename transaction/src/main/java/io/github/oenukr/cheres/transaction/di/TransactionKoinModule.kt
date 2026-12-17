// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.transaction.di

import io.github.oenukr.cheres.transaction.model.TransactionLaunchArgs
import io.github.oenukr.cheres.transaction.mvi.TransactionViewModel
import io.github.oenukr.cheres.transaction.port.TransactionPorts
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlin.time.Clock

val transactionModule = module {
    single {
        TransactionPorts(
            repository = get(),
            preferencesPort = get(),
            draftSessionStore = get(),
            exchangeRatePort = get(),
            receiptMediaPort = get(),
        )
    }
    @Suppress("InjectDispatcher")
    viewModel { (args: TransactionLaunchArgs) ->
        TransactionViewModel(
            launchArgs = args,
            savedStateHandle = get(),
            ports = get(),
            ioDispatcher = getOrNull(),
            clock = getOrNull() ?: Clock.System,
            transformDispatcher = getOrNull(named("transformDispatcher")) ?: Dispatchers.Default,
        )
    }
}
