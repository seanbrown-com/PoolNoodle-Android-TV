package nl.giejay.android.tv.immich.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import nl.giejay.android.tv.immich.R
import nl.giejay.android.tv.immich.ui.components.TvPillButton
import nl.giejay.android.tv.immich.ui.theme.ImmichTheme

private const val LOGO_SCALE = 4

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmailLoginScreen(
    state: LoginState,
    defaultHost: String,
    signIn: (String, String, String) -> Unit,
    signOut: () -> Unit,
    back: () -> Unit,
    other: () -> Unit,
) {
    val space = ImmichTheme.spacing
    val colors = ImmichTheme.colors
    val type = ImmichTheme.typography
    val initial = remember { FocusRequester() }
    // Android TV's floating keyboard reports a visible IME but reserves zero pixels for it.
    val floating = WindowInsets.isImeVisible && WindowInsets.ime.getBottom(LocalDensity.current) == 0
    Row(
        Modifier.fillMaxSize().background(colors.background).imePadding().padding(space.screenVertical),
        verticalAlignment = if (floating) Alignment.Top else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space.screenHorizontal),
    ) {
        Column(
            Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space.sm),
        ) {
            Image(painterResource(R.drawable.poolnoodle), null, Modifier.size(space.xl * LOGO_SCALE))
            Text(stringResource(R.string.poolnoodle_name), style = type.hero, color = colors.onBackground)
            val hint = if (state.connected) R.string.login_connected else R.string.login_hint
            Text(stringResource(hint), style = type.subtitle, color = colors.muted)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .background(colors.surface, ImmichTheme.shapes.dialog).padding(space.xl),
            verticalArrangement = Arrangement.spacedBy(space.sm),
        ) {
            val title = if (state.connected) R.string.settings_category_server else R.string.sign_in
            if (!floating) Text(stringResource(title), style = type.display, color = colors.onSurface)
            if (state.connected) {
                Text(state.server, style = type.subtitle, color = colors.muted)
                TvPillButton(stringResource(R.string.video_back), back, Modifier.focusRequester(initial),
                    enabled = !state.busy, emphasized = true)
                TvPillButton(stringResource(R.string.sign_out), signOut, enabled = !state.busy)
            } else {
                LoginFields(state, state.server.ifBlank { defaultHost }, initial, signIn, other)
            }
        }
    }
    LaunchedEffect(Unit) { initial.requestFocus() }
}

@Composable
private fun LoginFields(
    state: LoginState,
    address: String,
    initial: FocusRequester,
    signIn: (String, String, String) -> Unit,
    other: () -> Unit,
) {
    // Never put the password in saved instance state, a navigation argument or a preference.
    val host = remember { TextFieldState(address) }
    val email = remember { TextFieldState() }
    val password = remember { TextFieldState() }
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        keyboard?.hide()
        signIn(host.text.toString(), email.text.toString(), password.text.toString())
    }
    val focus = Modifier.focusRequester(initial)
    LoginField(R.string.server_url_text, host, KeyboardType.Uri,
        if (address.isBlank()) focus else Modifier)
    LoginField(R.string.email, email, KeyboardType.Email,
        if (address.isNotBlank()) focus else Modifier)
    LoginField(R.string.password, password, KeyboardType.Password, onDone = submit)
    LoginMessage(state, host.text.toString())
    Row(horizontalArrangement = Arrangement.spacedBy(ImmichTheme.spacing.sm)) {
        TvPillButton(stringResource(R.string.sign_in), submit, emphasized = true, enabled = !state.busy)
        TvPillButton(stringResource(R.string.login_other), other, enabled = !state.busy)
    }
}

@Composable
private fun LoginMessage(state: LoginState, host: String) {
    val message = when (state.error) {
        LoginError.ADDRESS -> R.string.enter_valid_server_url
        LoginError.REQUIRED -> R.string.login_required
        LoginError.REJECTED -> R.string.login_rejected
        LoginError.RATE_LIMIT -> R.string.login_limit
        LoginError.RESPONSE -> R.string.login_response
        LoginError.STORAGE -> R.string.login_storage
        LoginError.UNREACHABLE -> R.string.login_network
        null -> when {
            state.busy -> R.string.login_busy
            host.startsWith("http://", true) -> R.string.login_http
            else -> R.string.login_remember
        }
    }
    val color = if (state.error == null) ImmichTheme.colors.muted else ImmichTheme.colors.danger
    Text(stringResource(message), style = ImmichTheme.typography.body, color = color)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun LoginField(
    @StringRes label: Int,
    state: TextFieldState,
    kind: KeyboardType,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val input = modifier.fillMaxWidth().testTag("login_$kind").onPreviewKeyEvent { event ->
        val down = event.type == KeyEventType.KeyDown
        when (event.key) {
            Key.DirectionDown -> !down || focus.moveFocus(FocusDirection.Down)
            Key.DirectionUp -> !down || focus.moveFocus(FocusDirection.Up)
            Key.DirectionCenter -> {
                if (down) keyboard?.show()
                true
            }
            else -> false
        }
    }
    val options = KeyboardOptions(
        keyboardType = kind,
        autoCorrectEnabled = false,
        showKeyboardOnFocus = true,
        imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done,
    )
    val caption: @Composable () -> Unit = { Text(stringResource(label), style = ImmichTheme.typography.body) }
    if (onDone == null) {
        OutlinedTextField(
            state = state,
            modifier = input,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = ImmichTheme.typography.title,
            label = { caption() },
            shape = ImmichTheme.shapes.row,
            keyboardOptions = options,
            onKeyboardAction = { focus.moveFocus(FocusDirection.Down) },
        )
    } else {
        OutlinedSecureTextField(
            textObfuscationMode = TextObfuscationMode.Hidden,
            state = state,
            modifier = input,
            textStyle = ImmichTheme.typography.title,
            label = { caption() },
            shape = ImmichTheme.shapes.row,
            keyboardOptions = options,
            onKeyboardAction = { onDone() },
        )
    }
}
