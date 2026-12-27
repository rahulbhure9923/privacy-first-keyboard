package com.privacyfirstkeyboard

import android.content.Context
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.TextView

/** Vibration, sound and the letter popup when a key is pressed. */
internal class KeyFeedback(
  private val context: Context,
  private val state: KeyboardState,
  private val store: SettingsStore,
) {
  var root: ViewGroup? = null
  private var popupView: TextView? = null
  private var popupKey: View? = null

  fun press(key: View, contentDesc: String?, popupText: String?) {
    // Nothing in password boxes: it would help people nearby follow the typing.
    if (state.secretBox == true) return
    if (store.settings.keyVibrate) key.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    if (store.settings.keySound) {
      val sound = when (contentDesc) {
        "Space" -> AudioManager.FX_KEYPRESS_SPACEBAR
        "Backspace" -> AudioManager.FX_KEYPRESS_DELETE
        "Enter" -> AudioManager.FX_KEYPRESS_RETURN
        else -> AudioManager.FX_KEYPRESS_STANDARD
      }
      // -1 is the phone's default volume for key sounds.
      context.getSystemService(AudioManager::class.java).playSoundEffect(sound, -1f)
    }
    if (store.settings.keyPopup && popupText != null) showPopup(key, popupText)
  }

  private fun showPopup(key: View, text: String) {
    val root = root ?: return
    hidePopup(popupKey)
    val t = themeFor(context, store.settings.theme)
    val popup = TextView(context).apply {
      this.text = text
      setTextColor(t.activeText)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
      gravity = Gravity.CENTER
      background = GradientDrawable().apply {
        setColor(t.activeKey)
        cornerRadius = context.dp(9f).toFloat()
      }
    }
    val spot = Rect()
    key.getDrawingRect(spot)
    root.offsetDescendantRectToMyCoords(key, spot)
    val width = maxOf(key.width, context.dp(48f))
    val height = context.dp(50f)
    val left = (spot.centerX() - width / 2).coerceIn(0, maxOf(0, root.width - width))
    val top = maxOf(0, spot.top - height - context.dp(3f))
    popup.measure(
      View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
    )
    popup.layout(left, top, left + width, top + height)
    root.overlay.add(popup)
    popupView = popup
    popupKey = key
  }

  fun hidePopup(key: View? = popupKey) {
    if (key == null || key !== popupKey) return
    popupView?.let { root?.overlay?.remove(it) }
    popupView = null
    popupKey = null
  }
}
