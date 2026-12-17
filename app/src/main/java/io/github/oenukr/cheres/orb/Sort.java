// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.orb;

public class Sort {

    public final String field;
    public final boolean asc;

    public Sort(String field, boolean asc) {
        this.field = field;
        this.asc = asc;
    }
}
