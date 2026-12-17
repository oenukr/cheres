// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import io.github.oenukr.cheres.app.DependenciesHolder
import io.github.oenukr.cheres.service.FinancistoScheduleAllWorkManager
import io.github.oenukr.cheres.service.FinancistoScheduleAutoBackupWorkManager
import io.github.oenukr.cheres.utils.Logger

private const val PACKAGE_REPLACED = "android.intent.action.PACKAGE_REPLACED"

open class PackageReplaceReceiver : BroadcastReceiver() {

    private val logger: Logger = DependenciesHolder().logger

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        val action = intent.action
        val dataString = intent.dataString

        if (PACKAGE_REPLACED == action) {
            logger.d("Received $dataString")
            if ("package:${context.packageName}" == dataString) {
                logger.d("Re-scheduling all transactions")
                requestScheduleAll(context)
                requestScheduleAutoBackup(context)
            }
        }
    }

    protected fun requestScheduleAll(context: Context) = WorkManager.getInstance(context)
        .enqueue(OneTimeWorkRequestBuilder<FinancistoScheduleAllWorkManager>().build())

    protected fun requestScheduleAutoBackup(context: Context) = WorkManager.getInstance(context)
        .enqueue(OneTimeWorkRequestBuilder<FinancistoScheduleAutoBackupWorkManager>().build())
}
