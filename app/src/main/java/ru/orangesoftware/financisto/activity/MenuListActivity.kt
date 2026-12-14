// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.activity

import android.app.AlertDialog
import android.app.ProgressDialog
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.view.View
import android.widget.ListAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GooglePlayServicesUtil
import com.google.android.gms.common.api.Status
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.adapter.SummaryEntityListAdapter
import ru.orangesoftware.financisto.app.DependenciesHolder
import ru.orangesoftware.financisto.export.csv.CsvExportOptions
import ru.orangesoftware.financisto.export.csv.CsvImportOptions
import ru.orangesoftware.financisto.export.drive.DriveFileInfo
import ru.orangesoftware.financisto.export.drive.GoogleDriveClient
import ru.orangesoftware.financisto.export.drive.GoogleDriveResult
import ru.orangesoftware.financisto.export.dropbox.DropboxBackupTask
import ru.orangesoftware.financisto.export.dropbox.DropboxListFilesTask
import ru.orangesoftware.financisto.export.dropbox.DropboxRestoreTask
import ru.orangesoftware.financisto.export.qif.QifExportOptions
import ru.orangesoftware.financisto.export.qif.QifImportOptions
import ru.orangesoftware.financisto.service.DailyAutoBackupScheduler.Companion.scheduleNextAutoBackup
import ru.orangesoftware.financisto.utils.MyPreferences
import ru.orangesoftware.financisto.utils.PinProtection
import ru.orangesoftware.financisto.utils.SummaryEntityEnum

@Suppress("TooManyFunctions", "DEPRECATION")
open class MenuListActivity : FragmentActivity() {

    internal var googleDriveClient: GoogleDriveClient = DependenciesHolder().googleDriveClient
    internal var ioDispatcher: CoroutineDispatcher = DependenciesHolder().ioDispatcher
    private var progressDialog: ProgressDialog? = null
    private val dropboxProgressDialogs: MutableList<ProgressDialog> = mutableListOf()

    private var listViewInternal: ListView? = null
    private var listAdapterInternal: ListAdapter? = null

    val listView: ListView
        get() = ensureListView()

    fun getListAdapter(): ListAdapter? = listAdapterInternal

    fun setListAdapter(adapter: ListAdapter?) {
        listAdapterInternal = adapter
        if (listViewInternal != null || findViewById<View?>(android.R.id.list) != null) {
            ensureListView().adapter = adapter
        }
    }

    private fun ensureListView(): ListView {
        var lv = listViewInternal
        if (lv == null) {
            lv = findViewById(android.R.id.list)
                ?: error("Your content must have a ListView whose id attribute is 'android.R.id.list'")
            lv.setOnItemClickListener { parent, view, position, id ->
                onListItemClick(parent as ListView, view, position, id)
            }
            findViewById<View?>(android.R.id.empty)?.let { emptyView ->
                lv.emptyView = emptyView
            }
            if (listAdapterInternal != null) {
                lv.adapter = listAdapterInternal
            }
            listViewInternal = lv
        }
        return lv
    }

    override fun onContentChanged() {
        super.onContentChanged()
        ensureListView()
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(MyPreferences.switchLocale(base))
    }

    open fun init() {
        val items = MenuListItem.entries.toTypedArray<SummaryEntityEnum>()
        setListAdapter(SummaryEntityListAdapter(this, items))
    }

    protected open fun onListItemClick(l: ListView, v: View?, position: Int, id: Long) {
        MenuListItem.entries[position].call(this)
    }

    open fun onCsvExportResult(resultCode: Int, data: Intent?) {
        if (resultCode == RESULT_OK && data != null) {
            val options = CsvExportOptions.fromIntent(data)
            MenuListItem.doCsvExport(this, options)
        }
    }

    open fun onQifExportResult(resultCode: Int, data: Intent?) {
        if (resultCode == RESULT_OK && data != null) {
            val options = QifExportOptions.fromIntent(data)
            MenuListItem.doQifExport(this, options)
        }
    }

    open fun onCsvImportResult(resultCode: Int, data: Intent?) {
        if (resultCode == RESULT_OK && data != null) {
            val options = CsvImportOptions.fromIntent(data)
            MenuListItem.doCsvImport(this, options)
        }
    }

    open fun onQifImportResult(resultCode: Int, data: Intent?) {
        if (resultCode == RESULT_OK && data != null) {
            val options = QifImportOptions.fromIntent(data)
            MenuListItem.doQifImport(this, options)
        }
    }

    open fun onChangePreferences() {
        scheduleNextAutoBackup(this)
    }

    override fun onPause() {
        super.onPause()
        PinProtection.lock(this)
    }

    override fun onResume() {
        super.onResume()
        PinProtection.unlock(this)
    }

    override fun onDestroy() {
        dismissProgressDialog()
        dismissDropboxProgressDialogs()
        dismissDropboxSelectionDialog()
        super.onDestroy()
    }

    private fun dismissProgressDialog() {
        progressDialog?.let { dialog ->
            if (dialog.isShowing) {
                dialog.dismiss()
            }
        }
        progressDialog = null
    }

    private var dropboxSelectionDialog: AlertDialog? = null

    private fun trackDropboxDialog(dialog: ProgressDialog): ProgressDialog {
        dropboxProgressDialogs.add(dialog)
        dialog.setOnDismissListener {
            dropboxProgressDialogs.remove(dialog)
        }
        return dialog
    }

    private fun dismissDropboxProgressDialogs() {
        val dialogs = dropboxProgressDialogs.toList()
        dropboxProgressDialogs.clear()
        dialogs.forEach { dialog ->
            dialog.setOnDismissListener(null)
            if (dialog.isShowing) {
                dialog.dismiss()
            }
        }
    }

    private fun dismissDropboxSelectionDialog() {
        dropboxSelectionDialog?.let { dialog ->
            if (dialog.isShowing) {
                dialog.dismiss()
            }
        }
        dropboxSelectionDialog = null
    }

    // google drive

    private fun runDriveOperation(operation: () -> GoogleDriveResult) {
        lifecycleScope.launch {
            val result = withContext(ioDispatcher) {
                ensureActive()
                operation()
            }
            if (!isFinishing && !isDestroyed) {
                handleDriveResult(result)
            }
        }
    }

    internal fun handleDriveResult(result: GoogleDriveResult) {
        when (result) {
            is GoogleDriveResult.FileList -> onDriveList(result.files)
            is GoogleDriveResult.ConnectionFailed -> onDriveConnectionFailed(result.connectionResult)
            is GoogleDriveResult.BackupFailure -> onDriveBackupFailed(result.status)
            is GoogleDriveResult.BackupSuccess -> onDriveBackupSuccess(result.fileName)
            is GoogleDriveResult.RestoreSuccess -> onDriveRestoreSuccess()
            is GoogleDriveResult.Error -> onDriveBackupError(result.message)
        }
    }

    fun doGoogleDriveBackup() {
        progressDialog = ProgressDialog.show(this, null, getString(R.string.backup_database_gdocs_inprogress), true)
        runDriveOperation { googleDriveClient.doBackup() }
    }

    fun doGoogleDriveRestore() {
        progressDialog = ProgressDialog.show(this, null, getString(R.string.google_drive_loading_files), true)
        runDriveOperation { googleDriveClient.listFiles() }
    }

    fun onDriveList(files: List<DriveFileInfo>) {
        dismissProgressDialog()
        if (isFinishing || isDestroyed) return
        val fileNames: Array<CharSequence?> = getFileNames(files)
        var selectedDriveFile: DriveFileInfo? = null
        AlertDialog.Builder(this)
            .setTitle(R.string.restore_database_online_google_drive)
            .setPositiveButton(R.string.restore) { _, _ ->
                selectedDriveFile?.let { file ->
                    progressDialog = ProgressDialog.show(
                        this,
                        null,
                        getString(R.string.google_drive_restore_in_progress),
                        true,
                    )
                    runDriveOperation { googleDriveClient.doRestore(file) }
                }
            }
            .setSingleChoiceItems(fileNames, -1) { _, which ->
                if (which in files.indices) {
                    selectedDriveFile = files[which]
                }
            }
            .show()
    }

    private fun getFileNames(files: List<DriveFileInfo>): Array<CharSequence?> =
        Array(files.size) { i -> files[i].title }

    fun onDriveConnectionFailed(connectionResult: ConnectionResult) {
        dismissProgressDialog()
        if (connectionResult.hasResolution()) {
            try {
                connectionResult.startResolutionForResult(this, RESOLVE_CONNECTION_REQUEST_CODE)
            } catch (e: IntentSender.SendIntentException) {
                onDriveBackupError(e.message)
            }
        } else {
            GooglePlayServicesUtil.getErrorDialog(connectionResult.errorCode, this, 0)?.show()
        }
    }

    fun onDriveBackupFailed(status: Status) {
        dismissProgressDialog()
        if (status.hasResolution()) {
            try {
                status.startResolutionForResult(this, RESOLVE_CONNECTION_REQUEST_CODE)
            } catch (e: IntentSender.SendIntentException) {
                onDriveBackupError(e.message)
            }
        } else {
            GooglePlayServicesUtil.getErrorDialog(status.statusCode, this, 0)?.show()
        }
    }

    fun onDriveBackupSuccess(fileName: String) {
        dismissProgressDialog()
        Toast.makeText(
            this,
            getString(R.string.google_drive_backup_success, fileName),
            Toast.LENGTH_LONG,
        ).show()
    }

    fun onDriveRestoreSuccess() {
        dismissProgressDialog()
        Toast.makeText(this, R.string.restore_database_success, Toast.LENGTH_LONG).show()
    }

    fun onDriveBackupError(message: String?) {
        dismissProgressDialog()
        Toast.makeText(
            this,
            getString(R.string.google_drive_connection_failed, message),
            Toast.LENGTH_LONG,
        ).show()
    }

    open fun onConnectionRequest(resultCode: Int) {
        if (resultCode == RESULT_OK) {
            Toast.makeText(this, R.string.google_drive_connection_resolved, Toast.LENGTH_LONG).show()
        }
    }

    // dropbox

    fun doImportFromDropbox(backupFiles: Array<String>) {
        if (isFinishing || isDestroyed) return
        val items: Array<CharSequence?> = Array(backupFiles.size) { i -> backupFiles[i] }
        var selectedDropboxFile: String? = null
        dismissDropboxSelectionDialog()
        dropboxSelectionDialog = AlertDialog.Builder(this)
            .setTitle(R.string.restore_database_online_dropbox)
            .setPositiveButton(R.string.restore) { _, _ ->
                val file = selectedDropboxFile
                if (file != null) {
                    val d = trackDropboxDialog(
                        ProgressDialog.show(
                            this,
                            null,
                            getString(R.string.restore_database_inprogress_dropbox),
                            true,
                        ),
                    )
                    DropboxRestoreTask(this, d, file).execute()
                }
            }
            .setSingleChoiceItems(items, -1) { _, which ->
                if (which in backupFiles.indices) {
                    selectedDropboxFile = backupFiles[which]
                }
            }
            .show()
    }

    fun doDropboxBackup() {
        val d = trackDropboxDialog(
            ProgressDialog.show(this, null, getString(R.string.backup_database_dropbox_inprogress), true),
        )
        DropboxBackupTask(this, d).execute()
    }

    fun doDropboxRestore() {
        val d = trackDropboxDialog(
            ProgressDialog.show(this, null, getString(R.string.dropbox_loading_files), true),
        )
        DropboxListFilesTask(this, d, onFilesListed = ::doImportFromDropbox).execute()
    }

    companion object {
        const val RESOLVE_CONNECTION_REQUEST_CODE: Int = 1
    }
}
