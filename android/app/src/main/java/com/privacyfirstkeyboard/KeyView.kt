package com.privacyfirstkeyboard

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

internal fun Context.dp(value: Float): Int =
  TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

// Half of the 9dp row gap belongs to the keys above it, half to the keys below.
internal fun Context.gapAbove(): Int = dp(9f) / 2
internal fun Context.gapBelow(): Int = dp(9f) - gapAbove()

/** Draws one key and handles the touches on it. */
internal class KeyView(
  private val context: Context,
  private val typing: TypingActions,
  private val feedback: KeyFeedback,
) {
  private var pressCount = 0

  private fun dp(value: Float): Int = context.dp(value)

  fun build(
    label: String,
    width: Int,
    height: Int,
    bgColor: Int,
    textColor: Int,
    edgeColor: Int,
    rimColor: Int,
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
    val edge = FrameLayout(context).apply {
      val edgeBg = GradientDrawable().apply {
        setColor(edgeColor)
        cornerRadius = radius
      }
      background = InsetDrawable(edgeBg, left, context.gapAbove(), right, context.gapBelow())
      setPadding(left, context.gapAbove(), right, context.gapBelow() + dp(2f))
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
      setStroke(dp(1f), rimColor)
    }
    val key = FrameLayout(context).apply {
      background = keyBg
      contentDescription = contentDesc ?: label
      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        height,
      )
    }

    var labelView: TextView? = null
    if (iconRes != null) {
      val iv = ImageView(context).apply {
        setImageResource(iconRes)
        imageTintList = ColorStateList.valueOf(textColor)
        scaleType = ImageView.ScaleType.FIT_CENTER
        layoutParams = FrameLayout.LayoutParams(dp(iconSizeDp), dp(iconSizeDp)).apply {
          gravity = Gravity.CENTER
        }
      }
      key.addView(iv)
    } else {
      val tv = TextView(context).apply {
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
      val dot = View(context).apply {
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
      if (pressId == pressCount) onHold?.invoke()?.let { feedback.press(key, null, it) }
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
          feedback.press(key, contentDesc, pressed)
          if (repeatOnHold) {
            typing.startDeleting()
          }
          true
        }
        MotionEvent.ACTION_MOVE -> {
          if (repeatOnHold && !inside) {
            typing.stopDeleting()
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
          key.postDelayed({ feedback.hidePopup(key) }, 80L)
          if (repeatOnHold) typing.stopDeleting()
          if (inside) {
            key.performClick()
            if (!repeatOnHold && !pressOnDown) onPress()
          }
          true
        }
        MotionEvent.ACTION_CANCEL -> {
          key.alpha = 1f
          key.removeCallbacks(holdRunnable)
          feedback.hidePopup(key)
          if (repeatOnHold) typing.stopDeleting()
          true
        }
        else -> false
      }
    }

    edge.addView(key)
    return edge
  }
}
