package com.azerostudio.kadan.ui.theme

import android.content.Context
import com.azerostudio.kadan.widget.widgetOption
import android.content.res.Configuration
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.*

private val ink = Color.Black
private val paper = Color.White
private val silver = Color(0xFFE3E3E3)
private val muted = Color(0xFFBDBDBD)
private val card = Color(0xFF151515)
private val raised = Color(0xFF262626)
internal val SilverScheme = DarkColorScheme.copy(
    background = ink, onBackground = paper, surface = card, onSurface = paper,
    primary = silver, onPrimary = ink, secondary = muted, onSecondary = ink,
    tertiary = paper, onTertiary = ink, surfaceTint = silver,
    primaryContainer = raised, secondaryContainer = raised, tertiaryContainer = raised,
    onPrimaryContainer = paper, onSecondaryContainer = paper, onTertiaryContainer = paper,
    error = paper, onError = ink, errorContainer = Color.DarkGray, onErrorContainer = paper,
    surfaceVariant = raised, onSurfaceVariant = muted, surfaceContainerLowest = ink,
    surfaceContainerLow = card, surfaceContainer = raised, surfaceContainerHigh = Color(0xFF303030),
    surfaceContainerHighest = Color(0xFF393939), outline = Color.Gray, outlineVariant = Color.DarkGray,
    inverseSurface = silver, inverseOnSurface = ink, inversePrimary = Color.DarkGray,
    surfaceBright = Color.DarkGray, surfaceDim = card
)
internal val silverFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
internal val silverHeat = listOf(raised, Color.DarkGray, Color.Gray, muted, paper)
internal val silverAccents = KnoteAccents.map { (a,b) ->
    fun gray(c: Color) = Color(c.red*.3f+c.green*.6f+c.blue*.1f,c.red*.3f+c.green*.6f+c.blue*.1f,c.red*.3f+c.green*.6f+c.blue*.1f)
    gray(a) to gray(b)
}
internal class Appearance(val scheme: ColorScheme) {
    val mono = scheme === SilverScheme
    val artFilter = if (mono) silverFilter else null
    val light = scheme === LightColorScheme
    val Background = scheme.background
    val Surface = scheme.surface
    val Elevated = scheme.surfaceContainerHigh
    val Accent = scheme.primary
    val AccentPressed = if (mono) muted else EmberTokens.AccentPressed
    val AccentSoft = if (mono) paper else if (light) EmberTokens.AccentDeep else EmberTokens.AccentSoft
    val AccentDeep = if (mono) silver else EmberTokens.AccentDeep
    val TextPrimary = scheme.onSurface
    val TextSecondary = scheme.onSurfaceVariant
    val OnAccent = if (mono) ink else EmberTokens.OnAccent
    val heat = if (mono) silverHeat else EmberHeat
    val accents = if (mono) silverAccents else KnoteAccents
}
internal val darkAppearance = Appearance(DarkColorScheme)
internal val lightAppearance = Appearance(LightColorScheme)
internal val monoAppearance = Appearance(SilverScheme)
internal val LocalAppearance = staticCompositionLocalOf { darkAppearance }
internal fun Context.appearancePrefs() = getSharedPreferences("kadan_widget_settings", Context.MODE_PRIVATE)
internal fun Context.appearance(widget: Boolean = false): Appearance {
    val prefs = appearancePrefs()
    val mode = if (widget) widgetOption("widgetTheme")?.takeUnless { it == "APP" } else null
    return when (mode ?: prefs.getString("appTheme", null)) {
        "MONOCHROME" -> monoAppearance
        "LIGHT" -> lightAppearance
        "DARK" -> darkAppearance
        else -> if (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES) darkAppearance else lightAppearance
    }
}
internal fun Context.mirrorTheme(mode: ThemeMode, reduce: Boolean) {
    val prefs = appearancePrefs()
    val changed = prefs.getString("appTheme", null) != mode.name
    prefs.edit().putString("appTheme", mode.name).putBoolean("reduce", reduce).apply()
    if (changed) com.azerostudio.kadan.widget.KadanWidgetProvider.requestUpdate(this)
}
