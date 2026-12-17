// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.adapter.async

import android.database.Cursor
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.model.SmsTemplate

class SmsTemplateListSource(
    private val db: DatabaseAdapter,
    prepareCursor: Boolean,
) : CursorItemSource<SmsTemplate>() {

    @Volatile
    private var filter: String? = null

    init {
        if (prepareCursor) prepareCursor()
    }

    override fun initCursor(): Cursor =
        db.getSmsTemplatesWithFullInfo(filter)

    override fun loadItem(): SmsTemplate =
        SmsTemplate.fromListCursor(cursor)

    override fun clazz(): Class<SmsTemplate> = SmsTemplate::class.java

    override fun setConstraint(constraint: CharSequence?) {
        filter = constraint.toString()
    }
}
