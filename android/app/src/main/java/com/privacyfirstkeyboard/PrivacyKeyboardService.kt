package com.privacyfirstkeyboard

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.UserManager
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.security.SecureRandom
import java.text.BreakIterator
import java.util.Locale
import kotlin.math.abs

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
    val keyVibrate: Boolean = true,
    val keyPopup: Boolean = false,
    val keySound: Boolean = false,
    val numberRow: Boolean = false,
    val swaps: Map<String, String> = emptyMap(),
  )

  private val defaultOrder = "qwertyuiopasdfghjklzxcvbnm"
  private val defaultDigits = "1234567890"
  private val symbols = "1234567890@#₹_&-+()*\"':;!?"
  private val moreSymbols = "$%^=/\\|~`€[]{}<>£¥¢•°×÷§©®"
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
  private var digits = defaultDigits
  private var shuffleOn = true
  private var swapsOn = false
  private var shift = false
  private var capsLock = false
  private var lastShiftAt = 0L
  // The user's own shift tap wins over automatic capitals until the next letter.
  private var manualShift = false
  private var typedLetter = false
  private var pressCount = 0
  private var hasSelection = false
  private var lastSpaceAt = 0L
  private var spaceMadeStop = false
  private var spacePending = false
  private var sliding = false
  private var slideText: BreakIterator? = null
  private var slideOffset = 0
  private var slidePos = 0
  private var slideSteps = 0
  private var sym = false
  private var symPage2 = false
  // Set for number boxes, which get a number pad: the three extra keys it shows.
  private var padKeys: String? = null
  // The number pad the user opens from the 123 page.
  private var userPad = false
  // Null until the first text box opens.
  private var secretBox: Boolean? = null
  private var renderedLayout: Any? = null
  private var renderedWidth = 0
  private data class CharKeyViews(val label: TextView, val dot: View?, val hint: View?)
  private data class ToggleViews(val btn: FrameLayout, val icon: ImageView, val bar: View)

  private var rootContainer: LinearLayout? = null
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
  private var popupView: TextView? = null
  private var popupKey: View? = null
  private var navBottomInset: Int = 0
  private val deleteHandler = Handler(Looper.getMainLooper())
  private var deleteRepeats = 0
  private val deleteRepeatRunnable = object : Runnable {
    override fun run() {
      deleteRepeats++
      // About 1.5 seconds of holding, then whole words.
      if (deleteRepeats > 18 && isPlainText()) {
        deleteWord()
        deleteHandler.postDelayed(this, 250L)
      } else {
        sendBackspace()
        deleteHandler.postDelayed(this, 60L)
      }
    }
  }

  private fun sendBackspace() {
    currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
    currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
  }

  private fun deleteWord() {
    val before = currentInputConnection?.getTextBeforeCursor(64, 0)
    if (before.isNullOrEmpty()) {
      sendBackspace()
      return
    }
    var start = before.trimEnd().length
    while (start > 0 && !before[start - 1].isWhitespace()) start--
    if (before[start].isLowSurrogate()) start++
    currentInputConnection?.deleteSurroundingText(before.length - start, 0)
  }

  private fun isPlainText(): Boolean {
    val inputType = currentInputEditorInfo?.inputType ?: 0
    return secretBox != true &&
      inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT
  }

  // Null when the app didn't ask for capitals, so shift is left alone.
  private fun wantsCapital(): Boolean? {
    val inputType = currentInputEditorInfo?.inputType ?: 0
    val capFlags = InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
      InputType.TYPE_TEXT_FLAG_CAP_WORDS or
      InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
    if (capsLock || manualShift || !isPlainText() || inputType and capFlags == 0) return null
    return currentInputConnection?.getCursorCapsMode(inputType)?.let { it != 0 }
  }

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
    hasSelection = newSelStart != newSelEnd
    // Right after a letter the answer is always "no", so don't slow typing by asking the app.
    val inputType = currentInputEditorInfo?.inputType ?: 0
    val skip = typedLetter && inputType and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS == 0
    typedLetter = false
    if (skip || !isInputViewShown) return
    val capital = wantsCapital() ?: return
    if (capital != shift) {
      shift = capital
      updateCharKeys()
    }
  }

  private fun typeSpace() {
    val ic = currentInputConnection ?: return
    val now = SystemClock.uptimeMillis()
    spaceMadeStop = false
    if (now - lastSpaceAt <= 700L && isPlainText()) {
      val before = ic.getTextBeforeCursor(2, 0)
      if (before?.length == 2 && before[0].isLetterOrDigit() && before[1] == ' ') {
        ic.beginBatchEdit()
        ic.deleteSurroundingText(1, 0)
        ic.commitText(". ", 1)
        ic.endBatchEdit()
        spaceMadeStop = true
        lastSpaceAt = 0L
        return
      }
    }
    ic.commitText(" ", 1)
    lastSpaceAt = now
  }

  private fun slideCursor(dx: Float) {
    val ic = currentInputConnection ?: return
    if (!sliding) {
      if (abs(dx) < dp(16f)) return
      sliding = true
      lastSpaceAt = 0L
      // Space types on touch, so take it back now that this is a slide.
      if (!spacePending) {
        ic.beginBatchEdit()
        ic.deleteSurroundingText(if (spaceMadeStop) 2 else 1, 0)
        if (spaceMadeStop) ic.commitText(" ", 1)
        ic.endBatchEdit()
      }
      val shown = ic.getExtractedText(ExtractedTextRequest(), 0)
      val text = shown?.text?.toString() ?: return
      slideText = BreakIterator.getCharacterInstance().apply { setText(text) }
      slideOffset = shown.startOffset
      slidePos = shown.selectionEnd.coerceIn(0, text.length)
      slideSteps = 0
    }
    val text = slideText ?: return
    val steps = (dx / dp(9f)).toInt()
    val from = slidePos
    while (slideSteps < steps) {
      if (slidePos < text.last()) slidePos = text.following(slidePos)
      slideSteps++
    }
    while (slideSteps > steps) {
      if (slidePos > 0) slidePos = text.preceding(slidePos)
      slideSteps--
    }
    if (slidePos != from) ic.setSelection(slideOffset + slidePos, slideOffset + slidePos)
  }

  override fun onFinishInputView(finishingInput: Boolean) {
    deleteHandler.removeCallbacks(deleteRepeatRunnable)
    hidePopup(popupKey)
    super.onFinishInputView(finishingInput)
  }

  override fun onCreateInputView(): View {
    loadSettings()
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
    // In landscape the camera cutout can make the keyboard narrower than the screen.
    root.addOnLayoutChangeListener { v, left, _, right, _, _, _, _, _ ->
      if (right - left != renderedWidth) {
        v.post {
          renderKeyboard()
          updateCharKeys()
        }
      }
    }
    rootContainer = root
    KeyboardSystemModule.onAppSave = { root.post { applyAppSettings() } }
    renderKeyboard()
    return root
  }

  override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
    super.onStartInputView(info, restarting)
    loadSettings()
    val inputType = info?.inputType ?: 0
    padKeys = when (inputType and InputType.TYPE_MASK_CLASS) {
      InputType.TYPE_CLASS_NUMBER -> "-,."
      InputType.TYPE_CLASS_PHONE -> "+*#"
      InputType.TYPE_CLASS_DATETIME -> "-/:"
      else -> null
    }
    if (padKeys != null) sym = false
    val secret = isSecretBox(inputType)
    // "restarting" is the same box again, for example after the app cleared its text.
    val newBox = !restarting || secret != secretBox
    if (newBox) {
      shuffleOn = secret || settings.shuffleEnabled
      swapsOn = settings.swapsEnabled
      capsLock = false
      manualShift = false
      userPad = false
    }
    secretBox = secret
    hasSelection = info != null && info.initialSelStart != info.initialSelEnd
    shift = wantsCapital() ?: capsLock
    if (!shuffleOn || (newBox && settings.shuffleMode == "onOpen") || order == defaultOrder) {
      resetOrder()
    }
    if (renderedLayout != currentLayout()) renderKeyboard()
    updateCharKeys()
  }

  private fun applyAppSettings() {
    if (!isInputViewShown) return
    val old = settings
    loadSettings()
    if (settings.shuffleEnabled != old.shuffleEnabled || settings.shuffleMode != old.shuffleMode) {
      shuffleOn = secretBox == true || settings.shuffleEnabled
      resetOrder()
    }
    if (settings.swapsEnabled != old.swapsEnabled) swapsOn = settings.swapsEnabled
    if (renderedLayout != currentLayout()) renderKeyboard()
    updateCharKeys()
  }

  override fun onDestroy() {
    KeyboardSystemModule.onAppSave = null
    super.onDestroy()
  }

  private fun currentLayout(): Any =
    listOf(settings.theme, settings.keyHeight, padKeys, userPad, showsNumberRow())

  // In landscape a fifth row would cover most of the screen.
  private fun showsNumberRow(): Boolean =
    settings.numberRow && !isPad() &&
      resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE

  private fun isPad(): Boolean = padKeys != null || userPad

  private fun currentChars(): String = when {
    isPad() -> if (shuffleOn) digits else defaultDigits
    sym -> if (symPage2) moreSymbols else symbols
    else -> if (shuffleOn) order else defaultOrder
  }

  private fun resetOrder() {
    order = if (shuffleOn) shuffleLetters(order, null) else defaultOrder
    digits = if (shuffleOn) shuffleLetters(digits, null) else defaultDigits
  }

  private fun isSecretBox(inputType: Int): Boolean {
    val variation = inputType and InputType.TYPE_MASK_VARIATION
    return when (inputType and InputType.TYPE_MASK_CLASS) {
      InputType.TYPE_CLASS_TEXT ->
        variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
          variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
          variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
      // Codes sent by SMS use plain number boxes, so only amounts (decimal or signed) are left out.
      InputType.TYPE_CLASS_NUMBER ->
        variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD ||
          (inputType and (InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED)) == 0
      else -> false
    }
  }

  private fun saveSettings(update: Settings.() -> Settings) {
    loadSettings()
    settings = settings.update()
    if (!getSystemService(UserManager::class.java).isUserUnlocked) return
    try {
      val json = JSONObject()
        .put("theme", settings.theme)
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
      getSharedPreferences(KeyboardSystemModule.PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyboardSystemModule.SETTINGS_KEY, raw)
        .apply()
      lastRaw = raw
      KeyboardSystemModule.onKeyboardSave?.invoke(json)
    } catch (_: Exception) {
      // Keep typing if the settings can't be saved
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
        keyVibrate = json.optBoolean("keyVibrate", true),
        keyPopup = json.optBoolean("keyPopup", false),
        keySound = json.optBoolean("keySound", false),
        numberRow = json.optBoolean("numberRow", false),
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
      val chars = prev.toCharArray()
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
    renderedLayout = currentLayout()

    val t = themeFor(settings.theme)
    val h = keyHeightPx()
    val sidePad = dp(5f)
    val keyGap = dp(5.5f)
    renderedWidth = if (root.width > 0) root.width else resources.displayMetrics.widthPixels
    val screenW = renderedWidth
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
        resetOrder()
        updateCharKeys()
        // Password boxes always start shuffled, so a tap there is for that box only.
        if (secretBox != true) saveSettings { copy(shuffleEnabled = shuffleOn) }
      },
    )
    if (!isPad()) {
      topBar.addView(
        buildTopToggle(R.drawable.ic_key_swap, "Toggle swaps", swapsOn, t, { swapsToggleViews = it }) {
          swapsOn = !swapsOn
          updateCharKeys()
          saveSettings { copy(swapsEnabled = swapsOn) }
        }.apply {
          (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(6f)
        },
      )
    }
    root.addView(topBar)

    padKeys?.let {
      renderNumberPad(root, it, h, t)
      return
    }
    if (userPad) {
      renderUserPad(root, h, t)
      return
    }

    if (showsNumberRow()) {
      val numberRow = LinearLayout(this).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(sidePad, 0, sidePad, 0)
      }
      for (i in 0 until 10) numberRow.addView(buildNumberRowKey(i, keyW, h, t, if (i < 9) keyGap else 0))
      root.addView(numberRow)
    }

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
          shiftLabelView = TextView(this).apply {
            setTextColor(t.text)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
          }
          key.addView(shiftLabelView)
          capsBarView = View(this).apply {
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
        if (sym) {
          symPage2 = !symPage2
        } else {
          val now = SystemClock.uptimeMillis()
          capsLock = !capsLock && now - lastShiftAt <= ViewConfiguration.getDoubleTapTimeout()
          shift = capsLock || !shift
          manualShift = true
          lastShiftAt = now
        }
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
        buildCharKey(i, row3KeyW, h, t, if (i < 25) keyGap else 0),
      )
    }
    row3.addView(row3Middle)
    row3.addView(
      buildBackspaceKey(specialW, h, t),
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
        symPage2 = false
        shift = wantsCapital() ?: capsLock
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
      buildGlobeKey(keyW, h, t, keyGap),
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
        onMove = { slideCursor(it) },
        onUp = {
          if (spacePending && !sliding) typeSpace()
          slideText = null
        },
      ) {
        sliding = false
        // A space would replace selected text, so wait in case this is a slide.
        spacePending = hasSelection
        if (!spacePending) typeSpace()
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
      buildEnterKey(specialW, h, t),
    )
    root.addView(row4)
  }

  private fun renderNumberPad(root: LinearLayout, extraKeys: String, h: Int, t: ThemeColors) {
    val sidePad = dp(5f)
    val keyGap = dp(5.5f)
    val keyW = (renderedWidth - 2 * sidePad - 3 * keyGap) / 4
    for (row in 0 until 4) {
      val rowView = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT,
          LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        setPadding(sidePad, 0, sidePad, 0)
      }
      for (col in 0 until 4) {
        val margin = if (col < 3) keyGap else 0
        rowView.addView(
          when {
            row < 3 && col < 3 -> buildCharKey(row * 3 + col, keyW, h, t, margin)
            row == 3 && col == 0 -> buildGlobeKey(keyW, h, t, margin)
            row == 3 && col == 1 -> buildCharKey(9, keyW, h, t, margin)
            row == 0 -> buildBackspaceKey(keyW, h, t)
            row == 3 && col == 3 -> buildEnterKey(keyW, h, t)
            else -> buildTextKey(extraKeys[if (col == 2) 2 else row - 1].toString(), keyW, h, t, margin)
          },
        )
      }
      root.addView(rowView)
    }
  }

  private fun renderUserPad(root: LinearLayout, h: Int, t: ThemeColors) {
    val sidePad = dp(5f)
    val gap = dp(5.5f)
    val sideW = dp(52f)
    val digitW = (renderedWidth - 2 * sidePad - 2 * sideW - 4 * gap) / 3
    // Four symbols share the height of the three digit rows; each key adds its row gap and 2dp edge.
    val keyExtra = dp(9f) + dp(2f)
    val mathH = 3 * (h + keyExtra) / 4 - keyExtra

    val top = LinearLayout(this).apply { setPadding(sidePad, 0, sidePad, 0) }
    val mathColumn = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      clipChildren = false
    }
    for (ch in "+-*/") mathColumn.addView(buildTextKey(ch.toString(), sideW, mathH, t, gap))
    top.addView(mathColumn)
    val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    for (row in 0 until 3) {
      val rowView = LinearLayout(this)
      for (col in 0 until 3) rowView.addView(buildCharKey(row * 3 + col, digitW, h, t, gap))
      rowView.addView(
        when (row) {
          0 -> buildTextKey("%", sideW, h, t, 0)
          1 -> buildTextKey(" ", sideW, h, t, 0, label = "␣", contentDesc = "Space")
          else -> buildBackspaceKey(sideW, h, t)
        },
      )
      rows.addView(rowView)
    }
    top.addView(rows)
    root.addView(top)

    val smallW = (digitW - gap) * 2 / 5
    val wideW = digitW - gap - smallW
    val bottom = LinearLayout(this).apply { setPadding(sidePad, 0, sidePad, 0) }
    bottom.addView(buildLeavePadKey("abc", sideW, h, t, gap, openSymbols = false))
    bottom.addView(buildTextKey(",", smallW, h, t, gap))
    bottom.addView(buildLeavePadKey("!?#", wideW, h, t, gap, openSymbols = true))
    bottom.addView(buildCharKey(9, digitW, h, t, gap))
    bottom.addView(buildTextKey("=", wideW, h, t, gap))
    bottom.addView(buildTextKey(".", smallW, h, t, gap))
    bottom.addView(buildEnterKey(sideW, h, t))
    root.addView(bottom)
  }

  private fun buildLeavePadKey(
    label: String,
    width: Int,
    height: Int,
    t: ThemeColors,
    rightMargin: Int,
    openSymbols: Boolean,
  ): View =
    buildKeyCap(
      label = label,
      width = width,
      height = height,
      bgColor = t.specialKey,
      textColor = t.text,
      edgeColor = t.edge,
      fontSizeSp = 15f,
      rightMargin = rightMargin,
    ) {
      userPad = false
      sym = openSymbols
      renderKeyboard()
      updateCharKeys()
    }

  private fun buildTextKey(
    text: String,
    width: Int,
    height: Int,
    t: ThemeColors,
    rightMargin: Int,
    label: String = text,
    contentDesc: String = text,
  ): View =
    buildKeyCap(
      label = label,
      width = width,
      height = height,
      bgColor = t.specialKey,
      textColor = t.text,
      edgeColor = t.edge,
      fontSizeSp = 20f,
      rightMargin = rightMargin,
      contentDesc = contentDesc,
      pressOnDown = true,
    ) {
      currentInputConnection?.commitText(text, 1)
    }

  private fun buildBackspaceKey(width: Int, height: Int, t: ThemeColors): View =
    buildKeyCap(
      label = "",
      width = width,
      height = height,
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
    }

  private fun buildGlobeKey(width: Int, height: Int, t: ThemeColors, rightMargin: Int): View =
    buildKeyCap(
      label = "",
      width = width,
      height = height,
      bgColor = t.specialKey,
      textColor = t.text,
      edgeColor = t.edge,
      fontSizeSp = 16f,
      rightMargin = rightMargin,
      iconRes = R.drawable.ic_key_globe,
      iconSizeDp = 20f,
      contentDesc = "Switch keyboard",
      onCreated = { key, _, _ ->
        globeKeyView = key
        globeLabelView = TextView(this).apply {
          setTextColor(t.text)
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
          gravity = Gravity.CENTER
        }
        key.addView(globeLabelView)
      },
    ) {
      if (sym) {
        sym = false
        userPad = true
        renderKeyboard()
        updateCharKeys()
      } else {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
      }
    }

  private fun buildEnterKey(width: Int, height: Int, t: ThemeColors): View =
    buildKeyCap(
      label = "",
      width = width,
      height = height,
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
    val chars = currentChars()
    val count = minOf(charKeyViews.size, chars.length)
    for (i in 0 until count) {
      val ch = chars[i].toString()
      val views = charKeyViews[i]
      val label = if (!sym && shift) ch.uppercase(Locale.ROOT) else ch
      views.label.text = label
      (views.label.parent as View).contentDescription = label
      views.dot?.visibility =
        if (!sym && swapsOn && settings.swaps.containsKey(ch)) View.VISIBLE else View.INVISIBLE
      views.hint?.visibility = if (canHoldForNumber()) View.VISIBLE else View.INVISIBLE
    }
    numberRowViews.forEachIndexed { i, view ->
      view.text = (if (shuffleOn) digits else defaultDigits)[i].toString()
      (view.parent as View).contentDescription = view.text
    }
    symLabelView?.let {
      it.text = if (sym) "abc" else "123"
      (it.parent as View).contentDescription = it.text
    }
    val t = themeFor(settings.theme)
    updateToggle(shuffleToggleViews, shuffleOn, t)
    updateToggle(swapsToggleViews, swapsOn, t)
    (shiftKeyView?.background as? GradientDrawable)?.setColor(
      if (shift && !sym) t.activeKey else t.specialKey,
    )
    shiftIconView?.imageTintList = ColorStateList.valueOf(if (shift) t.activeText else t.text)
    shiftIconView?.visibility = if (sym) View.INVISIBLE else View.VISIBLE
    shiftLabelView?.text = if (!sym) "" else if (symPage2) "123" else "=\\<"
    globeKeyView?.getChildAt(0)?.visibility = if (sym) View.INVISIBLE else View.VISIBLE
    globeLabelView?.text = if (sym) "12\n34" else ""
    globeKeyView?.contentDescription = if (sym) "Number pad" else "Switch keyboard"
    capsBarView?.visibility = if (capsLock && !sym) View.VISIBLE else View.INVISIBLE
    shiftKeyView?.contentDescription = when {
      sym -> if (symPage2) "Numbers" else "More symbols"
      capsLock -> "Caps lock on"
      else -> "Shift"
    }
  }

  private fun buildNumberRowKey(
    index: Int,
    width: Int,
    height: Int,
    t: ThemeColors,
    rightMargin: Int,
  ): View =
    buildKeyCap(
      label = defaultDigits[index].toString(),
      width = width,
      height = height,
      bgColor = t.specialKey,
      textColor = t.text,
      edgeColor = t.edge,
      fontSizeSp = 19f,
      rightMargin = rightMargin,
      pressOnDown = true,
      extraLeft = if (index == 0) dp(5f) else 0,
      extraRight = if (index == 9) dp(5f) else 0,
      onCreated = { _, tv, _ -> if (tv != null) numberRowViews.add(tv) },
    ) {
      val digit = (if (shuffleOn) digits else defaultDigits)[index]
      currentInputConnection?.commitText(digit.toString(), 1)
      if (shuffleOn && settings.shuffleMode != "onOpen") {
        digits = shuffleLetters(digits, digit)
        updateCharKeys()
      }
    }

  private fun buildCharKey(
    index: Int,
    width: Int,
    height: Int,
    t: ThemeColors,
    rightMargin: Int,
  ): View {
    val chars = currentChars()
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
      fontSizeSp = if (isPad()) 24f else 21f,
      rightMargin = rightMargin,
      dotColor = t.dot,
      dotVisible = hasSwap,
      pressOnDown = true,
      extraLeft = when {
        userPad -> 0
        padKeys != null -> if (index < 9 && index % 3 == 0) dp(5f) else 0
        index == 0 || index == 10 -> dp(24f)
        index == 19 -> dp(5f)
        else -> 0
      },
      extraRight = when {
        isPad() -> 0
        index == 9 || index == 18 -> dp(24f)
        index == 25 -> dp(5f)
        else -> 0
      },
      onHold = if (index < 10 && !isPad()) ({ typeHeldNumber(index) }) else null,
      onCreated = { key, tv, dot ->
        val hint = if (index < 10 && !isPad()) {
          TextView(this).apply {
            text = defaultDigits[index].toString()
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
      val shown = currentChars()
      if (index < shown.length) {
        val currentCh = shown[index].toString()
        var out = if (!sym && swapsOn) settings.swaps[currentCh] ?: currentCh else currentCh
        if (shift && !sym) {
          out = out.uppercase(Locale.ROOT)
        }
        val reshuffle = shuffleOn && settings.shuffleMode != "onOpen" && !sym
        val hadShift = shift
        shift = capsLock
        manualShift = false
        lastShiftAt = 0L
        typedLetter = !sym && !isPad()
        currentInputConnection?.commitText(out, 1)
        if (reshuffle && isPad()) {
          digits = shuffleLetters(digits, currentCh[0])
        } else if (reshuffle) {
          order = shuffleLetters(order, currentCh[0])
        }
        if (reshuffle || hadShift != shift) updateCharKeys()
      }
    }
  }

  // Off in password boxes: the numbers never move, so a finger's position would give them away.
  private fun canHoldForNumber(): Boolean = !sym && !isPad() && isPlainText()

  // The letter was typed on touch, so swap it for the number. Returns the number, or null if not used.
  private fun typeHeldNumber(index: Int): String? {
    if (!canHoldForNumber()) return null
    val ic = currentInputConnection ?: return null
    val number = defaultDigits[index].toString()
    ic.beginBatchEdit()
    ic.deleteSurroundingText(1, 0)
    ic.commitText(number, 1)
    ic.endBatchEdit()
    return number
  }

  private fun signalKeyPress(key: View, contentDesc: String?, popupText: String?) {
    // Nothing in password boxes: it would help people nearby follow the typing.
    if (secretBox == true) return
    if (settings.keyVibrate) key.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    if (settings.keySound) {
      val sound = when (contentDesc) {
        "Space" -> AudioManager.FX_KEYPRESS_SPACEBAR
        "Backspace" -> AudioManager.FX_KEYPRESS_DELETE
        "Enter" -> AudioManager.FX_KEYPRESS_RETURN
        else -> AudioManager.FX_KEYPRESS_STANDARD
      }
      // -1 is the phone's default volume for key sounds.
      getSystemService(AudioManager::class.java).playSoundEffect(sound, -1f)
    }
    if (settings.keyPopup && popupText != null) showPopup(key, popupText)
  }

  private fun showPopup(key: View, text: String) {
    val root = rootContainer ?: return
    hidePopup(popupKey)
    val t = themeFor(settings.theme)
    val popup = TextView(this).apply {
      this.text = text
      setTextColor(t.activeText)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
      gravity = Gravity.CENTER
      background = GradientDrawable().apply {
        setColor(t.activeKey)
        cornerRadius = dp(9f).toFloat()
      }
    }
    val spot = Rect()
    key.getDrawingRect(spot)
    root.offsetDescendantRectToMyCoords(key, spot)
    val width = maxOf(key.width, dp(48f))
    val height = dp(50f)
    val left = (spot.centerX() - width / 2).coerceIn(0, maxOf(0, root.width - width))
    val top = maxOf(0, spot.top - height - dp(3f))
    popup.measure(
      View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
    )
    popup.layout(left, top, left + width, top + height)
    root.overlay.add(popup)
    popupView = popup
    popupKey = key
  }

  private fun hidePopup(key: View?) {
    if (key == null || key !== popupKey) return
    popupView?.let { rootContainer?.overlay?.remove(it) }
    popupView = null
    popupKey = null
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
    onHold: (() -> String?)? = null,
    onMove: ((Float) -> Unit)? = null,
    onUp: (() -> Unit)? = null,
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

    var downX = 0f
    var pressId = 0
    val holdRunnable = Runnable {
      // Another key pressed meanwhile means the last typed letter is no longer this one.
      if (pressId == pressCount) onHold?.invoke()?.let { signalKeyPress(key, null, it) }
    }
    edge.setOnTouchListener { v, event ->
      val inside = event.x in 0f..v.width.toFloat() && event.y in 0f..v.height.toFloat()
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          key.alpha = 0.6f
          downX = event.x
          pressId = ++pressCount
          if (onHold != null) {
            key.postDelayed(holdRunnable, ViewConfiguration.getLongPressTimeout().toLong())
          }
          // Read before onPress, which may shuffle this key to another letter.
          val pressed = if (pressOnDown && contentDesc != "Space") labelView?.text?.toString() else null
          if (repeatOnHold || pressOnDown) onPress()
          signalKeyPress(key, contentDesc, pressed)
          if (repeatOnHold) {
            deleteRepeats = 0
            deleteHandler.removeCallbacks(deleteRepeatRunnable)
            deleteHandler.postDelayed(deleteRepeatRunnable, 400L)
          }
          true
        }
        MotionEvent.ACTION_MOVE -> {
          if (repeatOnHold && !inside) {
            deleteHandler.removeCallbacks(deleteRepeatRunnable)
          }
          if (!inside) key.removeCallbacks(holdRunnable)
          onMove?.invoke(event.x - downX)
          true
        }
        MotionEvent.ACTION_UP -> {
          key.alpha = 1f
          key.removeCallbacks(holdRunnable)
          onUp?.invoke()
          // Stay a moment, so quick taps can still be seen.
          key.postDelayed({ hidePopup(key) }, 80L)
          if (repeatOnHold) deleteHandler.removeCallbacks(deleteRepeatRunnable)
          if (inside) {
            key.performClick()
            if (!repeatOnHold && !pressOnDown) onPress()
          }
          true
        }
        MotionEvent.ACTION_CANCEL -> {
          key.alpha = 1f
          key.removeCallbacks(holdRunnable)
          hidePopup(key)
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
