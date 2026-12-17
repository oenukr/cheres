// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.model.rates;

import static org.junit.Assert.assertEquals;

import io.github.oenukr.cheres.db.AbstractDbTest;
import io.github.oenukr.cheres.rates.ExchangeRate;
import io.github.oenukr.cheres.test.DateTime;

public abstract class AssertExchangeRate extends AbstractDbTest {

    public static void assertRate(DateTime date, double rate, ExchangeRate r) {
        assertEquals(rate, r.rate, 0.00001d);
        assertEquals(date.atMidnight().asLong(), r.date);
    }

}
