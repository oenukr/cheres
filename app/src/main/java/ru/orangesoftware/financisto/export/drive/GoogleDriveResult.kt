// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.export.drive

import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.api.Status

sealed interface GoogleDriveResult {
    data class BackupSuccess(val fileName: String) : GoogleDriveResult
    data object RestoreSuccess : GoogleDriveResult
    data class FileList(val files: List<DriveFileInfo>) : GoogleDriveResult
    data class ConnectionFailed(val connectionResult: ConnectionResult) : GoogleDriveResult
    data class BackupFailure(val status: Status) : GoogleDriveResult
    data class Error(val message: String?) : GoogleDriveResult
}
