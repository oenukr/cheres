// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import io.github.oenukr.cheres.activity.RequestPermissionActivity.Constants.REQUESTED_PERMISSION
import io.github.oenukr.cheres.ui.PermissionsPreferenceContent
import io.github.oenukr.cheres.ui.PermissionsViewModel
import io.github.oenukr.cheres.utils.MyPreferences
import org.koin.androidx.viewmodel.ext.android.viewModel

class RequestPermissionActivity : ComponentActivity() {

    private val viewModel: PermissionsViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val uiState by viewModel.uiState
            PermissionsPreferenceContent(
                uiState = uiState,
                onBackupFolderSelected = viewModel::onBackupFolderSelected,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(MyPreferences.switchLocale(newBase))
    }

    object Constants {
        const val REQUESTED_PERMISSION = "requestedPermission"
    }

    companion object {

        @JvmStatic
        fun intent(context: Context) = IntentBuilder(context)
    }

    class IntentBuilder(private val context: Context) {
        val intent: Intent = Intent(context, RequestPermissionActivity::class.java)

        fun requestedPermission(requestedPermission: String): IntentBuilder {
            intent.putExtra(REQUESTED_PERMISSION, requestedPermission)
            return this
        }

        fun start() {
            context.startActivity(intent)
        }
    }
}
