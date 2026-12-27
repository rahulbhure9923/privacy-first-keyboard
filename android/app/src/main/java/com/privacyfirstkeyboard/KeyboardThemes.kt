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
  "graphite" to ThemeColors(
    tray = Color.parseColor("#1E1F22"),
    key = Color.parseColor("#35373B"),
    text = Color.parseColor("#F1F2F4"),
    specialKey = Color.parseColor("#2A2C30"),
    activeKey = Color.parseColor("#A8C7FA"),
    activeText = Color.parseColor("#10213D"),
    edge = Color.argb(191, 0, 0, 0),
    dot = Color.parseColor("#A8C7FA"),
  ),
  "black" to ThemeColors(
    tray = Color.parseColor("#000000"),
    key = Color.parseColor("#1C1C1C"),
    text = Color.parseColor("#FFFFFF"),
    specialKey = Color.parseColor("#101010"),
    activeKey = Color.parseColor("#FFFFFF"),
    activeText = Color.parseColor("#000000"),
    edge = Color.argb(191, 0, 0, 0),
    dot = Color.parseColor("#FFFFFF"),
  ),
  "snow" to ThemeColors(
    tray = Color.parseColor("#E8EAED"),
    key = Color.parseColor("#FFFFFF"),
    text = Color.parseColor("#1F2124"),
    specialKey = Color.parseColor("#D3D7DC"),
    activeKey = Color.parseColor("#2F5FD0"),
    activeText = Color.parseColor("#FFFFFF"),
    edge = Color.argb(107, 80, 85, 95),
    dot = Color.parseColor("#2F5FD0"),
  ),
  "ocean" to ThemeColors(
    tray = Color.parseColor("#0F1C2E"),
    key = Color.parseColor("#1D3049"),
    text = Color.parseColor("#EAF2FB"),
    specialKey = Color.parseColor("#16263B"),
    activeKey = Color.parseColor("#5CC8E0"),
    activeText = Color.parseColor("#08202A"),
    edge = Color.argb(191, 0, 0, 0),
    dot = Color.parseColor("#5CC8E0"),
  ),
  "forest" to ThemeColors(
    tray = Color.parseColor("#14211A"),
    key = Color.parseColor("#24382C"),
    text = Color.parseColor("#EAF4EC"),
    specialKey = Color.parseColor("#1B2C22"),
    activeKey = Color.parseColor("#8FCF9B"),
    activeText = Color.parseColor("#0E2013"),
    edge = Color.argb(191, 0, 0, 0),
    dot = Color.parseColor("#8FCF9B"),
  ),
  "lavender" to ThemeColors(
    tray = Color.parseColor("#E4DFF2"),
    key = Color.parseColor("#FFFFFF"),
    text = Color.parseColor("#2A2140"),
    specialKey = Color.parseColor("#F1EDF9"),
    activeKey = Color.parseColor("#5B3FA0"),
    activeText = Color.parseColor("#FFFFFF"),
    edge = Color.argb(107, 80, 85, 95),
    dot = Color.parseColor("#5B3FA0"),
  ),
)

internal fun themeFor(context: Context, name: String): ThemeColors {
  val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
  val shown = if (name == "system" && nightMode == Configuration.UI_MODE_NIGHT_YES) "night" else name
  return themes[shown] ?: classicTheme
}
