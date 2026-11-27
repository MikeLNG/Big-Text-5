package app.bigtext5

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity(), MainActions {

    // A pin waiting on the notification permission prompt.
    private var pendingPin: Pair<String, TextStyleSpec>? = null

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val p = pendingPin; pendingPin = null
            if (granted && p != null) doPin(p.first, p.second)
            else if (!granted) Toast.makeText(this, "Pins need notifications turned on", Toast.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { AppTheme { MainScreen(this) } }
    }

    override fun onResume() {
        super.onResume()
        // Re-post in case a pin was lost (e.g. notifications were briefly blocked).
        if (hasNotificationPermission()) Pins.restoreAll(this)
    }

    override fun showFullScreen(text: String, style: TextStyleSpec) {
        startActivity(FullScreenActivity.intent(this, text, style))
    }

    override fun pin(text: String, style: TextStyleSpec) {
        if (hasNotificationPermission()) doPin(text, style)
        else {
            pendingPin = text to style
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun doPin(text: String, style: TextStyleSpec) {
        if (!Pins.pin(this, text, style)) Toast.makeText(this, "All pins are in use", Toast.LENGTH_SHORT).show()
    }

    override fun unpin(slot: Int) = Pins.unpin(this, slot)

    override fun readLicence(fontFile: String): String =
        runCatching { assets.open("licenses/$fontFile").bufferedReader().use { it.readText() } }.getOrDefault("Not found")

    private fun hasNotificationPermission() =
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}
