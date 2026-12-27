package com.privacyfirstkeyboard

import java.security.SecureRandom

internal const val DEFAULT_ORDER = "qwertyuiopasdfghjklzxcvbnm"
internal const val DEFAULT_DIGITS = "1234567890"
internal const val SYMBOLS = "1234567890@#₹_&-+()*\"':;!?"
internal const val MORE_SYMBOLS = "$%^=/\\|~`€[]{}<>£¥¢•°×÷§©®"

/** Holds the current order of the letters and digits, and mixes them. */
internal class KeyShuffler {
  var order = DEFAULT_ORDER
    private set
  var digits = DEFAULT_DIGITS
    private set
  private val secureRandom = SecureRandom()

  fun reset(shuffleOn: Boolean) {
    order = if (shuffleOn) shuffle(order, null) else DEFAULT_ORDER
    digits = if (shuffleOn) shuffle(digits, null) else DEFAULT_DIGITS
  }

  fun moveLetters(tapped: Char) {
    order = shuffle(order, tapped)
  }

  fun moveDigits(tapped: Char) {
    digits = shuffle(digits, tapped)
  }

  private fun shuffle(prev: String, avoidChar: Char?): String {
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
}
