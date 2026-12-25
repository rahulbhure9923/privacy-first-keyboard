package com.privacyfirstkeyboard

import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

class PrivacyKeyboardService : InputMethodService() {
  override fun onCreateInputView(): View {
    val container = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setBackgroundColor(Color.parseColor("#1E1E1E"))
      setPadding(32, 48, 32, 48)
      gravity = Gravity.CENTER
    }
    val label = TextView(this).apply {
      text = "Privacy Keyboard"
      setTextColor(Color.WHITE)
      textSize = 16f
      gravity = Gravity.CENTER
    }
    container.addView(label)
    return container
  }
}
