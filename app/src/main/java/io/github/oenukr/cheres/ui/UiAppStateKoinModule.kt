// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.ui

import android.net.Uri
import io.github.oenukr.cheres.activity.AboutViewModel
import io.github.oenukr.cheres.activity.PinLaunchParams
import io.github.oenukr.cheres.activity.PinViewModel
import io.github.oenukr.cheres.app.TRANSFORM_DISPATCHER
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val uiAppStateModule = module {
    viewModel { (appVersion: String) ->
        AboutViewModel(
            savedStateHandle = get(),
            appVersion = appVersion,
            transformDispatcher = get(TRANSFORM_DISPATCHER),
        )
    }
    viewModel { (launchParams: PinLaunchParams) ->
        PinViewModel(
            savedStateHandle = get(),
            launchParams = launchParams,
            preferences = get(),
            transformDispatcher = get(TRANSFORM_DISPATCHER),
            cryptoDispatcher = get(TRANSFORM_DISPATCHER),
        )
    }
    viewModel {
        val appContext = androidContext()
        val hasPersistedUriPermission: (Uri) -> Boolean = { uri ->
            appContext.contentResolver.persistedUriPermissions.any { it.uri == uri }
        }
        PermissionsViewModel(
            preferencesStore = get(),
            hasPersistedUriPermission = hasPersistedUriPermission,
            ioDispatcher = get(),
            transformDispatcher = get(TRANSFORM_DISPATCHER),
            applicationScope = get(),
        )
    }
}
