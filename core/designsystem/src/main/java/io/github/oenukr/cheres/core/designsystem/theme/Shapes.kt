// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val CheresShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(CheresDimens.RadiusTile),
    medium = RoundedCornerShape(CheresDimens.RadiusPill),
    large = RoundedCornerShape(CheresDimens.RadiusFormCard),
    extraLarge = RoundedCornerShape(CheresDimens.RadiusHeroCard),
)
