package com.privacyfirstkeyboard

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.UserManager
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.security.SecureRandom
import java.util.Locale

class PrivacyKeyboardService : InputMethodService() {

  private data class ThemeColors(
    val tray: Int,
    val key: Int,
    val text: Int,
    val specialKey: Int,
    val activeKey: Int,
    val activeText: Int,
    val edge: Int,
    val dot: Int,
  )

  private data class Settings(
    val theme: String = "classic",
    val keyHeight: String = "normal",
    val shuffleEnabled: Boolean = true,
    val shuffleMode: String = "everyKey",
    val swapsEnabled: Boolean = false,
    val swaps: Map<String, String> = emptyMap(),
  )

  private val defaultOrder = "qwertyuiopasdfghjklzxcvbnm"
  private val symbols = "1234567890@#₹_&-+()*\"':;!?"
  private val secureRandom = SecureRandom()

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
      activeKey = Color.parseColor("#C27A26"),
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
  )

  private var settings = Settings()
  private var lastRaw: String? = null
  private var order = defaultOrder
  private var shuffleOn = true
  private var swapsOn = false
  private var shift = false
  private var sym = false
  private data class CharKeyViews(val label: TextView, val dot: View?)
  private data class ToggleViews(val btn: FrameLayout, val icon: ImageView, val bar: View)

  private var rootContainer: LinearLayout? = null
  private val charKeyViews = mutableListOf<CharKeyViews>()
  private var shuffleToggleViews: ToggleViews? = null
  private var swapsToggleViews: ToggleViews? = null
  private var shiftKeyView: FrameLayout? = null
  private var shiftIconView: ImageView? = null
  private var symLabelView: TextView? = null
  private var navBottomInset: Int = 0
  private val deleteHandler = Handler(Looper.getMainLooper())
  private val deleteRepeatRunnable = object : Runnable {
    override fun run() {
      sendBackspace()
      deleteHandler.postDelayed(this, 60L)
    }
  }

  private fun sendBackspace() {
    currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
    currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
  }

  override fun onFinishInputView(finishingInput: Boolean) {
    deleteHandler.removeCallbacks(deleteRepeatRunnable)
    super.onFinishInputView(finishingInput)
  }

  override fun onCreateInputView(): View {
    loadSettings()
    shuffleOn = settings.shuffleEnabled
    swapsOn = settings.swapsEnabled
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
        if (bottom != navBottomInset) {
          navBottomInset = bottom
          v.setPadding(0, dp(5f), 0, bottomPad())
        }
        insets
      }
    }
    rootContainer = root
    renderKeyboard()
    return root
  }

  override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
    super.onStartInputView(info, restarting)
    val old = settings
    loadSettings()
    shuffleOn = settings.shuffleEnabled
    swapsOn = settings.swapsEnabled
    shift = false
    val firstEveryKey = settings.shuffleMode == "everyKey" && order == defaultOrder
    if (shuffleOn && (settings.shuffleMode == "onOpen" || firstEveryKey)) {
      order = shuffleLetters(order, null)
    } else if (!shuffleOn) {
      order = defaultOrder
    }
    if (settings.theme != old.theme || settings.keyHeight != old.keyHeight) {
      renderKeyboard()
    } else {
      updateCharKeys()
    }
  }

  private fun loadSettings() {
    // After a restart, saved settings can't be read until the first unlock, so use the defaults.
    if (!getSystemService(UserManager::class.java).isUserUnlocked) return
    val prefs = getSharedPreferences(KeyboardSystemModule.PREFS_NAME, Context.MODE_PRIVATE)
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
      val swapsMap = mutableMapOf<String, String>()
      val swapsObj = json.optJSONObject("swaps")
      if (swapsObj != null) {
        val keys = swapsObj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val v = swapsObj.optString(k, "")
          if (v.isNotEmpty()) swapsMap[k] = v
        }
      }
      settings = Settings(
        theme = json.optString("theme", "classic"),
        keyHeight = json.optString("keyHeight", "normal"),
        shuffleEnabled = json.optBoolean("shuffleEnabled", true),
        shuffleMode = json.optString("shuffleMode", "everyKey"),
        swapsEnabled = json.optBoolean("swapsEnabled", false),
        swaps = swapsMap,
      )
      lastRaw = raw
    } catch (_: Exception) {
      // Keep current settings if JSON is malformed
    }
  }

  private fun themeFor(name: String): ThemeColors = themes[name] ?: classicTheme

  private fun dp(value: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

  // Half of the 9dp row gap belongs to the keys above it, half to the keys below.
  private fun gapAbove(): Int = dp(9f) / 2
  private fun gapBelow(): Int = dp(9f) - gapAbove()
  private fun bottomPad(): Int = dp(12f) - gapBelow() + navBottomInset

  private fun keyHeightPx(): Int = when (settings.keyHeight) {
    "compact" -> dp(40f)
    "tall" -> dp(52f)
    else -> dp(46f)
  }

  private fun shuffleLetters(prev: String, avoidChar: Char?): String {
    val prevIdx = if (avoidChar != null) prev.indexOf(avoidChar) else -1
    var next = prev
    for (attempt in 0 until 20) {
      val chars = defaultOrder.toCharArray()
      for (i in chars.size - 1 downTo 1) {
        val j = secureRandom.nextInt(i + 1)
        val tmp = chars[i]
        chars[i] = chars[j]
        chars[j] = tmp
      }
      next = String(chars)
      if (next != prev && (avoidChar == null || prevIdx < 0 || next.indexOf(avoidChar) != prevIdx)) {
        return next
      }
    }
    return next
  }

  private fun renderKeyboard() {
    val root = rootContainer ?: return
    root.removeAllViews()
    charKeyViews.clear()
    shuffleToggleViews = null
    swapsToggleViews = null
    shiftKeyView = null
    shiftIconView = null

    val t = themeFor(settings.theme)
    val h = keyHeightPx()
    val sidePad = dp(5f)
    val keyGap = dp(5.5f)
    val screenW = resources.displayMetrics.widthPixels
    val keyW = ((screenW - 2 * sidePad - 9 * keyGap) / 10).coerceAtLeast(dp(26f))
    val specialW = dp(52f)
    val row3KeyW = ((screenW - 2 * sidePad - 2 * specialW - 6 * keyGap) / 7).coerceIn(dp(24f), keyW)

    root.setBackgroundColor(t.tray)
    root.setPadding(0, dp(5f), 0, bottomPad())

    // Top bar: Shuffle & Swaps toggles
    val topBar = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      ).apply { bottomMargin = dp(7f) - gapAbove() }
      setPadding(sidePad, 0, sidePad, 0)
    }
    topBar.addView(
      buildTopToggle(R.drawable.ic_key_shuffle, "Toggle shuffle", shuffleOn, t, { shuffleToggleViews = it }) {
        shuffleOn = !shuffleOn
        order = if (shuffleOn) shuffleLetters(order, null) else defaultOrder
        updateCharKeys()
      },
    )
    topBar.addView(
      buildTopToggle(R.drawable.ic_key_swap, "Toggle swaps", swapsOn, t, { swapsToggleViews = it }) {
        swapsOn = !swapsOn
        updateCharKeys()
      }.apply {
        (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(6f)
      },
    )
    root.addView(topBar)

    val chars = if (sym) symbols else if (shuffleOn) order else defaultOrder

    // Row 1: 10 keys
    val row1 = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_HORIZONTAL
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      )
      setPadding(sidePad, 0, sidePad, 0)
    }
    for (i in 0 until 10) {
      row1.addView(
        buildCharKey(i, keyW, h, t, if (i < 9) keyGap else 0),
      )
    }
    root.addView(row1)

    // Row 2: 9 keys centered
    val row2 = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_HORIZONTAL
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      )
      setPadding(sidePad, 0, sidePad, 0)
    }
    for (i in 10 until 19) {
      row2.addView(
        buildCharKey(i, keyW, h, t, if (i < 18) keyGap else 0),
      )
    }
    root.addView(row2)

    // Row 3: Shift + 7 keys + Backspace
    val row3 = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      )
      setPadding(sidePad, 0, sidePad, 0)
    }
    
    row3.addView(
      buildKeyCap(
        label = "",
        width = specialW,
        height = h,
        bgColor = if (shift) t.activeKey else t.specialKey,
        textColor = if (shift) t.activeText else t.text,
        edgeColor = t.edge,
        fontSizeSp = 20f,
        rightMargin = 0,
        iconRes = R.drawable.ic_key_shift,
        iconSizeDp = 22f,
        contentDesc = "Shift",
        onCreated = { key, _, _ ->
          shiftKeyView = key
          shiftIconView = key.getChildAt(0) as? ImageView
        },
      ) {
        if (!sym) {
          shift = !shift
          updateCharKeys()
        }
      },
    )
    val row3Middle = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_HORIZONTAL
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    for (i in 19 until 26) {
      row3Middle.addView(
        buildCharKey(i, row3KeyW, h, t, if (i < 25) keyGap else 0),
      )
    }
    row3.addView(row3Middle)
    row3.addView(
      buildKeyCap(
        label = "",
        width = specialW,
        height = h,
        bgColor = t.specialKey,
        textColor = t.text,
        edgeColor = t.edge,
        fontSizeSp = 19f,
        rightMargin = 0,
        iconRes = R.drawable.ic_key_backspace,
        iconSizeDp = 23f,
        contentDesc = "Backspace",
        repeatOnHold = true,
      ) {
        sendBackspace()
      },
    )
    root.addView(row3)

    // Row 4: 123/abc, comma, globe, space, period, enter
    val row4 = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      )
      setPadding(sidePad, 0, sidePad, 0)
    }
    row4.addView(
      buildKeyCap(
        label = if (sym) "abc" else "123",
        width = specialW,
        height = h,
        bgColor = t.specialKey,
        textColor = t.text,
        edgeColor = t.edge,
        fontSizeSp = 15f,
        rightMargin = keyGap,
        onCreated = { _, tv, _ -> symLabelView = tv },
      ) {
        sym = !sym
        shift = false
        updateCharKeys()
      },
    )
    row4.addView(
      buildKeyCap(
        label = ",",
        width = keyW,
        height = h,
        bgColor = t.specialKey,
        textColor = t.text,
        edgeColor = t.edge,
        fontSizeSp = 20f,
        rightMargin = keyGap,
        pressOnDown = true,
      ) {
        currentInputConnection?.commitText(",", 1)
      },
    )
    row4.addView(
      buildKeyCap(
        label = "",
        width = keyW,
        height = h,
        bgColor = t.specialKey,
        textColor = t.text,
        edgeColor = t.edge,
        fontSizeSp = 16f,
        rightMargin = keyGap,
        iconRes = R.drawable.ic_key_globe,
        iconSizeDp = 20f,
        contentDesc = "Switch keyboard",
      ) {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
      },
    )
    row4.addView(
      buildKeyCap(
        label = "English",
        width = 0,
        height = h,
        bgColor = t.key,
        textColor = t.text,
        edgeColor = t.edge,
        fontSizeSp = 15f,
        rightMargin = keyGap,
        weight = 1f,
        contentDesc = "Space",
        pressOnDown = true,
      ) {
        currentInputConnection?.commitText(" ", 1)
      },
    )
    row4.addView(
      buildKeyCap(
        label = ".",
        width = keyW,
        height = h,
        bgColor = t.specialKey,
        textColor = t.text,
        edgeColor = t.edge,
        fontSizeSp = 20f,
        rightMargin = keyGap,
        pressOnDown = true,
      ) {
        currentInputConnection?.commitText(".", 1)
      },
    )
    row4.addView(
      buildKeyCap(
        label = "",
        width = specialW,
        height = h,
        bgColor = t.activeKey,
        textColor = t.activeText,
        edgeColor = t.edge,
        fontSizeSp = 20f,
        rightMargin = 0,
        iconRes = R.drawable.ic_key_enter,
        iconSizeDp = 22f,
        contentDesc = "Enter",
      ) {
        val ic = currentInputConnection
        if (ic != null) {
          val imeOptions = currentInputEditorInfo?.imeOptions ?: 0
          val imeAction = imeOptions and EditorInfo.IME_MASK_ACTION
          val noEnterAction = (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
          if (!noEnterAction &&
            imeAction != EditorInfo.IME_ACTION_NONE &&
            imeAction != EditorInfo.IME_ACTION_UNSPECIFIED
          ) {
            ic.performEditorAction(imeAction)
          } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
          }
        }
      },
    )
    root.addView(row4)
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
    }
    val btn = FrameLayout(this).apply {
      background = bg
      contentDescription = contentDesc
      layoutParams = LinearLayout.LayoutParams(dp(48f), dp(44f))
      setOnClickListener { onClick() }
    }
    val icon = ImageView(this).apply {
      setImageResource(iconRes)
      imageTintList = ColorStateList.valueOf(if (active) t.activeText else t.text)
      scaleType = ImageView.ScaleType.FIT_CENTER
      layoutParams = FrameLayout.LayoutParams(dp(22f), dp(22f)).apply {
        gravity = Gravity.CENTER
        bottomMargin = dp(3f)
      }
    }
    btn.addView(icon)
    val bar = View(this).apply {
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

  private fun updateCharKeys() {
    val chars = if (sym) symbols else if (shuffleOn) order else defaultOrder
    val count = minOf(charKeyViews.size, chars.length)
    for (i in 0 until count) {
      val ch = chars[i].toString()
      val views = charKeyViews[i]
      val label = if (!sym && shift) ch.uppercase(Locale.ROOT) else ch
      views.label.text = label
      (views.label.parent as View).contentDescription = label
      views.dot?.visibility =
        if (!sym && swapsOn && settings.swaps.containsKey(ch)) View.VISIBLE else View.INVISIBLE
    }
    symLabelView?.let {
      it.text = if (sym) "abc" else "123"
      (it.parent as View).contentDescription = it.text
    }
    val t = themeFor(settings.theme)
    updateToggle(shuffleToggleViews, shuffleOn, t)
    updateToggle(swapsToggleViews, swapsOn, t)
    (shiftKeyView?.background as? GradientDrawable)?.setColor(
      if (shift) t.activeKey else t.specialKey,
    )
    shiftIconView?.imageTintList = ColorStateList.valueOf(if (shift) t.activeText else t.text)
  }

  private fun buildCharKey(
    index: Int,
    width: Int,
    height: Int,
    t: ThemeColors,
    rightMargin: Int,
  ): View {
    val chars = if (sym) symbols else if (shuffleOn) order else defaultOrder
    val ch = chars[index].toString()
    val label = if (!sym && shift) ch.uppercase(Locale.ROOT) else ch
    val hasSwap = !sym && swapsOn && settings.swaps.containsKey(ch)
    return buildKeyCap(
      label = label,
      width = width,
      height = height,
      bgColor = t.key,
      textColor = t.text,
      edgeColor = t.edge,
      fontSizeSp = 21f,
      rightMargin = rightMargin,
      dotColor = t.dot,
      dotVisible = hasSwap,
      pressOnDown = true,
      extraLeft = if (index == 0 || index == 10) dp(24f) else if (index == 19) dp(5f) else 0,
      extraRight = if (index == 9 || index == 18) dp(24f) else if (index == 25) dp(5f) else 0,
      onCreated = { _, tv, dot ->
        if (tv != null) charKeyViews.add(CharKeyViews(tv, dot))
      },
    ) {
      val currentChars = if (sym) symbols else if (shuffleOn) order else defaultOrder
      if (index < currentChars.length) {
        val currentCh = currentChars[index].toString()
        var out = if (!sym && swapsOn) settings.swaps[currentCh] ?: currentCh else currentCh
        if (shift && !sym) {
          out = out.uppercase(Locale.ROOT)
        }
        val reshuffle = shuffleOn && settings.shuffleMode == "everyKey" && !sym
        val hadShift = shift
        shift = false
        currentInputConnection?.commitText(out, 1)
        if (reshuffle) order = shuffleLetters(order, currentCh[0])
        if (reshuffle || hadShift) updateCharKeys()
      }
    }
  }

  private fun buildKeyCap(
    label: String,
    width: Int,
    height: Int,
    bgColor: Int,
    textColor: Int,
    edgeColor: Int,
    fontSizeSp: Float,
    rightMargin: Int,
    weight: Float = 0f,
    dotColor: Int? = null,
    dotVisible: Boolean = false,
    iconRes: Int? = null,
    iconSizeDp: Float = 22f,
    contentDesc: String? = null,
    repeatOnHold: Boolean = false,
    pressOnDown: Boolean = false,
    extraLeft: Int = 0,
    extraRight: Int = 0,
    onCreated: ((FrameLayout, TextView?, View?) -> Unit)? = null,
    onPress: () -> Unit,
  ): View {
    val radius = dp(7f).toFloat()
    // The touch area covers the gap around the key; negative margins keep the key where it was.
    val left = dp(5.5f) / 2 + extraLeft
    val right = dp(5.5f) / 2 + extraRight
    val edge = FrameLayout(this).apply {
      val edgeBg = GradientDrawable().apply {
        setColor(edgeColor)
        cornerRadius = radius
      }
      background = InsetDrawable(edgeBg, left, gapAbove(), right, gapBelow())
      setPadding(left, gapAbove(), right, gapBelow() + dp(2f))
      layoutParams = LinearLayout.LayoutParams(
        if (weight > 0f) 0 else width + left + right,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        weight,
      ).apply {
        leftMargin = -left
        this.rightMargin = rightMargin - right
      }
    }

    val keyBg = GradientDrawable().apply {
      setColor(bgColor)
      cornerRadius = radius
    }
    val key = FrameLayout(this).apply {
      background = keyBg
      contentDescription = contentDesc ?: label
      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        height,
      )
    }

    var labelView: TextView? = null
    if (iconRes != null) {
      val iv = ImageView(this).apply {
        setImageResource(iconRes)
        imageTintList = ColorStateList.valueOf(textColor)
        scaleType = ImageView.ScaleType.FIT_CENTER
        layoutParams = FrameLayout.LayoutParams(dp(iconSizeDp), dp(iconSizeDp)).apply {
          gravity = Gravity.CENTER
        }
      }
      key.addView(iv)
    } else {
      val tv = TextView(this).apply {
        text = label
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
        gravity = Gravity.CENTER
        layoutParams = FrameLayout.LayoutParams(
          FrameLayout.LayoutParams.MATCH_PARENT,
          FrameLayout.LayoutParams.MATCH_PARENT,
        )
      }
      key.addView(tv)
      labelView = tv
    }

    var dotView: View? = null
    if (dotColor != null) {
      val dot = View(this).apply {
        background = GradientDrawable().apply {
          shape = GradientDrawable.OVAL
          setColor(dotColor)
        }
        visibility = if (dotVisible) View.VISIBLE else View.INVISIBLE
        layoutParams = FrameLayout.LayoutParams(dp(6f), dp(6f)).apply {
          gravity = Gravity.TOP or Gravity.END
          topMargin = dp(4f)
          marginEnd = dp(4f)
        }
      }
      key.addView(dot)
      dotView = dot
    }

    onCreated?.invoke(key, labelView, dotView)

    edge.setOnTouchListener { v, event ->
      val inside = event.x in 0f..v.width.toFloat() && event.y in 0f..v.height.toFloat()
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          key.alpha = 0.6f
          if (repeatOnHold || pressOnDown) onPress()
          if (repeatOnHold) {
            deleteHandler.removeCallbacks(deleteRepeatRunnable)
            deleteHandler.postDelayed(deleteRepeatRunnable, 400L)
          }
          true
        }
        MotionEvent.ACTION_MOVE -> {
          if (repeatOnHold && !inside) {
            deleteHandler.removeCallbacks(deleteRepeatRunnable)
          }
          true
        }
        MotionEvent.ACTION_UP -> {
          key.alpha = 1f
          if (repeatOnHold) deleteHandler.removeCallbacks(deleteRepeatRunnable)
          if (inside) {
            key.performClick()
            if (!repeatOnHold && !pressOnDown) onPress()
          }
          true
        }
        MotionEvent.ACTION_CANCEL -> {
          key.alpha = 1f
          if (repeatOnHold) deleteHandler.removeCallbacks(deleteRepeatRunnable)
          true
        }
        else -> false
      }
    }

    edge.addView(key)
    return edge
  }
}
