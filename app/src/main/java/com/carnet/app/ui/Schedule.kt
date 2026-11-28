package com.carnet.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.carnet.app.data.AppData
import com.carnet.app.data.Catalog
import com.carnet.app.data.ItemKind
import com.carnet.app.data.ScheduleItem
import com.carnet.app.logic.Engine
import com.carnet.app.logic.Fmt
import com.carnet.app.logic.State
import java.time.LocalDate

@Composable
fun ScheduleScreen(data: AppData, today: LocalDate, bottomPad: Dp, onItem: (String) -> Unit, onNewItem: () -> Unit) {
    val lang = LocalLang.current
    val statuses = Engine.statuses(data, today)
    val now = Engine.currentKm(data, today)
    val groups = listOf(
        State.OVERDUE to tr("Overdue", "En retard"),
        State.SOON to tr("Due within 1,000 km", "Dans moins de 1 000 km"),
        State.OK to tr("Up to date", "À jour"),
        State.UNKNOWN to tr("No record yet", "Sans historique"),
        State.OFF to tr("Reminders off", "Rappels désactivés"),
    )
    ScrollScreen(
        title = tr("Maintenance", "Entretien"),
        subtitle = now?.let { (if (lang == "fr") "Calculé sur " else "Based on ") + Fmt.km(it) + if (Engine.isEstimated(data, today)) (if (lang == "fr") " (estimé)" else " (estimated)") else "" },
        bottomPad = bottomPad,
    ) {
        groups.forEach { (state, label) ->
            val list = statuses.filter { it.state == state }
            if (list.isNotEmpty()) {
                item(key = "h-$state") { SectionHeader("$label · ${list.size}") }
                item(key = "c-$state") {
                    Card {
                        list.forEachIndexed { i, s ->
                            Column {
                                DueRow(s, data, lang, divider = false) { onItem(s.item.id) }
                                if (s.item.priority) Row(Modifier.padding(start = 60.dp, bottom = 10.dp)) { Pill(tr("Key check", "Point clé"), C.amber) }
                                if (i < list.lastIndex) Hairline(60.dp)
                            }
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(20.dp))
            Card { ListRow(tr("Add custom item", "Ajouter un élément"), icon = Icons.Rounded.Add, tint = C.blueText, titleColor = C.blueText, divider = false, onClick = onNewItem) }
            FootNote(tr(
                "Reminders are based on distance only, with heads-ups at 1,000, 500 and 200 km before each item is due.",
                "Les rappels se basent uniquement sur le kilométrage, avec des alertes à 1 000, 500 et 200 km avant chaque échéance."
            ))
        }
    }
}

@Composable
fun ItemSheet(id: String, data: AppData, today: LocalDate, actions: Actions, onDismiss: () -> Unit, onMarkDone: () -> Unit) {
    val lang = LocalLang.current
    val item = data.items.firstOrNull { it.id == id } ?: return
    val st = Engine.itemStatus(data, item, today)
    var interval by remember { mutableStateOf(item.intervalKm.toString()) }
    var base by remember { mutableStateOf(item.baseKm?.toString() ?: "") }
    var enabled by remember { mutableStateOf(item.enabled) }
    val intervalOk = (Fmt.parseInt(interval) ?: 0) >= 500
    val related = data.entries.filter { id in it.itemsDone }.sortedByDescending { it.date }
    var confirmDelete by remember { mutableStateOf(false) }

    AppSheet(onDismiss) { close ->
        SheetBar(
            title = "",
            onCancel = close,
            saveLabel = tr("Save", "Enregistrer"),
            saveEnabled = intervalOk,
            onSave = {
                actions.saveItem(item.copy(
                    intervalKm = Fmt.parseInt(interval)!!,
                    baseKm = Fmt.parseInt(base),
                    baseDate = if (Fmt.parseInt(base) != item.baseKm) null else item.baseDate,
                    enabled = enabled,
                ))
                close()
            },
        )
        SheetBody {
            Text(Catalog.name(item, lang), style = T.title2, modifier = Modifier.padding(horizontal = 4.dp))
            Row(Modifier.padding(start = 4.dp, top = 6.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    when (st.state) {
                        State.OVERDUE -> tr("Overdue", "En retard")
                        State.SOON -> tr("Due soon", "Bientôt")
                        State.OK -> tr("Up to date", "À jour")
                        State.UNKNOWN -> tr("No record", "Sans historique")
                        State.OFF -> tr("Off", "Désactivé")
                    }, C.state(st.state)
                )
                Spacer(Modifier.width(6.dp))
                Pill(if (item.kind == ItemKind.INSPECT) tr("Inspection", "Contrôle") else tr("Replacement", "Remplacement"), C.text2)
                if (item.priority) { Spacer(Modifier.width(6.dp)); Pill(tr("Key check", "Point clé"), C.amber) }
            }
            Card {
                ListRow(tr("Last done", "Dernière fois"), trailing = st.lastKm?.let { Fmt.km(it) + (st.lastDate?.let { d -> "\n" + Fmt.date(d) } ?: "") } ?: "—")
                ListRow(tr("Next due", "Prochaine échéance"), trailing = st.dueKm?.let { Fmt.km(it) } ?: "—")
                ListRow(tr("Remaining", "Restant"), trailing = if (st.remaining != null) remainingText(st, lang) else "—", trailingColor = C.state(st.state), divider = false)
            }
            Catalog.tip(item.id, lang)?.let {
                Spacer(Modifier.height(16.dp))
                Card { Text(it, style = T.callout.copy(color = C.text), modifier = Modifier.padding(16.dp)) }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(tr("Log as done…", "Marquer comme fait…"), onClick = { onMarkDone() })
            Spacer(Modifier.height(24.dp))
            Card {
                FieldRow(tr("Interval", "Intervalle"), interval, { interval = it.filter(Char::isDigit) }, suffix = "km", keyboard = KeyboardType.Number,
                    error = if (!intervalOk) tr("At least 500 km", "Au moins 500 km") else null)
                FieldRow(tr("Done before log at", "Fait avant le carnet à"), base, { base = it.filter(Char::isDigit) }, placeholder = tr("optional", "facultatif"), suffix = "km", keyboard = KeyboardType.Number)
                ToggleRow(tr("Reminders", "Rappels"), enabled, { enabled = it }, divider = false)
            }
            FootNote(tr(
                "Use \"Done before log at\" for work done before you started this log, such as the last gearbox service. Logged entries take over when they are more recent.",
                "Utilisez « Fait avant le carnet à » pour une intervention antérieure au carnet, comme la dernière vidange de boîte. Les entrées saisies prennent le relais lorsqu'elles sont plus récentes."
            ))
            if (related.isNotEmpty()) {
                SectionHeader(tr("Logged", "Saisies"))
                Card { related.forEachIndexed { i, e -> ListRow(Labels.entryTitle(e, data, lang), Labels.dateKm(e), divider = i < related.lastIndex) } }
            }
            if (Catalog.get(item.id) == null) {
                Spacer(Modifier.height(24.dp))
                Card { ListRow(tr("Delete item", "Supprimer l'élément"), titleColor = C.red, divider = false, onClick = { confirmDelete = true }) }
            }
            Spacer(Modifier.height(40.dp))
        }
        if (confirmDelete) ConfirmDialog(
            title = tr("Delete this item?", "Supprimer cet élément ?"),
            text = tr("Its reminders stop. Logged entries are kept.", "Ses rappels s'arrêtent. Les entrées saisies sont conservées."),
            confirm = tr("Delete", "Supprimer"),
            onConfirm = { actions.deleteItem(item.id); confirmDelete = false; close() },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
fun NewItemSheet(actions: Actions, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var interval by remember { mutableStateOf("") }
    var inspect by remember { mutableStateOf(0) }
    val ok = name.isNotBlank() && (Fmt.parseInt(interval) ?: 0) >= 500
    AppSheet(onDismiss) { close ->
        SheetBar(tr("New item", "Nouvel élément"), close, tr("Add", "Ajouter"), ok) {
            actions.saveItem(ScheduleItem(
                id = "custom-" + Engine.newId(), customName = name.trim(), intervalKm = Fmt.parseInt(interval)!!,
                kind = if (inspect == 1) ItemKind.INSPECT else ItemKind.REPLACE,
            ))
            close()
        }
        SheetBody {
            Segmented(listOf(tr("Replacement", "Remplacement"), tr("Inspection", "Contrôle")), inspect, { inspect = it })
            Spacer(Modifier.height(16.dp))
            Card {
                FieldRow(tr("Name", "Nom"), name, { name = it }, placeholder = tr("e.g. Injectors", "ex. Injecteurs"))
                FieldRow(tr("Every", "Tous les"), interval, { interval = it.filter(Char::isDigit) }, placeholder = "20000", suffix = "km", keyboard = KeyboardType.Number, divider = false)
            }
        }
    }
}

