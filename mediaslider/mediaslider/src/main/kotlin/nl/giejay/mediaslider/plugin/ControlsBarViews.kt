package nl.giejay.mediaslider.plugin

import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

internal class ControlsBarViews(
    val rootContainer: LinearLayout,
    val videoProgressRow: LinearLayout,
    val seekBar: SeekBar,
    val positionText: TextView,
    val durationText: TextView,
    val glassPillBar: LinearLayout,
    val previousButton: LinearLayout,
    val playPauseButton: LinearLayout,
    val playPauseIcon: ImageView,
    val nextButton: LinearLayout,
    val captionButton: LinearLayout,
    val captionIcon: ImageView,
    val muteButton: LinearLayout,
    val muteIcon: ImageView,
    val intervalButton: LinearLayout,
    val intervalLabel: TextView,
    val shuffleButton: LinearLayout,
    val autoplayButton: LinearLayout,
    val detailsButton: LinearLayout,
    val favoriteButton: LinearLayout,
    val favoriteIcon: ImageView,
    val hideButton: LinearLayout,
    val overlayButton: LinearLayout,
    val progressTrack: FrameLayout,
    val progressFill: View,
)
