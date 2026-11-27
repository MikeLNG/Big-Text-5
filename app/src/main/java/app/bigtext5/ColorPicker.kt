package app.bigtext5

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

fun toHex(c: Int) = "#%06X".format(c and 0xFFFFFF)

/** Hue / saturation / brightness sliders plus a hex box (same picker as Screen Sleeper). */
@Composable
fun ColorPickerDialog(title: String, initial: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) } }
    var h by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1]) }
    var v by remember { mutableFloatStateOf(hsv[2]) }
    var hex by remember { mutableStateOf(toHex(initial)) }
    val color = android.graphics.Color.HSVToColor(floatArrayOf(h, sat, v))
    fun syncHex() { hex = toHex(android.graphics.Color.HSVToColor(floatArrayOf(h, sat, v))) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(color)))
                Spacer(Modifier.height(12.dp))
                Text("Hue", style = MaterialTheme.typography.labelLarge)
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(
                    Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) }.let {
                        it.dropLast(1) + Color.hsv(359.9f, 1f, 1f) }))
                )
                Slider(value = h, onValueChange = { h = it; syncHex() }, valueRange = 0f..359.9f)
                Text("Saturation", style = MaterialTheme.typography.labelLarge)
                Slider(value = sat, onValueChange = { sat = it; syncHex() })
                Text("Brightness", style = MaterialTheme.typography.labelLarge)
                Slider(value = v, onValueChange = { v = it; syncHex() })
                OutlinedTextField(
                    value = hex,
                    onValueChange = { t ->
                        hex = t.take(7)
                        val clean = hex.removePrefix("#")
                        if (clean.length == 6) clean.toLongOrNull(16)?.let { rgb ->
                            val out = FloatArray(3)
                            android.graphics.Color.colorToHSV((0xFF000000 or rgb).toInt(), out)
                            h = out[0]; sat = out[1]; v = out[2]
                        }
                    },
                    label = { Text("Hex") },
                    singleLine = true,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onPick(color) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
