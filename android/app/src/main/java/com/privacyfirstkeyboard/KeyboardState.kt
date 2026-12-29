package com.privacyfirstkeyboard

import android.text.InputType

/** What the keyboard is showing right now. */
internal class KeyboardState(private val shuffler: KeyShuffler) {
  var shuffleOn = true
  var swapsOn = false
  var shift = false
  var capsLock = false
  // The user's own shift tap wins over automatic capitals until the next letter.
  var manualShift = false
  var sym = false
  var symPage2 = false
  // The number row above the letters is on screen.
  var numberRowShown = false
  // Set for number boxes, which get a number pad: the three extra keys it shows.
  var padKeys: String? = null
  // The number pad the user opens from the 123 page.
  var userPad = false
  // Null until the first text box opens.
  var secretBox: Boolean? = null

  fun isPad(): Boolean = padKeys != null || userPad

  fun currentChars(): String = when {
    isPad() -> if (shuffleOn) shuffler.digits else DEFAULT_DIGITS
    sym && symPage2 -> MORE_SYMBOLS
    // The number row already has 1 to 0, so show more symbols in their place.
    sym && numberRowShown -> MORE_SYMBOLS.take(10) + SYMBOLS.drop(10)
    sym -> SYMBOLS
    else -> if (shuffleOn) shuffler.order else DEFAULT_ORDER
  }

  fun currentDigits(): String = if (shuffleOn) shuffler.digits else DEFAULT_DIGITS
}

internal fun isSecretBox(inputType: Int): Boolean {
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
