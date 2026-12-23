package nl.giejay.mediaslider.plugin

/** Half-open interval in the original player's time base. */
data class CaptionCue(val startMs: Long, val endMs: Long, val text: String)

/** Search from the current position so seeking and replay work without resetting a cursor. */
fun List<CaptionCue>.captionAt(position: Long): String? {
    val index = binarySearchBy(position) { it.startMs }
    val cue = getOrNull(if (index >= 0) index else -index - 2)
    return cue?.takeIf { position < it.endMs }?.text
}
