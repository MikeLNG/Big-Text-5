package app.bigtext5

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

enum class FontGroup(val title: String) {
    MONO("Monospace"),
    DISTINCT("Distinct characters"),
    EVERYDAY("Everyday"),
}

/** A bundled (or system) font. [regular]/[bold] are res/font ids; null bold = regular only. */
class FontDef(
    val id: String,
    val name: String,
    val group: FontGroup,
    val note: String,
    private val regular: Int? = null,
    private val bold: Int? = null,
    private val system: FontFamily? = null,
) {
    val hasBold get() = system != null || bold != null

    val family: FontFamily by lazy {
        system ?: FontFamily(
            listOfNotNull(
                regular?.let { Font(it, FontWeight.Normal) },
                bold?.let { Font(it, FontWeight.Bold) },
            )
        )
    }
}

object Fonts {
    val all: List<FontDef> = listOf(
        // Monospace: every character the same width; all keep 0/O and 1/I/l apart.
        FontDef("atkinson_mono", "Atkinson Hyperlegible Mono", FontGroup.MONO, "Low-vision design, slashed zero",
            R.font.atkinson_hyperlegible_mono_400, R.font.atkinson_hyperlegible_mono_700),
        FontDef("jetbrains_mono", "JetBrains Mono", FontGroup.MONO, "Tall letters, very clear shapes",
            R.font.jetbrains_mono_400, R.font.jetbrains_mono_700),
        FontDef("b612_mono", "B612 Mono", FontGroup.MONO, "Made for cockpit displays",
            R.font.b612_mono_400, R.font.b612_mono_700),
        FontDef("intel_one_mono", "Intel One Mono", FontGroup.MONO, "Designed with low-vision developers",
            R.font.intel_one_mono_400, R.font.intel_one_mono_700),
        FontDef("source_code_pro", "Source Code Pro", FontGroup.MONO, "Adobe, dotted zero",
            R.font.source_code_pro_400, R.font.source_code_pro_700),
        FontDef("ibm_plex_mono", "IBM Plex Mono", FontGroup.MONO, "Slab-style I and l",
            R.font.ibm_plex_mono_400, R.font.ibm_plex_mono_700),
        FontDef("fira_mono", "Fira Mono", FontGroup.MONO, "Clear and rounded",
            R.font.fira_mono_400, R.font.fira_mono_700),
        FontDef("fira_code", "Fira Code", FontGroup.MONO, "Fira Mono's coding sibling",
            R.font.fira_code_400, R.font.fira_code_700),
        FontDef("cascadia_mono", "Cascadia Mono", FontGroup.MONO, "Microsoft, friendly shapes",
            R.font.cascadia_mono_400, R.font.cascadia_mono_700),
        FontDef("red_hat_mono", "Red Hat Mono", FontGroup.MONO, "Clean and modern",
            R.font.red_hat_mono_400, R.font.red_hat_mono_700),
        FontDef("hack", "Hack", FontGroup.MONO, "Classic, very distinct",
            R.font.hack_400, R.font.hack_700),
        FontDef("dejavu_mono", "DejaVu Sans Mono", FontGroup.MONO, "Classic Linux font",
            R.font.dejavu_mono_400, R.font.dejavu_mono_700),
        FontDef("inconsolata", "Inconsolata", FontGroup.MONO, "Compact and light",
            R.font.inconsolata_400, R.font.inconsolata_700),
        FontDef("overpass_mono", "Overpass Mono", FontGroup.MONO, "Inspired by road signs",
            R.font.overpass_mono_400, R.font.overpass_mono_700),
        FontDef("monaspace_neon", "Monaspace Neon", FontGroup.MONO, "GitHub, neo-grotesque",
            R.font.monaspace_neon_400, R.font.monaspace_neon_700),
        FontDef("monaspace_argon", "Monaspace Argon", FontGroup.MONO, "GitHub, humanist",
            R.font.monaspace_argon_400, R.font.monaspace_argon_700),
        FontDef("monaspace_xenon", "Monaspace Xenon", FontGroup.MONO, "GitHub, slab serif",
            R.font.monaspace_xenon_400, R.font.monaspace_xenon_700),
        FontDef("monaspace_radon", "Monaspace Radon", FontGroup.MONO, "GitHub, handwriting",
            R.font.monaspace_radon_400, R.font.monaspace_radon_700),
        FontDef("monaspace_krypton", "Monaspace Krypton", FontGroup.MONO, "GitHub, mechanical",
            R.font.monaspace_krypton_400, R.font.monaspace_krypton_700),

        // Proportional fonts that still tell look-alike characters apart.
        FontDef("atkinson", "Atkinson Hyperlegible", FontGroup.DISTINCT, "Braille Institute, low-vision design",
            R.font.atkinson_hyperlegible_400, R.font.atkinson_hyperlegible_700),
        FontDef("andika", "Andika", FontGroup.DISTINCT, "SIL, made for early readers",
            R.font.andika_400, R.font.andika_700),
        FontDef("inclusive_sans", "Inclusive Sans", FontGroup.DISTINCT, "Modern accessibility font",
            R.font.inclusive_sans_400, R.font.inclusive_sans_700),
        FontDef("opendyslexic", "OpenDyslexic", FontGroup.DISTINCT, "Weighted letters for dyslexia",
            R.font.opendyslexic_400, R.font.opendyslexic_700),

        // Everyday fonts.
        FontDef("system", "System default", FontGroup.EVERYDAY, "Your phone's font", system = FontFamily.SansSerif),
        FontDef("system_serif", "System serif", FontGroup.EVERYDAY, "Your phone's serif font", system = FontFamily.Serif),
        FontDef("roboto_condensed", "Roboto Condensed", FontGroup.EVERYDAY, "Narrow, so long text goes bigger",
            R.font.roboto_condensed_400, R.font.roboto_condensed_700),
        FontDef("anton", "Anton", FontGroup.EVERYDAY, "Heavy display font for short words",
            R.font.anton_400),
    )

    val default: FontDef = all.first { it.id == "atkinson" }

    fun byId(id: String): FontDef = all.firstOrNull { it.id == id } ?: default
}
