// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.db;

import static org.junit.Assert.assertEquals;

import org.junit.Assert;
import org.junit.Test;

import io.github.oenukr.cheres.model.Account;
import io.github.oenukr.cheres.test.AccountBuilder;

public class AccountTest extends AbstractDbTest {

    @Test
    public void duplication_and_sort_order_ignoring() {
        Account a1 = AccountBuilder.createDefault(db);
        long dup1Id = db.duplicate(Account.class, a1.id);
        Account dup1 = db.getAccount(dup1Id);

        assertEquals(a1.title, dup1.title);
        assertEquals(a1.id + 1, dup1.id);
        Assert.assertFalse(db.updateEntitySortOrder(a1, 10));
    }

}
