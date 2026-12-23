package nl.giejay.mediaslider.plugin

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.media3.common.text.Cue
import androidx.media3.ui.SubtitleView
import com.zeuskartik.mediaslider.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.giejay.mediaslider.overlay.SliderStyle

private const val TICK_MS = 120L
private const val BAR_FRACTION = 0.23f
private const val PICTURE_FRACTION = 0.08f

/** Belongs to one ControlsOverlayPlugin. The caption surface stays up when the transport bar hides. */
@SuppressLint("UnsafeOptInUsageError")
internal class CaptionOverlay(
    private val root: ConstraintLayout,
    private val bar: ControlsBarViews,
    private val load: suspend (String) -> List<CaptionCue>,
    private val position: () -> Long?,
    private val refresh: () -> Unit,
) {
    private val surface = SubtitleView(root.context)
    private var job: Job? = null
    private var asset: String? = null
    private var track = emptyList<CaptionCue>()
    private var enabled = false
    private var rendered: String? = null

    init {
        root.addView(surface, ConstraintLayout.LayoutParams(-1, -1))
        surface.setUserDefaultStyle()
        surface.setUserDefaultTextSize()
        bar.captionButton.setOnClickListener { toggle() }
    }

    fun select(id: String?) {
        if (id == asset) return
        asset = id
        job?.cancel()
        track = emptyList()
        show(null)
        if (id == null) return
        job = CoroutineScope(Dispatchers.Main.immediate).launch {
            val loaded = withContext(Dispatchers.IO) { load(id) }
            if (asset != id || loaded.isEmpty()) return@launch
            track = loaded
            refresh()
            while (isActive) {
                if (enabled) {
                    show(position()?.let { track.captionAt(it) })
                    val visible = bar.rootContainer.visibility == View.VISIBLE
                    surface.setBottomPaddingFraction(if (visible) BAR_FRACTION else PICTURE_FRACTION)
                }
                delay(TICK_MS)
            }
        }
    }

    fun toggle(): Boolean {
        if (track.isEmpty()) return false
        enabled = !enabled
        if (!enabled) show(null)
        refresh()
        return true
    }

    fun style(style: SliderStyle) {
        val button = bar.captionButton
        button.visibility = if (track.isEmpty()) View.GONE else View.VISIBLE
        button.isSelected = enabled
        button.contentDescription = root.context.getString(
            if (enabled) R.string.media_disable_captions else R.string.media_enable_captions,
        )
        val color = if (enabled) style.accentColor else style.primaryTextColor
        bar.captionIcon.imageTintList = ColorStateList.valueOf(color)
    }

    private fun show(line: String?) {
        if (line == rendered) return
        rendered = line
        surface.setCues(if (line == null) emptyList() else listOf(Cue.Builder().setText(line).build()))
    }

    fun close() {
        job?.cancel()
        root.removeView(surface)
    }
}
