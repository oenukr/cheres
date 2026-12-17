// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.orb;

import android.content.ContentValues;

public interface Plugin {

    void withContentValues(String tableName, ContentValues values);

}
