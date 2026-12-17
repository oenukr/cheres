// SPDX-License-Identifier: GPL-2.0-only

package io.github.oenukr.cheres.test;

import io.github.oenukr.cheres.db.DatabaseAdapter;
import io.github.oenukr.cheres.model.Attribute;
import io.github.oenukr.cheres.model.TransactionAttribute;

public class AttributeBuilder {

    private final DatabaseAdapter db;

    private AttributeBuilder(DatabaseAdapter db) {
        this.db = db;
    }

    public static AttributeBuilder withDb(DatabaseAdapter db) {
        return new AttributeBuilder(db);
    }

    public Attribute createTextAttribute(String name) {
        return createAttribute(name, Attribute.TYPE_TEXT);
    }

    public Attribute createNumberAttribute(String name) {
        return createAttribute(name, Attribute.TYPE_NUMBER);
    }

    private Attribute createAttribute(String name, int type) {
        Attribute a = new Attribute();
        a.title = name;
        a.type = type;
        a.id = db.insertOrUpdate(a);
        return a;
    }

    public static TransactionAttribute attributeValue(Attribute a, String value) {
        return new TransactionAttribute(
                a.id,
                null,
                value
        );
    }

}
