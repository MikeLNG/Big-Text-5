package app.bigtext5

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import org.json.JSONObject

/** Landscape, immersive, screen kept on. Tap to show Invert / Close; back also closes. */
class FullScreenActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_TEXT = "text"
        private const val EXTRA_STYLE = "style"

        fun intent(context: Context, text: String, style: TextStyleSpec): Intent =
            Intent(context, FullScreenActivity::class.java)
                .putExtra(EXTRA_TEXT, text)
                .putExtra(EXTRA_STYLE, Store.encodeStyle(style).toString())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // The text is already shown on the lock screen, so it can open there without unlocking.
        setShowWhenLocked(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        Pins.clearLaunchers(this)
        render()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        Pins.clearLaunchers(this)
        render()
    }

    private fun render() {
        val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
        val style = Store.decodeStyle(intent.getStringExtra(EXTRA_STYLE)?.let { runCatching { JSONObject(it) }.getOrNull() })
        setContent { AppTheme { FullScreen(text, style, onClose = ::finish) } }
    }
}

@androidx.compose.runtime.Composable
fun FullScreen(text: String, style: TextStyleSpec, onClose: () -> Unit) {
    var inverted by rememberSaveable { mutableStateOf(false) }
    var controls by remember { mutableStateOf(false) }
    var taps by remember { mutableIntStateOf(0) }
    LaunchedEffect(controls, taps) {
        if (controls) { delay(3000); controls = false }
    }
    val spec = if (inverted) style.inverted() else style
    Box(
        Modifier.fillMaxSize().clickable(
            interactionSource = remember { MutableInteractionSource() }, indication = null,
        ) { controls = !controls; taps++ },
    ) {
        AutoFitText(text.ifBlank { " " }, spec, Modifier.fillMaxSize(), padding = 24.dp)
        AnimatedVisibility(controls, Modifier.align(Alignment.BottomCenter).padding(24.dp), enter = fadeIn(), exit = fadeOut()) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = { inverted = !inverted; taps++ }) { Text("Invert colours") }
                FilledTonalButton(onClick = onClose) { Text("Close") }
            }
        }
    }
}
