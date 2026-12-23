package nl.giejay.android.tv.immich.slider

import com.google.common.truth.Truth.assertThat
import nl.giejay.mediaslider.plugin.CaptionCue
import nl.giejay.mediaslider.plugin.captionAt
import org.junit.Test

class CaptionTimelineTest {
    @Test
    fun clearsInGapsAndFollowsBackwardSeeks() {
        val track = listOf(CaptionCue(300, 800, "One"), CaptionCue(900, 1200, "Two"))
        assertThat(track.captionAt(900)).isEqualTo("Two")
        assertThat(track.captionAt(1200)).isNull()
        assertThat(track.captionAt(800)).isNull()
        assertThat(track.captionAt(300)).isEqualTo("One")
        assertThat(track.captionAt(100)).isNull()
    }
}
