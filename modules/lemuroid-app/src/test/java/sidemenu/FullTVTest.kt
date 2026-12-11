package sidemenu

import android.app.Activity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.room.Room
import androidx.work.Configuration
import androidx.work.WorkManager
import com.swordfish.lemuroid.app.shared.GameInteractor
import com.swordfish.lemuroid.app.tv.compose.TVActions
import com.swordfish.lemuroid.app.tv.compose.TVApp
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.savesync.SaveSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Executors

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi", application = android.app.Application::class)
class FullTVTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun step(label: String, ms: Long = 1500) {
        rule.mainClock.advanceTimeBy(ms)
        rule.waitForIdle()
        val focused = runCatching {
            rule.onAllNodes(androidx.compose.ui.test.isFocused()).fetchSemanticsNodes().map { it.config.toString().take(120) }
        }.getOrNull()
        println("STEP $label focused=$focused")
    }

    private fun key(k: Key, label: String) {
        rule.onRoot().performKeyInput { pressKey(k) }
        step(label)
    }

    @Test
    fun full() {
        val ctx = rule.activity.applicationContext
        WorkManager.initialize(ctx, Configuration.Builder().setExecutor(Executors.newSingleThreadExecutor()).build())
        val db = Room.inMemoryDatabaseBuilder(ctx, RetrogradeDatabase::class.java).allowMainThreadQueries().build()
        db.gameDao().insert(
            (1..8).map {
                Game(fileName = "g$it.gba", fileUri = "file:///g$it.gba", title = "Game $it", systemId = "gba",
                    developer = null, coverFrontUrl = null, lastIndexedAt = 0, lastPlayedAt = 1000L + it, isFavorite = it % 2 == 0)
            },
        )
        val unsafe = sun.misc.Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as sun.misc.Unsafe
        val interactor = unsafe.allocateInstance(GameInteractor::class.java) as GameInteractor
        val sync = object : SaveSyncManager() {
            override fun getProvider() = ""
            override fun getSettingsActivity(): Class<out Activity>? = null
            override fun isSupported() = false
            override fun isConfigured() = false
            override fun getLastSyncInfo() = ""
            override fun getConfigInfo() = ""
            override suspend fun sync(cores: Set<CoreID>) {}
            override fun computeSavesSpace() = ""
            override fun computeStatesSpace(core: CoreID) = ""
        }
        val actions = TVActions(ctx, interactor, { println("OPEN SETTINGS $it") }, {}, sync)
        rule.setContent { TVApp(db, actions, MutableStateFlow(false)) }
        step("start", 3000)
        key(Key.DirectionLeft, "left")
        key(Key.DirectionDown, "down1")
        key(Key.DirectionDown, "down2")
        key(Key.DirectionDown, "down3")
        key(Key.DirectionRight, "right-settings")
        key(Key.DirectionDown, "down-in-settings")
        key(Key.DirectionLeft, "left-from-settings")
        key(Key.DirectionUp, "up->search?")
        key(Key.DirectionUp, "up->systems?")
        key(Key.DirectionUp, "up->favorites?")
        key(Key.DirectionRight, "right-favorites")
        key(Key.DirectionLeft, "left-from-favorites")
        key(Key.DirectionDown, "down->systems?")
        key(Key.DirectionUp, "up->favorites?")
    }
}
