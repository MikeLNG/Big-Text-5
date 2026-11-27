package app.bigtext5

import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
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
    @get:Rule val compose = createComposeRule()
    private val outDir = File("build/screenshots").apply { mkdirs() }

    private fun save(name: String) {
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        FileOutputStream(File(outDir, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val noActions = object : MainActions {
        override fun showFullScreen(text: String, style: TextStyleSpec) {}
        override fun pin(text: String, style: TextStyleSpec) {}
        override fun unpin(slot: Int) {}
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
        compose.onNodeWithText("Pin (1/3)").assertExists()
        save("main")
    }

    @Test fun fontList() {
        compose.setContent { AppTheme { FontList("hack", setOf("andika", "b612_mono"), {}, {}) } }
        compose.onNodeWithText("★ Favourites").assertExists()
        save("fonts")
    }

    @Test @Config(qualifiers = "w873dp-h393dp-xxhdpi-land")
    fun fullScreen() {
        compose.setContent {
            AppTheme { FullScreen("Hello there, this is big text", TextStyleSpec("atkinson"), onClose = {}) }
        }
        save("fullscreen")
    }
}
