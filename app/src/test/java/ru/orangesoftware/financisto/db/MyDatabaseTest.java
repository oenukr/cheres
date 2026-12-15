// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.widget.Button;

import org.junit.Assert;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.shadows.ShadowToast;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import ru.orangesoftware.financisto.R;
import ru.orangesoftware.financisto.activity.BudgetActivity;
import ru.orangesoftware.financisto.model.Account;
import ru.orangesoftware.financisto.model.Budget;
import ru.orangesoftware.financisto.model.Category;
import ru.orangesoftware.financisto.model.Payee;
import ru.orangesoftware.financisto.model.Project;
import ru.orangesoftware.financisto.model.Transaction;
import ru.orangesoftware.financisto.model.TransactionInfo;
import ru.orangesoftware.financisto.model.TransactionStatus;
import ru.orangesoftware.financisto.test.AccountBuilder;
import ru.orangesoftware.financisto.test.CategoryBuilder;
import ru.orangesoftware.financisto.test.ProjectBuilder;
import ru.orangesoftware.financisto.test.TransactionBuilder;
import ru.orangesoftware.orb.Query;

public class MyDatabaseTest extends AbstractDbTest {

    Account a1;
    Map<String, Category> categoriesMap;

    @Override
    public void setUp() throws Exception {
        super.setUp();
        a1 = AccountBuilder.createDefault(db);
        categoriesMap = CategoryBuilder.createDefaultHierarchy(db);
    }

    @Test
    public void entity_filtering() {
        ProjectBuilder.withDb(db).title("1 first").setActive().create();
        ProjectBuilder.withDb(db).title("2proj2").create();
        ProjectBuilder.withDb(db).title("3proj3").setActive().create();
        ProjectBuilder.withDb(db).title("4forth").setActive().create();

        List<Project> res = Query.readEntityList(db.queryEntities(Project.class, null, false, true), Project.class);
        Assert.assertEquals(3, res.size());

        res = Query.readEntityList(db.getAllEntities(Project.class), Project.class);
        Assert.assertEquals(4, res.size());

        res = Query.readEntityList(db.queryEntities(Project.class, null, true, true), Project.class);
        Assert.assertEquals(4, res.size());
        Assert.assertEquals("1 first", res.get(0).title);
        Assert.assertEquals("3proj3", res.get(1).title);
        Assert.assertEquals("4forth", res.get(2).title);
        Assert.assertEquals(Project.noProject().title, res.get(3).title);

        res = Query.readEntityList(db.queryEntities(Project.class, "proj", true, false), Project.class);
        Assert.assertEquals(3, res.size());
        Assert.assertEquals("2proj2", res.get(0).title);
        Assert.assertEquals("3proj3", res.get(1).title);
        Assert.assertEquals(Project.noProject().title, res.get(2).title);

        res = Query.readEntityList(db.queryEntities(Project.class, "proj", false, false), Project.class);
        Assert.assertEquals(2, res.size());
        Assert.assertEquals("2proj2", res.get(0).title);
        Assert.assertEquals("3proj3", res.get(1).title);

        res = Query.readEntityList(db.queryEntities(Project.class, "Proj", false, true), Project.class);
        Assert.assertEquals(1, res.size());
        Assert.assertEquals("3proj3", res.get(0).title);

        res = Query.readEntityList(db.queryEntities(Project.class, "o h", false, true), Project.class);
        Assert.assertEquals(1, res.size());
        Assert.assertEquals("4forth", res.get(0).title);
    }

    @Test
    public void payee_sort_order() { // currently we ignore sort_order column
        findOrInsertPayee("Payee1");
        findOrInsertPayee("Payee2");
        List<Payee> payees = db.getAllPayeeList();

        assertEquals("Sort order must be incremented for p1!", 1, payees.get(0).sortOrder);
        assertEquals("Sort order must be incremented for p2!", 2, payees.get(1).sortOrder);

        Payee p3 = findOrInsertPayee("Payee3");
        Payee p4 = findOrInsertPayee("Payee4");

        p3.sortOrder = 4;
        p4.sortOrder = 3;

        db.saveOrUpdate(p3);
        db.saveOrUpdate(p4);

        payees = db.getAllPayeeList();

        assertEquals("sort order mismatch:", "Payee4", payees.get(3).title);
        assertEquals("sort order mismatch:", "Payee3", payees.get(2).title);
    }

    @Test
    public void should_save_payee_once() {
        // given
        String payee = "Payee1";
        // when
        Payee p1 = findOrInsertPayee(payee);
        Payee p2 = findOrInsertPayee(payee);
        List<Payee> payees = db.getAllPayeeList();
        // then
        assertEquals("Ids should be the same!", p1.id, p2.id);
        assertEquals("List should be of size 1!", 1, payees.size());
        assertEquals("The first payee should be the one!", payees.get(0).title, payee);
    }

    @Test
    public void when_child_category_is_inserted_it_should_inherit_type_from_the_parent() {
        long a1Id = db.insertOrUpdate(createIncomeCategory("A1"), new ArrayList<>());
        long a2Id = db.insertOrUpdate(createExpenseCategory("A2"), new ArrayList<>());
        long a11id = db.insertChildCategory(a1Id, createExpenseCategory("a11"));
        long a21id = db.insertChildCategory(a2Id, createIncomeCategory("a21"));
        Category a1 = db.getCategoryWithParent(a1Id);
        Category a2 = db.getCategoryWithParent(a2Id);
        Category a11 = db.getCategoryWithParent(a11id);
        Category a21 = db.getCategoryWithParent(a21id);
        assertTrue(a1.isIncome());
        assertTrue(a2.isExpense());
        assertTrue(a11.isIncome());
        assertTrue(a21.isExpense());
    }

    @Test
    public void when_category_moves_under_a_new_parent_it_should_inherit_its_type_from_the_new_parent() {
        long a1Id = db.insertOrUpdate(createIncomeCategory("A1"), new ArrayList<>());
        long a2Id = db.insertOrUpdate(createExpenseCategory("A2"), new ArrayList<>());
        long a11Id = db.insertChildCategory(a1Id, createExpenseCategory("a11"));
        long a111Id = db.insertChildCategory(a11Id, createExpenseCategory("a111"));
        Category a2 = db.getCategoryWithParent(a2Id);
        Category a11 = db.getCategoryWithParent(a11Id);
        assertTrue(a11.isIncome());
        a11.parent = a2;
        a11.title = "a21";
        long a21id = db.insertOrUpdate(a11, new ArrayList<>());
        Category a21 = db.getCategoryWithParent(a21id);
        Category a211 = db.getCategoryWithParent(a111Id);
        assertTrue("Category should inherit new type", a21.isExpense());
        assertTrue("Child category should inherit new type", a211.isExpense());
    }

    @Test
    public void should_set_split_status_when_inserting_new_transaction() {
        // when
        Transaction t = TransactionBuilder.withDb(db).account(a1).amount(1000)
                .withSplit(categoriesMap.get("A1"), 100)
                .withSplit(categoriesMap.get("A2"), 900)
                .withStatus(TransactionStatus.CLEARED)
                .create();
        // then
        List<Transaction> splits = db.getSplitsForTransaction(t.id);
        for (Transaction split : splits) {
            assertEquals(t.status, split.status);
        }
    }

    @Test
    public void should_update_split_status_when_changing_status_of_the_parent_transaction() {
        // given
        Transaction t = TransactionBuilder.withDb(db).account(a1).amount(1000)
                .withSplit(categoriesMap.get("A1"), 100)
                .withSplit(categoriesMap.get("A2"), 900)
                .create();
        // when
        t.status = TransactionStatus.CLEARED;
        db.insertOrUpdate(t);
        // then
        List<Transaction> splits = db.getSplitsForTransaction(t.id);
        for (Transaction split : splits) {
            assertEquals(t.status, split.status);
        }
    }

    @Test
    public void should_run_mass_operations() {
        // given
        Transaction t1 = TransactionBuilder.withDb(db).account(a1).amount(1000).create();
        Transaction t2 = TransactionBuilder.withDb(db).account(a1).amount(-2000).create();
        long[] ids = {t1.id, t2.id};

        // when
        db.clearSelectedTransactions(ids);
        // then
        for (TransactionInfo info : db.getTransactionsForAccount(a1.id)) {
            assertEquals(info.status, TransactionStatus.CLEARED);
        }

        // when
        db.reconcileSelectedTransactions(ids);
        // then
        for (TransactionInfo info : db.getTransactionsForAccount(a1.id)) {
            assertEquals(info.status, TransactionStatus.RECONCILED);
        }

        // when
        db.deleteSelectedTransactions(ids);
        // then
        assertEquals(0, db.getTransactionsForAccount(a1.id).size());
    }

    @Test
    public void insertBudget_preserves_existing_budget_when_recurrence_produces_no_periods_or_invalid_end_date() {
        Budget budget = new Budget();
        budget.title = "Groceries";
        budget.categories = "0";
        budget.projects = "0";
        budget.currencyId = a1.currency.id;
        budget.currency = a1.currency;
        budget.amount = 50000;
        budget.recur = "WEEKLY,startDate=1700000000000,period=EXACTLY_TIMES,periodParam=1,days=MON";
        long existingId = db.insertBudget(budget);
        assertTrue(existingId > 0);

        Budget invalidStopsOnDate = db.load(Budget.class, existingId);
        assertNotNull(invalidStopsOnDate);
        invalidStopsOnDate.recur = "WEEKLY,startDate=1700000000000,period=STOPS_ON_DATE";
        assertThrows(IllegalArgumentException.class, () -> db.insertBudget(invalidStopsOnDate));

        Budget emptyPeriods = db.load(Budget.class, existingId);
        assertNotNull(emptyPeriods);
        emptyPeriods.recur = "WEEKLY,startDate=1700000000000,period=EXACTLY_TIMES,periodParam=0,days=MON";
        assertThrows(IllegalArgumentException.class, () -> db.insertBudget(emptyPeriods));

        Budget preserved = db.load(Budget.class, existingId);
        assertNotNull(preserved);
        assertEquals("Groceries", preserved.title);
    }

    @Test
    public void insertBudget_and_BudgetActivity_support_pre1970_stop_dates_and_handle_invalid_recurrence() {
        long pre1970Start = -86_400_000L * 20L;
        long pre1970End = -86_400_000L * 5L;
        Budget pre1970Budget = new Budget();
        pre1970Budget.title = "Pre1970";
        pre1970Budget.categories = "0";
        pre1970Budget.projects = "0";
        pre1970Budget.currencyId = a1.currency.id;
        pre1970Budget.currency = a1.currency;
        pre1970Budget.amount = 25000;
        pre1970Budget.recur = "NO_RECUR,startDate=" + pre1970Start + ",period=STOPS_ON_DATE,periodParam=" + pre1970End;
        long existingId = db.insertBudget(pre1970Budget);
        assertTrue(existingId > 0);

        Budget reloaded = db.load(Budget.class, existingId);
        assertNotNull(reloaded);
        assertEquals(pre1970Start, reloaded.startDate);
        assertEquals(pre1970End, reloaded.endDate);

        Intent editIntent = new Intent().putExtra(BudgetActivity.BUDGET_ID_EXTRA, existingId);
        BudgetActivity activity = Robolectric.buildActivity(BudgetActivity.class, editIntent).setup().get();
        Button okButton = activity.findViewById(R.id.bOK);

        // Simulate receiving a zero-period recurrence from RecurActivity and attempting to save.
        activity.findViewById(R.id.period_recur).performClick();
        Intent startedRecurIntent = org.robolectric.Shadows.shadowOf(activity).getNextStartedActivity();
        assertNotNull(startedRecurIntent);
        Intent invalidRecurResult = new Intent().putExtra(
                ru.orangesoftware.financisto.activity.RecurActivity.EXTRA_RECUR,
                "WEEKLY,startDate=1700000000000,period=EXACTLY_TIMES,periodParam=0,days=MON"
        );
        org.robolectric.Shadows.shadowOf(activity).receiveResult(
                startedRecurIntent,
                android.app.Activity.RESULT_OK,
                invalidRecurResult
        );
        okButton.performClick();

        assertFalse(activity.isFinishing());
        assertEquals(
                activity.getString(R.string.budget_error_invalid_recurrence),
                ShadowToast.getTextOfLatestToast()
        );
        Budget stillStored = db.load(Budget.class, existingId);
        assertNotNull(stillStored);
        assertEquals("Pre1970", stillStored.title);
    }

    private Category createIncomeCategory(String title) {
        Category c = new Category();
        c.title = title;
        c.makeThisCategoryIncome();
        return c;
    }

    private Category createExpenseCategory(String title) {
        Category c = new Category();
        c.title = title;
        c.makeThisCategoryExpense();
        return c;
    }

    private Payee findOrInsertPayee(String payee) {
        return db.findOrInsertEntityByTitle(Payee.class, payee);
    }

}
