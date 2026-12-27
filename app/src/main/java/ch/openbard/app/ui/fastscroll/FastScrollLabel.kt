package ch.openbard.app.ui.fastscroll

import java.text.BreakIterator
import java.util.Locale

internal fun fastScrollInitial(text: String?): String? {
    val trimmed = text?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(trimmed)
    val grapheme = trimmed.substring(0, iterator.next())
    val upper = grapheme.uppercase(Locale.ROOT)
    iterator.setText(upper)
    return upper.substring(0, iterator.next())
}
