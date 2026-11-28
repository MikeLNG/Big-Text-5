package app.bigtext5

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Renders the main screens (also saved to app/build/screenshots for review). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h873dp-xxhdpi")
class UiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val outDir = File("build/screenshots").apply { mkdirs() }

    private fun save(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        FileOutputStream(File(outDir, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val noActions = object : MainActions {
        override fun showFullScreen(text: String, style: TextStyleSpec) {}
        override fun pin(text: String, style: TextStyleSpec) {}
        override fun unpin(slot: Int) {}
        override fun openSettings(fix: Pins.Fix) {}
        override fun readLicence(fontFile: String) = ""
    }

    @Test fun mainScreen() {
        Store.init(ApplicationProvider.getApplicationContext())
        Store.update {
            AppState(
                text = "Gate 12",
                style = TextStyleSpec("jetbrains_mono", fg = 0xFFFFE600.toInt(), bg = 0xFF000000.toInt()),
                presets = listOf(
                    Preset("a", "Night", TextStyleSpec("atkinson_mono")),
                    Preset("b", "Day", TextStyleSpec("andika", fg = 0xFF000000.toInt(), bg = 0xFFFFFFFF.toInt())),
                ),
                pins = listOf(PinnedNote(1, "Wi-Fi: hunter2", TextStyleSpec("hack"))),
            )
        }
        compose.setContent { AppTheme { MainScreen(noActions) } }
        compose.onNodeWithText("Big Text 5").assertExists()
        compose.onNodeWithContentDescription("Pin").assertIsEnabled()
        compose.onAllNodesWithText("Empty", useUnmergedTree = true).assertCountEquals(2)
        save("main")
    }

    @Test fun fontList() {
        compose.setContent { AppTheme { FontList("hack", setOf("andika", "b612_mono"), {}, {}) } }
        compose.onNodeWithText("★ Favourites").assertExists()
        save("fonts")
    }

    @Test @Config(qualifiers = "w873dp-h393dp-land-xxhdpi")
    fun fullScreen() {
        compose.setContent {
            AppTheme { FullScreen("Hello there, this is big text", TextStyleSpec("atkinson"), onClose = {}) }
        }
        save("fullscreen")
    }
}
