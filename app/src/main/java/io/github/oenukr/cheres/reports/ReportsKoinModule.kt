// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.reports

import android.content.Context
import io.github.oenukr.cheres.app.TRANSFORM_DISPATCHER
import kotlinx.coroutines.CoroutineDispatcher
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val reportsAppStateModule = module {
    viewModel { (params: ReportLaunchParams) ->
        ReportViewModel(
            launchParams = params,
            db = get(),
            preferences = androidContext().getSharedPreferences(
                "ReportActivity_${params.reportTypeName}_DEFAULT",
                Context.MODE_PRIVATE,
            ),
            savedStateHandle = get(),
            ioDispatcher = get<CoroutineDispatcher>(),
            transformDispatcher = get<CoroutineDispatcher>(TRANSFORM_DISPATCHER),
        )
    }

    viewModel { (params: PieChartLaunchParams) ->
        PieChartViewModel(
            launchParams = params,
            db = get(),
            preferences = androidContext().getSharedPreferences(
                "ReportActivity_${params.reportTypeName}_DEFAULT",
                Context.MODE_PRIVATE,
            ),
            savedStateHandle = get(),
            ioDispatcher = get<CoroutineDispatcher>(),
            transformDispatcher = get<CoroutineDispatcher>(TRANSFORM_DISPATCHER),
        )
    }
}
