package nl.giejay.mediaslider.plugin

import android.view.View
import android.widget.LinearLayout
import com.zeuskartik.mediaslider.R

internal fun LinearLayout.switchState(enabled: Boolean, title: Int) {
    isSelected = enabled
    contentDescription = context.getString(
        if (enabled) R.string.slider_switch_on else R.string.slider_switch_off,
        context.getString(title),
    )
}

internal fun ControlsBarViews.wireFocusOrder(showSeekRow: Boolean) {
    val rowButtons = listOf(
        previousButton,
        playPauseButton,
        nextButton,
        muteButton,
        captionButton,
        intervalButton,
        shuffleButton,
        autoplayButton,
        detailsButton,
        favoriteButton,
        hideButton,
        overlayButton,
    ).filter { it.visibility == View.VISIBLE }

    rowButtons.forEachIndexed { idx, btn ->
        btn.nextFocusLeftId = rowButtons.getOrNull(idx - 1)?.id ?: btn.id
        btn.nextFocusRightId = rowButtons.getOrNull(idx + 1)?.id ?: btn.id
        btn.nextFocusUpId = if (showSeekRow) seekBar.id else btn.id
        btn.nextFocusDownId = btn.id
    }
    seekBar.nextFocusUpId = seekBar.id
    seekBar.nextFocusDownId = playPauseButton.id
}
