package nl.giejay.android.tv.immich.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import dagger.hilt.android.AndroidEntryPoint
import nl.giejay.android.tv.immich.album.AlbumsScreen
import nl.giejay.android.tv.immich.album.AlbumsViewModel
import nl.giejay.android.tv.immich.api.model.Asset
import nl.giejay.android.tv.immich.people.PeopleScreen
import nl.giejay.android.tv.immich.people.PeopleViewModel
import nl.giejay.android.tv.immich.search.PhotoSearchRoute
import nl.giejay.android.tv.immich.search.PhotoSearchViewModel
import nl.giejay.android.tv.immich.settings.AppearanceViewModel
import nl.giejay.android.tv.immich.settings.SettingsCategory
import nl.giejay.android.tv.immich.settings.SettingsHubAction
import nl.giejay.android.tv.immich.settings.SettingsHubNavigator
import nl.giejay.android.tv.immich.settings.SettingsHubRoute
import nl.giejay.android.tv.immich.settings.SettingsHubViewModel
import nl.giejay.android.tv.immich.shared.prefs.AppPreferences
import nl.giejay.android.tv.immich.ui.theme.HomeAction
import nl.giejay.android.tv.immich.ui.theme.ImmichTvTheme
import nl.giejay.android.tv.immich.ui.theme.ThemeRegistry
import nl.giejay.mediaslider.viewmodel.MediaSliderViewModel
import javax.inject.Inject

@AndroidEntryPoint
class HomeFragment : Fragment() {

    @Inject
    lateinit var appPreferences: AppPreferences

    private val viewModel: HomeViewModel by viewModels()
    private val appearanceViewModel: AppearanceViewModel by viewModels()
    private val settingsViewModel: SettingsHubViewModel by viewModels()
    private val albumsViewModel: AlbumsViewModel by viewModels()
    private val peopleViewModel: PeopleViewModel by viewModels()
    private val library: VideoLibraryViewModel by viewModels()
    private val searchViewModel: PhotoSearchViewModel by viewModels()
    private val sliderViewModel: MediaSliderViewModel by activityViewModels()

    private val sliderLauncher by lazy(LazyThreadSafetyMode.NONE) {
        HomeSliderLauncher(sliderViewModel, appPreferences)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            ImmichTvTheme(theme = ThemeRegistry.resolve(state.themeId, state.accent)) {
                BentoHomeScreen(
                    state = state,
                    onSelectDestination = viewModel::selectDestination,
                    onHomeAction = ::handleHomeAction,
                    onRetry = viewModel::refresh,
                    sectionContent = { sectionId -> SectionContent(sectionId) },
                )
            }
        }
    }

    @Composable
    private fun SectionContent(sectionId: String) {
        when (sectionId) {
            HomeSection.SETTINGS.name -> SettingsHubRoute(
                settingsViewModel = settingsViewModel,
                appearanceViewModel = appearanceViewModel,
                navigator = remember { SettingsHubNavigator(requireContext(), findNavController()) },
            )
            HomeSection.ALBUMS.name -> {
                val albumsState by albumsViewModel.uiState.collectAsStateWithLifecycle()
                AlbumsScreen(
                    state = albumsState,
                    onAction = albumsViewModel::onAction,
                    onOpenAlbum = { albumId, albumTitle ->
                        findNavController().navigate(
                            HomeFragmentDirections.actionHomeFragmentToAlbumDetailsFragment(albumId, albumTitle),
                        )
                    },
                )
            }
            HomeSection.PEOPLE.name -> {
                val peopleState by peopleViewModel.uiState.collectAsStateWithLifecycle()
                PeopleScreen(
                    state = peopleState,
                    onAction = peopleViewModel::onAction,
                    onOpenPerson = { personId, personName ->
                        findNavController().navigate(
                            HomeFragmentDirections.actionHomeFragmentToPersonAssetsFragment(personId, personName),
                        )
                    },
                )
            }
            HomeSection.SEARCH.name -> PhotoSearchRoute(searchViewModel, ::openSearchResult)
            else -> key(sectionId) {
                VideoLibraryScreen(HomeSection.valueOf(sectionId), library) { assets, id, shuffle ->
                    launchSlider(assets, startAssetId = id, shuffle = shuffle)
                }
            }
        }
    }

    private fun handleHomeAction(action: HomeAction) {
        when (action) {
            is HomeAction.OpenSection -> {
                if (action.sectionId == HomeSection.MEMORIES.name) {
                    val memory = viewModel.firstMemory() ?: return
                    launchSlider(memory.assets, timelineView = true)
                } else {
                    viewModel.selectDestination(action.sectionId)
                }
            }
            is HomeAction.OpenCard -> handleCardClick(action)
            is HomeAction.OpenPerson -> findNavController().navigate(
                HomeFragmentDirections.actionHomeFragmentToPersonAssetsFragment(
                    action.person.id,
                    action.person.name,
                ),
            )
            HomeAction.OpenScreensaverSettings -> {
                settingsViewModel.onAction(SettingsHubAction.SelectCategory(SettingsCategory.SCREENSAVER))
                viewModel.selectDestination(HomeSection.SETTINGS.name)
            }
            HomeAction.ToggleScreensaver -> viewModel.toggleScreensaver()
        }
    }

    private fun handleCardClick(action: HomeAction.OpenCard) {
        when (action.sectionId) {
            HomeSection.ALBUMS.name -> findNavController().navigate(
                HomeFragmentDirections.actionHomeFragmentToAlbumDetailsFragment(
                    action.card.id,
                    action.card.title,
                ),
            )
            HomeSection.MEMORIES.name -> {
                val assets = viewModel.assetsForMemory(action.card.id)
                launchSlider(assets, timelineView = true)
            }
            HomeSection.RECENT.name -> {
                val assets = viewModel.recentAssets()
                launchSlider(assets, startAssetId = action.card.id)
            }
        }
    }

    private fun openSearchResult(asset: Asset) {
        launchSlider(searchViewModel.state.value.assets, startAssetId = asset.id)
    }

    private fun launchSlider(
        assets: List<Asset>,
        startAssetId: String? = null,
        timelineView: Boolean = false,
        shuffle: Boolean = false,
        loadMoreAssets: (suspend () -> Pair<List<Asset>, Boolean>)? = null,
    ) {
        val source = viewModel.uiState.value.selectedDestinationId
        sliderLauncher.launch(
            assets = assets,
            startAssetId = startAssetId,
            timelineView = timelineView,
            loadMoreAssets = loadMoreAssets,
            shuffle = shuffle,
            onAssetSelected = { id ->
                when (source) {
                    HomeSection.SEARCH.name -> searchViewModel.restoreFocusTo(id)
                    HOME_OVERVIEW_ID -> Unit
                    else -> library.returnTo(id)
                }
            },
            onAssetHidden = { id ->
                library.remove(id)
                searchViewModel.remove(id)
                viewModel.refresh()
            },
            navigate = { findNavController().navigate(HomeFragmentDirections.actionToPhotoSlider(timelineView)) },
        )
    }
}
