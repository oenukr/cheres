// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.orb;

public interface Expression {
	
	Selection toSelection(EntityDefinition ed);
	
}
