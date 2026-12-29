package com.privacyfirstkeyboard

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

/** The kinds of keys, what each one does, and how they change while typing. */
internal class KeyboardKeys(
  private val context: InputMethodService,
  private val store: SettingsStore,
  private val shuffler: KeyShuffler,
  private val state: KeyboardState,
  private val typing: TypingActions,
  private val keyView: KeyView,
) {
  private data class CharKeyViews(val label: TextView, val dot: View?, val hint: View?)
  private data class ToggleViews(val btn: FrameLayout, val icon: ImageView, val bar: View)

  // Set by the service: draws the keyboard again when a key opens another page.
  var onLayoutChange: () -> Unit = {}
  private var lastShiftAt = 0L
  private val charKeyViews = mutableListOf<CharKeyViews>()
  private val numberRowViews = mutableListOf<TextView>()
  private var shuffleToggleViews: ToggleViews? = null
  private var swapsToggleViews: ToggleViews? = null
  private var shiftKeyView: FrameLayout? = null
  private var shiftIconView: ImageView? = null
  private var shiftLabelView: TextView? = null
  private var capsBarView: View? = null
  private var symLabelView: TextView? = null
  private var globeKeyView: FrameLayout? = null
  private var globeLabelView: TextView? = null
  private var enterKeyView: FrameLayout? = null

  private fun dp(value: Float): Int = context.dp(value)

  fun clear() {
    charKeyViews.clear()
    numberRowViews.clear()
    shuffleToggleViews = null
    swapsToggleViews = null
    shiftKeyView = null
    shiftIconView = null
    shiftLabelView = null
    capsBarView = null
    symLabelView = null
    globeKeyView = null
    globeLabelView = null
    enterKeyView = null
  }

  fun update() {
    val chars = state.currentChars()
    val count = minOf(charKeyViews.size, chars.length)
    for (i in 0 until count) {
      val ch = chars[i].toString()
      val views = charKeyViews[i]
      val label = if (!state.sym && state.shift) ch.uppercase(Locale.ROOT) else ch
      views.label.text = label
      (views.label.parent as View).contentDescription = label
      views.dot?.visibility =
        if (!state.sym && state.swapsOn && store.settings.swaps.containsKey(ch)) View.VISIBLE else View.INVISIBLE
      views.hint?.visibility = if (typing.canHoldForNumber()) View.VISIBLE else View.INVISIBLE
    }
    numberRowViews.forEachIndexed { i, view ->
      view.text = state.currentDigits()[i].toString()
      (view.parent as View).contentDescription = view.text
    }
    symLabelView?.let {
      it.text = if (state.sym) "abc" else "123"
      (it.parent as View).contentDescription = it.text
    }
    val t = themeFor(context, store.settings)
    updateToggle(shuffleToggleViews, state.shuffleOn, t)
    updateToggle(swapsToggleViews, state.swapsOn, t)
    (shiftKeyView?.background as? GradientDrawable)?.setColor(
      if (state.shift && !state.sym) t.activeKey else t.specialKey,
    )
    shiftIconView?.imageTintList = ColorStateList.valueOf(if (state.shift) t.activeText else t.text)
    shiftIconView?.visibility = if (state.sym) View.INVISIBLE else View.VISIBLE
    shiftLabelView?.text = if (!state.sym) "" else if (state.symPage2) "123" else "=\\<"
    globeKeyView?.getChildAt(0)?.visibility = if (state.sym) View.INVISIBLE else View.VISIBLE
    globeLabelView?.text = if (state.sym) "12\n34" else ""
    globeKeyView?.contentDescription = if (state.sym) "Number pad" else "Switch keyboard"
    capsBarView?.visibility = if (state.capsLock && !state.sym) View.VISIBLE else View.INVISIBLE
    shiftKeyView?.contentDescription = when {
      state.sym -> if (state.symPage2) "Numbers" else "More symbols"
      state.capsLock -> "Caps lock on"
      else -> "Shift"
    }
    updateEnterKey()
  }

  private fun updateEnterKey() {
    val (icon, name) = when (enterAction()) {
      EditorInfo.IME_ACTION_SEARCH -> R.drawable.ic_key_search to "Search"
      EditorInfo.IME_ACTION_SEND -> R.drawable.ic_key_send to "Send"
      EditorInfo.IME_ACTION_GO -> R.drawable.ic_key_next to "Go"
      EditorInfo.IME_ACTION_NEXT -> R.drawable.ic_key_next to "Next"
      EditorInfo.IME_ACTION_DONE -> R.drawable.ic_key_done to "Done"
      else -> R.drawable.ic_key_enter to "Enter"
    }
    (enterKeyView?.getChildAt(0) as? ImageView)?.setImageResource(icon)
    enterKeyView?.contentDescription = name
  }

  // What the text box wants Enter to do. Null when it should be a plain Enter.
  private fun enterAction(): Int? {
    val imeOptions = context.currentInputEditorInfo?.imeOptions ?: 0
    if (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) return null
    return (imeOptions and EditorInfo.IME_MASK_ACTION).takeIf {
      it != EditorInfo.IME_ACTION_NONE && it != EditorInfo.IME_ACTION_UNSPECIFIED
    }
  }

  fun buildShuffleToggle(t: ThemeColors): View =
    buildTopToggle(R.drawable.ic_key_shuffle, "Toggle shuffle", state.shuffleOn, t, { shuffleToggleViews = it }) {
      state.shuffleOn = !state.shuffleOn
      shuffler.reset(state.shuffleOn)
      update()
      // Password boxes always start shuffled, so a tap there is for that box only.
      if (state.secretBox != true) store.save { copy(shuffleEnabled = state.shuffleOn) }
    }

  fun buildSwapsToggle(t: ThemeColors): View =
    buildTopToggle(R.drawable.ic_key_swap, "Toggle swaps", state.swapsOn, t, { swapsToggleViews = it }) {
      state.swapsOn = !state.swapsOn
      update()
      store.save { copy(swapsEnabled = state.swapsOn) }
    }

  fun buildThemesButton(t: ThemeColors): View =
    buildTopToggle(R.drawable.ic_key_theme, "Themes", false, t, {}) { openApp("themes") }

  fun buildSettingsButton(t: ThemeColors): View =
    buildTopToggle(R.drawable.ic_key_settings, "Settings", false, t, {}) { openApp("menu") }

  // App.tsx turns the link into a screen.
  private fun openApp(screen: String) {
    val link = Uri.parse("privacykeyboard://$screen")
    context.requestHideSelf(0)
    context.startActivity(
      Intent(Intent.ACTION_VIEW, link, context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
  }

  fun buildCharKey(
    index: Int,
    width: Int,
    height: Int,
    t: ThemeColors,
    rightMargin: Int,
  ): View {
    val chars = state.currentChars()
    val ch = chars[index].toString()
    val label = if (!state.sym && state.shift) ch.uppercase(Locale.ROOT) else ch
    val hasSwap = !state.sym && state.swapsOn && store.settings.swaps.containsKey(ch)
    return keyView.build(
      label = label,
      width = width,
      height = height,
      bgColor = t.key,
      textColor = t.text,
      edgeColor = t.edge,
      rimColor = t.rim,
      fontSizeSp = if (state.isPad()) 24f else 21f,
      rightMargin = rightMargin,
      dotColor = t.dot,
      dotVisible = hasSwap,
      pressOnDown = true,
      extraLeft = when {
        state.userPad -> 0
        state.padKeys != null -> if (index < 9 && index % 3 == 0) dp(5f) else 0
        index == 0 || index == 10 -> dp(24f)
        index == 19 -> dp(5f)
        else -> 0
      },
      extraRight = when {
        state.isPad() -> 0
        index == 9 || index == 18 -> dp(24f)
        index == 25 -> dp(5f)
        else -> 0
      },
      onHold = if (index < 10 && !state.isPad()) ({ typing.typeHeldNumber(index) }) else null,
      onCreated = { key, tv, dot ->
        val hint = if (index < 10 && !state.isPad()) {
          TextView(context).apply {
            text = DEFAULT_DIGITS[index].toString()
            setTextColor(t.text)
            alpha = 0.6f
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            layoutParams = FrameLayout.LayoutParams(
              FrameLayout.LayoutParams.WRAP_CONTENT,
              FrameLayout.LayoutParams.WRAP_CONTENT,
            ).apply { marginStart = dp(4f) }
          }
        } else {
          null
        }
        if (hint != null) key.addView(hint)
        if (tv != null) charKeyViews.add(CharKeyViews(tv, dot, hint))
      },
    ) {
      val shown = state.currentChars()
      if (index < shown.length) {
        val currentCh = shown[index].toString()
        var out = if (!state.sym && state.swapsOn) store.settings.swaps[currentCh] ?: currentCh else currentCh
        if (state.shift && !state.sym) {
          out = out.uppercase(Locale.ROOT)
        }
        val reshuffle = state.shuffleOn && store.settings.shuffleMode != "onOpen" && !state.sym
        val hadShift = state.shift
        state.shift = state.capsLock
        state.manualShift = false
        lastShiftAt = 0L
        typing.typedLetter = !state.sym && !state.isPad()
        context.currentInputConnection?.commitText(out, 1)
        if (reshuffle && state.isPad()) {
          shuffler.moveDigits(currentCh[0])
        } else if (reshuffle) {
          shuffler.moveLetters(currentCh[0])
        }
        if (reshuffle || hadShift != state.shift) update()
      }
    }
  }

  fun buildNumberRowKey(
    index: Int,
    width: Int,
    height: Int,
    t: ThemeColors,
    rightMargin: Int,
  ): View =
    keyView.build(
      label = DEFAULT_DIGITS[index].toString(),
      width = width,
      height = height,
      bgColor = t.specialKey,
      textColor = t.text,
      edgeColor = t.edge,
      rimColor = t.rim,
      fontSizeSp = 19f,
      rightMargin = rightMargin,
      pressOnDown = true,
      extraLeft = if (index == 0) dp(5f) else 0,
      extraRight = if (index == 9) dp(5f) else 0,
      onCreated = { _, tv, _ -> if (tv != null) numberRowViews.add(tv) },
    ) {
      val digit = state.currentDigits()[index]
      context.currentInputConnection?.commitText(digit.toString(), 1)
      if (state.shuffleOn && store.settings.shuffleMode != "onOpen") {
        shuffler.moveDigits(digit)
        update()
      }
    }

  fun buildShiftKey(width: Int, height: Int, t: ThemeColors): View =
    keyView.build(
      label = "",
      width = width,
      height = height,
      bgColor = if (state.shift) t.activeKey else t.specialKey,
      textColor = if (state.shift) t.activeText else t.text,
      edgeColor = t.edge,
      rimColor = t.rim,
      fontSizeSp = 20f,
      rightMargin = 0,
      iconRes = R.drawable.ic_key_shift,
      iconSizeDp = 22f,
      contentDesc = "Shift",
      onCreated = { key, _, _ ->
        shiftKeyView = key
        shiftIconView = key.getChildAt(0) as? ImageView
        shiftLabelView = TextView(context).apply {
          setTextColor(t.text)
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
          gravity = Gravity.CENTER
        }
        key.addView(shiftLabelView)
        capsBarView = View(context).apply {
          background = GradientDrawable().apply {
            setColor(t.activeText)
            cornerRadius = dp(2f).toFloat()
          }
          layoutParams = FrameLayout.LayoutParams(dp(14f), dp(3f)).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(5f)
          }
        }
        key.addView(capsBarView)
      },
    ) {
      if (state.sym) {
        state.symPage2 = !state.symPage2
      } else {
        val now = SystemClock.uptimeMillis()
        state.capsLock = !state.capsLock && now - lastShiftAt <= ViewConfiguration.getDoubleTapTimeout()
        state.shift = state.capsLock || !state.shift
        state.manualShift = true
        lastShiftAt = now
      }
      update()
    }

  fun buildSymbolsKey(width: Int, height: Int, t: ThemeColors, rightMargin: Int): View =
    keyView.build(
      label = if (state.sym) "abc" else "123",
      width = width,
      height = height,
      bgColor = t.specialKey,
      textColor = t.text,
      edgeColor = t.edge,
      rimColor = t.rim,
      fontSizeSp = 15f,
      rightMargin = rightMargin,
      onCreated = { _, tv, _ -> symLabelView = tv },
    ) {
      state.sym = !state.sym
      state.symPage2 = false
      state.shift = typing.wantsCapital() ?: state.capsLock
      update()
    }

  fun buildGlobeKey(width: Int, height: Int, t: ThemeColors, rightMargin: Int): View =
    keyView.build(
      label = "",
      width = width,
      height = height,
      bgColor = t.specialKey,
      textColor = t.text,
      edgeColor = t.edge,
      rimColor = t.rim,
      fontSizeSp = 16f,
      rightMargin = rightMargin,
      iconRes = R.drawable.ic_key_globe,
      iconSizeDp = 20f,
      contentDesc = "Switch keyboard",
      onCreated = { key, _, _ ->
        globeKeyView = key
        globeLabelView = TextView(context).apply {
          setTextColor(t.text)
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
          gravity = Gravity.CENTER
        }
        key.addView(globeLabelView)
      },
    ) {
      if (state.sym) {
        state.sym = false
        state.userPad = true
        onLayoutChange()
        update()
      } else {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
      }
    }

  fun buildSpaceKey(height: Int, t: ThemeColors, rightMargin: Int): View =
    keyView.build(
      label = "English",
      width = 0,
      height = height,
      bgColor = t.key,
      textColor = t.text,
      edgeColor = t.edge,
      rimColor = t.rim,
      fontSizeSp = 15f,
      rightMargin = rightMargin,
      weight = 1f,
      contentDesc = "Space",
      pressOnDown = true,
      onMove = { typing.slideCursor(it) },
      onUp = { typing.spaceUp() },
    ) {
      typing.spaceDown()
    }

  fun buildTextKey(
    text: String,
    width: Int,
    height: Int,
    t: ThemeColors,
    rightMargin: Int,
    label: String = text,
    contentDesc: String = text,
  ): View =
    keyView.build(
      label = label,
      width = width,
      height = height,
      bgColor = t.specialKey,
      textColor = t.text,
      edgeColor = t.edge,
      rimColor = t.rim,
      fontSizeSp = 20f,
      rightMargin = rightMargin,
      contentDesc = contentDesc,
      pressOnDown = true,
    ) {
      context.currentInputConnection?.commitText(text, 1)
    }

  fun buildBackspaceKey(width: Int, height: Int, t: ThemeColors): View =
    keyView.build(
      label = "",
      width = width,
      height = height,
      bgColor = t.specialKey,
      textColor = t.text,
      edgeColor = t.edge,
      rimColor = t.rim,
      fontSizeSp = 19f,
      rightMargin = 0,
      iconRes = R.drawable.ic_key_backspace,
      iconSizeDp = 23f,
      contentDesc = "Backspace",
      repeatOnHold = true,
    ) {
      typing.sendBackspace()
    }

  fun buildEnterKey(width: Int, height: Int, t: ThemeColors): View =
    keyView.build(
      label = "",
      width = width,
      height = height,
      bgColor = t.activeKey,
      textColor = t.activeText,
      edgeColor = t.edge,
      rimColor = t.rim,
      fontSizeSp = 20f,
      rightMargin = 0,
      iconRes = R.drawable.ic_key_enter,
      iconSizeDp = 22f,
      contentDesc = "Enter",
      onCreated = { key, _, _ -> enterKeyView = key },
    ) {
      val ic = context.currentInputConnection
      if (ic != null) {
        val action = enterAction()
        if (action != null) {
          ic.performEditorAction(action)
        } else {
          ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
          ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
      }
    }

  fun buildLeavePadKey(
    label: String,
    width: Int,
    height: Int,
    t: ThemeColors,
    rightMargin: Int,
    openSymbols: Boolean,
  ): View =
    keyView.build(
      label = label,
      width = width,
      height = height,
      bgColor = t.specialKey,
      textColor = t.text,
      edgeColor = t.edge,
      rimColor = t.rim,
      fontSizeSp = 15f,
      rightMargin = rightMargin,
    ) {
      state.userPad = false
      state.sym = openSymbols
      onLayoutChange()
      update()
    }

  private fun buildTopToggle(
    iconRes: Int,
    contentDesc: String,
    active: Boolean,
    t: ThemeColors,
    onCreated: (ToggleViews) -> Unit,
    onClick: () -> Unit,
  ): FrameLayout {
    val bg = GradientDrawable().apply {
      setColor(if (active) t.activeKey else t.specialKey)
      cornerRadius = dp(9f).toFloat()
      setStroke(dp(1f), t.rim)
    }
    val btn = FrameLayout(context).apply {
      background = bg
      contentDescription = contentDesc
      layoutParams = LinearLayout.LayoutParams(dp(48f), dp(44f))
      setOnClickListener { onClick() }
    }
    val icon = ImageView(context).apply {
      setImageResource(iconRes)
      imageTintList = ColorStateList.valueOf(if (active) t.activeText else t.text)
      scaleType = ImageView.ScaleType.FIT_CENTER
      layoutParams = FrameLayout.LayoutParams(dp(22f), dp(22f)).apply {
        gravity = Gravity.CENTER
        bottomMargin = dp(3f)
      }
    }
    btn.addView(icon)
    val bar = View(context).apply {
      background = GradientDrawable().apply {
        setColor(t.activeText)
        cornerRadius = dp(2f).toFloat()
      }
      visibility = if (active) View.VISIBLE else View.GONE
      layoutParams = FrameLayout.LayoutParams(dp(14f), dp(3f)).apply {
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        bottomMargin = dp(5f)
      }
    }
    btn.addView(bar)
    onCreated(ToggleViews(btn, icon, bar))
    return btn
  }

  private fun updateToggle(views: ToggleViews?, active: Boolean, t: ThemeColors) {
    views ?: return
    (views.btn.background as? GradientDrawable)?.setColor(if (active) t.activeKey else t.specialKey)
    views.icon.imageTintList = ColorStateList.valueOf(if (active) t.activeText else t.text)
    (views.bar.background as? GradientDrawable)?.setColor(t.activeText)
    views.bar.visibility = if (active) View.VISIBLE else View.GONE
  }
}
