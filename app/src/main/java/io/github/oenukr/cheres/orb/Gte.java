// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.orb;

import java.util.Collections;

public class Gte implements Expression {

	private final String field;
	private final Object value;
	
	Gte(String field, Object value) {
		this.field = field;
		this.value = value;
	}
	
	@Override
	public Selection toSelection(EntityDefinition ed) {
		return new Selection("("+ed.getColumnForField(field)+">=?)", Collections.singletonList(String.valueOf(value)));
	}

}
