package sidemenu

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.AppTheme
import com.swordfish.lemuroid.app.tv.compose.SideMenu
import com.swordfish.lemuroid.app.tv.compose.TVSection
import com.swordfish.lemuroid.app.tv.compose.TVTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi", application = android.app.Application::class)
class SideMenuTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test
    fun downSwitches() {
        var section by mutableStateOf(TVSection.HOME)
        val log = mutableListOf<String>()
        rule.setContent {
            AppTheme(darkTheme = true) {
                TVTheme {
                    SideMenu(selected = section, onSelected = { item, clicked ->
                        log += "select $item clicked=$clicked"
                        section = item
                    }) {
                        val fr = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(500)
                            fr.requestFocus()
                        }
                        Box(
                            Modifier.fillMaxSize().padding(start = 120.dp),
                        ) {
                            androidx.compose.foundation.layout.Column {
                                Box(Modifier.size(100.dp).focusRequester(fr).focusable())
                                Box(Modifier.size(100.dp).focusable())
                            }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        rule.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        println("LOG0 $log section=$section")
        rule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        println("LOG1 $log section=$section")
        rule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        println("LOG2 $log section=$section")
        assertEquals(TVSection.SYSTEMS, section)
    }
}
