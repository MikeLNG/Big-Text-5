package app.bigtext5

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

fun TextStyleSpec.toTextStyle(): TextStyle = TextStyle(
    fontFamily = font.family,
    fontWeight = if (bold && font.hasBold) FontWeight.Bold else FontWeight.Normal,
    color = Color(fg),
    textAlign = TextAlign.Center,
    lineHeight = 1.1.em,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
)

/**
 * The largest font size at which [text] fits in [maxWidth] × [maxHeight] px, wrapping only between
 * words (a single word is never split across lines).
 */
fun fitFontSize(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    maxWidth: Int,
    maxHeight: Int,
    density: Density,
): TextUnit {
    if (text.isBlank() || maxWidth <= 0 || maxHeight <= 0) return 12.sp
    fun sp(px: Float) = with(density) { px.toSp() }
    val probePx = 100f

    // Text width scales linearly with size, so the widest word at 100px caps the size.
    val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val widestWord = words.maxOf {
        measurer.measure(it, style.copy(fontSize = sp(probePx)), softWrap = false, maxLines = 1).size.width
    }.coerceAtLeast(1)
    var hi = probePx * maxWidth / widestWord * 0.98f
    hi = hi.coerceAtMost(maxHeight.toFloat() * 1.2f)
    var lo = 4f
    if (fits(measurer, text, style.copy(fontSize = sp(hi)), maxWidth, maxHeight)) return sp(hi)
    repeat(18) {
        val mid = (lo + hi) / 2
        if (fits(measurer, text, style.copy(fontSize = sp(mid)), maxWidth, maxHeight)) lo = mid else hi = mid
    }
    return sp(lo)
}

private fun fits(measurer: TextMeasurer, text: String, style: TextStyle, maxWidth: Int, maxHeight: Int): Boolean {
    val r = measurer.measure(text, style, constraints = Constraints(maxWidth = maxWidth))
    return r.size.height <= maxHeight && !r.didOverflowWidth
}

/** [text] drawn as large as fits, centred, on the style's background. */
@Composable
fun AutoFitText(text: String, spec: TextStyleSpec, modifier: Modifier = Modifier, padding: Dp = 16.dp) {
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val density = LocalDensity.current
    val style = remember(spec) { spec.toTextStyle() }
    BoxWithConstraints(modifier.background(Color(spec.bg)).padding(padding), contentAlignment = Alignment.Center) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val size = remember(text, style, w, h, density) { fitFontSize(measurer, text, style, w, h, density) }
        Box(contentAlignment = Alignment.Center) {
            Text(text, style = style.copy(fontSize = size))
        }
    }
}
