package app.bigtext5

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test fun pinsStopAtThree() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        Store.init(ctx)
        Store.update { AppState() }
        repeat(3) { assertTrue(Pins.pin(ctx, "note $it", TextStyleSpec())) }
        assertFalse(Pins.pin(ctx, "fourth", TextStyleSpec()))
        assertEquals(listOf(1, 2, 3), Store.current.pins.map { it.slot })
        Pins.unpin(ctx, 2)
        assertTrue(Pins.pin(ctx, "again", TextStyleSpec()))
        assertEquals(setOf(1, 2, 3), Store.current.pins.map { it.slot }.toSet())
        assertFalse(Pins.pin(ctx, "   ", TextStyleSpec()))
    }
}
