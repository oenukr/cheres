// SPDX-License-Identifier: GPL-2.0-only

package ru.orangesoftware.financisto.backup;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;

import org.junit.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.orangesoftware.financisto.db.AbstractDbTest;
import ru.orangesoftware.financisto.export.Export;
import ru.orangesoftware.financisto.filter.WhereFilter;
import ru.orangesoftware.financisto.model.Account;
import ru.orangesoftware.financisto.model.AccountType;
import ru.orangesoftware.financisto.model.AccountUiMapper;
import ru.orangesoftware.financisto.model.Attribute;
import ru.orangesoftware.financisto.model.CardIssuer;
import ru.orangesoftware.financisto.model.Currency;
import ru.orangesoftware.financisto.model.ElectronicPaymentType;
import ru.orangesoftware.financisto.model.MyLocation;
import ru.orangesoftware.financisto.model.SymbolFormat;
import ru.orangesoftware.financisto.model.Transaction;
import ru.orangesoftware.financisto.model.TransactionInfo;
import ru.orangesoftware.financisto.model.TransactionStatus;
import ru.orangesoftware.financisto.utils.FileUtils;

public class LegacyDatabaseRestoreTest extends AbstractDbTest {

    @Test
    public void should_restore_database_from_legacy_financisto1_backup_file() throws Exception {
        //given
        String backupFileContent = "PACKAGE:ru.orangesoftware.financisto\n" +
                "VERSION_CODE:88\n" +
                "VERSION_NAME:1.6.6\n" +
                "DATABASE_VERSION:204\n" +
                "#START\n" +
                "$ENTITY:currency\n" +
                "_id:3\n" +
                "name:EUR\n" +
                "title:European Euro\n" +
                "symbol:e\n" +
                "is_default:0\n" +
                "decimals:2\n" +
                "symbol_format:RS\n" +
                "updated_on:1363016900623\n" +
                "$$\n" +
                "$ENTITY:category\n" +
                "_id:0\n" +
                "title:No category\n" +
                "left:-1\n" +
                "right:82\n" +
                "last_location_id:0\n" +
                "last_project_id:0\n" +
                "sort_order:0\n" +
                "type:0\n" +
                "updated_on:0\n" +
                "remote_key:crebits-aaa::agxzfmZsb3d6ci1ocmRyEAsSCENhdGVnb3J5GISZPgyiAQtjcmViaXRzLWFhYQ\n" +
                "$$\n" +
                "$ENTITY:account\n" +
                "_id:20\n" +
                "title:PayPal\n" +
                "creation_date:1399552438975\n" +
                "currency_id:3\n" +
                "total_amount:375\n" +
                "type:PAYPAL\n" +
                "sort_order:0\n" +
                "is_active:1\n" +
                "is_include_into_totals:1\n" +
                "last_category_id:0\n" +
                "last_account_id:0\n" +
                "total_limit:0\n" +
                "card_issuer:VISA\n" +
                "closing_day:0\n" +
                "payment_day:0\n" +
                "last_transaction_date:1399552438985\n" +
                "updated_on:1399552438975\n" +
                "$$\n" +
                "$ENTITY:transactions\n" +
                "_id:2430\n" +
                "from_account_id:20\n" +
                "to_account_id:0\n" +
                "category_id:-1\n" +
                "project_id:0\n" +
                "location_id:0\n" +
                "from_amount:-1710\n" +
                "to_amount:0\n" +
                "datetime:1311064737834\n" +
                "provider:network\n" +
                "accuracy:1525\n" +
                "latitude:1.34163\n" +
                "longitude:103.97\n" +
                "is_template:0\n" +
                "status:UR\n" +
                "is_ccard_payment:0\n" +
                "last_recurrence:1311251678604\n" +
                "payee_id:0\n" +
                "parent_id:0\n" +
                "updated_on:0\n" +
                "original_currency_id:0\n" +
                "original_from_amount:0\n" +
                "$$\n" +
                "#END";
        //when
        restoreDatabase(backupFileContent);
        //then
        Account account = getAccount();
        assertEquals(AccountType.ELECTRONIC.name(), account.type);
        assertEquals(ElectronicPaymentType.PAYPAL.name(), account.cardIssuer);
        //and
        TransactionInfo transaction = getTransaction(account);
        assertTrue(transaction.isSplitParent());
    }

    @Test
    public void should_restore_newer_backup_into_older_database_version_by_removing_unknown_columns() throws Exception {
        //given
        String backupFileContent = "PACKAGE:ru.orangesoftware.financisto\n" +
                "VERSION_CODE:888\n" +
                "VERSION_NAME:3.0.0\n" +
                "DATABASE_VERSION:300\n" +
                "#START\n" +
                "$ENTITY:currency\n" +
                "_id:3\n" +
                "new_column:EUR\n" +
                "is_active:1\n" +
                "name:EUR\n" +
                "title:European Euro\n" +
                "symbol:e\n" +
                "is_default:0\n" +
                "decimals:2\n" +
                "symbol_format:RS\n" +
                "updated_on:1363016900623\n" +
                "$$\n" +
                "$ENTITY:category\n" +
                "_id:0\n" +
                "new_column:EUR\n" +
                "title:No category\n" +
                "left:-1\n" +
                "right:82\n" +
                "last_location_id:0\n" +
                "last_project_id:0\n" +
                "sort_order:0\n" +
                "type:0\n" +
                "updated_on:0\n" +
                "remote_key:crebits-aaa::agxzfmZsb3d6ci1ocmRyEAsSCENhdGVnb3J5GISZPgyiAQtjcmViaXRzLWFhYQ\n" +
                "$$\n" +
                "$ENTITY:category\n" +
                "_id:1\n" +
                "new_column:EUR\n" +
                "title:No category\n" +
                "left:-1\n" +
                "right:82\n" +
                "last_location_id:0\n" +
                "last_project_id:0\n" +
                "sort_order:0\n" +
                "type:0\n" +
                "updated_on:0\n" +
                "$$\n" +
                "$ENTITY:account\n" +
                "_id:20\n" +
                "new_column:EUR\n" +
                "title:PayPal\n" +
                "creation_date:1399552438975\n" +
                "currency_id:3\n" +
                "total_amount:375\n" +
                "type:PAYPAL\n" +
                "sort_order:0\n" +
                "is_active:1\n" +
                "is_include_into_totals:1\n" +
                "last_category_id:0\n" +
                "last_account_id:0\n" +
                "total_limit:0\n" +
                "card_issuer:VISA\n" +
                "closing_day:0\n" +
                "payment_day:0\n" +
                "last_transaction_date:1399552438985\n" +
                "updated_on:1399552438975\n" +
                "$$\n" +
                "$ENTITY:transactions\n" +
                "_id:2430\n" +
                "new_column:EUR\n" +
                "from_account_id:20\n" +
                "to_account_id:0\n" +
                "category_id:-1\n" +
                "project_id:0\n" +
                "location_id:0\n" +
                "from_amount:-1710\n" +
                "to_amount:0\n" +
                "datetime:1311064737834\n" +
                "provider:network\n" +
                "accuracy:1525\n" +
                "latitude:1.34163\n" +
                "longitude:103.97\n" +
                "is_template:0\n" +
                "status:UR\n" +
                "is_ccard_payment:0\n" +
                "last_recurrence:1311251678604\n" +
                "payee_id:0\n" +
                "parent_id:0\n" +
                "updated_on:0\n" +
                "original_currency_id:0\n" +
                "original_from_amount:0\n" +
                "$$\n" +
                "#END";
        //when
        restoreDatabase(backupFileContent);
        //then
        Account account = getAccount();
        assertEquals(AccountType.ELECTRONIC.name(), account.type);
        assertEquals(ElectronicPaymentType.PAYPAL.name(), account.cardIssuer);
        //and
        TransactionInfo transaction = getTransaction(account);
        assertTrue(transaction.isSplitParent());
    }

    @Test
    public void should_restore_account_totals() throws Exception {
        // given
        String backupFileContent = FileUtils.testFileAsString("20180116_125426_694.backup");
        // when
        restoreDatabase(backupFileContent);
        // then
        Account account = getAccount();
        assertThat(account.totalAmount, is(375L));
    }

    @Test
    public void should_restore_titles_for_attributes_and_locations() throws Exception {
        // given
        String backupFileContent = FileUtils.testFileAsString("20180116_125426_694.backup");
        // when
        restoreDatabase(backupFileContent);
        // then
        Attribute attribute = db.getAttribute(1);
        assertNotNull(attribute);
        assertThat(attribute.title, is("Кол-во поездок"));
        // and
        List<MyLocation> locations = db.getAllLocationsList(false);
        assertThat(locations.size(), is(1));
        assertThat(locations.get(0).title, is("Starbucks"));
    }

    @Test
    public void should_restore_all_legacy_short_transaction_statuses() throws Exception {
        // given
        String backupFileContent = legacyStatusBackupPayload();
        // when
        restoreDatabase(backupFileContent);
        // then raw SQLite status column is migrated to canonical names
        assertEquals("CLEARED", readRawTransactionStatus(2431L));
        assertEquals("RECONCILED", readRawTransactionStatus(2432L));
        assertEquals("UNRECONCILED", readRawTransactionStatus(2433L));
        assertEquals("PENDING", readRawTransactionStatus(2434L));
        assertEquals("RESTORED", readRawTransactionStatus(2435L));

        // and DatabaseMappers (getTransactionsForAccount / getTransaction) preserve statuses
        Account account = getAccount();
        Map<Long, TransactionStatus> mappedById = new HashMap<>();
        for (TransactionInfo info : db.getTransactionsForAccount(account.id)) {
            mappedById.put(info.id, info.status);
        }
        assertEquals(TransactionStatus.CLEARED, mappedById.get(2431L));
        assertEquals(TransactionStatus.RECONCILED, mappedById.get(2432L));
        assertEquals(TransactionStatus.UNRECONCILED, mappedById.get(2433L));
        assertEquals(TransactionStatus.PENDING, mappedById.get(2434L));
        assertEquals(TransactionStatus.RESTORED, mappedById.get(2435L));

        assertEquals(TransactionStatus.CLEARED, db.getTransaction(2431L).status);
        assertEquals(TransactionStatus.RECONCILED, db.getTransaction(2432L).status);
        assertEquals(TransactionStatus.UNRECONCILED, db.getTransaction(2433L).status);
        assertEquals(TransactionStatus.PENDING, db.getTransaction(2434L).status);
        assertEquals(TransactionStatus.RESTORED, db.getTransaction(2435L).status);

        // and blotter cursor mappers load migrated statuses cleanly
        assertBlotterCursorStatuses();
    }

    @Test
    public void should_normalize_account_types_issuers_and_symbol_formats_on_restore_and_unmigrated_read() throws Exception {
        String backupFileContent = "PACKAGE:ru.orangesoftware.financisto\n" +
                "VERSION_CODE:88\n" +
                "VERSION_NAME:1.6.6\n" +
                "DATABASE_VERSION:204\n" +
                "#START\n" +
                "$ENTITY:currency\n" +
                "_id:3\n" +
                "name:EUR\n" +
                "title:European Euro\n" +
                "symbol:e\n" +
                "is_default:0\n" +
                "decimals:2\n" +
                "symbol_format:UNKNOWN_FORMAT\n" +
                "$$\n" +
                "$ENTITY:account\n" +
                "_id:20\n" +
                "title:Legacy Card\n" +
                "creation_date:1399552438975\n" +
                "currency_id:3\n" +
                "type:CREDIT_CARD\n" +
                "card_issuer:UNKNOWN_ISSUER\n" +
                "is_active:1\n" +
                "$$\n" +
                "$ENTITY:account\n" +
                "_id:21\n" +
                "title:Legacy Wallet\n" +
                "creation_date:1399552438975\n" +
                "currency_id:3\n" +
                "type:ELECTRONIC\n" +
                "card_issuer:UNKNOWN_WALLET\n" +
                "is_active:1\n" +
                "$$\n" +
                "#END";

        restoreDatabase(backupFileContent);

        Currency restoredCurrency = db.get(Currency.class, 3L);
        assertNotNull(restoredCurrency);
        assertEquals(SymbolFormat.RS, restoredCurrency.symbolFormat);

        Account card = db.getAccount(20L);
        assertNotNull(card);
        assertEquals(AccountType.CREDIT_CARD.getDbCode(), card.type);
        assertEquals(CardIssuer.DEFAULT.getDbCode(), card.cardIssuer);

        Account wallet = db.getAccount(21L);
        assertNotNull(wallet);
        assertEquals(AccountType.ELECTRONIC.getDbCode(), wallet.type);
        assertEquals(ElectronicPaymentType.PAYPAL.getDbCode(), wallet.cardIssuer);

        // Simulate unmigrated SQLite rows written directly outside DatabaseImport.
        db.db().execSQL("UPDATE account SET type='PAYPAL', card_issuer='VISA' WHERE _id=21");
        db.db().execSQL("UPDATE currency SET symbol_format='BOGUS' WHERE _id=3");

        Account unmigratedPaypal = db.getAccount(21L);
        assertEquals(AccountType.ELECTRONIC, AccountUiMapper.resolvedAccountType(unmigratedPaypal));
        assertEquals(ElectronicPaymentType.PAYPAL, AccountUiMapper.resolvedElectronicPaymentType(unmigratedPaypal));

        Currency unmigratedCurrency = db.get(Currency.class, 3L);
        assertEquals(SymbolFormat.RS, unmigratedCurrency.symbolFormat);
    }

    @Test
    public void should_parse_unmigrated_legacy_short_rows_without_crashing() throws Exception {
        // given
        restoreDatabase(legacyStatusBackupPayload());
        db.db().execSQL("UPDATE transactions SET status='CL' WHERE _id=2431");
        db.db().execSQL("UPDATE transactions SET status='RC' WHERE _id=2432");
        db.db().execSQL("UPDATE transactions SET status='UR' WHERE _id=2433");
        db.db().execSQL("UPDATE transactions SET status='PN' WHERE _id=2434");
        db.db().execSQL("UPDATE transactions SET status='RS' WHERE _id=2435");

        // when / then
        assertEquals(TransactionStatus.CLEARED, db.getTransaction(2431L).status);
        assertEquals(TransactionStatus.RECONCILED, db.getTransaction(2432L).status);
        assertEquals(TransactionStatus.UNRECONCILED, db.getTransaction(2433L).status);
        assertEquals(TransactionStatus.PENDING, db.getTransaction(2434L).status);
        assertEquals(TransactionStatus.RESTORED, db.getTransaction(2435L).status);

        Account account = getAccount();
        Map<Long, TransactionStatus> mappedById = new HashMap<>();
        for (TransactionInfo info : db.getTransactionsForAccount(account.id)) {
            mappedById.put(info.id, info.status);
        }
        assertEquals(TransactionStatus.CLEARED, mappedById.get(2431L));
        assertEquals(TransactionStatus.RECONCILED, mappedById.get(2432L));
        assertEquals(TransactionStatus.UNRECONCILED, mappedById.get(2433L));
        assertEquals(TransactionStatus.PENDING, mappedById.get(2434L));
        assertEquals(TransactionStatus.RESTORED, mappedById.get(2435L));

        assertBlotterCursorStatuses();

        Map<Long, TransactionStatus> orbById = new HashMap<>();
        for (TransactionInfo info : db.createQuery(TransactionInfo.class).list()) {
            orbById.put(info.id, info.status);
        }
        assertEquals(TransactionStatus.CLEARED, orbById.get(2431L));
        assertEquals(TransactionStatus.RECONCILED, orbById.get(2432L));
        assertEquals(TransactionStatus.UNRECONCILED, orbById.get(2433L));
        assertEquals(TransactionStatus.PENDING, orbById.get(2434L));
        assertEquals(TransactionStatus.RESTORED, orbById.get(2435L));
    }

    @Test
    public void should_convert_legacy_card_account_types_to_debit_card_with_card_issuer() throws Exception {
        String[] legacyTypes = {"VISA", "VISA_ELECTRON", "MASTERCARD", "MAESTRO", "AMEX"};
        StringBuilder backup = new StringBuilder()
                .append("PACKAGE:ru.orangesoftware.financisto\n")
                .append("VERSION_CODE:88\n")
                .append("VERSION_NAME:1.6.6\n")
                .append("DATABASE_VERSION:204\n")
                .append("#START\n")
                .append("$ENTITY:currency\n")
                .append("_id:3\n")
                .append("name:EUR\n")
                .append("title:European Euro\n")
                .append("symbol:e\n")
                .append("is_default:0\n")
                .append("decimals:2\n")
                .append("symbol_format:RS\n")
                .append("$$\n");
        for (int i = 0; i < legacyTypes.length; i++) {
            long id = 100L + i;
            backup.append("$ENTITY:account\n")
                    .append("_id:").append(id).append("\n")
                    .append("title:Card ").append(legacyTypes[i]).append("\n")
                    .append("creation_date:1399552438975\n")
                    .append("currency_id:3\n")
                    .append("total_amount:0\n")
                    .append("type:").append(legacyTypes[i]).append("\n")
                    .append("sort_order:").append(i).append("\n")
                    .append("is_active:1\n")
                    .append("is_include_into_totals:1\n")
                    .append("last_category_id:0\n")
                    .append("last_account_id:0\n")
                    .append("total_limit:0\n")
                    .append("closing_day:0\n")
                    .append("payment_day:0\n")
                    .append("last_transaction_date:1399552438985\n")
                    .append("$$\n");
        }
        backup.append("#END");

        restoreDatabase(backup.toString());

        for (int i = 0; i < legacyTypes.length; i++) {
            Account account = db.getAccount(100L + i);
            assertNotNull(account);
            assertEquals(AccountType.DEBIT_CARD.getDbCode(), account.type);
            assertEquals(CardIssuer.fromCode(legacyTypes[i]).getDbCode(), account.cardIssuer);
        }
    }

    private void assertBlotterCursorStatuses() {
        Map<Long, TransactionStatus> txStatuses = new HashMap<>();
        Map<Long, TransactionStatus> infoStatuses = new HashMap<>();
        try (Cursor c = db.getBlotter(WhereFilter.empty())) {
            while (c.moveToNext()) {
                Transaction tx = Transaction.fromBlotterCursor(c);
                TransactionInfo info = TransactionInfo.fromBlotterCursor(c);
                txStatuses.put(tx.id, tx.status);
                infoStatuses.put(info.id, info.status);
            }
        }
        assertEquals(TransactionStatus.CLEARED, txStatuses.get(2431L));
        assertEquals(TransactionStatus.RECONCILED, txStatuses.get(2432L));
        assertEquals(TransactionStatus.UNRECONCILED, txStatuses.get(2433L));
        assertEquals(TransactionStatus.PENDING, txStatuses.get(2434L));
        assertEquals(TransactionStatus.RESTORED, txStatuses.get(2435L));
        assertEquals(TransactionStatus.CLEARED, infoStatuses.get(2431L));
        assertEquals(TransactionStatus.RECONCILED, infoStatuses.get(2432L));
        assertEquals(TransactionStatus.UNRECONCILED, infoStatuses.get(2433L));
        assertEquals(TransactionStatus.PENDING, infoStatuses.get(2434L));
        assertEquals(TransactionStatus.RESTORED, infoStatuses.get(2435L));
    }

    private String readRawTransactionStatus(long id) {
        try (Cursor c = db.db().rawQuery("SELECT status FROM transactions WHERE _id=?", new String[]{String.valueOf(id)})) {
            assertTrue(c.moveToFirst());
            return c.getString(0);
        }
    }

    private String legacyStatusBackupPayload() {
        return "PACKAGE:ru.orangesoftware.financisto\n" +
                "VERSION_CODE:88\n" +
                "VERSION_NAME:1.6.6\n" +
                "DATABASE_VERSION:204\n" +
                "#START\n" +
                "$ENTITY:currency\n" +
                "_id:3\n" +
                "name:EUR\n" +
                "title:European Euro\n" +
                "symbol:e\n" +
                "is_default:0\n" +
                "decimals:2\n" +
                "symbol_format:RS\n" +
                "updated_on:1363016900623\n" +
                "$$\n" +
                "$ENTITY:category\n" +
                "_id:0\n" +
                "title:No category\n" +
                "left:-1\n" +
                "right:82\n" +
                "last_location_id:0\n" +
                "last_project_id:0\n" +
                "sort_order:0\n" +
                "type:0\n" +
                "updated_on:0\n" +
                "$$\n" +
                "$ENTITY:account\n" +
                "_id:20\n" +
                "title:Checking\n" +
                "creation_date:1399552438975\n" +
                "currency_id:3\n" +
                "total_amount:0\n" +
                "type:CASH\n" +
                "sort_order:0\n" +
                "is_active:1\n" +
                "is_include_into_totals:1\n" +
                "last_category_id:0\n" +
                "last_account_id:0\n" +
                "total_limit:0\n" +
                "closing_day:0\n" +
                "payment_day:0\n" +
                "last_transaction_date:1399552438985\n" +
                "updated_on:1399552438975\n" +
                "$$\n" +
                legacyTransactionEntity(2431L, "CL", -100L) +
                legacyTransactionEntity(2432L, "RC", -200L) +
                legacyTransactionEntity(2433L, "UR", -300L) +
                legacyTransactionEntity(2434L, "PN", -400L) +
                legacyTransactionEntity(2435L, "RS", -500L) +
                "#END";
    }

    private String legacyTransactionEntity(long id, String status, long amount) {
        return "$ENTITY:transactions\n" +
                "_id:" + id + "\n" +
                "from_account_id:20\n" +
                "to_account_id:0\n" +
                "category_id:0\n" +
                "project_id:0\n" +
                "location_id:0\n" +
                "from_amount:" + amount + "\n" +
                "to_amount:0\n" +
                "datetime:1311064737834\n" +
                "is_template:0\n" +
                "status:" + status + "\n" +
                "is_ccard_payment:0\n" +
                "last_recurrence:1311251678604\n" +
                "payee_id:0\n" +
                "parent_id:0\n" +
                "updated_on:0\n" +
                "original_currency_id:0\n" +
                "original_from_amount:0\n" +
                "$$\n";
    }

    protected Account getAccount() {
        List<Account> accounts = db.getAllAccountsList();
        assertEquals(1, accounts.size());
        return accounts.get(0);
    }

    private TransactionInfo getTransaction(Account account) {
        List<TransactionInfo> transactions = db.getTransactionsForAccount(account.id);
        assertEquals(1, transactions.size());
        return transactions.get(0);
    }

    private void restoreDatabase(String fileContent) throws IOException {
        Context context = getContext();
        String fileName = createBackupFile(fileContent);
        try {
            DatabaseImport databaseImport = DatabaseImport.createFromFileBackup(context, db, fileName);
            databaseImport.importDatabase();
        } finally {
            deleteBackupFile(fileName);
        }
    }

    private String createBackupFile(String fileContent) throws IOException {
        String fileName = "backup_" + System.currentTimeMillis() + ".backup";
        OutputStream out = getContext().getContentResolver().openOutputStream(Export.getBackupFolder(getContext()).createFile("*/*", fileName).getUri());
        out.write(fileContent.getBytes());
        out.flush();
        out.close();
        return fileName;
    }

    private void deleteBackupFile(String fileName) {
        Export.getBackupFolder(getContext()).findFile(fileName).delete();
    }

}
