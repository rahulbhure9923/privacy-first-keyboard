package com.privacyfirstkeyboard

import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout

class PrivacyKeyboardService : InputMethodService() {

  private val store = SettingsStore(this)
  private val shuffler = KeyShuffler()
  private val state = KeyboardState(shuffler)
  private val typing = TypingActions(this, state)
  private val feedback = KeyFeedback(this, state, store)
  private val keys = KeyboardKeys(this, store, shuffler, state, typing, KeyView(this, typing, feedback))
  private val layouts = KeyboardLayouts(this, store, state, keys)

  override fun onUpdateSelection(
    oldSelStart: Int,
    oldSelEnd: Int,
    newSelStart: Int,
    newSelEnd: Int,
    candidatesStart: Int,
    candidatesEnd: Int,
  ) {
    super.onUpdateSelection(
      oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd,
    )
    typing.hasSelection = newSelStart != newSelEnd
    // Right after a letter the answer is always "no", so don't slow typing by asking the app.
    val inputType = currentInputEditorInfo?.inputType ?: 0
    val skip = typing.typedLetter && inputType and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS == 0
    typing.typedLetter = false
    if (skip || !isInputViewShown) return
    val capital = typing.wantsCapital() ?: return
    if (capital != state.shift) {
      state.shift = capital
      keys.update()
    }
  }

  override fun onFinishInputView(finishingInput: Boolean) {
    typing.stopDeleting()
    feedback.hidePopup()
    super.onFinishInputView(finishingInput)
  }

  override fun onCreateInputView(): View {
    store.load()
    val root = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
      )
      setOnApplyWindowInsetsListener { v, insets ->
        val bottom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          // captionBar is Android's own row with the hide and globe icons; bottomPad() already adds 12dp.
          maxOf(
            insets.getInsets(WindowInsets.Type.navigationBars()).bottom,
            insets.getInsets(WindowInsets.Type.captionBar()).bottom - dp(12f),
          )
        } else {
          @Suppress("DEPRECATION")
          insets.systemWindowInsetBottom
        }
        if (bottom != layouts.navBottomInset) {
          layouts.navBottomInset = bottom
          v.setPadding(0, dp(5f), 0, layouts.bottomPad())
        }
        insets
      }
    }
    // In landscape the camera cutout can make the keyboard narrower than the screen.
    root.addOnLayoutChangeListener { v, left, _, right, _, _, _, _, _ ->
      if (right - left != layouts.renderedWidth) {
        v.post {
          layouts.render()
          keys.update()
        }
      }
    }
    layouts.root = root
    keys.onLayoutChange = { layouts.render() }
    feedback.root = root
    KeyboardSystemModule.onAppSave = { root.post { applyAppSettings() } }
    layouts.render()
    return root
  }

  override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
    super.onStartInputView(info, restarting)
    store.load()
    val inputType = info?.inputType ?: 0
    state.padKeys = when (inputType and InputType.TYPE_MASK_CLASS) {
      InputType.TYPE_CLASS_NUMBER -> "-,."
      InputType.TYPE_CLASS_PHONE -> "+*#"
      InputType.TYPE_CLASS_DATETIME -> "-/:"
      else -> null
    }
    if (state.padKeys != null) state.sym = false
    val secret = isSecretBox(inputType)
    // "restarting" is the same box again, for example after the app cleared its text.
    val newBox = !restarting || secret != state.secretBox
    if (newBox) {
      state.shuffleOn = secret || store.settings.shuffleEnabled
      state.swapsOn = store.settings.swapsEnabled
      state.capsLock = false
      state.manualShift = false
      state.userPad = false
    }
    state.secretBox = secret
    typing.hasSelection = info != null && info.initialSelStart != info.initialSelEnd
    state.shift = typing.wantsCapital() ?: state.capsLock
    if (!state.shuffleOn || (newBox && store.settings.shuffleMode == "onOpen") || shuffler.order == DEFAULT_ORDER) {
      shuffler.reset(state.shuffleOn)
    }
    layouts.renderIfChanged()
    keys.update()
  }

  private fun applyAppSettings() {
    if (!isInputViewShown) return
    val old = store.settings
    store.load()
    if (store.settings.shuffleEnabled != old.shuffleEnabled || store.settings.shuffleMode != old.shuffleMode) {
      state.shuffleOn = state.secretBox == true || store.settings.shuffleEnabled
      shuffler.reset(state.shuffleOn)
    }
    if (store.settings.swapsEnabled != old.swapsEnabled) state.swapsOn = store.settings.swapsEnabled
    layouts.renderIfChanged()
    keys.update()
  }

  override fun onDestroy() {
    KeyboardSystemModule.onAppSave = null
    super.onDestroy()
  }
}
