package com.privacyfirstkeyboard

import android.app.KeyguardManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout

/** Places the keys: letters and symbols, the number box pad and the user's number pad. */
internal class KeyboardLayouts(
  private val context: Context,
  private val store: SettingsStore,
  private val state: KeyboardState,
  private val keys: KeyboardKeys,
) {
  var root: LinearLayout? = null
  var navBottomInset = 0
  var renderedWidth = 0
    private set
  private var renderedLayout: Any? = null
  private var loadedPhoto: Pair<String, Boolean>? = null
  private var photoBitmap: Bitmap? = null

  private fun dp(value: Float): Int = context.dp(value)

  fun renderIfChanged() {
    if (renderedLayout != currentLayout()) render()
  }

  private fun currentLayout(): Any =
    listOf(
      themeFor(context, store.settings),
      store.settings.keyHeight,
      state.padKeys,
      state.userPad,
      showsNumberRow(),
      showsAppButtons(),
    )

  // In landscape a fifth row would cover most of the screen.
  private fun showsNumberRow(): Boolean =
    store.settings.numberRow && !state.isPad() &&
      context.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE

  // The app can't open over the lock screen.
  private fun showsAppButtons(): Boolean =
    !context.getSystemService(KeyguardManager::class.java).isKeyguardLocked

  fun bottomPad(): Int = dp(12f) - context.gapBelow() + navBottomInset

  private fun keyHeightPx(): Int = when (store.settings.keyHeight) {
    "compact" -> dp(40f)
    "tall" -> dp(52f)
    else -> dp(46f)
  }

  private fun drawBackground(root: LinearLayout, t: ThemeColors) {
    val photo = t.photo?.let { it.name to it.blurred }
    if (photo != loadedPhoto) {
      loadedPhoto = photo
      photoBitmap = photo?.let { (name, blurred) -> ThemePhotos.load(context, name, blurred) }
    }
    val bitmap = photoBitmap
    if (t.photo != null && bitmap != null) {
      root.background = PhotoBackground(bitmap, t.photo.position, t.photo.shade)
    } else if (t.glass) {
      root.background = GlassBackground(t.tray, t.activeKey, t.key)
    } else {
      root.setBackgroundColor(t.tray)
    }
  }

  fun render() {
    val root = root ?: return
    root.removeAllViews()
    keys.clear()
    renderedLayout = currentLayout()
    state.numberRowShown = showsNumberRow()

    val t = themeFor(context, store.settings)
    val h = keyHeightPx()
    val sidePad = dp(5f)
    val keyGap = dp(5.5f)
    renderedWidth = if (root.width > 0) root.width else context.resources.displayMetrics.widthPixels
    val screenW = renderedWidth
    val keyW = ((screenW - 2 * sidePad - 9 * keyGap) / 10).coerceAtLeast(dp(26f))
    val specialW = dp(52f)
    val row3KeyW = ((screenW - 2 * sidePad - 2 * specialW - 6 * keyGap) / 7).coerceIn(dp(24f), keyW)

    drawBackground(root, t)
    root.setPadding(0, dp(5f), 0, bottomPad())

    // Top bar: Shuffle & Swaps toggles, then Themes & Settings on the right
    val topBar = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      ).apply { bottomMargin = dp(7f) - context.gapAbove() }
      setPadding(sidePad, 0, sidePad, 0)
    }
    topBar.addView(keys.buildShuffleToggle(t))
    if (!state.isPad()) {
      topBar.addView(
        keys.buildSwapsToggle(t).apply {
          (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(6f)
        },
      )
    }
    if (showsAppButtons()) {
      topBar.addView(View(context), LinearLayout.LayoutParams(0, 0, 1f))
      topBar.addView(keys.buildThemesButton(t))
      topBar.addView(
        keys.buildSettingsButton(t).apply {
          (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(6f)
        },
      )
    }
    root.addView(topBar)

    state.padKeys?.let {
      renderNumberPad(root, it, h, t)
      return
    }
    if (state.userPad) {
      renderUserPad(root, h, t)
      return
    }

    if (showsNumberRow()) {
      val numberRow = LinearLayout(context).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(sidePad, 0, sidePad, 0)
      }
      for (i in 0 until 10) numberRow.addView(keys.buildNumberRowKey(i, keyW, h, t, if (i < 9) keyGap else 0))
      root.addView(numberRow)
    }

    // Row 1: 10 keys
    val row1 = LinearLayout(context).apply {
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
        keys.buildCharKey(i, keyW, h, t, if (i < 9) keyGap else 0),
      )
    }
    root.addView(row1)

    // Row 2: 9 keys centered
    val row2 = LinearLayout(context).apply {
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
        keys.buildCharKey(i, keyW, h, t, if (i < 18) keyGap else 0),
      )
    }
    root.addView(row2)

    // Row 3: Shift + 7 keys + Backspace
    val row3 = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      )
      setPadding(sidePad, 0, sidePad, 0)
    }

    row3.addView(keys.buildShiftKey(specialW, h, t))
    val row3Middle = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_HORIZONTAL
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    for (i in 19 until 26) {
      row3Middle.addView(
        keys.buildCharKey(i, row3KeyW, h, t, if (i < 25) keyGap else 0),
      )
    }
    row3.addView(row3Middle)
    row3.addView(
      keys.buildBackspaceKey(specialW, h, t),
    )
    root.addView(row3)

    // Row 4: 123/abc, comma, globe, space, period, enter
    val row4 = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      )
      setPadding(sidePad, 0, sidePad, 0)
    }
    row4.addView(keys.buildSymbolsKey(specialW, h, t, keyGap))
    row4.addView(keys.buildTextKey(",", keyW, h, t, keyGap))
    row4.addView(keys.buildGlobeKey(keyW, h, t, keyGap))
    row4.addView(keys.buildSpaceKey(h, t, keyGap))
    row4.addView(keys.buildTextKey(".", keyW, h, t, keyGap))
    row4.addView(keys.buildEnterKey(specialW, h, t))
    root.addView(row4)
  }

  private fun renderNumberPad(root: LinearLayout, extraKeys: String, h: Int, t: ThemeColors) {
    val sidePad = dp(5f)
    val keyGap = dp(5.5f)
    val keyW = (renderedWidth - 2 * sidePad - 3 * keyGap) / 4
    for (row in 0 until 4) {
      val rowView = LinearLayout(context).apply {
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
            row < 3 && col < 3 -> keys.buildCharKey(row * 3 + col, keyW, h, t, margin)
            row == 3 && col == 0 -> keys.buildGlobeKey(keyW, h, t, margin)
            row == 3 && col == 1 -> keys.buildCharKey(9, keyW, h, t, margin)
            row == 0 -> keys.buildBackspaceKey(keyW, h, t)
            row == 3 && col == 3 -> keys.buildEnterKey(keyW, h, t)
            else -> keys.buildTextKey(extraKeys[if (col == 2) 2 else row - 1].toString(), keyW, h, t, margin)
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

    val top = LinearLayout(context).apply { setPadding(sidePad, 0, sidePad, 0) }
    val mathColumn = LinearLayout(context).apply {
      orientation = LinearLayout.VERTICAL
      clipChildren = false
    }
    for (ch in "+-*/") mathColumn.addView(keys.buildTextKey(ch.toString(), sideW, mathH, t, gap))
    top.addView(mathColumn)
    val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    for (row in 0 until 3) {
      val rowView = LinearLayout(context)
      for (col in 0 until 3) rowView.addView(keys.buildCharKey(row * 3 + col, digitW, h, t, gap))
      rowView.addView(
        when (row) {
          0 -> keys.buildTextKey("%", sideW, h, t, 0)
          1 -> keys.buildTextKey(" ", sideW, h, t, 0, label = "␣", contentDesc = "Space")
          else -> keys.buildBackspaceKey(sideW, h, t)
        },
      )
      rows.addView(rowView)
    }
    top.addView(rows)
    root.addView(top)

    val smallW = (digitW - gap) * 2 / 5
    val wideW = digitW - gap - smallW
    val bottom = LinearLayout(context).apply { setPadding(sidePad, 0, sidePad, 0) }
    bottom.addView(keys.buildLeavePadKey("abc", sideW, h, t, gap, openSymbols = false))
    bottom.addView(keys.buildTextKey(",", smallW, h, t, gap))
    bottom.addView(keys.buildLeavePadKey("!?#", wideW, h, t, gap, openSymbols = true))
    bottom.addView(keys.buildCharKey(9, digitW, h, t, gap))
    bottom.addView(keys.buildTextKey("=", wideW, h, t, gap))
    bottom.addView(keys.buildTextKey(".", smallW, h, t, gap))
    bottom.addView(keys.buildEnterKey(sideW, h, t))
    root.addView(bottom)
  }
}
