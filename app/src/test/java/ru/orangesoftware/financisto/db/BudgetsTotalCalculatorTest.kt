// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.db

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import ru.orangesoftware.financisto.model.Account
import ru.orangesoftware.financisto.model.Budget
import ru.orangesoftware.financisto.model.Category
import ru.orangesoftware.financisto.model.Currency
import ru.orangesoftware.financisto.model.Project
import ru.orangesoftware.financisto.rates.ExchangeRateProvider
import ru.orangesoftware.financisto.test.AccountBuilder
import ru.orangesoftware.financisto.test.CategoryBuilder
import ru.orangesoftware.financisto.test.CurrencyBuilder
import ru.orangesoftware.financisto.test.DateTime
import ru.orangesoftware.financisto.test.RateBuilder
import ru.orangesoftware.financisto.test.TransactionBuilder
import ru.orangesoftware.financisto.utils.Logger
import kotlin.coroutines.CoroutineContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class BudgetsTotalCalculatorTest : AbstractDbTest() {

    private lateinit var homeCurrency: Currency
    private lateinit var foreignCurrency: Currency
    private lateinit var homeAccount: Account
    private lateinit var foreignAccount: Account
    private lateinit var categoriesMap: Map<String, Category>
    private lateinit var project1: Project
    private lateinit var project2: Project

    @Before
    override fun setUp() {
        super.setUp()
        homeCurrency = CurrencyBuilder.withDb(db)
            .name("USD")
            .title("US Dollar")
            .symbol("$")
            .makeDefault()
            .create()
        foreignCurrency = CurrencyBuilder.withDb(db)
            .name("EUR")
            .title("Euro")
            .symbol("€")
            .create()
        homeAccount = AccountBuilder.createDefault(db, homeCurrency)
        foreignAccount = AccountBuilder.createDefault(db, foreignCurrency)
        categoriesMap = CategoryBuilder.createDefaultHierarchy(db)

        project1 = Project().apply {
            title = "P1"
            isActive = true
        }
        db.saveOrUpdate(project1)

        project2 = Project().apply {
            title = "P2"
            isActive = true
        }
        db.saveOrUpdate(project2)
    }

    @Test
    fun updateBudgets_populatesSpentAndLabelsWithoutDispatcher() = runBlocking {
        val catA = requireNotNull(categoriesMap["A"])
        val budget = createBudget(
            currency = homeCurrency,
            amount = 1000L,
            categories = catA.id.toString(),
            projects = project1.id.toString(),
        )

        TransactionBuilder.withDb(db)
            .account(homeAccount)
            .dateTime(DateTime.date(2011, 4, 10).atNoon())
            .amount(-250L)
            .category(catA)
            .project(project1.title)
            .create()

        val calculator = BudgetsTotalCalculator(db, listOf(budget))
        calculator.updateBudgets()

        assertTrue(budget.updated)
        assertEquals(-250L, budget.spent)
        assertEquals("A", budget.categoriesText)
        assertEquals("P1", budget.projectsText)
    }

    @Test
    fun updateBudgets_populatesSpentAndLabelsOnProvidedMainDispatcher() = runBlocking {
        val catA = requireNotNull(categoriesMap["A"])
        val catB = requireNotNull(categoriesMap["B"])
        val budget = createBudget(
            currency = homeCurrency,
            amount = 2000L,
            categories = "${catA.id},${catB.id}",
            projects = "${project1.id},${project2.id}",
        )

        var mainDispatcherCalls = 0
        val trackingDispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                mainDispatcherCalls++
                assertFalse(budget.updated)
                assertEquals(0L, budget.spent)
                assertEquals("", budget.categoriesText)
                assertEquals("", budget.projectsText)
                block.run()
                assertTrue(budget.updated)
                assertEquals(-400L, budget.spent)
                assertEquals("A,B", budget.categoriesText)
                assertEquals("P1,P2", budget.projectsText)
            }
        }

        TransactionBuilder.withDb(db)
            .account(homeAccount)
            .dateTime(DateTime.date(2011, 4, 15).atNoon())
            .amount(-400L)
            .category(catA)
            .create()

        val calculator = BudgetsTotalCalculator(db, listOf(budget))
        calculator.updateBudgets(trackingDispatcher)

        assertEquals(1, mainDispatcherCalls)
        assertTrue(budget.updated)
        assertEquals(-400L, budget.spent)
        assertEquals("A,B", budget.categoriesText)
        assertEquals("P1,P2", budget.projectsText)
    }

    @Test
    fun updateBudgets_whenNoCategoriesOrProjects_setsNullLabels() = runBlocking {
        val budget = createBudget(
            currency = homeCurrency,
            amount = 500L,
            categories = "",
            projects = "",
        )

        val calculator = BudgetsTotalCalculator(db, listOf(budget))
        calculator.updateBudgets()

        assertTrue(budget.updated)
        assertNull(budget.categoriesText)
        assertNull(budget.projectsText)
    }

    @Test
    fun updateBudgets_whenCancelled_throwsCancellationException() = runBlocking {
        val catA = requireNotNull(categoriesMap["A"])
        val budget1 = createBudget(
            currency = homeCurrency,
            amount = 1000L,
            categories = catA.id.toString(),
            projects = null,
        )
        val budget2 = createBudget(
            currency = homeCurrency,
            amount = 2000L,
            categories = catA.id.toString(),
            projects = null,
        )
        val job = Job()
        val cancellingDb = object : DatabaseAdapter(context) {
            override fun getCategoriesList(includeNoCategory: Boolean): List<Category> =
                db.getCategoriesList(includeNoCategory)

            override fun getAllProjectsList(includeNoProject: Boolean): ArrayList<Project> =
                db.getAllProjectsList(includeNoProject)

            override fun fetchBudgetBalance(
                categories: Map<Long, Category>?,
                projects: Map<Long, Project>?,
                b: Budget?,
            ): Long {
                val balance = db.fetchBudgetBalance(categories, projects, b)
                if (b === budget1) {
                    job.cancel()
                }
                return balance
            }
        }
        val calculator = BudgetsTotalCalculator(cancellingDb, listOf(budget1, budget2))

        try {
            withContext(job + Dispatchers.Unconfined) {
                calculator.updateBudgets()
            }
            fail("Expected CancellationException to be thrown")
        } catch (expected: CancellationException) {
            assertTrue(budget1.updated)
            assertFalse(budget2.updated)
        }
    }

    @Test
    fun calculateTotals_aggregatesBudgetsByCurrency() = runBlocking {
        val catA = requireNotNull(categoriesMap["A"])
        val b1 = createBudget(currency = homeCurrency, amount = 1000L, categories = catA.id.toString(), projects = null)
        val b2 = createBudget(currency = homeCurrency, amount = 500L, categories = catA.id.toString(), projects = null)
        val b3 = createBudget(
            currency = foreignCurrency,
            amount = 800L,
            categories = catA.id.toString(),
            projects = null
        )

        b1.spent = -300L
        b2.spent = -100L
        b3.spent = -200L

        val calculator = BudgetsTotalCalculator(db, listOf(b1, b2, b3))
        val totals = calculator.calculateTotals().associateBy { it.currency.id }

        assertEquals(2, totals.size)
        val usdTotal = requireNotNull(totals[homeCurrency.id])
        assertEquals(-400L, usdTotal.amount)
        assertEquals(1100L, usdTotal.balance)

        val eurTotal = requireNotNull(totals[foreignCurrency.id])
        assertEquals(-200L, eurTotal.amount)
        assertEquals(600L, eurTotal.balance)
    }

    @Test
    fun calculateTotalInHomeCurrency_convertsUsingLatestRates() {
        RateBuilder.withDb(db)
            .from(foreignCurrency)
            .to(homeCurrency)
            .at(DateTime.date(2011, 4, 1))
            .rate(2.0f)
            .create()

        val catA = requireNotNull(categoriesMap["A"])
        val bHome = createBudget(
            currency = homeCurrency,
            amount = 1000L,
            categories = catA.id.toString(),
            projects = null
        )
        val bForeign = createBudget(
            currency = foreignCurrency,
            amount = 500L,
            categories = catA.id.toString(),
            projects = null
        )
        bHome.spent = -200L
        bForeign.spent = -100L

        val calculator = BudgetsTotalCalculator(db, listOf(bHome, bForeign))
        val homeTotal = calculator.calculateTotalInHomeCurrency()

        assertFalse(homeTotal.isError)
        assertEquals(homeCurrency.id, homeTotal.currency.id)
        // amount = -200 + (2.0 * -100) = -400
        assertEquals(-400L, homeTotal.amount)
        // balance = (1000 - 200) + 2.0 * (500 - 100) = 800 + 800 = 1600
        assertEquals(1600L, homeTotal.balance)
    }

    @Test
    fun calculateTotalInHomeCurrency_whenRateMissing_returnsTotalWithError() {
        val catA = requireNotNull(categoriesMap["A"])
        val bForeign = createBudget(
            currency = foreignCurrency,
            amount = 500L,
            categories = catA.id.toString(),
            projects = null
        )
        bForeign.spent = -100L

        val calculator = BudgetsTotalCalculator(db, listOf(bForeign))
        val homeTotal = calculator.calculateTotalInHomeCurrency()

        assertTrue(homeTotal.isError)
        assertNotNull(homeTotal.error)
        assertEquals(foreignCurrency.id, homeTotal.error?.currency?.id)
    }

    @Test
    fun updateBudgets_logsElapsedDurationFromTimeSource() = runBlocking {
        val catA = requireNotNull(categoriesMap["A"])
        val budget = createBudget(
            currency = homeCurrency,
            amount = 1000L,
            categories = catA.id.toString(),
            projects = null,
        )
        val timeSource = TestTimeSource()
        val logger = RecordingLogger()
        val timedDb = object : DatabaseAdapter(context) {
            override fun getCategoriesList(includeNoCategory: Boolean): List<Category> =
                db.getCategoriesList(includeNoCategory)

            override fun getAllProjectsList(includeNoProject: Boolean): ArrayList<Project> =
                db.getAllProjectsList(includeNoProject)

            override fun fetchBudgetBalance(
                categories: Map<Long, Category>?,
                projects: Map<Long, Project>?,
                b: Budget?,
            ): Long {
                timeSource += 37.milliseconds
                return db.fetchBudgetBalance(categories, projects, b)
            }
        }

        val calculator = BudgetsTotalCalculator(timedDb, listOf(budget), timeSource, logger)
        calculator.updateBudgets()

        assertEquals(listOf("BUDGET UPDATE" to listOf<Any?>("37ms")), logger.debugLogs)
    }

    @Test
    fun updateBudgets_whenCancelled_stillLogsElapsedDuration() = runBlocking {
        val catA = requireNotNull(categoriesMap["A"])
        val budget1 = createBudget(
            currency = homeCurrency,
            amount = 1000L,
            categories = catA.id.toString(),
            projects = null,
        )
        val budget2 = createBudget(
            currency = homeCurrency,
            amount = 2000L,
            categories = catA.id.toString(),
            projects = null,
        )
        val job = Job()
        val timeSource = TestTimeSource()
        val logger = RecordingLogger()
        val cancellingDb = object : DatabaseAdapter(context) {
            override fun getCategoriesList(includeNoCategory: Boolean): List<Category> =
                db.getCategoriesList(includeNoCategory)

            override fun getAllProjectsList(includeNoProject: Boolean): ArrayList<Project> =
                db.getAllProjectsList(includeNoProject)

            override fun fetchBudgetBalance(
                categories: Map<Long, Category>?,
                projects: Map<Long, Project>?,
                b: Budget?,
            ): Long {
                val balance = db.fetchBudgetBalance(categories, projects, b)
                if (b === budget1) {
                    timeSource += 19.milliseconds
                    job.cancel()
                }
                return balance
            }
        }
        val calculator = BudgetsTotalCalculator(cancellingDb, listOf(budget1, budget2), timeSource, logger)

        try {
            withContext(job + Dispatchers.Unconfined) {
                calculator.updateBudgets()
            }
            fail("Expected CancellationException to be thrown")
        } catch (expected: CancellationException) {
            assertEquals(listOf("BUDGET UPDATE" to listOf<Any?>("19ms")), logger.debugLogs)
        }
    }

    @Test
    fun calculateTotalInHomeCurrency_logsElapsedDurationFromTimeSource() {
        RateBuilder.withDb(db)
            .from(foreignCurrency)
            .to(homeCurrency)
            .at(DateTime.date(2011, 4, 1))
            .rate(2.0f)
            .create()

        val catA = requireNotNull(categoriesMap["A"])
        val bHome = createBudget(
            currency = homeCurrency,
            amount = 1000L,
            categories = catA.id.toString(),
            projects = null,
        )
        val bForeign = createBudget(
            currency = foreignCurrency,
            amount = 500L,
            categories = catA.id.toString(),
            projects = null,
        )
        bHome.spent = -200L
        bForeign.spent = -100L

        val timeSource = TestTimeSource()
        val logger = RecordingLogger()
        val timedDb = object : DatabaseAdapter(context) {
            override fun getLatestRates(): ExchangeRateProvider {
                timeSource += 25.milliseconds
                return db.latestRates
            }

            override fun getHomeCurrency(): Currency = db.homeCurrency
        }

        val calculator = BudgetsTotalCalculator(timedDb, listOf(bHome, bForeign), timeSource, logger)
        val homeTotal = calculator.calculateTotalInHomeCurrency()

        assertFalse(homeTotal.isError)
        assertEquals(-400L, homeTotal.amount)
        assertEquals(1600L, homeTotal.balance)
        assertEquals(listOf("BUDGET TOTALS" to listOf<Any?>("25ms")), logger.debugLogs)
    }

    @Test
    fun calculateTotalInHomeCurrency_whenRateMissing_stillLogsElapsedDuration() {
        val catA = requireNotNull(categoriesMap["A"])
        val bForeign = createBudget(
            currency = foreignCurrency,
            amount = 500L,
            categories = catA.id.toString(),
            projects = null,
        )
        bForeign.spent = -100L

        val timeSource = TestTimeSource()
        val logger = RecordingLogger()
        val timedDb = object : DatabaseAdapter(context) {
            override fun getLatestRates(): ExchangeRateProvider {
                timeSource += 14.milliseconds
                return db.latestRates
            }

            override fun getHomeCurrency(): Currency = db.homeCurrency
        }

        val calculator = BudgetsTotalCalculator(timedDb, listOf(bForeign), timeSource, logger)
        val homeTotal = calculator.calculateTotalInHomeCurrency()

        assertTrue(homeTotal.isError)
        assertEquals(listOf("BUDGET TOTALS" to listOf<Any?>("14ms")), logger.debugLogs)
    }

    private class RecordingLogger : Logger {
        val debugLogs = mutableListOf<Pair<String?, List<Any?>>>()

        override fun e(message: String?, vararg args: Any?) = Unit

        override fun e(t: Throwable?, message: String?, vararg args: Any?) = Unit

        override fun d(message: String?, vararg args: Any?) {
            debugLogs.add(message to args.toList())
        }

        override fun i(message: String?, vararg args: Any?) = Unit

        override fun i(t: Throwable?, message: String?, vararg args: Any?) = Unit

        override fun w(message: String?, vararg args: Any?) = Unit

        override fun w(t: Throwable?, message: String?, vararg args: Any?) = Unit
    }

    private fun createBudget(
        currency: Currency,
        amount: Long,
        categories: String?,
        projects: String?,
    ): Budget {
        val budget = Budget().apply {
            this.currency = currency
            this.amount = amount
            this.categories = categories
            this.projects = projects
            this.expanded = true
            this.includeSubcategories = true
            this.startDate = DateTime.date(2011, 4, 1).atMidnight().asLong()
            this.endDate = DateTime.date(2011, 4, 30).at(23, 59, 59, 999).asLong()
        }
        db.saveOrUpdate(budget)
        return budget
    }
}
