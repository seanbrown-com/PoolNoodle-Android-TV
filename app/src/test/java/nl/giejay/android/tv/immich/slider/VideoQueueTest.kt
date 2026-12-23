package nl.giejay.android.tv.immich.slider

import com.google.common.truth.Truth.assertThat
import nl.giejay.mediaslider.plugin.VideoQueue
import org.junit.Test
import kotlin.random.Random

class VideoQueueTest {
    @Test
    fun sequentialPlaybackSkipsPhotosAndStopsAtTheEnd() {
        val queue = VideoQueue()
        assertThat(queue.autoplay).isFalse()
        assertThat(queue.next(0, 4) { it != 1 }).isEqualTo(2)
        assertThat(queue.next(3, 4) { true }).isNull()
        assertThat(queue.next(0, 1) { true }).isNull()
    }

    @Test
    fun shuffleVisitsEveryOtherVideoInTheSelectionOnce() {
        val queue = VideoQueue(autoplay = true, shuffle = true, random = Random(11))
        var current = 2
        val seen = mutableListOf<Int>()
        repeat(3) {
            current = requireNotNull(queue.next(current, 5) { it != 1 })
            seen.add(current)
        }
        assertThat(seen).containsExactly(0, 3, 4)
        assertThat(queue.next(current, 5) { it != 1 }).isNull()
        assertThat(queue.next(current, 6) { it != 1 }).isEqualTo(5)
        queue.shuffle = false
        assertThat(queue.next(2, 5) { true }).isEqualTo(3)
    }

    @Test
    fun shuffleRespectsManuallyVisitedClipsAndSingletons() {
        val queue = VideoQueue(shuffle = true)
        queue.selected(1)
        assertThat(queue.next(2, 3) { true }).isEqualTo(0)
        assertThat(queue.next(0, 1) { true }).isNull()
    }
}
