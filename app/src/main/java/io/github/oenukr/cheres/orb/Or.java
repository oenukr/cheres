// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.orb;


class Or extends CompoundExpression {

	Or(Expression... e) {
		super("OR", e);
	}

}
