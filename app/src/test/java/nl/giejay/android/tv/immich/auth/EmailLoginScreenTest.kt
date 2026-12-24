package nl.giejay.android.tv.immich.auth

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.awaitCancellation
import nl.giejay.android.tv.immich.ui.theme.ImmichTvTheme
import nl.giejay.android.tv.immich.ui.theme.ThemeRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class EmailLoginScreenTest {
    @get:Rule val compose = createComposeRule()

    private var keyboardSessions = 0
    private val submissions = mutableListOf<List<String>>()
    private var otherSelected = false

    @OptIn(ExperimentalComposeUiApi::class)
    private fun show(address: String = "") {
        lateinit var input: InputModeManager
        compose.setContent {
            input = LocalInputModeManager.current
            InterceptPlatformTextInput(interceptor = { _, _ ->
                keyboardSessions++
                awaitCancellation()
            }) {
                ImmichTvTheme(ThemeRegistry.resolve()) {
                    EmailLoginScreen(
                        state = LoginState(server = address, connected = false),
                        defaultHost = "",
                        signIn = { host, email, password -> submissions.add(listOf(host, email, password)) },
                        signOut = {},
                        back = {},
                        other = { otherSelected = true },
                    )
                }
            }
        }
        // Synthetic Compose key events bypass Android's switch from touch to remote focus.
        compose.runOnIdle { input.requestInputMode(InputMode.Keyboard) }
    }

    private fun field(name: String) = compose.onNodeWithTag("login_$name").assertIsDisplayed().assertIsFocused()

    private fun press(name: String, key: Key) = field(name).performKeyInput { pressKey(key) }

    @Test
    fun remoteReachesEveryControlWithoutStartingTheKeyboard() {
        show()
        press("Uri", Key.DirectionUp)
        press("Uri", Key.DirectionDown)
        press("Email", Key.DirectionDown)
        press("Password", Key.DirectionDown)
        press("submit", Key.DirectionRight)
        press("other", Key.DirectionUp)
        press("Password", Key.DirectionUp)
        press("Email", Key.DirectionUp)
        press("Uri", Key.DirectionDown)
        press("Email", Key.DirectionDown)
        press("Password", Key.DirectionDown)
        press("submit", Key.DirectionRight)
        press("other", Key.DirectionCenter)
        compose.runOnIdle {
            assertThat(otherSelected).isTrue()
            assertThat(submissions).isEmpty()
            assertThat(keyboardSessions).isEqualTo(0)
        }
    }

    @Test
    fun selectStartsEditingAndDownMovesPastFilledFieldsWithoutReopeningTheKeyboard() {
        show()
        press("Uri", Key.DirectionCenter)
        field("Uri").performTextInput("http://example.test")
        field("Uri").performImeAction()
        field("Email")
        compose.runOnIdle { assertThat(keyboardSessions).isEqualTo(1) }
        press("Email", Key.DirectionCenter)
        field("Email").performTextInput("tv@example.test")
        press("Email", Key.DirectionDown)
        press("Password", Key.DirectionCenter)
        field("Password").performTextInput("test password")
        press("Password", Key.DirectionUp)
        press("Email", Key.DirectionDown)
        press("Password", Key.DirectionDown)
        press("submit", Key.DirectionCenter)
        compose.runOnIdle {
            assertThat(keyboardSessions).isEqualTo(3)
            assertThat(submissions).containsExactly(listOf("http://example.test", "tv@example.test", "test password"))
        }
    }

    @Test
    fun savedServerStartsOnEmailAndNextThenDoneSubmitsOnce() {
        show("https://example.test")
        press("Email", Key.DirectionCenter)
        field("Email").performTextInput("viewer@example.test")
        field("Email").performImeAction()
        press("Password", Key.DirectionCenter)
        field("Password").performTextInput("secret")
        field("Password").performImeAction()
        compose.runOnIdle {
            assertThat(submissions).containsExactly(listOf("https://example.test", "viewer@example.test", "secret"))
        }
    }
}
