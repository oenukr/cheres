// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.app

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import ru.orangesoftware.financisto.utils.MyPreferences

class FinancistoApp : Application() {

    override fun onCreate() {
        init()
        super.onCreate()
    }

    fun init() {
        val dependencies = DependenciesHolder()
        dependencies.appStateSyncController.start()
        dependencies.preferencesStore.seedFromLegacyIfNeeded()
    }

    override fun attachBaseContext(base: Context?) {
        start(this)
        super.attachBaseContext(MyPreferences.switchLocale(base))
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        MyPreferences.switchLocale(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        if (GlobalContext.getOrNull() != null) {
            DependenciesHolder().appStateSyncController.stop()
        }
        stopKoin()
    }
}
