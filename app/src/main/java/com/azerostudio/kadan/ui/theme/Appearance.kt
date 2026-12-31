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
private val card = Color(0xFF111111)
private val raised = Color(0xFF202020)
internal val SilverScheme = DarkColorScheme.copy(
    background = ink, onBackground = paper, surface = card, onSurface = paper,
    primary = silver, onPrimary = ink, secondary = muted, onSecondary = ink,
    tertiary = paper, onTertiary = ink, surfaceTint = silver,
    primaryContainer = raised, secondaryContainer = raised, tertiaryContainer = raised,
    onPrimaryContainer = paper, onSecondaryContainer = paper, onTertiaryContainer = paper,
    error = Color(0xFFFF9895), onError = ink, errorContainer = Color(0xFF441A1D), onErrorContainer = Color(0xFFFFDAD8),
    surfaceVariant = raised, onSurfaceVariant = muted, surfaceContainerLowest = ink,
    surfaceContainerLow = card, surfaceContainer = raised, surfaceContainerHigh = Color(0xFF282828),
    surfaceContainerHighest = Color(0xFF353535), outline = Color.Gray, outlineVariant = Color.White.copy(alpha=.19f),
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
    val danger = scheme.error
    val warning = if(light) Color(0xFF805000) else Color(0xFFFFCA68)
    val success = if(light) Color(0xFF116639) else Color(0xFF75DFA5)
    val information = if(light) Color(0xFF145DA9) else Color(0xFF90C5FF)
    fun priority(value:Int) = when(value) {
        com.azerostudio.kadan.data.Task.PRIORITY_TINGGI -> danger
        com.azerostudio.kadan.data.Task.PRIORITY_RENDAH -> success
        else -> warning
    }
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
