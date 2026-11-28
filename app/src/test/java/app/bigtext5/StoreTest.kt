package app.bigtext5

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StoreTest {

    @Test fun jsonRoundTrip() {
        val style = TextStyleSpec("hack", bold = false, fg = 0xFFFFE600.toInt(), bg = 0xFF000000.toInt())
        val s = AppState(
            text = "Gate 12\nSeat 3A",
            style = style,
            favourites = setOf("hack", "andika"),
            presets = listOf(Preset("p1", "Airport", style)),
            pins = listOf(PinnedNote(2, "Hello", TextStyleSpec())),
        )
        assertEquals(s, Store.decode(Store.encode(s)))
    }

    @Test fun unknownFontFallsBack() {
        assertEquals(Fonts.default, TextStyleSpec(fontId = "nope").font)
    }

    @Test fun fontIdsAreUnique() {
        assertEquals(Fonts.all.size, Fonts.all.map { it.id }.toSet().size)
    }

    @Test fun pinsStopAtThreeAndPostNotifications() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        org.robolectric.Shadows.shadowOf(ctx as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val nm = ctx.getSystemService(android.app.NotificationManager::class.java)
        Store.init(ctx)
        Store.update { AppState() }
        assertEquals(null, Pins.diagnose(ctx))

        repeat(3) { assertEquals(Pins.PinResult.Ok, Pins.pin(ctx, "note $it", TextStyleSpec())) }
        assertEquals(Pins.PinResult.Full, Pins.pin(ctx, "fourth", TextStyleSpec()))
        assertEquals(listOf(1, 2, 3), Store.current.pins.map { it.slot })
        assertEquals(setOf(1, 2, 3), nm.activeNotifications.map { it.id }.toSet())
        val n = nm.activeNotifications.first { it.id == 1 }.notification
        assertTrue("pins must be ongoing", n.flags and android.app.Notification.FLAG_ONGOING_EVENT != 0)
        assertEquals(android.app.Notification.VISIBILITY_PUBLIC, n.visibility)

        Pins.unpin(ctx, 2)
        assertEquals(setOf(1, 3), nm.activeNotifications.map { it.id }.toSet())
        assertEquals(Pins.PinResult.Ok, Pins.pin(ctx, "again", TextStyleSpec()))
        assertEquals(setOf(1, 2, 3), Store.current.pins.map { it.slot }.toSet())
        assertEquals(Pins.PinResult.Blank, Pins.pin(ctx, "   ", TextStyleSpec()))
    }

    @Test fun diagnoseSpotsMissingPermission() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        org.robolectric.Shadows.shadowOf(ctx as android.app.Application).denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val p = Pins.diagnose(ctx)
        assertTrue(p != null && !p.fixInChannel)
    }
}
