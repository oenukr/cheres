// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.export;

import static org.junit.Assert.assertNotNull;

import io.github.oenukr.cheres.db.AbstractDbTest;
import io.github.oenukr.cheres.model.Account;
import io.github.oenukr.cheres.model.AccountType;
import io.github.oenukr.cheres.model.Currency;
import io.github.oenukr.cheres.test.CurrencyBuilder;

public abstract class AbstractImportExportTest extends AbstractDbTest {

    protected Account createFirstAccount() {
        Currency c = createCurrency("SGD");
        Account a = new Account();
        a.title = "My Cash Account";
        a.type = AccountType.CASH.name();
        a.currency = c;
        a.totalAmount = 0;
        a.sortOrder = 100;
        a.note = "AAA\nBBB:CCC";
        db.saveAccount(a);
        assertNotNull(db.load(Account.class, a.id));
        return a;
    }

    protected Account createSecondAccount() {
        Currency c = createCurrency("CZK");
        Account a = new Account();
        a.title = "My Bank Account";
        a.type = AccountType.BANK.name();
        a.currency = c;
        a.totalAmount = 0;
        a.sortOrder = 50;
        db.saveAccount(a);
        assertNotNull(db.load(Account.class, a.id));
        return a;
    }

    private Currency createCurrency(String currency) {
        Currency c = CurrencyBuilder.withDb(db)
                .title("Singapore Dollar")
                .name(currency)
                .separators("''", "'.'")
                .symbol("S$")
                .create();
        assertNotNull(db.load(Currency.class, c.id));
        return c;
    }

}
