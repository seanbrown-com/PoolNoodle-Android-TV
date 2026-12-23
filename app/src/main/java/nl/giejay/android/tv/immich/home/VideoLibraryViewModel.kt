package nl.giejay.android.tv.immich.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

internal data class LibraryState(
    val query: VideoQuery,
    val result: VideoResult = VideoResult(),
    val busy: Boolean = false,
    val error: Int? = null,
)

@HiltViewModel
internal class VideoLibraryViewModel @Inject constructor(
    private val repository: VideoLibraryRepository,
) : ViewModel() {
    private val state = MutableStateFlow<LibraryState?>(null)
    val uiState = state.asStateFlow()
    private var request: Job? = null
    var mapPosition: MapPosition? = null
    var returningId: String? = null
        private set

    fun returnTo(id: String?) {
        returningId = id
    }

    fun remove(id: String) {
        val current = state.value ?: return
        val page = current.result.page
        val index = page.assets.indexOfFirst { it.id == id }
        if (index < 0) return
        val remaining = page.assets.filterNot { it.id == id }
        returningId = remaining.getOrNull(index.coerceAtMost(remaining.lastIndex))?.id
        state.value = current.copy(result = current.result.copy(page = page.copy(assets = remaining)))
    }

    fun open(section: HomeSection) {
        if (section == state.value?.query?.section) return
        mapPosition = null
        val event = VideoEvent.BIRTHDAYS.takeIf { section == HomeSection.EVENTS }
        select(VideoQuery(section, event = event))
    }

    fun more() {
        val current = state.value ?: return
        if (!current.busy && current.result.page.cursor.more) select(current.query, true)
    }

    fun select(query: VideoQuery, more: Boolean = false) {
        if (!more) returningId = null
        request?.cancel()
        val previous = state.value?.takeIf { it.query.section == query.section }?.result ?: VideoResult()
        val data = if (more) previous else previous.copy(page = VideoPage())
        val initial = LibraryState(query, data, busy = true)
        state.value = initial
        request = viewModelScope.launch {
            val next = repository.load(query, data, more)
            state.value = initial.copy(
                result = next.getOrNull() ?: data,
                error = next.leftOrNull(),
                busy = false,
            )
        }
    }
}
