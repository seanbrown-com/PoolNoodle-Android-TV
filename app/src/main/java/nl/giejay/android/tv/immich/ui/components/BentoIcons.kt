package nl.giejay.android.tv.immich.ui.components

import androidx.annotation.DrawableRes
import nl.giejay.android.tv.immich.R
import nl.giejay.android.tv.immich.home.HomeSection

@DrawableRes
fun navIconForSection(id: String): Int = when (id) {
    HomeSection.SEARCH.name -> R.drawable.ic_bento_search
    HomeSection.TIMELINE.name -> R.drawable.ic_bento_timeline
    HomeSection.ALBUMS.name -> R.drawable.ic_bento_albums
    HomeSection.PEOPLE.name -> R.drawable.ic_bento_people
    HomeSection.RECENT.name -> R.drawable.ic_bento_recent
    HomeSection.SEASONAL.name -> R.drawable.ic_bento_seasonal
    HomeSection.FAVORITES.name -> R.drawable.ic_bento_favorites
    HomeSection.EVENTS.name -> R.drawable.ic_bento_events
    HomeSection.WORDS.name -> R.drawable.ic_bento_words
    HomeSection.TAGS.name -> R.drawable.ic_bento_tags
    HomeSection.MAP.name -> R.drawable.ic_bento_location
    HomeSection.SETTINGS.name -> R.drawable.ic_bento_settings
    else -> R.drawable.ic_bento_home
}
