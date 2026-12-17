// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.db

import android.content.ContentValues
import io.github.oenukr.cheres.db.DatabaseHelper.LOCATIONS_TABLE
import io.github.oenukr.cheres.orb.Plugin

class DatabaseFixPlugin : Plugin {
    override fun withContentValues(tableName: String?, values: ContentValues?) {
        if (LOCATIONS_TABLE == tableName) {
            // since there is no easy way to drop a column in SQLite
            values?.put("name", values.getAsString("title"))
        }
    }
}
