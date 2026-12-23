package nl.giejay.mediaslider.plugin

import android.view.View
import android.widget.FrameLayout
import nl.giejay.mediaslider.view.MediaSliderController
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val SECONDS_PER_MINUTE = 60L
private const val MILLIS_PER_SECOND = 1_000L

internal fun ControlsBarViews.updateBottomProgress(index: Int, total: Int, show: Boolean) {
    val v = this
    if (!show || total <= 1) {
        v.progressTrack.visibility = View.GONE
        return
    }
    v.progressTrack.visibility = View.VISIBLE
    v.progressTrack.post {
        val trackW = v.progressTrack.width
        if (trackW > 0) {
            val fraction = ((index + 1).coerceIn(1, total).toFloat() / total.toFloat())
            v.progressFill.layoutParams = FrameLayout.LayoutParams(
                (trackW * fraction).toInt().coerceAtLeast(1),
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
        }
    }
}

internal fun ControlsBarViews.renderProgress(controller: MediaSliderController?, isSeeking: Boolean) {
    val v = this
    val player = controller?.currentPlayer
    val duration = player?.contentDuration ?: 0L
    if (player == null || duration <= 0L) return
    val pos = player.currentPosition.coerceAtLeast(0L)
    if (!isSeeking) {
        val maxSec = (duration / MILLIS_PER_SECOND).toInt().coerceAtLeast(1)
        if (v.seekBar.max != maxSec) v.seekBar.max = maxSec
        v.seekBar.progress = (pos / MILLIS_PER_SECOND).toInt()
    }
    v.positionText.text = formatDuration(pos)
    v.durationText.text = formatDuration(duration)
}

private fun formatDuration(ms: Long): String {
    val totalSec = TimeUnit.MILLISECONDS.toSeconds(ms.coerceAtLeast(0L))
    return String.format(
        Locale.getDefault(),
        "%d:%02d",
        totalSec / SECONDS_PER_MINUTE,
        totalSec % SECONDS_PER_MINUTE,
    )
}
