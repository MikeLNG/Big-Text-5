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
    const val CHANNEL_ID = "pinned"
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

    sealed interface PinResult {
        data object Ok : PinResult
        data object Blank : PinResult
        data object Full : PinResult
        /** Saved in the app, but the phone isn't showing the notification. */
        data class NotShown(val reason: String) : PinResult
    }

    /** Pins [text] in the first free slot and checks the phone is actually showing it. */
    fun pin(context: Context, text: String, style: TextStyleSpec): PinResult {
        if (text.isBlank()) return PinResult.Blank
        var added: PinnedNote? = null
        Store.update { s ->
            val slot = (1..AppState.MAX_PINS).firstOrNull { n -> s.pins.none { it.slot == n } } ?: return@update s
            added = PinnedNote(slot, text, style)
            s.copy(pins = s.pins + added!!)
        }
        val note = added ?: return PinResult.Full
        val error = runCatching { post(context, note) }.getOrElse { "${it.javaClass.simpleName}: ${it.message}" }
        return when {
            error != null -> PinResult.NotShown(error)
            !isShowing(context, note.slot) -> PinResult.NotShown(problem(context) ?: "Android accepted the notification but isn't showing it.")
            else -> PinResult.Ok
        }
    }

    fun isShowing(context: Context, slot: Int): Boolean =
        runCatching { nm(context).activeNotifications.any { it.id == slot } }.getOrDefault(false)

    /**
     * Why pinned notes wouldn't show, in plain words, or null if everything looks fine.
     * [Problem.fix] says which settings screen fixes it.
     */
    enum class Fix { APP, CHANNEL, DND, FULL_SCREEN }
    data class Problem(val message: String, val fix: Fix)

    fun diagnose(context: Context): Problem? {
        val nm = nm(context)
        if (context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            return Problem("Notifications aren't allowed for Big Text 5, so pins can't show.", Fix.APP)
        if (!nm.areNotificationsEnabled())
            return Problem("Notifications are turned off for Big Text 5, so pins can't show.", Fix.APP)
        ensureChannel(context)
        val ch = nm.getNotificationChannel(CHANNEL_ID)
        return when {
            ch == null -> Problem("The Pinned notes category is missing.", Fix.APP)
            ch.importance == NotificationManager.IMPORTANCE_NONE ->
                Problem("The Pinned notes category is turned off, so pins can't show.", Fix.CHANNEL)
            ch.importance == NotificationManager.IMPORTANCE_MIN ->
                Problem("Pinned notes are set to minimised, so they're hidden from the status bar and lock screen.", Fix.CHANNEL)
            ch.lockscreenVisibility == Notification.VISIBILITY_SECRET ->
                Problem("Pinned notes are hidden on the lock screen.", Fix.CHANNEL)
            // Do Not Disturb or a Mode can hide notifications even though Android reports them as posted.
            nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN && !ch.canBypassDnd() ->
                Problem("Do Not Disturb (or a Mode) is on and may be hiding your pins. Turn it off, or allow Big Text 5 as an exception.", Fix.DND)
            !canOpenOverLockScreen(context) ->
                Problem("To open full screen from the lock screen, allow Big Text 5 to show full screen notifications.", Fix.FULL_SCREEN)
            else -> null
        }
    }

    private fun problem(context: Context) = diagnose(context)?.message

    fun unpin(context: Context, slot: Int) {
        nm(context).cancel(slot)
        Store.update { s -> s.copy(pins = s.pins.filterNot { it.slot == slot }) }
    }

    /** Re-posts every pinned note (after a reboot or app update). */
    fun restoreAll(context: Context) {
        Store.current.pins.forEach { runCatching { post(context, it) } }
    }

    // ---- opening full screen over the lock screen ------------------------------------------------

    private const val LAUNCH_CHANNEL_ID = "launch"
    const val ACTION_LAUNCH = "app.bigtext5.LAUNCH"
    private const val LAUNCH_ID_BASE = 100

    // Explicit components: the receivers have no intent filters, so an action alone never reaches them.
    internal fun launchIntent(context: Context) = Intent(context, LaunchReceiver::class.java).setAction(ACTION_LAUNCH)
    internal fun dismissIntent(context: Context) = Intent(context, PinDismissedReceiver::class.java).setAction(ACTION_DISMISSED)

    private fun launchViaReceiver(context: Context, slot: Int) = PendingIntent.getBroadcast(
        context, 10 + slot,
        launchIntent(context).putExtra(EXTRA_SLOT, slot),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /**
     * Opens [note] full screen from a notification button. Apps can't start a screen straight from a
     * notification broadcast, so this posts a short-lived "full-screen intent" notification: on the
     * lock screen Android launches it immediately (like an alarm); when unlocked it shows as a
     * pop-up you tap.
     */
    fun launchFullScreen(context: Context, note: PinnedNote) {
        val nm = nm(context)
        nm.createNotificationChannel(
            NotificationChannel(LAUNCH_CHANNEL_ID, "Opening full screen", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Briefly used to open a pinned note full screen over the lock screen."
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
        val open = PendingIntent.getActivity(
            context, 20 + note.slot,
            FullScreenActivity.intent(context, note.text, note.style),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = Notification.Builder(context, LAUNCH_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Tap to show full screen")
            .setContentText(note.text.lineSequence().first().take(80))
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .setAutoCancel(true)
            .setTimeoutAfter(15_000)
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .build()
        runCatching { nm.notify(LAUNCH_ID_BASE + note.slot, n) }
    }

    /** Clears any launcher notifications once full screen is open. */
    fun clearLaunchers(context: Context) {
        (1..AppState.MAX_PINS).forEach { nm(context).cancel(LAUNCH_ID_BASE + it) }
    }

    fun canOpenOverLockScreen(context: Context): Boolean =
        runCatching { nm(context).canUseFullScreenIntent() }.getOrDefault(true)

    /** Posts [note]; returns an error message if Android refused it. */
    private fun post(context: Context, note: PinnedNote): String? {
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, note.slot,
            FullScreenActivity.intent(context, note.text, note.style),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val dismissed = PendingIntent.getBroadcast(
            context, note.slot,
            dismissIntent(context).putExtra(EXTRA_SLOT, note.slot),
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
            // Notification buttons that open a screen always ask for an unlock first, so this one
            // sends a broadcast instead; LaunchReceiver then opens full screen the way alarm apps do.
            .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?, "Full screen", launchViaReceiver(context, note.slot))
                .setAuthenticationRequired(false)
                .build())
            .addExtras(android.os.Bundle().apply {
                putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
                putString(EXTRA_SHORT_CRITICAL_TEXT, firstLine.take(10))
            })
            .build()
        return runCatching { nm(context).notify(note.slot, n) }.exceptionOrNull()?.let { "${it.javaClass.simpleName}: ${it.message}" }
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

/** The pin's Full screen button. */
class LaunchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Pins.ACTION_LAUNCH) return
        Store.init(context)
        val slot = intent.getIntExtra(Pins.EXTRA_SLOT, -1)
        Store.current.pins.firstOrNull { it.slot == slot }?.let { Pins.launchFullScreen(context, it) }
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
