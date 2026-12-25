package com.privacyfirstkeyboard

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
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
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import kotlin.random.Random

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

  private var settings = Settings()
  private var order = defaultOrder
  private var shuffleOn = true
  private var swapsOn = false
  private var shift = false
  private var sym = false
  private data class CharKeyViews(val label: TextView, val dot: View)

  private var rootContainer: LinearLayout? = null
  private val charKeyViews = mutableListOf<CharKeyViews>()
  private var shiftKeyView: FrameLayout? = null
  private var shiftLabelView: TextView? = null
  private var navBottomInset: Int = 0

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
          insets.getInsets(WindowInsets.Type.navigationBars()).bottom
        } else {
          @Suppress("DEPRECATION")
          insets.systemWindowInsetBottom
        }
        if (bottom != navBottomInset) {
          navBottomInset = bottom
          v.setPadding(dp(5f), dp(5f), dp(5f), dp(12f) + navBottomInset)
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
    loadSettings()
    shuffleOn = settings.shuffleEnabled
    swapsOn = settings.swapsEnabled
    shift = false
    if (shuffleOn && settings.shuffleMode == "onOpen") {
      order = shuffleLetters(order, null)
    } else if (!shuffleOn) {
      order = defaultOrder
    }
    renderKeyboard()
  }

  private fun loadSettings() {
    val prefs = getSharedPreferences(KeyboardSystemModule.PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KeyboardSystemModule.SETTINGS_KEY, null) ?: return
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
    } catch (_: Exception) {
      // Keep current settings if JSON is malformed
    }
  }

  private fun themeFor(name: String): ThemeColors = when (name) {
    "paper" -> ThemeColors(
      tray = Color.parseColor("#F8F5F0"),
      key = Color.parseColor("#FFFFFF"),
      text = Color.parseColor("#241B14"),
      specialKey = Color.parseColor("#E3DACC"),
      activeKey = Color.parseColor("#7A4A1D"),
      activeText = Color.parseColor("#FFF8EE"),
      edge = Color.argb(107, 107, 95, 85),
      dot = Color.parseColor("#B9731F"),
    )
    "amber" -> ThemeColors(
      tray = Color.parseColor("#B9731F"),
      key = Color.parseColor("#FFF8EE"),
      text = Color.parseColor("#241B14"),
      specialKey = Color.parseColor("#E3DACC"),
      activeKey = Color.parseColor("#2A1E16"),
      activeText = Color.parseColor("#FFF8EE"),
      edge = Color.argb(115, 36, 27, 20),
      dot = Color.parseColor("#B9731F"),
    )
    "cocoa" -> ThemeColors(
      tray = Color.parseColor("#7A4A1D"),
      key = Color.parseColor("#F1EAE0"),
      text = Color.parseColor("#241B14"),
      specialKey = Color.parseColor("#E3DACC"),
      activeKey = Color.parseColor("#2A1E16"),
      activeText = Color.parseColor("#FFF8EE"),
      edge = Color.argb(115, 36, 27, 20),
      dot = Color.parseColor("#B9731F"),
    )
    "night" -> ThemeColors(
      tray = Color.parseColor("#17120E"),
      key = Color.parseColor("#2A1E16"),
      text = Color.parseColor("#F4ECE2"),
      specialKey = Color.parseColor("#211A15"),
      activeKey = Color.parseColor("#C27A26"),
      activeText = Color.parseColor("#17120E"),
      edge = Color.argb(191, 0, 0, 0),
      dot = Color.parseColor("#C27A26"),
    )
    "contrast" -> ThemeColors(
      tray = Color.parseColor("#241B14"),
      key = Color.parseColor("#FFFFFF"),
      text = Color.parseColor("#241B14"),
      specialKey = Color.parseColor("#E3DACC"),
      activeKey = Color.parseColor("#C27A26"),
      activeText = Color.parseColor("#17120E"),
      edge = Color.argb(107, 107, 95, 85),
      dot = Color.parseColor("#C27A26"),
    )
    else -> ThemeColors(
      tray = Color.parseColor("#E3DACC"),
      key = Color.parseColor("#FFFFFF"),
      text = Color.parseColor("#241B14"),
      specialKey = Color.parseColor("#F1EAE0"),
      activeKey = Color.parseColor("#2A1E16"),
      activeText = Color.parseColor("#FFF8EE"),
      edge = Color.argb(107, 107, 95, 85),
      dot = Color.parseColor("#B9731F"),
    )
  }

  private fun dp(value: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

  private fun keyHeightPx(): Int = when (settings.keyHeight) {
    "compact" -> dp(40f)
    "tall" -> dp(52f)
    else -> dp(46f)
  }

  private fun shuffleLetters(prev: String, avoidChar: Char?): String {
    val chars = defaultOrder.toCharArray()
    for (i in chars.size - 1 downTo 1) {
      val j = Random.nextInt(i + 1)
      val tmp = chars[i]
      chars[i] = chars[j]
      chars[j] = tmp
    }
    val next = String(chars)
    if (next == prev) return shuffleLetters(prev, avoidChar)
    if (avoidChar != null && next.indexOf(avoidChar) == prev.indexOf(avoidChar)) {
      return shuffleLetters(prev, avoidChar)
    }
    return next
  }

  private fun renderKeyboard() {
    val root = rootContainer ?: return
    root.removeAllViews()
    charKeyViews.clear()
    shiftKeyView = null
    shiftLabelView = null

    val t = themeFor(settings.theme)
    val h = keyHeightPx()
    val sidePad = dp(5f)
    val rowGap = dp(9f)
    val keyGap = dp(5.5f)
    val screenW = resources.displayMetrics.widthPixels
    val keyW = ((screenW - 2 * sidePad - 9 * keyGap) / 10).coerceAtLeast(dp(26f))
    val specialW = dp(52f)

    root.setBackgroundColor(t.tray)
    root.setPadding(sidePad, dp(5f), sidePad, dp(12f) + navBottomInset)

    // Top bar: Shuffle & Swaps toggles
    val topBar = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      ).apply { bottomMargin = dp(7f) }
    }
    topBar.addView(
      buildTopToggle("⇄", shuffleOn, t) {
        shuffleOn = !shuffleOn
        order = if (shuffleOn) shuffleLetters(order, null) else defaultOrder
        renderKeyboard()
      },
    )
    topBar.addView(
      buildTopToggle("⇅", swapsOn, t) {
        swapsOn = !swapsOn
        renderKeyboard()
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
      ).apply { bottomMargin = rowGap }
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
      ).apply { bottomMargin = rowGap }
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
      ).apply { bottomMargin = rowGap }
    }
    
    row3.addView(
      buildKeyCap(
        label = "⇧",
        width = specialW,
        height = h,
        bgColor = if (shift) t.activeKey else t.specialKey,
        textColor = if (shift) t.activeText else t.text,
        edgeColor = t.edge,
        fontSizeSp = 20f,
        rightMargin = 0,
        onCreated = { key, tv, _ ->
          shiftKeyView = key
          shiftLabelView = tv
        },
      ) {
        shift = !shift
        updateCharKeys()
      },
    )
    val row3Middle = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_HORIZONTAL
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    for (i in 19 until 26) {
      row3Middle.addView(
        buildCharKey(i, keyW, h, t, if (i < 25) keyGap else 0),
      )
    }
    row3.addView(row3Middle)
    row3.addView(
      buildKeyCap(
        label = "⌫",
        width = specialW,
        height = h,
        bgColor = t.specialKey,
        textColor = t.text,
        edgeColor = t.edge,
        fontSizeSp = 19f,
        rightMargin = 0,
      ) {
        currentInputConnection?.deleteSurroundingText(1, 0)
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
      ) {
        sym = !sym
        shift = false
        renderKeyboard()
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
      ) {
        currentInputConnection?.commitText(",", 1)
      },
    )
    row4.addView(
      buildKeyCap(
        label = "🌐",
        width = keyW,
        height = h,
        bgColor = t.specialKey,
        textColor = t.text,
        edgeColor = t.edge,
        fontSizeSp = 16f,
        rightMargin = keyGap,
      ) {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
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
      ) {
        currentInputConnection?.commitText(".", 1)
      },
    )
    row4.addView(
      buildKeyCap(
        label = "↵",
        width = specialW,
        height = h,
        bgColor = t.activeKey,
        textColor = t.activeText,
        edgeColor = t.edge,
        fontSizeSp = 20f,
        rightMargin = 0,
      ) {
        currentInputConnection?.sendKeyEvent(
          KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER),
        )
        currentInputConnection?.sendKeyEvent(
          KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER),
        )
      },
    )
    root.addView(row4)
  }

  private fun buildTopToggle(
    symbol: String,
    active: Boolean,
    t: ThemeColors,
    onClick: () -> Unit,
  ): FrameLayout {
    val bg = GradientDrawable().apply {
      setColor(if (active) t.activeKey else t.specialKey)
      cornerRadius = dp(9f).toFloat()
    }
    val btn = FrameLayout(this).apply {
      background = bg
      layoutParams = LinearLayout.LayoutParams(dp(48f), dp(44f))
      setOnClickListener { onClick() }
    }
    val tv = TextView(this).apply {
      text = symbol
      setTextColor(if (active) t.activeText else t.text)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
      gravity = Gravity.CENTER
      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT,
      ).apply { bottomMargin = dp(3f) }
    }
    btn.addView(tv)
    if (active) {
      val bar = View(this).apply {
        background = GradientDrawable().apply {
          setColor(t.activeText)
          cornerRadius = dp(2f).toFloat()
        }
        layoutParams = FrameLayout.LayoutParams(dp(14f), dp(3f)).apply {
          gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
          bottomMargin = dp(5f)
        }
      }
      btn.addView(bar)
    }
    return btn
  }

  private fun updateCharKeys() {
    val chars = if (sym) symbols else if (shuffleOn) order else defaultOrder
    for (i in 0 until charKeyViews.size) {
      val ch = chars[i].toString()
      val views = charKeyViews[i]
      views.label.text = if (!sym && shift) ch.uppercase() else ch
      views.dot.visibility =
        if (!sym && swapsOn && settings.swaps.containsKey(ch)) View.VISIBLE else View.GONE
    }
    val t = themeFor(settings.theme)
    (shiftKeyView?.background as? GradientDrawable)?.setColor(
      if (shift) t.activeKey else t.specialKey,
    )
    shiftLabelView?.setTextColor(if (shift) t.activeText else t.text)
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
    val label = if (!sym && shift) ch.uppercase() else ch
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
      onCreated = { _, tv, dot ->
        if (dot != null) charKeyViews.add(CharKeyViews(tv, dot))
      },
    ) {
      val currentChars = if (sym) symbols else if (shuffleOn) order else defaultOrder
      val currentCh = currentChars[index].toString()
      var out = if (!sym && swapsOn) settings.swaps[currentCh] ?: currentCh else currentCh
      if (shift && !sym) {
        out = out.uppercase()
      }
      shift = false
      currentInputConnection?.commitText(out, 1)
      if (shuffleOn && settings.shuffleMode == "everyKey" && !sym) {
        order = shuffleLetters(order, currentCh[0])
      }
      updateCharKeys()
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
    onCreated: ((FrameLayout, TextView, View?) -> Unit)? = null,
    onPress: () -> Unit,
  ): View {
    val radius = dp(7f).toFloat()
    val edge = FrameLayout(this).apply {
      background = GradientDrawable().apply {
        setColor(edgeColor)
        cornerRadius = radius
      }
      setPadding(0, 0, 0, dp(2f))
      layoutParams = LinearLayout.LayoutParams(
        if (weight > 0f) 0 else width,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        weight,
      ).apply {
        this.rightMargin = rightMargin
      }
    }

    val keyBg = GradientDrawable().apply {
      setColor(bgColor)
      cornerRadius = radius
    }
    val key = FrameLayout(this).apply {
      background = keyBg
      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        height,
      )
    }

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

    var dotView: View? = null
    if (dotColor != null) {
      val dot = View(this).apply {
        background = GradientDrawable().apply {
          shape = GradientDrawable.OVAL
          setColor(dotColor)
        }
        visibility = if (dotVisible) View.VISIBLE else View.GONE
        layoutParams = FrameLayout.LayoutParams(dp(6f), dp(6f)).apply {
          gravity = Gravity.TOP or Gravity.END
          topMargin = dp(4f)
          marginEnd = dp(4f)
        }
      }
      key.addView(dot)
      dotView = dot
    }

    onCreated?.invoke(key, tv, dotView)

    key.setOnTouchListener { _, event ->
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> true
        MotionEvent.ACTION_UP -> {
          onPress()
          true
        }
        MotionEvent.ACTION_CANCEL -> true
        else -> false
      }
    }

    edge.addView(key)
    return edge
  }
}
