package com.carnet.app.ui

import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.carnet.app.data.Photos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.carnet.app.data.AppData
import com.carnet.app.data.Axle
import com.carnet.app.data.Catalog
import com.carnet.app.data.Entry
import com.carnet.app.data.EntryType
import com.carnet.app.data.PaperKind
import com.carnet.app.data.TyreAction
import com.carnet.app.logic.Engine
import com.carnet.app.logic.Fmt
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

val SheetBg = Color(0xFF0C0D10)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = SheetBg,
        contentColor = C.text,
        scrimColor = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = C.text3, width = 36.dp, height = 5.dp) },
    ) {
        Column(Modifier.fillMaxWidth().imePadding()) { content(close) }
    }
}

@Composable
fun SheetBar(title: String, onCancel: () -> Unit, saveLabel: String?, saveEnabled: Boolean = true, onSave: () -> Unit = {}) {
    Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp)) {
        Box(Modifier.align(Alignment.CenterStart)) { TextAction(tr("Cancel", "Annuler"), onClick = onCancel) }
        Text(title, style = T.headline, modifier = Modifier.align(Alignment.Center))
        if (saveLabel != null) Box(Modifier.align(Alignment.CenterEnd)) {
            TextAction(saveLabel, style = T.headline, enabled = saveEnabled, onClick = onSave)
        }
    }
}

@Composable
fun ColumnScope.SheetBody(content: @Composable ColumnScope.() -> Unit) {
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + bottom),
        content = content,
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit, confirmColor: androidx.compose.ui.graphics.Color = C.red) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.surface2,
        title = { Text(title, style = T.headline) },
        text = { Text(text, style = T.callout.copy(color = C.text2)) },
        confirmButton = { TextAction(confirm, color = confirmColor, style = T.headline, onClick = onConfirm) },
        dismissButton = { TextAction(tr("Cancel", "Annuler"), onClick = onDismiss) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePick(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val st = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    val colors = DatePickerDefaults.colors(
        containerColor = C.surface2, selectedDayContainerColor = C.blue, todayDateBorderColor = C.blueText,
        todayContentColor = C.blueText, selectedYearContainerColor = C.blue,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextAction("OK", style = T.headline) {
                st.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onDismiss()
            }
        },
        dismissButton = { TextAction(tr("Cancel", "Annuler"), onClick = onDismiss) },
        colors = colors,
    ) { DatePicker(st, colors = colors) }
}

@Composable
fun DateRow(label: String, date: LocalDate?, onClick: () -> Unit, divider: Boolean = true) {
    ListRow(label, trailing = date?.let { Fmt.date(it) } ?: tr("Choose", "Choisir"), trailingColor = C.blueText, divider = divider, onClick = onClick)
}

@Composable
fun TypePickerSheet(onDismiss: () -> Unit, onPick: (EntryType) -> Unit) {
    val lang = LocalLang.current
    AppSheet(onDismiss) { close ->
        SheetBar(tr("New entry", "Nouvelle entrée"), close, null)
        SheetBody {
            Card {
                val types = listOf(EntryType.FUEL, EntryType.OIL, EntryType.SERVICE, EntryType.TYRES, EntryType.PAPER)
                val subs = mapOf(
                    EntryType.FUEL to tr("Litres, price, full or partial", "Litres, prix, plein ou partiel"),
                    EntryType.OIL to tr("Oil, filters, spec", "Huile, filtres, norme"),
                    EntryType.SERVICE to tr("Any maintenance or repair", "Tout entretien ou réparation"),
                    EntryType.TYRES to tr("New tyres, rotation, alignment, tread", "Pneus neufs, croisement, parallélisme, usure"),
                    EntryType.PAPER to tr("Insurance, visite technique, vignette", "Assurance, visite technique, vignette"),
                )
                types.forEachIndexed { i, t ->
                    ListRow(Labels.typeName(t, lang), subs[t], Labels.typeIcon(t), Labels.typeColor(t), chevron = true, divider = i < types.lastIndex) { onPick(t) }
                }
            }
        }
    }
}

@Composable
fun EntryFormSheet(sh: Sheet.Form, data: AppData, today: LocalDate, actions: Actions, onDismiss: () -> Unit) {
    AppSheet(onDismiss) { close -> EntryForm(sh, data, today, actions, close) }
}

private fun numText(v: Double?): String = v?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.EntryForm(sh: Sheet.Form, data: AppData, today: LocalDate, actions: Actions, close: () -> Unit) {
    val lang = LocalLang.current
    val view = LocalView.current
    val ex = sh.existing
    val type = sh.type

    var date by remember { mutableStateOf(ex?.let { Engine.date(it.date) } ?: today) }
    var km by remember { mutableStateOf(ex?.km?.toString() ?: "") }
    var cost by remember { mutableStateOf(numText(ex?.cost)) }
    var litres by remember { mutableStateOf(numText(ex?.litres)) }
    var full by remember { mutableStateOf(ex?.fullTank ?: true) }
    var oilBrand by remember { mutableStateOf(ex?.oilBrand ?: "") }
    var oilSpec by remember { mutableStateOf(ex?.oilSpec?.ifBlank { null } ?: "BMW LL-04") }
    var oilVisc by remember { mutableStateOf(ex?.oilViscosity?.ifBlank { null } ?: "5W-30") }
    var oilLitres by remember { mutableStateOf(ex?.oilLitres?.let(::numText) ?: if (ex == null) "5.2" else "") }
    var filterBrand by remember { mutableStateOf(ex?.filterBrand ?: "") }
    var items by remember { mutableStateOf((ex?.itemsDone ?: sh.itemIds).filter { it != "oil" }.toSet()) }
    var title by remember { mutableStateOf(ex?.title ?: "") }
    var garage by remember { mutableStateOf(ex?.garage ?: "") }
    var notes by remember { mutableStateOf(ex?.notes ?: "") }
    var tAction by remember { mutableStateOf(ex?.tyreAction ?: TyreAction.NEW) }
    var axle by remember { mutableStateOf(ex?.axle ?: Axle.BOTH) }
    var alsoAlign by remember { mutableStateOf(ex?.itemsDone?.contains("alignment") ?: true) }
    var tBrand by remember { mutableStateOf(ex?.tyreBrand ?: "") }
    var tSize by remember { mutableStateOf(ex?.tyreSize?.ifBlank { null } ?: "225/50 R17 RFT") }
    var dot by remember { mutableStateOf(ex?.tyreDot ?: "") }
    var tread by remember { mutableStateOf(numText(ex?.treadMm)) }
    var pKind by remember { mutableStateOf(ex?.paperKind ?: sh.paperKind ?: PaperKind.INSURANCE) }
    var until by remember { mutableStateOf(ex?.validUntil?.let(Engine::date)) }
    var picking by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf(ex?.photos ?: emptyList()) }
    val added = remember { mutableListOf<String>() }
    var busy by remember { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<Int?>(null) }
    var camUri by remember { mutableStateOf<Uri?>(null) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    fun addFrom(uris: List<Uri>, cleanup: (() -> Unit)? = null) {
        if (uris.isEmpty()) return
        busy = true
        scope.launch {
            val names = withContext(Dispatchers.IO) { uris.mapNotNull { Photos.importImage(ctx, it) }.also { cleanup?.invoke() } }
            added += names
            photos = photos + names
            busy = false
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris -> addFrom(uris) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = camUri
        if (ok && u != null) addFrom(listOf(u)) { File(ctx.cacheDir, "camera").listFiles()?.forEach { it.delete() } }
    }
    fun openCamera() {
        val f = File(ctx.cacheDir, "camera").apply { mkdirs() }.let { File(it, "shot-${System.currentTimeMillis()}.jpg") }
        val u = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        camUri = u
        runCatching { camera.launch(u) }
    }
    val cancel: () -> Unit = { Photos.delete(ctx, added); close() }

    val kmVal = Fmt.parseInt(km)
    val last = Engine.lastReading(data)
    val kmNeeded = type == EntryType.FUEL || type == EntryType.OIL || type == EntryType.SERVICE ||
        (type == EntryType.TYRES && tAction != TyreAction.TREAD)
    val kmWarn = if (kmVal != null && last != null && kmVal < last.km && !date.isBefore(last.date) && ex?.km != kmVal)
        (if (lang == "fr") "Inférieur au dernier relevé (${Fmt.km(last.km)})" else "Lower than the last reading (${Fmt.km(last.km)})") else null
    val valid = when (type) {
        EntryType.FUEL -> kmVal != null && (Fmt.parseDouble(litres) ?: 0.0) > 0
        EntryType.OIL -> kmVal != null
        EntryType.SERVICE -> kmVal != null && (title.isNotBlank() || items.isNotEmpty())
        EntryType.TYRES -> if (tAction == TyreAction.TREAD) Fmt.parseDouble(tread) != null else kmVal != null
        EntryType.PAPER -> until != null
        EntryType.ODOMETER -> kmVal != null
    }

    fun build(): Entry {
        val done = when (type) {
            EntryType.OIL -> listOf("oil") + items.toList()
            EntryType.SERVICE -> items.toList()
            EntryType.TYRES -> when (tAction) {
                TyreAction.ROTATION -> listOf("rotation")
                TyreAction.ALIGNMENT -> listOf("alignment")
                TyreAction.NEW -> if (alsoAlign) listOf("alignment") else emptyList()
                TyreAction.TREAD -> emptyList()
            }
            else -> emptyList()
        }
        return Entry(
            id = ex?.id ?: Engine.newId(),
            type = type,
            date = date.toString(),
            km = kmVal,
            cost = Fmt.parseDouble(cost),
            title = if (type == EntryType.SERVICE) title.trim() else "",
            notes = notes.trim(),
            garage = garage.trim(),
            itemsDone = done,
            litres = if (type == EntryType.FUEL) Fmt.parseDouble(litres) else null,
            fullTank = if (type == EntryType.FUEL) full else true,
            oilBrand = if (type == EntryType.OIL) oilBrand.trim() else "",
            oilSpec = if (type == EntryType.OIL) oilSpec.trim() else "",
            oilViscosity = if (type == EntryType.OIL) oilVisc.trim() else "",
            oilLitres = if (type == EntryType.OIL) Fmt.parseDouble(oilLitres) else null,
            filterBrand = if (type == EntryType.OIL) filterBrand.trim() else "",
            tyreAction = if (type == EntryType.TYRES) tAction else null,
            axle = if (type == EntryType.TYRES) axle else null,
            tyreBrand = if (type == EntryType.TYRES) tBrand.trim() else "",
            tyreSize = if (type == EntryType.TYRES && tAction == TyreAction.NEW) tSize.trim() else "",
            tyreDot = if (type == EntryType.TYRES && tAction == TyreAction.NEW) dot.filter(Char::isDigit) else "",
            treadMm = if (type == EntryType.TYRES) Fmt.parseDouble(tread) else null,
            paperKind = if (type == EntryType.PAPER) pKind else null,
            validUntil = if (type == EntryType.PAPER) until?.toString() else null,
            photos = photos,
        )
    }

    SheetBar(
        title = Labels.typeName(type, lang),
        onCancel = cancel,
        saveLabel = tr("Save", "Enregistrer"),
        saveEnabled = valid,
        onSave = {
            actions.saveEntry(build())
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            close()
        },
    )

    SheetBody {
        // Type selectors first: they change which fields appear.
        if (type == EntryType.TYRES) {
            Segmented(
                listOf(tr("New", "Neufs"), tr("Rotation", "Croisement"), tr("Alignment", "Parallélisme"), tr("Tread", "Usure")),
                TyreAction.entries.indexOf(tAction), { tAction = TyreAction.entries[it] },
            )
            Spacer(Modifier.height(16.dp))
        }
        if (type == EntryType.PAPER) {
            Segmented(
                listOf(tr("Insurance", "Assurance"), tr("Inspection", "Visite tech."), "Vignette"),
                PaperKind.entries.indexOf(pKind), { pKind = PaperKind.entries[it] },
            )
            Spacer(Modifier.height(16.dp))
        }

        Card(Modifier.animateContentSize(calm())) {
            DateRow(tr("Date", "Date"), date, { picking = "date" })
            if (type != EntryType.PAPER) {
                FieldRow(
                    tr("Odometer", "Kilométrage"), km, { km = it.filter(Char::isDigit) },
                    placeholder = Engine.currentKm(data, today)?.let { "≈ " + Fmt.num(it) } ?: "",
                    suffix = "km", keyboard = KeyboardType.Number,
                    error = kmWarn,
                )
            }
            when (type) {
                EntryType.FUEL -> {
                    FieldRow(tr("Litres", "Litres"), litres, { litres = it }, placeholder = "0", suffix = "L", keyboard = KeyboardType.Decimal)
                    FieldRow(tr("Total paid", "Total payé"), cost, { cost = it }, placeholder = "0", suffix = "MAD", keyboard = KeyboardType.Decimal)
                    val l = Fmt.parseDouble(litres); val c = Fmt.parseDouble(cost)
                    if (l != null && c != null && l > 0) ListRow(tr("Price per litre", "Prix au litre"), trailing = "${Fmt.dec(c / l, 2, lang)} MAD")
                    ToggleRow(tr("Full tank", "Plein complet"), full, { full = it },
                        subtitle = tr("Used to calculate consumption", "Sert au calcul de la consommation"), divider = false)
                }
                EntryType.PAPER -> {
                    DateRow(tr("Valid until", "Valable jusqu'au"), until, { picking = "until" })
                    FieldRow(tr("Cost", "Coût"), cost, { cost = it }, placeholder = "0", suffix = "MAD", keyboard = KeyboardType.Decimal, divider = false)
                }
                EntryType.TYRES -> {
                    if (tAction == TyreAction.NEW || tAction == TyreAction.TREAD) {
                        ListRow(tr("Axle", "Essieu"), divider = false)
                        Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                            Segmented(listOf(tr("Front", "Avant"), tr("Rear", "Arrière"), tr("Both", "Les deux")), Axle.entries.indexOf(axle), { axle = Axle.entries[it] })
                        }
                        Hairline()
                    }
                    if (tAction == TyreAction.NEW) {
                        FieldRow(tr("Brand & model", "Marque & modèle"), tBrand, { tBrand = it }, placeholder = "Pirelli Cinturato P7")
                        FieldRow(tr("Size", "Dimension"), tSize, { tSize = it })
                        FieldRow("DOT", dot, { dot = it.filter(Char::isDigit).take(4) }, placeholder = tr("week+year, e.g. 2423", "semaine+année, ex. 2423"), keyboard = KeyboardType.Number)
                        ToggleRow(tr("Balanced & aligned too", "Équilibrage & parallélisme aussi"), alsoAlign, { alsoAlign = it })
                    }
                    if (tAction == TyreAction.NEW || tAction == TyreAction.TREAD) {
                        FieldRow(tr("Tread depth", "Profondeur"), tread, { tread = it }, placeholder = "8", suffix = "mm", keyboard = KeyboardType.Decimal)
                    }
                    FieldRow(tr("Cost", "Coût"), cost, { cost = it }, placeholder = "0", suffix = "MAD", keyboard = KeyboardType.Decimal, divider = false)
                }
                else -> FieldRow(tr("Cost", "Coût"), cost, { cost = it }, placeholder = "0", suffix = "MAD", keyboard = KeyboardType.Decimal, divider = false)
            }
        }

        if (type == EntryType.OIL) {
            SectionHeader(tr("Oil", "Huile"))
            Card {
                FieldRow(tr("Brand", "Marque"), oilBrand, { oilBrand = it }, placeholder = "Castrol, Motul…")
                FieldRow(tr("Spec", "Norme"), oilSpec, { oilSpec = it })
                FieldRow(tr("Viscosity", "Viscosité"), oilVisc, { oilVisc = it })
                FieldRow(tr("Quantity", "Quantité"), oilLitres, { oilLitres = it }, suffix = "L", keyboard = KeyboardType.Decimal)
                FieldRow(tr("Oil filter", "Filtre à huile"), filterBrand, { filterBrand = it }, placeholder = "Mann, Mahle…", divider = false)
            }
            SectionHeader(tr("Also done", "Fait aussi"))
            ItemChips(data, lang, items, { id -> items = if (id in items) items - id else items + id },
                featured = listOf("air_filter", "cabin_filter", "fuel_filter", "alignment", "rotation", "timing_chain"))
        }

        if (type == EntryType.SERVICE) {
            SectionHeader(tr("Work done", "Travaux"))
            ItemChips(data, lang, items, { id -> items = if (id in items) items - id else items + id }, featured = null)
            Spacer(Modifier.height(12.dp))
            Card {
                FieldRow(tr("Other work", "Autre travail"), title, { title = it }, placeholder = tr("optional", "facultatif"), divider = false)
            }
        }

        if (type != EntryType.PAPER) {
            Spacer(Modifier.height(16.dp))
            Card { FieldRow(tr("Garage", "Garage"), garage, { garage = it }, placeholder = tr("optional", "facultatif"), divider = false) }
        }
        Spacer(Modifier.height(16.dp))
        Card { MultilineField(notes, { notes = it }, tr("Notes", "Notes")) }

        SectionHeader(if (photos.isEmpty()) tr("Photos", "Photos") else "${tr("Photos", "Photos")} · ${photos.size}")
        PhotoStrip(
            photos, busy,
            onCamera = { openCamera() },
            onGallery = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onOpen = { viewer = it },
        )

        if (ex != null) {
            Spacer(Modifier.height(24.dp))
            Card { ListRow(tr("Delete entry", "Supprimer l'entrée"), titleColor = C.red, divider = false, onClick = { confirmDelete = true }) }
        }
        Spacer(Modifier.height(24.dp))
    }

    viewer?.let { start ->
        PhotoViewer(
            photos, start,
            onDismiss = { viewer = null },
            onRemove = { name ->
                photos = photos - name
                if (name in added) { added -= name; Photos.delete(ctx, listOf(name)) }
                if (photos.isEmpty()) viewer = null
            },
        )
    }

    when (picking) {
        "date" -> DatePick(date, { date = it }, { picking = null })
        "until" -> DatePick(until ?: today.plusYears(1), { until = it }, { picking = null })
    }
    if (confirmDelete && ex != null) ConfirmDialog(
        title = tr("Delete this entry?", "Supprimer cette entrée ?"),
        text = tr("This cannot be undone.", "Cette action est définitive."),
        confirm = tr("Delete", "Supprimer"),
        onConfirm = { actions.deleteEntry(ex.id); confirmDelete = false; close() },
        onDismiss = { confirmDelete = false },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemChips(data: AppData, lang: String, selected: Set<String>, onToggle: (String) -> Unit, featured: List<String>?) {
    var all by remember { mutableStateOf(featured == null || selected.any { it !in featured }) }
    val ids = data.items.filter { it.enabled && it.id != "oil" }.map { it.id }
    val shown = if (all || featured == null) ids else featured.filter { it in ids }
    FlowRow(
        Modifier.fillMaxWidth().animateContentSize(calm()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        shown.forEach { id ->
            val on = id in selected
            val bg by animateColorAsState(if (on) C.blue else C.surface2, calm(), label = "chip")
            Text(
                Catalog.nameById(id, data, lang),
                style = T.sub.copy(color = if (on) Color.White else C.text, fontWeight = if (on) FontWeight.Medium else null),
                modifier = Modifier.pressScale({ onToggle(id) }).clip(CircleShape).background(bg).padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
        if (!all && featured != null) {
            Text(
                tr("More…", "Plus…"), style = T.sub.copy(color = C.blueText),
                modifier = Modifier.pressScale({ all = true }).clip(CircleShape).background(C.surface).padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
fun OdometerSheet(data: AppData, today: LocalDate, actions: Actions, onDismiss: () -> Unit) {
    val lang = LocalLang.current
    val view = LocalView.current
    val last = Engine.lastReading(data)
    var km by remember { mutableStateOf("") }
    val v = Fmt.parseInt(km)
    val tooLow = v != null && last != null && v < last.km
    AppSheet(onDismiss) { close ->
        SheetBar(tr("Odometer", "Kilométrage"), close, tr("Save", "Enregistrer"), v != null && !tooLow) {
            actions.setOdometer(v!!)
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            close()
        }
        SheetBody {
            Spacer(Modifier.height(24.dp))
            Text(tr("Current reading", "Relevé actuel"), style = T.footnote, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                if (km.isEmpty()) Text(Engine.currentKm(data, today)?.let { Fmt.num(it) } ?: "0", style = T.hero.copy(color = C.text3), textAlign = TextAlign.Center)
                BasicTextField(
                    value = km, onValueChange = { km = it.filter(Char::isDigit).take(7) },
                    singleLine = true,
                    textStyle = T.hero.copy(textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(C.blueText),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text("km", style = T.title3.copy(color = C.text2), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
            Text(
                when {
                    tooLow -> if (lang == "fr") "Inférieur au dernier relevé (${Fmt.km(last!!.km)})" else "Lower than the last reading (${Fmt.km(last!!.km)})"
                    last != null -> if (lang == "fr") "Dernier relevé : ${Fmt.km(last.km)} le ${Fmt.date(last.date)}" else "Last reading: ${Fmt.km(last.km)} on ${Fmt.date(last.date)}"
                    else -> ""
                },
                style = T.footnote.copy(color = if (tooLow) C.red else C.text2), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun KmBadge(text: String) {
    Row(Modifier.clip(RoundedCornerShape(8.dp)).background(C.surface2).padding(horizontal = 8.dp, vertical = 4.dp)) {
        Text(text, style = T.footnote.copy(color = C.text))
    }
}
