package com.privacyfirstkeyboard

import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.ExtractedTextRequest
import java.text.BreakIterator
import kotlin.math.abs

/** Everything that changes the text beyond typing a plain letter. */
internal class TypingActions(
  private val service: InputMethodService,
  private val state: KeyboardState,
) {
  var typedLetter = false
  var hasSelection = false
  private var lastSpaceAt = 0L
  private var spaceMadeStop = false
  private var spacePending = false
  private var sliding = false
  private var slideText: BreakIterator? = null
  private var slideOffset = 0
  private var slidePos = 0
  private var slideSteps = 0
  private val handler = Handler(Looper.getMainLooper())
  private var deleteRepeats = 0
  private val deleteRepeatRunnable = object : Runnable {
    override fun run() {
      deleteRepeats++
      // About 1.5 seconds of holding, then whole words.
      if (deleteRepeats > 18 && isPlainText()) {
        deleteWord()
        handler.postDelayed(this, 250L)
      } else {
        sendBackspace()
        handler.postDelayed(this, 60L)
      }
    }
  }

  fun sendBackspace() {
    service.currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
    service.currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
  }

  private fun deleteWord() {
    val before = service.currentInputConnection?.getTextBeforeCursor(64, 0)
    if (before.isNullOrEmpty()) {
      sendBackspace()
      return
    }
    var start = before.trimEnd().length
    while (start > 0 && !before[start - 1].isWhitespace()) start--
    if (before[start].isLowSurrogate()) start++
    service.currentInputConnection?.deleteSurroundingText(before.length - start, 0)
  }

  fun isPlainText(): Boolean {
    val inputType = service.currentInputEditorInfo?.inputType ?: 0
    return state.secretBox != true &&
      inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT
  }

  // Null when the app didn't ask for capitals, so shift is left alone.
  fun wantsCapital(): Boolean? {
    val inputType = service.currentInputEditorInfo?.inputType ?: 0
    val capFlags = InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
      InputType.TYPE_TEXT_FLAG_CAP_WORDS or
      InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
    if (state.capsLock || state.manualShift || !isPlainText() || inputType and capFlags == 0) return null
    return service.currentInputConnection?.getCursorCapsMode(inputType)?.let { it != 0 }
  }

  private fun typeSpace() {
    val ic = service.currentInputConnection ?: return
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

  fun slideCursor(dx: Float) {
    val ic = service.currentInputConnection ?: return
    if (!sliding) {
      if (abs(dx) < service.dp(16f)) return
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
    val steps = (dx / service.dp(9f)).toInt()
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

  // Off in password boxes: the numbers never move, so a finger's position would give them away.
  fun canHoldForNumber(): Boolean = !state.sym && !state.isPad() && isPlainText()

  // The letter was typed on touch, so swap it for the number. Returns the number, or null if not used.
  fun typeHeldNumber(index: Int): String? {
    if (!canHoldForNumber()) return null
    val ic = service.currentInputConnection ?: return null
    val number = DEFAULT_DIGITS[index].toString()
    ic.beginBatchEdit()
    ic.deleteSurroundingText(1, 0)
    ic.commitText(number, 1)
    ic.endBatchEdit()
    return number
  }

  fun spaceDown() {
    sliding = false
    // A space would replace selected text, so wait in case this is a slide.
    spacePending = hasSelection
    if (!spacePending) typeSpace()
  }

  fun spaceUp() {
    if (spacePending && !sliding) typeSpace()
    slideText = null
  }

  fun startDeleting() {
    deleteRepeats = 0
    stopDeleting()
    handler.postDelayed(deleteRepeatRunnable, 400L)
  }

  fun stopDeleting() {
    handler.removeCallbacks(deleteRepeatRunnable)
  }
}
