package com.azerostudio.kadan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** Apply semantic roles and artwork colors together, including nested previews. */
@Composable
fun KadanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    monochrome: Boolean = LocalAppearance.current.mono,
    content: @Composable () -> Unit
) {
    val palette = if (monochrome) monoAppearance else if (darkTheme) darkAppearance else lightAppearance
    androidx.compose.runtime.CompositionLocalProvider(LocalAppearance provides palette) {

        MaterialTheme(
            colorScheme = palette.scheme,
            typography = KadanTypography,
            shapes = KadanShapes,
            content = content
        )
    }
}
