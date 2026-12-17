// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

object CheresTheme {
    val semanticColors: CheresSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCheresSemanticColors.current

    val dimens: CheresDimens = CheresDimens
}

@Composable
fun CheresTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) CheresDarkColorScheme else CheresLightColorScheme
    val semanticColors = if (darkTheme) DarkCheresSemanticColors else LightCheresSemanticColors

    CompositionLocalProvider(LocalCheresSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CheresTypography,
            shapes = CheresShapes,
            content = content,
        )
    }
}
