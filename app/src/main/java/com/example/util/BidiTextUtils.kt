package com.example.util

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection

/**
 * Normalizes Eastern Arabic numerals (`٠-٩`, U+0660..U+0669) and Extended Arabic-Indic / Persian
 * numerals (`۰-۹`, U+06F0..U+06F9) to standard Western LTR ASCII digits (`0-9`).
 *
 * Because each numeral maps 1-to-1 by character index, replacing digits inside `onValueChange`
 * preserves the exact `TextField` cursor selection without any caret offset shifts.
 */
fun normalizeToWesternDigits(input: String): String {
    if (input.isEmpty()) return input
    var needsConversion = false
    for (i in input.indices) {
        val code = input[i].code
        if (code in 0x0660..0x0669 || code in 0x06F0..0x06F9) {
            needsConversion = true
            break
        }
    }
    if (!needsConversion) return input

    val chars = CharArray(input.length)
    for (i in input.indices) {
        val ch = input[i]
        val code = ch.code
        chars[i] = when (code) {
            in 0x0660..0x0669 -> ('0'.code + (code - 0x0660)).toChar()
            in 0x06F0..0x06F9 -> ('0'.code + (code - 0x06F0)).toChar()
            else -> ch
        }
    }
    return String(chars)
}

/**
 * Returns a copy of this [TextStyle] configured with [TextDirection.ContentOrRtl] so the cursor
 * dynamically starts on the right for empty or Arabic-leading inputs while handling mixed
 * Arabic, English words, and LTR numbers smoothly without cursor jumping.
 */
fun TextStyle.withContentOrRtlDirection(): TextStyle =
    copy(textDirection = TextDirection.ContentOrRtl)

/**
 * Returns a copy of this [TextStyle] configured with [TextDirection.Ltr] so numeric/code fields
 * (barcodes, prices, passwords, API keys) always flow strictly Left-to-Right.
 */
fun TextStyle.withLtrDirection(): TextStyle =
    copy(textDirection = TextDirection.Ltr)

/**
 * Resolves whether [text] should lay out RTL based on its first strong Unicode directional character.
 * Falls back to [defaultIsRtl] when [text] is empty or contains only neutral/numeric characters.
 */
fun resolveContentIsRtl(text: String, defaultIsRtl: Boolean): Boolean {
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        when (Character.getDirectionality(cp)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
        }
        i += Character.charCount(cp)
    }
    return defaultIsRtl
}
