package com.privacyfirstkeyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color

internal data class ThemeColors(
  val tray: Int,
  val key: Int,
  val text: Int,
  val specialKey: Int,
  val activeKey: Int,
  val activeText: Int,
  val edge: Int,
  val dot: Int,
)

private val classicTheme = ThemeColors(
  tray = Color.parseColor("#E3DACC"),
  key = Color.parseColor("#FFFFFF"),
  text = Color.parseColor("#241B14"),
  specialKey = Color.parseColor("#F1EAE0"),
  activeKey = Color.parseColor("#2A1E16"),
  activeText = Color.parseColor("#FFF8EE"),
  edge = Color.argb(107, 107, 95, 85),
  dot = Color.parseColor("#B9731F"),
)

private val themes = mapOf(
  "paper" to ThemeColors(
    tray = Color.parseColor("#F8F5F0"),
    key = Color.parseColor("#FFFFFF"),
    text = Color.parseColor("#241B14"),
    specialKey = Color.parseColor("#E3DACC"),
    activeKey = Color.parseColor("#7A4A1D"),
    activeText = Color.parseColor("#FFF8EE"),
    edge = Color.argb(107, 107, 95, 85),
    dot = Color.parseColor("#B9731F"),
  ),
  "amber" to ThemeColors(
    tray = Color.parseColor("#B9731F"),
    key = Color.parseColor("#FFF8EE"),
    text = Color.parseColor("#241B14"),
    specialKey = Color.parseColor("#E3DACC"),
    activeKey = Color.parseColor("#2A1E16"),
    activeText = Color.parseColor("#FFF8EE"),
    edge = Color.argb(115, 36, 27, 20),
    dot = Color.parseColor("#B9731F"),
  ),
  "cocoa" to ThemeColors(
    tray = Color.parseColor("#7A4A1D"),
    key = Color.parseColor("#F1EAE0"),
    text = Color.parseColor("#241B14"),
    specialKey = Color.parseColor("#E3DACC"),
    activeKey = Color.parseColor("#2A1E16"),
    activeText = Color.parseColor("#FFF8EE"),
    edge = Color.argb(115, 36, 27, 20),
    dot = Color.parseColor("#B9731F"),
  ),
  "night" to ThemeColors(
    tray = Color.parseColor("#17120E"),
    key = Color.parseColor("#2A1E16"),
    text = Color.parseColor("#F4ECE2"),
    specialKey = Color.parseColor("#211A15"),
    activeKey = Color.parseColor("#E3DACC"),
    activeText = Color.parseColor("#17120E"),
    edge = Color.argb(191, 0, 0, 0),
    dot = Color.parseColor("#C27A26"),
  ),
  "contrast" to ThemeColors(
    tray = Color.parseColor("#241B14"),
    key = Color.parseColor("#FFFFFF"),
    text = Color.parseColor("#241B14"),
    specialKey = Color.parseColor("#E3DACC"),
    activeKey = Color.parseColor("#C27A26"),
    activeText = Color.parseColor("#17120E"),
    edge = Color.argb(107, 107, 95, 85),
    dot = Color.parseColor("#C27A26"),
  ),
)

internal fun themeFor(context: Context, name: String): ThemeColors {
  val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
  val shown = if (name == "system" && nightMode == Configuration.UI_MODE_NIGHT_YES) "night" else name
  return themes[shown] ?: classicTheme
}
