// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.export

import android.app.Activity
import android.app.ProgressDialog
import android.content.Context
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.backup.DatabaseImport
import io.github.oenukr.cheres.db.DatabaseAdapter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

@Suppress("DEPRECATION")
class BackupImportTask @JvmOverloads constructor(
    activity: Activity,
    dialog: ProgressDialog?,
    coroutineScope: CoroutineScope? = null,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
) : ImportExportAsyncTask(activity, dialog, coroutineScope, ioDispatcher, mainDispatcher) {

    override suspend fun work(context: Context, db: DatabaseAdapter, vararg params: String?): Any {
        currentCoroutineContext().ensureActive()
        val filename = params.getOrNull(0) ?: throw IllegalArgumentException("Backup file path required")
        DatabaseImport.createFromFileBackup(context, db, filename).importDatabase()
        return true
    }

    override fun getSuccessMessage(result: Any?): String =
        appContext.getString(R.string.restore_database_success)
}
