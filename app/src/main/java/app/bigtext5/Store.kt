package app.bigtext5

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** How text looks: font, weight and colours (ARGB ints). */
data class TextStyleSpec(
    val fontId: String = Fonts.default.id,
    val bold: Boolean = true,
    val fg: Int = 0xFFFFFFFF.toInt(),
    val bg: Int = 0xFF000000.toInt(),
) {
    val font get() = Fonts.byId(fontId)
    fun inverted() = copy(fg = bg, bg = fg)
}

data class Preset(val id: String, val name: String, val style: TextStyleSpec)

/** A note pinned to the notification shade. [slot] is 1..MAX_PINS and doubles as the notification id. */
data class PinnedNote(val slot: Int, val text: String, val style: TextStyleSpec)

data class AppState(
    val text: String = "",
    val style: TextStyleSpec = TextStyleSpec(),
    val favourites: Set<String> = emptySet(),
    val presets: List<Preset> = emptyList(),
    val pins: List<PinnedNote> = emptyList(),
) {
    val canPin get() = pins.size < MAX_PINS

    companion object {
        const val MAX_PINS = 3
    }
}

fun newId(): String = UUID.randomUUID().toString()

/** Colour schemes offered as one-tap swatches (text on background). */
data class ColorScheme(val name: String, val fg: Int, val bg: Int)

object Schemes {
    private fun c(hex: Long) = hex.toInt()
    val all = listOf(
        ColorScheme("White on black", c(0xFFFFFFFF), c(0xFF000000)),
        ColorScheme("Black on white", c(0xFF000000), c(0xFFFFFFFF)),
        ColorScheme("Yellow on black", c(0xFFFFE600), c(0xFF000000)),
        ColorScheme("Black on yellow", c(0xFF000000), c(0xFFFFE600)),
        ColorScheme("Green on black", c(0xFF39FF6A), c(0xFF000000)),
        ColorScheme("Amber on black", c(0xFFFFB000), c(0xFF000000)),
        ColorScheme("Cyan on black", c(0xFF2EF2FF), c(0xFF000000)),
        ColorScheme("Red on black", c(0xFFFF3B30), c(0xFF000000)),
        ColorScheme("White on blue", c(0xFFFFFFFF), c(0xFF0B3D91)),
        ColorScheme("White on red", c(0xFFFFFFFF), c(0xFFC62828)),
        ColorScheme("White on green", c(0xFFFFFFFF), c(0xFF1B5E20)),
        ColorScheme("Black on pink", c(0xFF000000), c(0xFFFF8AD8)),
        ColorScheme("Navy on cream", c(0xFF14213D), c(0xFFFFF4DC)),
        ColorScheme("White on purple", c(0xFFFFFFFF), c(0xFF4A148C)),
    )
}

object Store {
    private const val KEY = "state"
    private lateinit var prefs: SharedPreferences
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> get() = _state
    val current: AppState get() = _state.value

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.getSharedPreferences("bigtext5", Context.MODE_PRIVATE)
        _state.value = prefs.getString(KEY, null)?.let { runCatching { decode(JSONObject(it)) }.getOrNull() } ?: AppState()
    }

    @Synchronized
    fun update(f: (AppState) -> AppState) {
        val next = f(_state.value)
        if (next == _state.value) return
        _state.value = next
        prefs.edit().putString(KEY, encode(next).toString()).apply()
    }

    // ---- JSON ----------------------------------------------------------------------------------

    internal fun encodeStyle(s: TextStyleSpec) = JSONObject()
        .put("font", s.fontId).put("bold", s.bold).put("fg", s.fg).put("bg", s.bg)

    internal fun decodeStyle(o: JSONObject?): TextStyleSpec {
        val d = TextStyleSpec()
        if (o == null) return d
        return TextStyleSpec(
            fontId = o.optString("font", d.fontId),
            bold = o.optBoolean("bold", d.bold),
            fg = o.optInt("fg", d.fg),
            bg = o.optInt("bg", d.bg),
        )
    }

    internal fun encode(s: AppState): JSONObject = JSONObject()
        .put("text", s.text)
        .put("style", encodeStyle(s.style))
        .put("favourites", JSONArray(s.favourites.toList()))
        .put("presets", JSONArray().apply {
            s.presets.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("style", encodeStyle(it.style))) }
        })
        .put("pins", JSONArray().apply {
            s.pins.forEach { put(JSONObject().put("slot", it.slot).put("text", it.text).put("style", encodeStyle(it.style))) }
        })

    internal fun decode(o: JSONObject): AppState {
        fun <T> arr(name: String, f: (JSONObject) -> T): List<T> =
            o.optJSONArray(name)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(f) } } ?: emptyList()
        val favs = o.optJSONArray("favourites")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet()
        return AppState(
            text = o.optString("text", ""),
            style = decodeStyle(o.optJSONObject("style")),
            favourites = favs,
            presets = arr("presets") { Preset(it.optString("id", newId()), it.optString("name", "Preset"), decodeStyle(it.optJSONObject("style"))) },
            pins = arr("pins") { PinnedNote(it.optInt("slot"), it.optString("text"), decodeStyle(it.optJSONObject("style"))) }
                .filter { it.slot in 1..AppState.MAX_PINS }
                .distinctBy { it.slot },
        )
    }
}
