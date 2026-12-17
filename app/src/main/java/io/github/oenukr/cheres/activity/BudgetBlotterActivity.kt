// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import android.database.Cursor
import android.os.Bundle
import android.view.View
import android.widget.ListAdapter
import io.github.oenukr.cheres.adapter.TransactionsListAdapter
import io.github.oenukr.cheres.app.DependenciesHolder
import io.github.oenukr.cheres.blotter.TotalCalculationTask
import io.github.oenukr.cheres.model.Budget
import io.github.oenukr.cheres.model.Category
import io.github.oenukr.cheres.model.MyEntity
import io.github.oenukr.cheres.model.Project
import io.github.oenukr.cheres.model.Total
import io.github.oenukr.cheres.utils.Logger
import kotlin.time.measureTimedValue

class BudgetBlotterActivity : BlotterActivity() {

    private val logger: Logger = DependenciesHolder().logger

    private val categories: Map<Long, Category> by lazy {
        MyEntity.asMap(db.getCategoriesList(true))
    }
    private val projects: Map<Long, Project> by lazy {
        MyEntity.asMap(db.getActiveProjectsList(true))
    }

    override fun internalOnCreate(savedInstanceState: Bundle?) {
        super.internalOnCreate(savedInstanceState)
        bFilter?.visibility = View.GONE
    }

    override fun createCursor(): Cursor? {
        val budgetId = blotterFilter.budgetId
        return getBlotterForBudget(budgetId)
    }

    override fun createAdapter(cursor: Cursor?): ListAdapter? {
        return TransactionsListAdapter(this, db, cursor)
    }

    private fun getBlotterForBudget(budgetId: Long): Cursor? {
        val b = db.load(Budget::class.java, budgetId) ?: return null
        val where = Budget.createWhere(b, categories, projects)
        return db.getBlotterWithSplits(where)
    }

    public override fun createTotalCalculationTask(): TotalCalculationTask {
        return object : TotalCalculationTask(this, totalText) {
            @Suppress("TooGenericExceptionCaught")
            override fun getTotalInHomeCurrency(): Total {
                return try {
                    val (total, duration) = measureTimedValue {
                        val budgetId = blotterFilter.budgetId
                        val b = db.load(Budget::class.java, budgetId)
                        val total = Total(b.budgetCurrency)
                        total.balance = db.fetchBudgetBalance(categories, projects, b)
                        total
                    }
                    logger.d("${duration.inWholeMilliseconds}ms")
                    total
                } catch (ex: Exception) {
                    logger.e(ex, "Unexpected error")
                    Total.ZERO
                }
            }

            override fun getTotals(): Array<Total> = emptyArray()
        }
    }
}
