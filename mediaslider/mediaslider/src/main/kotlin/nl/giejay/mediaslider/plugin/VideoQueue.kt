package nl.giejay.mediaslider.plugin

import nl.giejay.mediaslider.config.MediaSliderConfiguration
import nl.giejay.mediaslider.model.SliderItemType
import kotlin.random.Random

internal fun MediaSliderConfiguration.nextVideo(current: Int): Int? =
    videoQueue?.next(current, items.size) { items[it].type == SliderItemType.VIDEO }

/** Per-viewer switches. Indices refer to the original screen, including later pages. */
class VideoQueue(
    var autoplay: Boolean = false,
    shuffle: Boolean = false,
    private val random: Random = Random.Default,
) {
    private val played = mutableSetOf<Int>()
    var shuffle = shuffle
        set(value) {
            if (value != field) played.clear()
            field = value
        }

    /** Record manual skips as well as automatically advanced items. */
    fun selected(index: Int) {
        if (shuffle) played.add(index)
    }

    /** A null result ends this pass. The current item is never picked again. */
    fun next(current: Int, size: Int, isVideo: (Int) -> Boolean): Int? {
        if (!shuffle) return (current + 1 until size).firstOrNull(isVideo)
        selected(current)
        return (0 until size).filter { it !in played && isVideo(it) }.randomOrNull(random)
    }
}
