package app.bigtext5

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

const val SAMPLE = "AaBbCc 0oO 1Il"

/** What the screen can ask the activity to do. */
interface MainActions {
    fun showFullScreen(text: String, style: TextStyleSpec)
    fun pin(text: String, style: TextStyleSpec)
    fun unpin(slot: Int)
    fun openSettings(fix: Pins.Fix)
    fun readLicence(fontFile: String): String
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    actions: MainActions,
    status: Pins.Problem? = null,
    pinMessage: String? = null,
    onDismissMessage: () -> Unit = {},
) {
    val s by Store.state.collectAsState()
    var fontPicker by remember { mutableStateOf(false) }
    var savePreset by remember { mutableStateOf(false) }
    var editPreset by remember { mutableStateOf<Preset?>(null) }
    var licences by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text("Big Text 5") }) }) { pad ->
        Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).imePadding()) {
            // ---- fixed: text box, the 3 pin slots, divider ----
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InputBox(
                    text = s.text,
                    canPin = s.canPin,
                    onText = { t -> Store.update { it.copy(text = t) } },
                    onPin = { actions.pin(s.text, s.style) },
                    onFullScreen = { actions.showFullScreen(s.text, s.style) },
                )
                PinSlots(
                    pins = s.pins,
                    onShow = { actions.showFullScreen(it.text, it.style) },
                    onRemove = { actions.unpin(it.slot) },
                    onLoad = { p -> Store.update { it.copy(text = p.text, style = p.style) } },
                )
            }
            HorizontalDivider()

            // ---- scrollable: everything else ----
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = pad.calculateBottomPadding() + 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (status != null) item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(status.message, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { actions.openSettings(status.fix) }) {
                                Text(when (status.fix) {
                                    Pins.Fix.APP -> "Open notification settings"
                                    Pins.Fix.CHANNEL -> "Open Pinned notes settings"
                                    Pins.Fix.DND -> "Open Do Not Disturb settings"
                                    Pins.Fix.FULL_SCREEN -> "Allow full screen notifications"
                                })
                            }
                        }
                    }
                }
                item {
                    // Landscape-shaped preview of what full screen will look like.
                    AutoFitText(
                        s.text.ifBlank { "Type something above" }, s.style,
                        Modifier.fillMaxWidth().aspectRatio(2f).clip(RoundedCornerShape(16.dp)), padding = 10.dp,
                    )
                }

                item { SectionTitle("Presets") }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(s.presets, key = { it.id }) { p ->
                            PresetCard(p.name, p.style, selected = p.style == s.style,
                                onClick = { Store.update { it.copy(style = p.style) } },
                                onLongClick = { editPreset = p })
                        }
                        item { SavePresetCard { savePreset = true } }
                    }
                    if (s.presets.isNotEmpty()) Text("Tap to use, long-press to rename or delete.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp))
                }

                item { SectionTitle("Font") }
                item {
                    Card(onClick = { fontPicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(s.style.font.name, style = MaterialTheme.typography.labelLarge)
                            Text(SAMPLE, style = s.style.toTextStyle().copy(
                                color = MaterialTheme.colorScheme.onSurface, fontSize = 30.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Start))
                            Text("Tap to change", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Bold")
                            if (!s.style.font.hasBold) Text("${s.style.font.name} only comes in one weight",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = s.style.bold, onCheckedChange = { b -> Store.update { it.copy(style = it.style.copy(bold = b)) } })
                    }
                }

                item { SectionTitle("Colours") }
                item { ColoursSection(s.style) }

                item {
                    HorizontalDivider()
                    TextButton(onClick = { licences = true }) { Text("Font licences") }
                }
            }
        }
    }

    if (fontPicker) FontPickerDialog(
        selected = s.style.fontId, favourites = s.favourites,
        onPick = { id -> Store.update { it.copy(style = it.style.copy(fontId = id)) }; fontPicker = false },
        onToggleFavourite = { id ->
            Store.update { it.copy(favourites = if (id in it.favourites) it.favourites - id else it.favourites + id) }
        },
        onDismiss = { fontPicker = false },
    )
    if (savePreset) NameDialog(
        title = "Save as preset", initial = "Preset ${s.presets.size + 1}", confirm = "Save",
        onDismiss = { savePreset = false },
        onConfirm = { name -> Store.update { it.copy(presets = it.presets + Preset(newId(), name, it.style)) }; savePreset = false },
    )
    editPreset?.let { p ->
        NameDialog(
            title = "Edit preset", initial = p.name, confirm = "Rename",
            onDismiss = { editPreset = null },
            onConfirm = { name -> Store.update { st -> st.copy(presets = st.presets.map { if (it.id == p.id) it.copy(name = name) else it }) }; editPreset = null },
            onDelete = { Store.update { st -> st.copy(presets = st.presets.filterNot { it.id == p.id }) }; editPreset = null },
        )
    }
    if (licences) LicencesDialog(actions, onDismiss = { licences = false })
    if (pinMessage != null) AlertDialog(
        onDismissRequest = onDismissMessage,
        title = { Text("Pin") },
        text = { Text(pinMessage) },
        confirmButton = { TextButton(onClick = onDismissMessage) { Text("OK") } },
        dismissButton = if (status != null) {
            { TextButton(onClick = { onDismissMessage(); actions.openSettings(status.fix) }) { Text("Open settings") } }
        } else null,
    )
}

@Composable
private fun SectionTitle(t: String) {
    Text(t, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp))
}

// ---- presets ---------------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetCard(name: String, style: TextStyleSpec, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(
        Modifier.width(128.dp).clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AutoFitText(
            "AaBbCc\n0oO 1Il", style,
            Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(14.dp))
                .border(if (selected) 3.dp else 1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(14.dp)),
            padding = 8.dp,
        )
        Text(name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp))
    }
}

@Composable
private fun SavePresetCard(onClick: () -> Unit) {
    Column(Modifier.width(128.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center) {
            Text("+", fontSize = 32.sp, color = MaterialTheme.colorScheme.primary)
        }
        Text("Save current", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp, bottom = 2.dp))
    }
}

@Composable
private fun NameDialog(
    title: String, initial: String, confirm: String,
    onDismiss: () -> Unit, onConfirm: (String) -> Unit, onDelete: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(name, { name = it.take(40) }, label = { Text("Name") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onConfirm(name.trim().ifEmpty { initial }) }) { Text(confirm) } },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

// ---- colours ---------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColoursSection(style: TextStyleSpec) {
    var editing by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Schemes.all.forEach { c ->
                val selected = style.fg == c.fg && style.bg == c.bg
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(Color(c.bg))
                        .border(if (selected) 3.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(12.dp))
                        .clickable { Store.update { it.copy(style = it.style.copy(fg = c.fg, bg = c.bg)) } },
                    contentAlignment = Alignment.Center,
                ) { Text("Aa", color = Color(c.fg), fontWeight = FontWeight.Bold, fontSize = 18.sp) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ColourButton("Text", style.fg, Modifier.weight(1f)) { editing = "Text colour" }
            ColourButton("Background", style.bg, Modifier.weight(1f)) { editing = "Background colour" }
            OutlinedButton(onClick = { Store.update { it.copy(style = it.style.inverted()) } }) { Text("⇄ Swap") }
        }
    }
    editing?.let { which ->
        val isText = which == "Text colour"
        ColorPickerDialog(which, if (isText) style.fg else style.bg, onDismiss = { editing = null }) { col ->
            Store.update { it.copy(style = if (isText) it.style.copy(fg = col) else it.style.copy(bg = col)) }
            editing = null
        }
    }
}

@Composable
private fun ColourButton(label: String, color: Int, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(horizontal = 10.dp)) {
        Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(Color(color))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)))
        Spacer(Modifier.width(8.dp))
        Text(label, maxLines = 1)
    }
}

// ---- input box and pin slots -------------------------------------------------------------

private val SmallRound = 36.dp

/** The text box, with small round Full screen and Pin buttons in its top-right corner. */
@Composable
private fun InputBox(text: String, canPin: Boolean, onText: (String) -> Unit, onPin: () -> Unit, onFullScreen: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = text,
            onValueChange = onText,
            placeholder = { Text("Type anything") },
            minLines = 3,
            maxLines = 3,
            // Keeps the text clear of the two buttons.
            trailingIcon = { Spacer(Modifier.width(SmallRound * 2 + 14.dp)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalIconButton(onClick = onFullScreen, enabled = text.isNotBlank(), modifier = Modifier.size(SmallRound)) {
                Icon(painterResource(R.drawable.ic_fullscreen), contentDescription = "Full screen", modifier = Modifier.size(20.dp))
            }
            FilledIconButton(onClick = onPin, enabled = text.isNotBlank() && canPin, modifier = Modifier.size(SmallRound)) {
                Icon(painterResource(R.drawable.ic_pin), contentDescription = "Pin", modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** The 3 pin slots side by side. Tap a pin to show it full screen; long-press for Remove / Load. */
@Composable
private fun PinSlots(pins: List<PinnedNote>, onShow: (PinnedNote) -> Unit, onRemove: (PinnedNote) -> Unit, onLoad: (PinnedNote) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..AppState.MAX_PINS).forEach { slot ->
            val p = pins.firstOrNull { it.slot == slot }
            Box(Modifier.weight(1f).height(56.dp)) {
                if (p == null) EmptySlot(Modifier.fillMaxSize())
                else PinSlot(p, Modifier.fillMaxSize(), onShow, onRemove, onLoad)
            }
        }
    }
}

@Composable
private fun EmptySlot(modifier: Modifier) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier.drawBehind {
            val r = 12.dp.toPx()
            drawRoundRect(
                color = outline, cornerRadius = CornerRadius(r, r),
                style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
            )
        },
        contentAlignment = Alignment.Center,
    ) {
        Text("Empty", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinSlot(p: PinnedNote, modifier: Modifier, onShow: (PinnedNote) -> Unit, onRemove: (PinnedNote) -> Unit, onLoad: (PinnedNote) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        AutoFitText(
            p.text, p.style,
            Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                .combinedClickable(onClick = { onShow(p) }, onLongClick = { menu = true }),
            padding = 4.dp,
        )
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Load into text box") }, onClick = { menu = false; onLoad(p) })
            DropdownMenuItem(text = { Text("Remove", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; onRemove(p) })
        }
    }
}

// ---- font picker -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontPickerDialog(
    selected: String, favourites: Set<String>,
    onPick: (String) -> Unit, onToggleFavourite: (String) -> Unit, onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column {
                TopAppBar(
                    title = { Text("Choose a font") },
                    actions = { TextButton(onClick = onDismiss) { Text("Done") } },
                )
                FontList(selected, favourites, onPick, onToggleFavourite)
            }
        }
    }
}

@Composable
fun FontList(selected: String, favourites: Set<String>, onPick: (String) -> Unit, onToggleFavourite: (String) -> Unit) {
    val favs = Fonts.all.filter { it.id in favourites }
    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
        if (favs.isNotEmpty()) {
            item { GroupHeader("★ Favourites") }
            items(favs, key = { "fav-" + it.id }) { FontRow(it, it.id == selected, true, onPick, onToggleFavourite) }
        }
        FontGroup.entries.forEach { g ->
            item { GroupHeader(g.title) }
            items(Fonts.all.filter { it.group == g }, key = { it.id }) {
                FontRow(it, it.id == selected, it.id in favourites, onPick, onToggleFavourite)
            }
        }
    }
}

@Composable
private fun GroupHeader(t: String) {
    Text(t, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp))
}

@Composable
private fun FontRow(f: FontDef, selected: Boolean, favourite: Boolean, onPick: (String) -> Unit, onToggleFavourite: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .clickable { onPick(f.id) }
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(f.name, style = MaterialTheme.typography.labelLarge)
            Text(SAMPLE, fontFamily = f.family, fontSize = 28.sp, maxLines = 1, overflow = TextOverflow.Clip)
            Text(f.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = { onToggleFavourite(f.id) }) {
            Text(if (favourite) "★" else "☆", fontSize = 24.sp,
                color = if (favourite) Color(0xFFF5B400) else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---- licences --------------------------------------------------------------------------------

@Composable
private fun LicencesDialog(actions: MainActions, onDismiss: () -> Unit) {
    var open by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(open?.removeSuffix(".txt") ?: "Font licences") },
        text = {
            LazyColumn(Modifier.height(420.dp)) {
                val file = open
                if (file == null) {
                    item {
                        Text("All fonts are free to bundle. Most use the SIL Open Font License; DejaVu uses the Bitstream Vera licence and Hack uses MIT plus Bitstream Vera. Tap one to read it.",
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    items(LICENCE_FILES) { f ->
                        Text(f.removeSuffix(".txt"), modifier = Modifier.fillMaxWidth().clickable { open = f }.padding(vertical = 10.dp))
                    }
                } else item {
                    Text(actions.readLicence(file), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (open != null) open = null else onDismiss() }) { Text(if (open != null) "Back" else "Close") }
        },
    )
}

val LICENCE_FILES = listOf(
    "andika.txt", "anton.txt", "atkinson-hyperlegible.txt", "atkinson-hyperlegible-mono.txt", "b612-mono.txt",
    "cascadia-mono.txt", "dejavu-mono.txt", "fira-code.txt", "fira-mono.txt", "hack.txt", "ibm-plex-mono.txt",
    "inclusive-sans.txt", "inconsolata.txt", "intel-one-mono.txt", "jetbrains-mono.txt", "monaspace-argon.txt",
    "monaspace-krypton.txt", "monaspace-neon.txt", "monaspace-radon.txt", "monaspace-xenon.txt", "opendyslexic.txt",
    "overpass-mono.txt", "red-hat-mono.txt", "roboto-condensed.txt", "source-code-pro.txt",
)
