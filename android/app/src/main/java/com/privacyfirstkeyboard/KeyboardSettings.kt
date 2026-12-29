package com.privacyfirstkeyboard

import android.content.Context
import android.os.UserManager
import org.json.JSONObject

internal data class KeyboardSettings(
  val theme: String = "system",
  val customTheme: Map<String, String> = emptyMap(),
  val keyHeight: String = "normal",
  val shuffleEnabled: Boolean = true,
  val shuffleMode: String = "everyKey",
  val swapsEnabled: Boolean = false,
  val keyVibrate: Boolean = true,
  val keyPopup: Boolean = false,
  val keySound: Boolean = false,
  val numberRow: Boolean = false,
  val swaps: Map<String, String> = emptyMap(),
)

/** Loads and saves the settings, which are stored encrypted and shared with the app. */
internal class SettingsStore(private val context: Context) {
  var settings = KeyboardSettings()
    private set
  private var lastRaw: String? = null

  fun save(update: KeyboardSettings.() -> KeyboardSettings) {
    load()
    settings = settings.update()
    if (!context.getSystemService(UserManager::class.java).isUserUnlocked) return
    try {
      val json = JSONObject()
        .put("theme", settings.theme)
        .put("customTheme", JSONObject(settings.customTheme))
        .put("keyHeight", settings.keyHeight)
        .put("shuffleEnabled", settings.shuffleEnabled)
        .put("shuffleMode", settings.shuffleMode)
        .put("swapsEnabled", settings.swapsEnabled)
        .put("keyVibrate", settings.keyVibrate)
        .put("keyPopup", settings.keyPopup)
        .put("keySound", settings.keySound)
        .put("numberRow", settings.numberRow)
        .put("swaps", JSONObject(settings.swaps))
        .toString()
      val raw = KeyboardSystemModule.encrypt(json)
      context.getSharedPreferences(KeyboardSystemModule.PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyboardSystemModule.SETTINGS_KEY, raw)
        .apply()
      lastRaw = raw
      KeyboardSystemModule.onKeyboardSave?.invoke(json)
    } catch (_: Exception) {
      // Keep typing if the settings can't be saved
    }
  }

  fun load() {
    // After a restart, saved settings can't be read until the first unlock, so use the defaults.
    if (!context.getSystemService(UserManager::class.java).isUserUnlocked) return
    val prefs = context.getSharedPreferences(KeyboardSystemModule.PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KeyboardSystemModule.SETTINGS_KEY, null) ?: return
    if (raw == lastRaw) return
    try {
      val plain = KeyboardSystemModule.decrypt(raw) ?: if (raw.trimStart().startsWith("{")) {
        prefs.edit()
          .putString(KeyboardSystemModule.SETTINGS_KEY, KeyboardSystemModule.encrypt(raw))
          .apply()
        raw
      } else {
        return
      }
      val json = JSONObject(plain)
      settings = KeyboardSettings(
        theme = json.optString("theme", "system"),
        customTheme = readMap(json, "customTheme"),
        keyHeight = json.optString("keyHeight", "normal"),
        shuffleEnabled = json.optBoolean("shuffleEnabled", true),
        shuffleMode = json.optString("shuffleMode", "everyKey"),
        swapsEnabled = json.optBoolean("swapsEnabled", false),
        keyVibrate = json.optBoolean("keyVibrate", true),
        keyPopup = json.optBoolean("keyPopup", false),
        keySound = json.optBoolean("keySound", false),
        numberRow = json.optBoolean("numberRow", false),
        swaps = readMap(json, "swaps"),
      )
      lastRaw = raw
    } catch (_: Exception) {
      // Keep current settings if JSON is malformed
    }
  }

  private fun readMap(json: JSONObject, name: String): Map<String, String> {
    val saved = json.optJSONObject(name) ?: return emptyMap()
    return saved.keys().asSequence()
      .map { it to saved.optString(it, "") }
      .filter { it.second.isNotEmpty() }
      .toMap()
  }
}
