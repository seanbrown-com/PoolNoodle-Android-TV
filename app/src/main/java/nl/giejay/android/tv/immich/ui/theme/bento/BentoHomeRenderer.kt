package nl.giejay.android.tv.immich.ui.theme.bento

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import nl.giejay.android.tv.immich.home.HomeSection
import nl.giejay.android.tv.immich.ui.components.focusMemory
import nl.giejay.android.tv.immich.ui.theme.HomeAction
import nl.giejay.android.tv.immich.ui.theme.HomeRenderer
import nl.giejay.android.tv.immich.ui.theme.HomeSectionState
import nl.giejay.android.tv.immich.ui.theme.ImmichTheme
import nl.giejay.android.tv.immich.ui.theme.MediaCardModel

private const val TOP_GRID_WEIGHT = 2f
private const val BOTTOM_GRID_WEIGHT = 1f

/**
 * First library photo in the feed, used as the hero image when there is no memory with a photo.
 * Keeps the hero from rendering an empty gradient or a letter monogram.
 */
internal fun heroFallbackCard(sections: List<HomeSectionState>): MediaCardModel? =
    sections.firstNotNullOfOrNull { section ->
        section.cards.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }
    }

/** Sections the "Browse your library" hero must not open: they are not ways to browse photos. */
private val NON_BROWSE_SECTIONS = setOf(HomeSection.MEMORIES.name, HomeSection.SEARCH.name, HomeSection.SETTINGS.name)

/**
 * Where the hero goes when there is no memory to open. Its copy promises the timeline, so the
 * timeline wins when it is shown; otherwise the first visible section that browses photos.
 */
internal fun heroFallbackSectionId(sections: List<HomeSectionState>): String {
    val ids = sections.map { it.sectionId }
    return ids.firstOrNull { it == HomeSection.TIMELINE.name }
        ?: ids.firstOrNull { it !in NON_BROWSE_SECTIONS }
        ?: HomeSection.TIMELINE.name
}

object BentoHomeRenderer : HomeRenderer {

    @Composable
    override fun Render(
        sections: List<HomeSectionState>,
        onAction: (HomeAction) -> Unit,
        modifier: Modifier,
    ) {
        val spacing = ImmichTheme.spacing
        val byId = sections.associateBy { it.sectionId }
        // Never leave the hero empty: reuse the first library photo when there is no memory.
        val fallbackCard = heroFallbackCard(sections)
        // First entry from the nav lands on the hero tile, not the tile nearest the nav item.
        val heroRequester = remember { FocusRequester() }

        Column(
            modifier = modifier
                .fillMaxSize()
                .testTag("bento_home_feed")
                .focusMemory(heroRequester)
                .padding(
                    start = spacing.contentStart,
                    end = spacing.contentEnd,
                    bottom = spacing.screenVertical,
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.gridGap),
        ) {
            TopBentoArea(
                byId = byId,
                fallbackSectionId = heroFallbackSectionId(sections),
                fallbackCard = fallbackCard,
                onAction = onAction,
                heroRequester = heroRequester,
                modifier = Modifier
                    .weight(TOP_GRID_WEIGHT)
                    .fillMaxWidth(),
            )
            BottomBentoRow(
                sections = sections,
                onAction = onAction,
                modifier = Modifier
                    .weight(BOTTOM_GRID_WEIGHT)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TopBentoArea(
    byId: Map<String, HomeSectionState>,
    fallbackSectionId: String,
    fallbackCard: MediaCardModel?,
    onAction: (HomeAction) -> Unit,
    heroRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val spacing = ImmichTheme.spacing
    val memoriesSection = byId[HomeSection.MEMORIES.name]
    val heroCard = memoriesSection?.cards?.firstOrNull()
    val people = byId[HomeSection.PEOPLE.name]
    val favorites = byId[HomeSection.FAVORITES.name]
    val seasonal = byId[HomeSection.SEASONAL.name]
    val hasRightColumn = people != null || favorites != null || seasonal != null

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.gridGap),
    ) {
        BentoHeroTile(
            heroCard = heroCard,
            fallbackCard = fallbackCard,
            onClick = {
                if (heroCard != null) {
                    onAction(HomeAction.OpenCard(HomeSection.MEMORIES.name, heroCard))
                } else {
                    onAction(HomeAction.OpenSection(fallbackSectionId))
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .focusRequester(heroRequester),
        )
        if (hasRightColumn) {
            RightBentoCluster(
                people = people,
                favorites = favorites,
                seasonal = seasonal,
                onAction = onAction,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun RightBentoCluster(
    people: HomeSectionState?,
    favorites: HomeSectionState?,
    seasonal: HomeSectionState?,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ImmichTheme.spacing
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.gridGap),
    ) {
        if (people != null || favorites != null) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gridGap),
            ) {
                if (people != null) {
                    BentoPeopleTile(
                        section = people,
                        onClick = { onAction(HomeAction.OpenSection(HomeSection.PEOPLE.name)) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                if (favorites != null) {
                    BentoFavoritesTile(
                        section = favorites,
                        onClick = { onAction(HomeAction.OpenSection(HomeSection.FAVORITES.name)) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
        if (seasonal != null) {
            BentoSeasonalTile(
                section = seasonal,
                onClick = { onAction(HomeAction.OpenSection(HomeSection.SEASONAL.name)) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BottomBentoRow(
    sections: List<HomeSectionState>,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ImmichTheme.spacing
    val bottomSections = sections.filter {
        it.sectionId == HomeSection.ALBUMS.name ||
            it.sectionId == HomeSection.RECENT.name ||
            it.sectionId == HomeSection.EVENTS.name ||
            it.sectionId == HomeSection.SETTINGS.name
    }
    if (bottomSections.isEmpty()) return

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.gridGap),
    ) {
        bottomSections.forEach { section ->
            val tileModifier = Modifier
                .weight(1f)
                .fillMaxHeight()
            when (section.sectionId) {
                HomeSection.ALBUMS.name -> BentoAlbumsCountTile(
                    section = section,
                    onClick = { onAction(HomeAction.OpenSection(HomeSection.ALBUMS.name)) },
                    modifier = tileModifier,
                )
                HomeSection.RECENT.name -> BentoRecentTile(
                    section = section,
                    onClick = { onAction(HomeAction.OpenSection(HomeSection.RECENT.name)) },
                    modifier = tileModifier,
                )
                HomeSection.EVENTS.name -> BentoEventsTile(
                    section = section,
                    onClick = { onAction(HomeAction.OpenSection(HomeSection.EVENTS.name)) },
                    modifier = tileModifier,
                )
                HomeSection.SETTINGS.name -> BentoScreensaverTile(
                    section = section,
                    onClick = { onAction(HomeAction.OpenScreensaverSettings) },
                    onToggle = { onAction(HomeAction.ToggleScreensaver) },
                    modifier = tileModifier,
                )
            }
        }
    }
}
