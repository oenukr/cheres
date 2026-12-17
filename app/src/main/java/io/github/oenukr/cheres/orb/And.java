// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.orb;


class And extends CompoundExpression {

	And(Expression... e) {
		super("AND", e);
	}

}
