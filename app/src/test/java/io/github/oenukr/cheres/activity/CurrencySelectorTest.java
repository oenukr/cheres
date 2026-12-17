// SPDX-License-Identifier: GPL-2.0-only

package io.github.oenukr.cheres.activity;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import io.github.oenukr.cheres.db.AbstractDbTest;
import io.github.oenukr.cheres.model.Currency;

public class CurrencySelectorTest extends AbstractDbTest {

    CurrencySelector selector;
    long currencyId;

    public void setUp() throws Exception {
        super.setUp();
        selector = new CurrencySelector(getContext(), db, currencyId -> CurrencySelectorTest.this.currencyId = currencyId);
    }

    @Test
    public void should_add_selected_currency_as_default_if_it_is_the_very_first_currency_added() {
        //given
        givenNoCurrenciesYetExist();
        //when
        selector.addSelectedCurrency(1);
        //then
        Currency currency1 = db.load(Currency.class, currencyId);
        assertTrue(currency1.isDefault);

        //when
        selector.addSelectedCurrency(2);
        //then
        Currency currency2 = db.load(Currency.class, currencyId);
        assertTrue(currency1.isDefault);
        assertFalse(currency2.isDefault);
    }

    private void givenNoCurrenciesYetExist() {
        assertTrue(db.getAllCurrenciesList().isEmpty());
    }

}
