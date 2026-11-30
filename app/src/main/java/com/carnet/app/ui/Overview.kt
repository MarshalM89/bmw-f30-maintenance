package com.carnet.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carnet.app.data.AppData
import com.carnet.app.data.Catalog
import com.carnet.app.data.Entry
import com.carnet.app.data.EntryType
import com.carnet.app.data.PaperKind
import com.carnet.app.logic.Engine
import com.carnet.app.logic.Fmt
import com.carnet.app.logic.ItemStatus
import com.carnet.app.logic.PaperStatus
import com.carnet.app.logic.State
import java.time.LocalDate
import kotlin.math.abs

@Composable
fun OverviewScreen(
    data: AppData,
    today: LocalDate,
    bottomPad: androidx.compose.ui.unit.Dp,
    onSettings: () -> Unit,
    onOdometer: () -> Unit,
    onSchedule: () -> Unit,
    onHistory: () -> Unit,
    onItem: (String) -> Unit,
    onPaper: (PaperKind) -> Unit,
    onEntry: (Entry) -> Unit,
) {
    val lang = LocalLang.current
    val statuses = Engine.statuses(data, today)
    val papers = Engine.paperStatuses(data, today)
    val urgentPapers = papers.filter { it.state == State.OVERDUE || it.state == State.SOON }
    val dueItems = statuses.filter { it.state == State.OVERDUE || it.state == State.SOON || it.state == State.OK }
        .take((5 - urgentPapers.size).coerceAtLeast(2))
    val unknownKey = statuses.filter { it.state == State.UNKNOWN && it.item.priority }
    val history = data.entries.filter { it.type != EntryType.ODOMETER }
        .sortedWith(compareByDescending<Entry> { it.date }.thenByDescending { it.km ?: 0 })

    ScrollScreen(
        title = data.settings.carName,
        subtitle = data.settings.carDetails,
        bottomPad = bottomPad,
        trailing = {
            Icon(Icons.Rounded.Settings, tr("Settings", "Réglages"), tint = C.blueText, modifier = Modifier.size(26.dp).pressScale(onSettings))
        },
    ) {
        item { Spacer(Modifier.height(16.dp)); OdometerCard(data, today, statuses.firstOrNull { it.item.id == "oil" }, onOdometer, onItem) }

        item { SectionHeader(tr("Due next", "Prochaines échéances"), tr("See all", "Tout voir"), onSchedule) }
        item {
            Card {
                urgentPapers.forEach { PaperRow(it, divider = true) { onPaper(it.kind) } }
                dueItems.forEachIndexed { i, s -> DueRow(s, data, lang, divider = i < dueItems.lastIndex) { onItem(s.item.id) } }
                if (dueItems.isEmpty() && urgentPapers.isEmpty()) FootNote(tr("Nothing scheduled yet.", "Rien de planifié pour l'instant."))
            }
        }
        if (unknownKey.isNotEmpty()) item {
            Spacer(Modifier.height(12.dp))
            Card {
                ListRow(
                    title = if (lang == "fr") "${unknownKey.size} contrôles clés sans historique" else "${unknownKey.size} key checks have no record yet",
                    subtitle = unknownKey.joinToString(", ") { Catalog.name(it.item, lang) },
                    icon = Icons.Rounded.Warning, tint = C.amber, chevron = true, divider = false,
                    onClick = onSchedule,
                )
            }
        }

        item { SectionHeader(tr("History", "Historique"), if (history.size > 4) tr("See all", "Tout voir") else null, onHistory) }
        item {
            Card {
                if (history.isEmpty()) FootNote(tr("No entries yet. Tap + to add one.", "Aucune entrée. Touchez + pour en ajouter."))
                val shown = history.take(4)
                shown.forEachIndexed { i, e -> EntryRow(e, data, lang, divider = i < shown.lastIndex) { onEntry(e) } }
            }
        }

        item { SectionHeader(tr("Statistics", "Statistiques")) }
        item { StatsGrid(data, today, lang) }
    }
}

@Composable
private fun OdometerCard(data: AppData, today: LocalDate, oil: ItemStatus?, onOdometer: () -> Unit, onItem: (String) -> Unit) {
    val lang = LocalLang.current
    val km = Engine.currentKm(data, today)
    val last = Engine.lastReading(data)
    val est = Engine.isEstimated(data, today)
    Card {
        Column(Modifier.pressHighlight(onOdometer).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("ODOMETER", "KILOMÉTRAGE"), style = T.caption.copy(color = C.text2, letterSpacing = 0.8.sp), modifier = Modifier.weight(1f))
                Text(tr("Update", "Mettre à jour"), style = T.footnote.copy(color = C.blueText))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                buildAnnotatedString {
                    if (est) withStyle(SpanStyle(color = C.text2)) { append("≈ ") }
                    append(km?.let { Fmt.num(it) } ?: "—")
                    withStyle(SpanStyle(fontSize = 20.sp, color = C.text2, letterSpacing = 0.sp)) { append(" km") }
                },
                style = T.hero,
            )
            if (last != null) Text(
                if (est) (if (lang == "fr") "Estimé · dernier relevé ${Fmt.km(last.km)} le ${Fmt.date(last.date)}"
                else "Estimated · last reading ${Fmt.km(last.km)} on ${Fmt.date(last.date)}")
                else (if (lang == "fr") "Relevé ${Labels.ago(last.date, today, lang)}" else "Updated ${Labels.ago(last.date, today, lang)}"),
                style = T.footnote,
            )
        }
        if (oil != null && oil.remaining != null) {
            Hairline(0.dp)
            Column(Modifier.pressHighlight { onItem("oil") }.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Labels.typeIcon(EntryType.OIL), C.amber, 28.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(tr("Next oil change", "Prochaine vidange"), style = T.headline, modifier = Modifier.weight(1f))
                    Text(remainingText(oil, lang), style = T.callout.copy(color = C.state(oil.state), fontFeatureSettings = "tnum"))
                }
                Spacer(Modifier.height(10.dp))
                ProgressLine(oil.progress, C.state(oil.state))
                Spacer(Modifier.height(6.dp))
                Text(
                    (if (lang == "fr") "Prévue à " else "Due at ") + Fmt.km(oil.dueKm!!),
                    style = T.footnote,
                )
            }
        }
    }
}

fun remainingText(s: ItemStatus, lang: String): String {
    val r = s.remaining ?: return if (lang == "fr") "Inconnu" else "Unknown"
    return if (r <= 0) (if (lang == "fr") "dépassé de ${Fmt.km(abs(r))}" else "${Fmt.km(abs(r))} over")
    else (if (lang == "fr") "dans ${Fmt.km(r)}" else "in ${Fmt.km(r)}")
}

@Composable
fun DueRow(s: ItemStatus, data: AppData, lang: String, divider: Boolean, onClick: () -> Unit) {
    val color = C.state(s.state)
    ListRow(
        title = Catalog.name(s.item, lang),
        subtitle = when (s.state) {
            State.UNKNOWN -> (if (lang == "fr") "Tous les ${Fmt.km(s.item.intervalKm)} · aucun historique" else "Every ${Fmt.km(s.item.intervalKm)} · no record yet")
            State.OFF -> if (lang == "fr") "Rappels désactivés" else "Reminders off"
            else -> (if (lang == "fr") "Prévu à " else "Due at ") + Fmt.km(s.dueKm!!)
        },
        icon = Labels.kindIcon(s.item.kind),
        tint = if (s.state == State.UNKNOWN || s.state == State.OFF) C.text2 else color,
        trailing = if (s.remaining != null && s.state != State.OFF) remainingText(s, lang) else null,
        trailingColor = color,
        divider = divider,
        extra = if (s.remaining != null && s.state != State.OFF) ({
            ProgressLine(s.progress, color)
        }) else null,
        onClick = onClick,
    )
}

@Composable
fun PaperRow(p: PaperStatus, divider: Boolean, onClick: () -> Unit) {
    val lang = LocalLang.current
    ListRow(
        title = Engine.paperName(p.kind, lang),
        subtitle = p.validUntil?.let { (if (lang == "fr") "Valable jusqu'au " else "Valid until ") + Fmt.date(it) }
            ?: tr("No expiry date set", "Aucune date d'échéance"),
        icon = Labels.typeIcon(EntryType.PAPER),
        tint = if (p.state == State.UNKNOWN) C.text2 else C.state(p.state),
        trailing = p.daysLeft?.let { Labels.daysText(it, lang) } ?: tr("Set", "Saisir"),
        trailingColor = if (p.daysLeft == null) C.blueText else C.state(p.state),
        divider = divider,
        onClick = onClick,
    )
}

@Composable
fun EntryRow(e: Entry, data: AppData, lang: String, divider: Boolean, onClick: () -> Unit) {
    val detail = Labels.entryDetail(e, data, lang)
    ListRow(
        title = Labels.entryTitle(e, data, lang),
        subtitle = listOfNotNull(Labels.dateKm(e), detail).joinToString("\n"),
        icon = Labels.typeIcon(e.type),
        tint = Labels.typeColor(e.type),
        trailing = e.cost?.let { Fmt.mad(it) },
        divider = divider,
        extra = if (e.photos.isNotEmpty()) ({ PhotoPreviewRow(e.photos) }) else null,
        onClick = onClick,
    )
}

@Composable
private fun StatsGrid(data: AppData, today: LocalDate, lang: String) {
    val fuel = Engine.fuelStats(data)
    val spent = Engine.spendInYear(data, today.year)
    val cpk = Engine.costPerKm12m(data, today)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                Modifier.weight(1f), (if (lang == "fr") "Dépensé en " else "Spent in ") + today.year,
                Fmt.mad(spent),
                Engine.spendByType(data, today.year)[EntryType.FUEL]?.let { (if (lang == "fr") "dont carburant " else "fuel ") + Fmt.mad(it) }
                    ?: tr("All logged costs", "Tous les coûts saisis"),
            )
            StatTile(
                Modifier.weight(1f), tr("Consumption", "Consommation"),
                fuel.avgL100?.let { "${Fmt.dec(it, 1, lang)} L" } ?: "—",
                when {
                    fuel.avgL100 == null -> tr("Log two full tanks", "Saisir deux pleins complets")
                    fuel.lastL100 != null -> (if (lang == "fr") "/100 km · dernier " else "/100 km · last ") + Fmt.dec(fuel.lastL100, 1, lang)
                    else -> "/100 km"
                },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                Modifier.weight(1f), tr("Fuel cost / km", "Carburant / km"),
                fuel.fuelCostPerKm?.let { "${Fmt.dec(it, 2, lang)} MAD" } ?: "—",
                tr("Full-to-full fills", "Entre pleins complets"),
            )
            StatTile(
                Modifier.weight(1f), tr("Running cost / km", "Coût total / km"),
                cpk?.let { "${Fmt.dec(it, 2, lang)} MAD" } ?: "—",
                tr("All costs, last 12 months", "Tous coûts, 12 derniers mois"),
            )
        }
    }
}

@Composable
private fun StatTile(modifier: Modifier, label: String, value: String, sub: String) {
    Column(modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).background(C.surface).padding(14.dp)) {
        Text(label, style = T.footnote, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(value, style = T.num, maxLines = 1)
        Text(sub, style = T.caption, maxLines = 2)
    }
}

@Composable
fun StatusDot(color: androidx.compose.ui.graphics.Color) {
    Box(Modifier.size(8.dp).clip(CircleShape).background(color))
}
