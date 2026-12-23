package nl.giejay.android.tv.immich.home

import androidx.annotation.StringRes
import kotlinx.serialization.Serializable
import nl.giejay.android.tv.immich.R

const val HOME_OVERVIEW_ID = "HOME"

@Serializable
enum class HomeSection(
    @StringRes val titleRes: Int,
    val canHide: Boolean = true,
    val isNavDestination: Boolean = true,
) {
    MEMORIES(R.string.memories, isNavDestination = false),
    SEARCH(R.string.photo_search),
    TIMELINE(R.string.timeline),
    ALBUMS(R.string.albums),
    PEOPLE(R.string.people),
    RECENT(R.string.recent),
    PHOTOS(R.string.photos),
    RANDOM(R.string.random),
    SEASONAL(R.string.seasonal),
    FOLDERS(R.string.folders),
    PARTNERS(R.string.partners),
    FAVORITES(R.string.video_favorites),
    EVENTS(R.string.video_events),
    WORDS(R.string.video_words),
    TAGS(R.string.video_tags),
    SPEECH(R.string.video_speech), // Legacy layout value. Spoken Word now lives in Search.
    MAP(R.string.video_map),
    SETTINGS(R.string.settings, canHide = false),
}

@Serializable
data class HomeSectionSetting(
    val section: HomeSection,
    val visible: Boolean = true,
)

@Serializable
data class HomeLayoutConfig(
    val sections: List<HomeSectionSetting> = HomeLayoutDefaults.defaultLayout(),
    val migratedFromLegacy: Boolean = false,
)

object HomeLayoutDefaults {
    // Old names must still decode in a saved layout. Retire them before building either menu.
    val available = HomeSection.entries - setOf(
        HomeSection.PHOTOS, HomeSection.RANDOM, HomeSection.FOLDERS, HomeSection.PARTNERS, HomeSection.SPEECH,
    )

    fun defaultLayout(): List<HomeSectionSetting> =
        available.map { HomeSectionSetting(section = it, visible = true) }
}
