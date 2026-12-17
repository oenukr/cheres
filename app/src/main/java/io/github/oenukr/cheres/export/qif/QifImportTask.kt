// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.export.qif

import android.app.Activity
import android.app.ProgressDialog
import android.content.Context
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.app.DependenciesHolder
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.export.ImportExportAsyncTask
import io.github.oenukr.cheres.export.ImportExportException
import io.github.oenukr.cheres.utils.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

@Suppress("DEPRECATION")
class QifImportTask @JvmOverloads constructor(
    activity: Activity,
    dialog: ProgressDialog?,
    private val options: QifImportOptions,
    coroutineScope: CoroutineScope? = null,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
) : ImportExportAsyncTask(activity, dialog, coroutineScope, ioDispatcher, mainDispatcher) {

    private val logger: Logger = DependenciesHolder().logger

    @Suppress("TooGenericExceptionCaught")
    override suspend fun work(context: Context, db: DatabaseAdapter, vararg params: String?): Any? {
        return try {
            currentCoroutineContext().ensureActive()
            val qifImport = QifImport(context, db, options)
            qifImport.importDatabase()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.e(e, "Qif import error")
            throw ImportExportException(R.string.qif_import_error)
        }
    }

    override fun getSuccessMessage(result: Any?): String =
        appContext.getString(R.string.qif_import_success)
}
