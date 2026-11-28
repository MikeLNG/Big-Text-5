package app.bigtext5

import android.Manifest
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity(), MainActions {

    // A pin waiting on the notification permission prompt.
    private var pendingPin: Pair<String, TextStyleSpec>? = null

    /** Why pins can't show right now (shown as a warning card), refreshed on resume and after pinning. */
    private var status by mutableStateOf<Pins.Problem?>(null)
    /** Result of the last pin attempt when it went wrong (shown as a dialog). */
    private var pinMessage by mutableStateOf<String?>(null)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val p = pendingPin; pendingPin = null
            refreshStatus()
            if (granted && p != null) doPin(p.first, p.second)
            else if (!granted) pinMessage = "Pins need notifications. Allow them in Settings to pin notes."
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                MainScreen(this, status = status, pinMessage = pinMessage, onDismissMessage = { pinMessage = null })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        // Re-post in case a pin was lost (e.g. notifications were briefly blocked).
        if (status == null) Pins.restoreAll(this)
    }

    private fun refreshStatus() { status = Pins.diagnose(this) }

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
        when (val r = Pins.pin(this, text, style)) {
            Pins.PinResult.Ok -> {}
            Pins.PinResult.Blank -> pinMessage = "Type something to pin first."
            Pins.PinResult.Full -> pinMessage = "All ${AppState.MAX_PINS} pins are in use. Remove one to pin another."
            is Pins.PinResult.NotShown -> pinMessage =
                "Pinned in the app, but your phone isn't showing the notification.\n\n${r.reason}"
        }
        refreshStatus()
    }

    override fun unpin(slot: Int) = Pins.unpin(this, slot)

    override fun openSettings(fix: Pins.Fix) {
        val app = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        val tries = when (fix) {
            Pins.Fix.APP -> listOf(app)
            Pins.Fix.CHANNEL -> listOf(
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, Pins.CHANNEL_ID),
                app,
            )
            // The main Do Not Disturb / Modes page isn't a public constant; fall back to the priority page.
            Pins.Fix.FULL_SCREEN -> listOf(
                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, android.net.Uri.fromParts("package", packageName, null)),
                app,
            )
            Pins.Fix.DND -> listOf(Intent("android.settings.ZEN_MODE_SETTINGS"), Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS), app)
        }
        tries.firstOrNull { runCatching { startActivity(it) }.isSuccess }
    }

    // Do Not Disturb can be toggled from quick settings while the app is open, without a resume.
    private val dndReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refreshStatus()
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(dndReceiver, IntentFilter(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED), RECEIVER_NOT_EXPORTED)
    }

    override fun onStop() {
        unregisterReceiver(dndReceiver)
        super.onStop()
    }

    override fun readLicence(fontFile: String): String =
        runCatching { assets.open("licenses/$fontFile").bufferedReader().use { it.readText() } }.getOrDefault("Not found")

    private fun hasNotificationPermission() =
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}
