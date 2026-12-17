// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.export.qif

import android.app.Activity
import android.app.ProgressDialog
import android.content.Context
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.export.ImportExportAsyncTask
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

@Suppress("DEPRECATION")
class QifExportTask @JvmOverloads constructor(
    context: Activity,
    dialog: ProgressDialog?,
    private val options: QifExportOptions,
    coroutineScope: CoroutineScope? = null,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
) : ImportExportAsyncTask(context, dialog, coroutineScope, ioDispatcher, mainDispatcher) {

    override suspend fun work(context: Context, db: DatabaseAdapter, vararg params: String?): Any? {
        currentCoroutineContext().ensureActive()
        val qifExport = QifExport(context, db, options)
        val backupFileName = qifExport.export()
        currentCoroutineContext().ensureActive()
        if (options.uploadToDropbox) {
            doUploadToDropbox(context, backupFileName)
        }
        return backupFileName
    }

    override fun getSuccessMessage(result: Any?): String? = result?.toString()
}
