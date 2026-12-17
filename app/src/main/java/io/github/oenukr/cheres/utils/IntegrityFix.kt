// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.utils

import io.github.oenukr.cheres.db.DatabaseAdapter

class IntegrityFix(private val db: DatabaseAdapter) {

    fun fix() {
        db.restoreSystemEntities()
        db.recalculateAccountsBalances()
        db.rebuildRunningBalances()
    }
}
