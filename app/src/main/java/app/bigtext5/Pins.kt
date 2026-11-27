package app.bigtext5

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Pinned notes are ongoing notifications: they can't be swiped away while the phone is locked,
 * can be swiped away once unlocked (Android 14+ rule), and are removed from the app's list either way.
 */
object Pins {
    private const val CHANNEL_ID = "pinned"
    const val ACTION_DISMISSED = "app.bigtext5.PIN_DISMISSED"
    const val EXTRA_SLOT = "slot"

    // Android 16 "Live Update" extras, set by key so this builds on any SDK.
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"
    private const val EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText"

    private fun nm(context: Context) = context.getSystemService(NotificationManager::class.java)

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "Pinned notes", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Notes you pinned. They stay until you remove them."
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm(context).createNotificationChannel(channel)
    }

    /** Pins [text] in the first free slot. Returns false if all slots are taken or the text is blank. */
    fun pin(context: Context, text: String, style: TextStyleSpec): Boolean {
        if (text.isBlank()) return false
        var added: PinnedNote? = null
        Store.update { s ->
            val slot = (1..AppState.MAX_PINS).firstOrNull { n -> s.pins.none { it.slot == n } } ?: return@update s
            added = PinnedNote(slot, text, style)
            s.copy(pins = s.pins + added!!)
        }
        added?.let { post(context, it) }
        return added != null
    }

    fun unpin(context: Context, slot: Int) {
        nm(context).cancel(slot)
        Store.update { s -> s.copy(pins = s.pins.filterNot { it.slot == slot }) }
    }

    /** Re-posts every pinned note (after a reboot or app update). */
    fun restoreAll(context: Context) {
        Store.current.pins.forEach { post(context, it) }
    }

    private fun post(context: Context, note: PinnedNote) {
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, note.slot,
            FullScreenActivity.intent(context, note.text, note.style),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val dismissed = PendingIntent.getBroadcast(
            context, note.slot,
            Intent(ACTION_DISMISSED).setPackage(context.packageName).putExtra(EXTRA_SLOT, note.slot),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val firstLine = note.text.lineSequence().first().trim()
        val n = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(firstLine.take(80))
            .setContentText(note.text.take(200))
            .setStyle(Notification.BigTextStyle().bigText(note.text))
            .setContentIntent(open)
            .setDeleteIntent(dismissed)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setSortKey("pin${note.slot}")
            .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?, "Full screen", open).build())
            .addExtras(android.os.Bundle().apply {
                putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
                putString(EXTRA_SHORT_CRITICAL_TEXT, firstLine.take(10))
            })
            .build()
        runCatching { nm(context).notify(note.slot, n) }
    }
}

/** Removes a note from the list when its notification is swiped away. */
class PinDismissedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Pins.ACTION_DISMISSED) return
        Store.init(context)
        val slot = intent.getIntExtra(Pins.EXTRA_SLOT, -1)
        Store.update { s -> s.copy(pins = s.pins.filterNot { it.slot == slot }) }
    }
}

/** Brings pinned notes back after a reboot or an app update. */
class RestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                Store.init(context)
                Pins.restoreAll(context)
            }
        }
    }
}
