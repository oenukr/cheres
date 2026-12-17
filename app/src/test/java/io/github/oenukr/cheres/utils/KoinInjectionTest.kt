// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.utils

import androidx.lifecycle.SavedStateHandle
import io.github.oenukr.cheres.activity.AboutViewModel
import io.github.oenukr.cheres.activity.PinLaunchParams
import io.github.oenukr.cheres.activity.PinViewModel
import io.github.oenukr.cheres.app.modules
import io.github.oenukr.cheres.reports.PieChartLaunchParams
import io.github.oenukr.cheres.reports.PieChartViewModel
import io.github.oenukr.cheres.reports.ReportLaunchParams
import io.github.oenukr.cheres.reports.ReportViewModel
import io.github.oenukr.cheres.transaction.model.TransactionLaunchArgs
import io.github.oenukr.cheres.transaction.mvi.TransactionViewModel
import io.github.oenukr.cheres.ui.PermissionsViewModel
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.definition
import org.koin.test.verify.injectedParameters
import org.koin.test.verify.verify

class KoinInjectionTest {

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun checkKoinModule() {
        // Verify Koin configuration
        org.koin.dsl.module { includes(modules) }.verify(
            extraTypes = listOf(android.content.Context::class),
            injections = injectedParameters(
                definition<TransactionViewModel>(TransactionLaunchArgs::class, SavedStateHandle::class),
                definition<AboutViewModel>(String::class, SavedStateHandle::class),
                definition<PinViewModel>(PinLaunchParams::class, SavedStateHandle::class),
                definition<PermissionsViewModel>(Function1::class),
                definition<ReportViewModel>(ReportLaunchParams::class, SavedStateHandle::class),
                definition<PieChartViewModel>(PieChartLaunchParams::class, SavedStateHandle::class),
            ),
        )
    }
}
