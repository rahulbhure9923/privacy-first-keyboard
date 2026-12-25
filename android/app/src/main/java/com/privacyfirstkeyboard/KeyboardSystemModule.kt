package com.privacyfirstkeyboard

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.UiThreadUtil

class KeyboardSystemModule(reactContext: ReactApplicationContext) :
  ReactContextBaseJavaModule(reactContext) {

  override fun getName(): String = "KeyboardSystem"

  @ReactMethod
  fun openKeyboardSettings() {
    val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    reactApplicationContext.startActivity(intent)
  }

  @ReactMethod
  fun showInputMethodPicker() {
    UiThreadUtil.runOnUiThread {
      val imm =
        reactApplicationContext.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
      imm.showInputMethodPicker()
    }
  }

  @ReactMethod
  fun syncSettings(json: String) {
    reactApplicationContext
      .getSharedPreferences("privacy_keyboard_prefs", Context.MODE_PRIVATE)
      .edit()
      .putString("keyboard_settings_v1", json)
      .apply()
  }

  @ReactMethod
  fun getKeyboardStatus(promise: Promise) {
    try {
      val pkg = reactApplicationContext.packageName
      val imm =
        reactApplicationContext.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
      val enabled = imm.enabledInputMethodList.any { it.packageName == pkg }
      val defaultIme = Settings.Secure.getString(
        reactApplicationContext.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD,
      )
      val selected = defaultIme?.startsWith("$pkg/") == true

      val result = Arguments.createMap().apply {
        putBoolean("enabled", enabled)
        putBoolean("selected", selected)
      }
      promise.resolve(result)
    } catch (e: Exception) {
      promise.reject("KEYBOARD_STATUS_ERROR", e.message, e)
    }
  }
}
