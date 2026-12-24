package nl.giejay.android.tv.immich.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.SoftwareKeyboardController

/** Fire TV can open a full-screen keyboard. Moving the highlight must never start an input session. */
internal class LoginFocus {
    val signIn = FocusRequester()
    val other = FocusRequester()
    private val urlTarget = FocusRequester()
    private val emailTarget = FocusRequester()
    private val passwordTarget = FocusRequester()
    val server = LoginFieldFocus(urlTarget, FocusRequester.Cancel, emailTarget)
    val email = LoginFieldFocus(emailTarget, urlTarget, passwordTarget)
    val password = LoginFieldFocus(passwordTarget, emailTarget, signIn)

    fun button(target: FocusRequester) = Modifier.focusRequester(target).focusProperties {
        up = password.target
        if (target == signIn) right = other else left = signIn
    }
}

internal class LoginFieldFocus(
    val target: FocusRequester,
    private val above: FocusRequester,
    private val below: FocusRequester,
) {
    var editing by mutableStateOf(false)
        private set

    fun input(keyboard: SoftwareKeyboardController?) = Modifier
        .focusRequester(target)
        .focusProperties {
            up = above
            down = below
            previous = above
            next = below
        }
        .onFocusChanged { if (!it.hasFocus) editing = false }
        .onPreviewKeyEvent { event -> handleKey(event, keyboard) }

    fun advance(keyboard: SoftwareKeyboardController?) = move(below, keyboard)

    private fun move(destination: FocusRequester, keyboard: SoftwareKeyboardController?) {
        keyboard?.hide()
        if (destination != FocusRequester.Cancel) destination.requestFocus()
    }

    private fun handleKey(event: KeyEvent, keyboard: SoftwareKeyboardController?): Boolean = when (event.key) {
        Key.DirectionUp, Key.DirectionDown -> {
            if (event.type == KeyEventType.KeyDown) {
                move(if (event.key == Key.DirectionUp) above else below, keyboard)
            }
            true
        }
        Key.DirectionCenter -> {
            if (event.type == KeyEventType.KeyUp) {
                if (editing) keyboard?.show() else editing = true
            }
            true
        }
        // Leave Enter to an active editor for Next/Done. A key-up may reach the following field.
        Key.Enter, Key.NumPadEnter -> if (editing) {
            false
        } else {
            if (event.type == KeyEventType.KeyDown) editing = true
            true
        }
        else -> false
    }
}
