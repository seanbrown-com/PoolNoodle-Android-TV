package nl.giejay.android.tv.immich.auth

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import dagger.hilt.android.AndroidEntryPoint
import nl.giejay.android.tv.immich.BuildConfig
import nl.giejay.android.tv.immich.R
import nl.giejay.android.tv.immich.shared.prefs.ACCENT_COLOR
import nl.giejay.android.tv.immich.shared.prefs.APP_THEME
import nl.giejay.android.tv.immich.shared.prefs.AppPreferences
import nl.giejay.android.tv.immich.ui.theme.ImmichTvTheme
import nl.giejay.android.tv.immich.ui.theme.ThemeRegistry
import javax.inject.Inject

@AndroidEntryPoint
class EmailLoginFragment : Fragment() {
    @Inject
    lateinit var preferences: AppPreferences
    private val model: EmailLoginViewModel by viewModels()

    private var previousInputMode = 0

    @Suppress("DEPRECATION")
    override fun onStart() {
        super.onStart()
        previousInputMode = requireActivity().window.attributes.softInputMode
        // TV normally pans the whole window to the caret. Let the scrollable form handle IME insets.
        requireActivity().window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    override fun onStop() {
        requireActivity().window.setSoftInputMode(previousInputMode)
        super.onStop()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by model.uiState.collectAsStateWithLifecycle()
                BackHandler(enabled = state.busy) {}
                LaunchedEffect(state.openHome, state.signedOut) {
                    if (state.openHome || state.signedOut) {
                        val destination = if (state.openHome) R.id.homeFragment else R.id.authFragment
                        findNavController().navigate(
                            destination, null, NavOptions.Builder().setPopUpTo(R.id.nav_graph, false).build(),
                        )
                    }
                }
                ImmichTvTheme(ThemeRegistry.resolve(preferences.get(APP_THEME), preferences.get(ACCENT_COLOR))) {
                    EmailLoginScreen(
                        state = state,
                        defaultHost = if (BuildConfig.DEBUG && Build.HARDWARE in setOf("ranchu", "goldfish")) {
                            "http://10.0.2.2:2284"
                        } else {
                            ""
                        },
                        signIn = model::signIn,
                        signOut = model::signOut,
                        back = { findNavController().popBackStack() },
                        other = { findNavController().navigate(R.id.legacyAuthFragment) },
                    )
                }
            }
        }
}
