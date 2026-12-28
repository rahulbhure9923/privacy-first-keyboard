package com.privacyfirstkeyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import java.io.File

internal data class ThemeColors(
  val tray: Int,
  val key: Int,
  val text: Int,
  val specialKey: Int,
  val activeKey: Int,
  val activeText: Int,
  val edge: Int,
  val dot: Int,
  val photo: ThemePhoto? = null,
  val glass: Boolean = false,
  // The thin bright line around a glass key.
  val rim: Int = Color.TRANSPARENT,
)

/** The shade over the photo helps the letters stand out. */
internal data class ThemePhoto(val name: String, val position: Float, val shade: Int, val blurred: Boolean)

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
  "glass" to ThemeColors(
    tray = Color.parseColor("#A9C4F5"),
    key = Color.parseColor("#73FFFFFF"),
    text = Color.parseColor("#14192B"),
    specialKey = Color.parseColor("#73DCE6FA"),
    activeKey = Color.parseColor("#5B3FA0"),
    activeText = Color.parseColor("#FFFFFF"),
    edge = Color.TRANSPARENT,
    dot = Color.parseColor("#5B3FA0"),
    glass = true,
    rim = Color.argb(153, 255, 255, 255),
  ),
)

internal fun themeFor(context: Context, settings: KeyboardSettings): ThemeColors {
  if (settings.theme == "custom") return customTheme(settings.customTheme) ?: classicTheme
  val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
  // A theme that no longer exists follows the phone, like "system".
  val followsPhone = settings.theme != "classic" && settings.theme !in themes
  val shown = if (followsPhone && nightMode == Configuration.UI_MODE_NIGHT_YES) "night" else settings.theme
  return themes[shown] ?: classicTheme
}

// Null when a saved color is missing or broken.
private fun customTheme(colors: Map<String, String>): ThemeColors? = try {
  val key = Color.parseColor(colors.getValue("key"))
  val activeKey = Color.parseColor(colors.getValue("activeKey"))
  val text = Color.parseColor(colors.getValue("text"))
  val specialKey = Color.parseColor(colors.getValue("specialKey"))
  val glass = colors["glass"] == "true"
  val lightText = Color.luminance(text) > 0.5f
  val photo = colors["photo"]?.let {
    ThemePhoto(
      name = File(it).name,
      position = colors["photoPosition"]?.toFloatOrNull() ?: 0.5f,
      shade = if (lightText) Color.argb(64, 0, 0, 0) else Color.argb(64, 255, 255, 255),
      blurred = glass,
    )
  }
  val keyOpacity = if (photo == null && !glass) 1f else colors["keyOpacity"]?.toFloatOrNull() ?: 0.6f
  ThemeColors(
    tray = Color.parseColor(colors.getValue("tray")),
    key = withOpacity(key, keyOpacity),
    text = text,
    specialKey = withOpacity(specialKey, keyOpacity),
    activeKey = activeKey,
    activeText = Color.parseColor(colors.getValue("activeText")),
    edge = when {
      // The edge lies under the whole key, so it would show through.
      photo != null || glass -> Color.TRANSPARENT
      Color.luminance(key) < 0.2f -> Color.argb(191, 0, 0, 0)
      else -> Color.argb(107, 80, 85, 95)
    },
    dot = activeKey,
    photo = photo,
    glass = glass,
    rim = if (glass) Color.argb(if (lightText) 64 else 153, 255, 255, 255) else Color.TRANSPARENT,
  )
} catch (_: Exception) {
  null
}

private fun withOpacity(color: Int, opacity: Float): Int =
  Color.argb((opacity * 255).toInt().coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
