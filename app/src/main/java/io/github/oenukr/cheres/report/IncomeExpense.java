// SPDX-License-Identifier: GPL-2.0-only

package io.github.oenukr.cheres.report;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import java.util.Collections;
import java.util.Set;

import io.github.oenukr.cheres.R;
import io.github.oenukr.cheres.utils.EntityEnum;
import io.github.oenukr.cheres.utils.PersistableEnum;
import io.github.oenukr.cheres.utils.PersistableEnums;

/**
 * Created by IntelliJ IDEA.
 * User: solomonk
 * Date: 5/12/12
 * Time: 1:40 AM
 */
public enum IncomeExpense implements EntityEnum, PersistableEnum {

    BOTH("BOTH", R.string.report_income_expense_both, R.drawable.ic_menu_report_both),
    EXPENSE("EXPENSE", R.string.report_income_expense_expense, R.drawable.ic_menu_report_expense),
    INCOME("INCOME", R.string.report_income_expense_income, R.drawable.ic_menu_report_income),
    SUMMARY("SUMMARY", R.string.report_income_expense_summary, R.drawable.ic_menu_report_summary);

    private final String dbCode;
    @StringRes
    private final int titleId;
    @DrawableRes
    private final int iconId;

    IncomeExpense(String dbCode, @StringRes int titleId, @DrawableRes int iconId) {
        this.dbCode = dbCode;
        this.titleId = titleId;
        this.iconId = iconId;
    }

    @Override
    @StringRes
    public int getTitleId() {
        return titleId;
    }

    @Override
    @DrawableRes
    public int getIconId() {
        return iconId;
    }

    @NonNull
    @Override
    public String getName() {
        return name();
    }

    @NonNull
    @Override
    public String getDbCode() {
        return dbCode;
    }

    @NonNull
    @Override
    public Set<String> getLegacyCodes() {
        return Collections.emptySet();
    }

    @Nullable
    public static IncomeExpense fromCodeOrNull(@Nullable String raw) {
        return PersistableEnums.fromCodeOrNull(values(), raw);
    }

    @NonNull
    public static IncomeExpense fromCode(@Nullable String raw) {
        return PersistableEnums.fromCode(values(), raw, BOTH);
    }
}
