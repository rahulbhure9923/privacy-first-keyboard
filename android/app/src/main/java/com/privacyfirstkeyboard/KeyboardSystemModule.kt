package com.privacyfirstkeyboard

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.view.inputmethod.InputMethodManager
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.UiThreadUtil
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class KeyboardSystemModule(reactContext: ReactApplicationContext) :
  ReactContextBaseJavaModule(reactContext) {

  companion object {
    const val PREFS_NAME = "privacy_keyboard_prefs"
    const val SETTINGS_KEY = "keyboard_settings_v1"
    private const val MMKV_KEY_PREF = "mmkv_key_v1"
    private const val KEYSTORE_ALIAS = "privacy_keyboard_key"
    private const val GCM_IV_SIZE = 12
    private const val GCM_TAG_BITS = 128

    @Volatile
    private var cachedKey: SecretKey? = null

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
      cachedKey?.let { return it }
      val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
      (keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey)?.let {
        cachedKey = it
        return it
      }
      return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
        init(
          KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
          )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build(),
        )
        generateKey().also { cachedKey = it }
      }
    }

    internal fun encrypt(plain: String): String {
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
      val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
      return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    internal fun decrypt(encoded: String): String? = try {
      val data = Base64.decode(encoded, Base64.NO_WRAP)
      if (data.size <= GCM_IV_SIZE) {
        null
      } else {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
          Cipher.DECRYPT_MODE,
          getOrCreateKey(),
          GCMParameterSpec(GCM_TAG_BITS, data, 0, GCM_IV_SIZE),
        )
        String(cipher.doFinal(data, GCM_IV_SIZE, data.size - GCM_IV_SIZE), Charsets.UTF_8)
      }
    } catch (_: Exception) {
      cachedKey = null
      null
    }
  }

  override fun getName(): String = "KeyboardSystem"

  @ReactMethod
  fun openKeyboardSettings() {
    val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      reactApplicationContext.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
      // Ignore if device has no input method settings activity
    }
  }

  @ReactMethod
  fun showInputMethodPicker() {
    UiThreadUtil.runOnUiThread {
      val imm =
        reactApplicationContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
      imm?.showInputMethodPicker()
    }
  }

  @ReactMethod(isBlockingSynchronousMethod = true)
  fun getMmkvKey(): String {
    val prefs = reactApplicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val existing = prefs.getString(MMKV_KEY_PREF, null)
    if (existing != null) {
      val decrypted = decrypt(existing)
      if (decrypted != null && decrypted.length == 32) {
        return decrypted
      }
      throw IllegalStateException("Failed to decrypt stored MMKV key")
    }
    // 24 random bytes base64-encoded = exact 32 ASCII bytes required for MMKV AES-256
    val keyBytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
    val key = Base64.encodeToString(keyBytes, Base64.NO_WRAP)
    prefs.edit().putString(MMKV_KEY_PREF, encrypt(key)).apply()
    return key
  }

  @ReactMethod
  fun syncSettings(json: String) {
    try {
      reactApplicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(SETTINGS_KEY, encrypt(json))
        .apply()
    } catch (_: Exception) {
      // Avoid crashing the bridge thread on transient keystore errors
    }
  }

  @ReactMethod
  fun getKeyboardStatus(promise: Promise) {
    try {
      val pkg = reactApplicationContext.packageName
      val imm =
        reactApplicationContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
          ?: return promise.reject("KEYBOARD_STATUS_ERROR", "InputMethodManager unavailable")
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
