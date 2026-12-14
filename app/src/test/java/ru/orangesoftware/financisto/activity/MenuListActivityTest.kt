// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.activity

import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.preference.PreferenceManager
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowToast
import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.db.AbstractDbTest
import ru.orangesoftware.financisto.export.drive.DriveFileInfo
import ru.orangesoftware.financisto.export.drive.GoogleDriveClient
import ru.orangesoftware.financisto.export.drive.GoogleDriveResult
import ru.orangesoftware.financisto.model.Account
import ru.orangesoftware.financisto.model.Currency
import ru.orangesoftware.financisto.service.DailyAutoBackupScheduler
import ru.orangesoftware.financisto.test.AccountBuilder
import ru.orangesoftware.financisto.test.CurrencyBuilder
import ru.orangesoftware.financisto.test.DateTime
import ru.orangesoftware.financisto.utils.CurrencyCache
import java.util.Calendar
import java.util.Date

@Suppress("DEPRECATION")
class MenuListActivityTest : AbstractDbTest() {

    private lateinit var homeCurrency: Currency
    private lateinit var account: Account

    @Before
    override fun setUp() {
        super.setUp()
        homeCurrency = CurrencyBuilder.withDb(db)
            .name("USD")
            .title("Dollar")
            .symbol("$")
            .separators("','", "'.'")
            .makeDefault()
            .create()

        account = AccountBuilder.createDefault(db, homeCurrency)
        CurrencyCache.initialize(db)
    }

    @Test
    fun activity_bindsAllMenuItemsInListView() {
        val controller = Robolectric.buildActivity(MenuListActivity_::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        val listView = activity.listView
        assertNotNull(listView)
        assertEquals(MenuListItem.entries.size, listView.count)

        controller.destroy()
    }

    @Test
    fun onListItemClick_preferencesItem_startsPreferencesActivity() {
        val controller = Robolectric.buildActivity(MenuListActivity_::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        val preferencesIndex = MenuListItem.entries.indexOf(MenuListItem.MENU_PREFERENCES)
        assertTrue(preferencesIndex >= 0)

        activity.listView.performItemClick(null, preferencesIndex, preferencesIndex.toLong())

        val shadowActivity = shadowOf(activity)
        val startedIntent = shadowActivity.nextStartedActivityForResult
        assertNotNull(startedIntent)
        assertEquals(PreferencesActivity::class.java.name, startedIntent.intent.component?.className)
        assertEquals(MenuListItem.ACTIVITY_CHANGE_PREFERENCES, startedIntent.requestCode)

        controller.destroy()
    }

    @Test
    fun onActivityResult_csvExportResult_executesExportTask() {
        val controller = Robolectric.buildActivity(MenuListActivity_::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        ru.orangesoftware.financisto.export.Export.DEFAULT_EXPORT_PATH.mkdirs()
        val intent = Intent().apply {
            putExtra("CSV_EXPORT_DECIMALS", 2)
            putExtra("CSV_EXPORT_DECIMAL_SEPARATOR", "'.'")
            putExtra("CSV_EXPORT_GROUP_SEPARATOR", "','")
            putExtra(CsvExportActivity.CSV_EXPORT_FIELD_SEPARATOR, ',')
            putExtra(CsvExportActivity.CSV_EXPORT_INCLUDE_HEADER, true)
            putExtra(CsvExportActivity.CSV_EXPORT_SPLITS, false)
            putExtra(CsvExportActivity.CSV_EXPORT_UPLOAD_TO_DROPBOX, false)
        }

        ShadowToast.reset()
        activity.onCsvExportResult(Activity.RESULT_OK, intent)

        var toastText: String? = null
        repeat(50) {
            if (toastText == null) {
                ShadowLooper.idleMainLooper()
                toastText = ShadowToast.getTextOfLatestToast()
                if (toastText == null) {
                    Thread.sleep(50)
                }
            }
        }

        assertNotNull("Expected CSV export success toast", toastText)
        assertTrue(
            "Expected toast to contain CSV success message, got: $toastText",
            requireNotNull(toastText).contains(".csv"),
        )

        controller.destroy()
    }

    @Test
    fun onChangePreferences_schedulesAutoBackup() {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putBoolean("auto_backup_enabled", true)
            .putInt("auto_backup_time", 1430)
            .commit()

        val controller = Robolectric.buildActivity(MenuListActivity_::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        val fixedNow = DateTime.date(2026, 1, 15).at(15, 0, 0, 0).asLong()
        DailyAutoBackupScheduler.nowProvider = { fixedNow }
        try {
            activity.onChangePreferences()
            ShadowLooper.idleMainLooper()
        } finally {
            DailyAutoBackupScheduler.nowProvider = { System.currentTimeMillis() }
        }

        val alarmManager = activity.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = shadowOf(alarmManager)
        val matchingAlarm = shadowAlarmManager.scheduledAlarms.firstOrNull { alarm ->
            val operation = alarm.operation ?: return@firstOrNull false
            val shadowPendingIntent = shadowOf(operation)
            val savedIntent = shadowPendingIntent.savedIntent
            shadowPendingIntent.requestCode == -100 &&
                savedIntent.action == "ru.orangesoftware.financisto.SCHEDULED_BACKUP" &&
                savedIntent.component?.className == ScheduledAlarmReceiver::class.java.name
        }
        assertNotNull(
            "Expected scheduled auto-backup alarm targeting ScheduledAlarmReceiver",
            matchingAlarm,
        )
        val triggerAtMs = requireNotNull(matchingAlarm).triggerAtMs
        assertTrue(
            "Expected triggerAtMs ($triggerAtMs) to be rolled over past fixedNow ($fixedNow)",
            triggerAtMs > fixedNow,
        )
        val calendar = Calendar.getInstance().apply {
            timeInMillis = triggerAtMs
        }
        assertEquals(14, calendar.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, calendar.get(Calendar.MINUTE))
        assertEquals(16, calendar.get(Calendar.DAY_OF_MONTH))

        controller.destroy()
    }

    @Test
    fun dropboxBackupAndRestore_viaMenuListItem_runsTasks() {
        val controller = Robolectric.buildActivity(MenuListActivity_::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        MenuListItem.DROPBOX_BACKUP.call(activity)
        ShadowLooper.idleMainLooper()

        val latestAlert = ShadowAlertDialog.getLatestAlertDialog()
        assertNotNull(latestAlert)

        MenuListItem.DROPBOX_RESTORE.call(activity)
        ShadowLooper.idleMainLooper()

        controller.destroy()
    }

    @Test
    fun doImportFromDropbox_displaysFileListDialog_andIgnoresWhenDestroyed() {
        val controller = Robolectric.buildActivity(MenuListActivity_::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        val backupFiles = arrayOf("backup_file_1.backup", "backup_file_2.backup")
        activity.doImportFromDropbox(backupFiles)
        ShadowLooper.idleMainLooper()

        val dialog = ShadowAlertDialog.getLatestAlertDialog()
        assertNotNull(dialog)
        val shadowDialog = shadowOf(dialog)
        assertEquals(activity.getString(R.string.restore_database_online_dropbox), shadowDialog.title)

        controller.destroy()
        ShadowAlertDialog.reset()
        activity.doImportFromDropbox(backupFiles)
        assertNull(ShadowAlertDialog.getLatestAlertDialog())
    }

    @Test
    fun googleDriveBackupAndRestore_invokesClientAndHandlesResults() {
        val controller = Robolectric.buildActivity(MenuListActivity_::class.java).setup()
        val activity = controller.get()
        val driveClient = mock<GoogleDriveClient>()
        val fileInfo = DriveFileInfo(null, "drive_backup.backup", Date())
        whenever(driveClient.doBackup()).thenReturn(GoogleDriveResult.BackupSuccess("drive_out.backup"))
        whenever(driveClient.listFiles()).thenReturn(GoogleDriveResult.FileList(listOf(fileInfo)))
        activity.googleDriveClient = driveClient
        activity.ioDispatcher = Dispatchers.Main.immediate
        ShadowLooper.idleMainLooper()

        try {
            ShadowToast.reset()
            activity.doGoogleDriveBackup()
            ShadowLooper.idleMainLooper()

            verify(driveClient).doBackup()
            val toast = ShadowToast.getTextOfLatestToast()
            assertNotNull(toast)
            assertTrue(requireNotNull(toast).contains("drive_out.backup"))

            activity.doGoogleDriveRestore()
            ShadowLooper.idleMainLooper()

            verify(driveClient).listFiles()
            val dialog = ShadowAlertDialog.getLatestAlertDialog()
            assertNotNull(dialog)
            assertEquals(
                activity.getString(R.string.restore_database_online_google_drive),
                shadowOf(dialog).title,
            )
        } finally {
            controller.destroy()
        }
    }

    @Test
    fun onDriveList_displaysDialogAndCallsDoRestoreOnConfirm() {
        val controller = Robolectric.buildActivity(MenuListActivity_::class.java).setup()
        val activity = controller.get()
        val driveClient = mock<GoogleDriveClient>()
        val fileInfo = DriveFileInfo(null, "drive_backup.backup", Date())
        whenever(driveClient.doRestore(fileInfo)).thenReturn(GoogleDriveResult.RestoreSuccess)
        activity.googleDriveClient = driveClient
        activity.ioDispatcher = Dispatchers.Main.immediate
        ShadowLooper.idleMainLooper()

        try {
            ShadowToast.reset()
            activity.onDriveList(listOf(fileInfo))
            ShadowLooper.idleMainLooper()

            val dialog = ShadowAlertDialog.getLatestAlertDialog()
            assertNotNull(dialog)
            val shadowDialog = shadowOf(dialog)
            assertEquals(activity.getString(R.string.restore_database_online_google_drive), shadowDialog.title)

            shadowDialog.clickOnItem(0)
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
            ShadowLooper.idleMainLooper()

            verify(driveClient).doRestore(fileInfo)
            assertEquals(activity.getString(R.string.restore_database_success), ShadowToast.getTextOfLatestToast())
        } finally {
            controller.destroy()
        }
    }

    @Test
    fun driveResultsAndConnectionHandlers_displayExpectedToasts() {
        val controller = Robolectric.buildActivity(MenuListActivity_::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        activity.handleDriveResult(GoogleDriveResult.BackupSuccess("my_backup_123.backup"))
        var toast = ShadowToast.getTextOfLatestToast()
        assertNotNull(toast)
        assertTrue(requireNotNull(toast).contains("my_backup_123.backup"))

        activity.handleDriveResult(GoogleDriveResult.RestoreSuccess)
        toast = ShadowToast.getTextOfLatestToast()
        assertNotNull(toast)
        assertEquals(activity.getString(R.string.restore_database_success), toast)

        activity.handleDriveResult(GoogleDriveResult.Error("network_timeout"))
        toast = ShadowToast.getTextOfLatestToast()
        assertNotNull(toast)
        assertTrue(requireNotNull(toast).contains("network_timeout"))

        activity.onConnectionRequest(Activity.RESULT_OK)
        toast = ShadowToast.getTextOfLatestToast()
        assertNotNull(toast)
        assertEquals(activity.getString(R.string.google_drive_connection_resolved), toast)

        controller.destroy()
    }

    @Test
    fun lifecycle_pauseAndResume_runsCleanly() {
        val controller = Robolectric.buildActivity(MenuListActivity_::class.java).setup()
        ShadowLooper.idleMainLooper()

        controller.pause()
        controller.resume()
        controller.destroy()
    }
}
