// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.export.dropbox

import android.app.Activity
import android.app.ProgressDialog
import android.content.Context
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.export.ImportExportAsyncTask
import io.github.oenukr.cheres.export.ImportExportException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

@Suppress("DEPRECATION")
open class DropboxListFilesTask @JvmOverloads constructor(
    context: Activity,
    dialog: ProgressDialog?,
    coroutineScope: CoroutineScope? = null,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
    private val onFilesListed: ((Array<String>) -> Unit)? = null,
) : ImportExportAsyncTask(context, dialog, coroutineScope, ioDispatcher, mainDispatcher) {

    init {
        setShowResultMessage(false)
        setListener { result ->
            @Suppress("UNCHECKED_CAST")
            val files = (result as? Array<String>)
                ?: (result as? List<String>)?.toTypedArray()
                ?: emptyArray()
            onFilesListed?.invoke(files)
        }
    }

    override suspend fun executeWork(vararg params: String?): Any? =
        listFiles(appContext)

    override suspend fun work(context: Context, db: DatabaseAdapter, vararg params: String?): Any? =
        listFiles(context)

    private suspend fun listFiles(context: Context): Array<String> =
        try {
            currentCoroutineContext().ensureActive()
            val dropbox = Dropbox(context)
            val files = dropbox.listFiles()
            files.toTypedArray()
        } catch (e: CancellationException) {
            throw e
        } catch (ignored: Exception) {
            throw ImportExportException(R.string.dropbox_error)
        }

    override fun getSuccessMessage(result: Any?): String? = null
}
