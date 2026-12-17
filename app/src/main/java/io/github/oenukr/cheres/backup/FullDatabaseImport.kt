// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.service.RecurrenceScheduler
import io.github.oenukr.cheres.utils.CurrencyCache
import io.github.oenukr.cheres.utils.IntegrityFix
import java.io.IOException

abstract class FullDatabaseImport(
    protected val context: Context,
    protected val dbAdapter: DatabaseAdapter,
) {
    protected val db: SQLiteDatabase = dbAdapter.db()

    @Throws(IOException::class)
    fun importDatabase() {
        db.beginTransaction()
        try {
            cleanDatabase()
            restoreDatabase()
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        IntegrityFix(dbAdapter).fix()
        CurrencyCache.initialize(dbAdapter)
        scheduleAll()
    }

    @Throws(IOException::class)
    protected abstract fun restoreDatabase()

    private fun cleanDatabase() {
        tablesToClean().forEach {
            db.execSQL("delete from $it")
        }
    }

    protected open fun tablesToClean(): List<String> =
        Backup.BACKUP_TABLES.asList().plus("running_balance")

    private fun scheduleAll() = RecurrenceScheduler(dbAdapter).scheduleAll(context)
}
