// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.service

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import io.github.oenukr.cheres.service.DailyAutoBackupScheduler.Companion.scheduleNextAutoBackup

class FinancistoScheduleAutoBackupWorkManager(
    context: Context,
    workerParams: WorkerParameters,
) : Worker(context, workerParams) {
    override fun doWork(): Result {
        scheduleNextAutoBackup(applicationContext)

        return Result.success()
    }
}
