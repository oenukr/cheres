// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.test;

import io.github.oenukr.cheres.db.DatabaseAdapter;
import io.github.oenukr.cheres.model.SmsTemplate;

public class SmsTemplateBuilder {

    private final DatabaseAdapter db;
    private final SmsTemplate t = new SmsTemplate();

    public static SmsTemplate createDefault(DatabaseAdapter db) {
        return withDb(db).title("900").template("<::> <:D:> <::> <:P:>р TEREMOK<::><:B:>р").create();
    }

    public static SmsTemplateBuilder withDb(DatabaseAdapter db) {
        return new SmsTemplateBuilder(db);
    }

    private SmsTemplateBuilder(DatabaseAdapter db) {
        this.db = db;
    }

    public SmsTemplateBuilder title(String title) {
        t.title = title;
        return this;
    }

    public SmsTemplateBuilder template(String template) {
        t.template = template;
        return this;
    }

    public SmsTemplateBuilder accountId(int id) {
        t.accountId = id;
        return this;
    }

    public SmsTemplateBuilder categoryId(int id) {
        t.categoryId = id;
        return this;
    }

    public SmsTemplateBuilder income(boolean income) {
        t.isIncome = income;
        return this;
    }

    public SmsTemplateBuilder sortOrder(int sortOrder) {
        t.sortOrder = sortOrder;
        return this;
    }

    public SmsTemplate create() {
        return db.get(SmsTemplate.class, db.saveOrUpdate(t));
    }
}
