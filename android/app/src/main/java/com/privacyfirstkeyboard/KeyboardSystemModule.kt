package com.privacyfirstkeyboard

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.view.inputmethod.InputMethodManager
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.BaseActivityEventListener
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.UiThreadUtil
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

class KeyboardSystemModule(reactContext: ReactApplicationContext) :
  ReactContextBaseJavaModule(reactContext) {

  companion object {
    const val PREFS_NAME = "privacy_keyboard_prefs"
    const val SETTINGS_KEY = "keyboard_settings_v1"
    private const val MMKV_KEY_PREF = "mmkv_key_v1"
    // Must match ENCRYPTED_STORAGE_ID in useKeyboardSettings.tsx
    private const val MMKV_FILE = "mmkv/privacy-keyboard-settings-v2"
    private const val KEYSTORE_ALIAS = "privacy_keyboard_key"
    private const val GCM_IV_SIZE = 12
    private const val GCM_TAG_BITS = 128
    private const val PICK_PHOTO_REQUEST = 7301

    // Tells the app when the keyboard's own buttons change a setting.
    internal var onKeyboardSave: ((String) -> Unit)? = null

    // Tells an open keyboard when the app changes a setting.
    internal var onAppSave: (() -> Unit)? = null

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

    private fun decryptOrThrow(encoded: String): String {
      val data = Base64.decode(encoded, Base64.NO_WRAP)
      require(data.size > GCM_IV_SIZE)
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(
        Cipher.DECRYPT_MODE,
        getOrCreateKey(),
        GCMParameterSpec(GCM_TAG_BITS, data, 0, GCM_IV_SIZE),
      )
      return String(cipher.doFinal(data, GCM_IV_SIZE, data.size - GCM_IV_SIZE), Charsets.UTF_8)
    }

    internal fun decrypt(encoded: String): String? = try {
      decryptOrThrow(encoded)
    } catch (_: Exception) {
      cachedKey = null
      null
    }
  }

  private var photoPromise: Promise? = null
  private val photoListener = object : BaseActivityEventListener() {
    override fun onActivityResult(activity: Activity, requestCode: Int, resultCode: Int, data: Intent?) {
      if (requestCode != PICK_PHOTO_REQUEST) return
      val promise = photoPromise ?: return
      photoPromise = null
      val uri = data?.data ?: data?.clipData?.getItemAt(0)?.uri
      if (resultCode != Activity.RESULT_OK || uri == null) {
        promise.resolve(null)
        return
      }
      Thread {
        try {
          val (file, ratio) = ThemePhotos.save(reactApplicationContext, uri)
          promise.resolve(
            Arguments.createMap().apply {
              putString("photo", file.path)
              putDouble("photoRatio", ratio.toDouble())
            },
          )
        } catch (e: Exception) {
          promise.reject("PHOTO_ERROR", e.message, e)
        } catch (e: OutOfMemoryError) {
          promise.reject("PHOTO_ERROR", "The photo is too large", e)
        }
      }.start()
    }
  }

  override fun getName(): String = "KeyboardSystem"

  override fun initialize() {
    super.initialize()
    reactApplicationContext.addActivityEventListener(photoListener)
    onKeyboardSave = { json ->
      if (reactApplicationContext.hasActiveReactInstance()) {
        reactApplicationContext.emitDeviceEvent("keyboardSettingsSaved", json)
      }
    }
  }

  override fun invalidate() {
    onKeyboardSave = null
    reactApplicationContext.removeActivityEventListener(photoListener)
    super.invalidate()
  }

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

  // Android's photo picker shares only the photo the user taps, so no permission is needed.
  @ReactMethod
  fun pickPhoto(promise: Promise) {
    val activity = reactApplicationContext.currentActivity
      ?: return promise.reject("PHOTO_ERROR", "The app is not open")
    photoPromise?.resolve(null)
    photoPromise = promise
    try {
      val intent = PickVisualMedia().createIntent(activity, PickVisualMediaRequest(PickVisualMedia.ImageOnly))
      activity.startActivityForResult(intent, PICK_PHOTO_REQUEST)
    } catch (e: ActivityNotFoundException) {
      photoPromise = null
      promise.reject("PHOTO_ERROR", e.message, e)
    }
  }

  @ReactMethod(isBlockingSynchronousMethod = true)
  fun getMmkvKey(): String {
    val prefs = reactApplicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val existing = prefs.getString(MMKV_KEY_PREF, null)
    if (existing != null) {
      try {
        return decrypt(existing) ?: decryptOrThrow(existing)
      } catch (_: AEADBadTagException) {
        // The original Keystore key is gone, so the saved settings are unreadable: start with defaults.
        // Any other error may be temporary, so it is thrown and nothing is deleted.
        File(reactApplicationContext.filesDir, MMKV_FILE).delete()
        File(reactApplicationContext.filesDir, "$MMKV_FILE.crc").delete()
        prefs.edit().remove(SETTINGS_KEY).apply()
      }
    }
    // 24 random bytes base64-encoded = exact 32 ASCII bytes required for MMKV AES-256
    val keyBytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
    val key = Base64.encodeToString(keyBytes, Base64.NO_WRAP)
    prefs.edit().putString(MMKV_KEY_PREF, encrypt(key)).apply()
    return key
  }

  @ReactMethod(isBlockingSynchronousMethod = true)
  fun getSyncedSettings(): String? =
    reactApplicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(SETTINGS_KEY, null)
      ?.let { decrypt(it) }

  @ReactMethod
  fun syncSettings(json: String) {
    try {
      reactApplicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(SETTINGS_KEY, encrypt(json))
        .apply()
      onAppSave?.invoke()
      val photo = JSONObject(json).optJSONObject("customTheme")?.optString("photo").orEmpty()
      ThemePhotos.deleteAllExcept(reactApplicationContext, File(photo).name)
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
