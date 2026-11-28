package com.carnet.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import com.carnet.app.data.Advice
import com.carnet.app.data.AdviceSection
import com.carnet.app.data.AppData
import com.carnet.app.data.EntryType
import com.carnet.app.data.PaperKind
import com.carnet.app.data.Severity
import com.carnet.app.logic.Engine
import com.carnet.app.logic.Fmt
import com.carnet.app.logic.TyreSet
import java.time.LocalDate

@Composable
fun CarScreen(data: AppData, today: LocalDate, bottomPad: Dp, onTyres: () -> Unit, onPaper: (PaperKind) -> Unit, onOdometer: () -> Unit) {
    val lang = LocalLang.current
    val (front, rear) = Engine.tyres(data)
    val now = Engine.currentKm(data, today)
    ScrollScreen(title = tr("My car", "Ma voiture"), bottomPad = bottomPad) {
        item {
            Spacer(Modifier.height(16.dp))
            Card {
                ListRow(tr("Model", "Modèle"), trailing = data.settings.carName)
                ListRow(tr("Version", "Version"), trailing = "F30 · 2014")
                ListRow(tr("Engine", "Moteur"), trailing = "N47 · 2.0 diesel")
                ListRow(tr("Gearbox", "Boîte"), trailing = "ZF 8HP auto")
                ListRow(tr("Tyre size", "Pneus"), trailing = "225/50 R17 RFT")
                ListRow(tr("Odometer", "Kilométrage"), trailing = now?.let { (if (Engine.isEstimated(data, today)) "≈ " else "") + Fmt.km(it) } ?: "—",
                    trailingColor = C.blueText, divider = false, onClick = onOdometer)
            }
        }
        item { SectionHeader(tr("Tyres", "Pneus"), tr("Log", "Saisir"), onTyres) }
        item {
            Card {
                TyreBlock(tr("Front axle", "Essieu avant"), front, now, today, lang, divider = true, onClick = onTyres)
                TyreBlock(tr("Rear axle", "Essieu arrière"), rear, now, today, lang, divider = false, onClick = onTyres)
            }
            FootNote(tr("Rotations swap the front and rear sets automatically.", "Un croisement permute automatiquement les trains avant et arrière."))
        }
        item { SectionHeader(tr("Documents", "Documents")) }
        item {
            Card {
                val ps = Engine.paperStatuses(data, today)
                ps.forEachIndexed { i, p -> PaperRow(p, divider = i < ps.lastIndex) { onPaper(p.kind) } }
            }
            FootNote(tr("Reminders 30, 7 and 1 day before expiry.", "Rappels 30, 7 et 1 jour avant l'échéance."))
        }
    }
}

@Composable
private fun TyreBlock(label: String, set: TyreSet?, now: Int?, today: LocalDate, lang: String, divider: Boolean, onClick: () -> Unit) {
    if (set == null) {
        ListRow(label, tr("No tyre details yet", "Pas encore de détails"), Labels.typeIcon(EntryType.TYRES), C.text2, chevron = true, divider = divider, onClick = onClick)
        return
    }
    val lines = mutableListOf<String>()
    listOf(set.brand, set.size).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotBlank() }?.let { lines += it }
    if (set.dot.isNotBlank()) {
        val age = Engine.dotAgeYears(set.dot, today)
        lines += "DOT ${set.dot}" + (age?.let { if (lang == "fr") " · ${Fmt.dec(it, 1, lang)} ans" else " · ${Fmt.dec(it, 1, lang)} years old" } ?: "")
    }
    if (set.fitKm != null) {
        val since = now?.let { it - set.fitKm }
        lines += (if (lang == "fr") "Montés à ${Fmt.km(set.fitKm)}" else "Fitted at ${Fmt.km(set.fitKm)}") +
            (since?.takeIf { it >= 0 }?.let { if (lang == "fr") " · ${Fmt.km(it)} parcourus" else " · ${Fmt.km(it)} driven" } ?: "")
    }
    val age = Engine.dotAgeYears(set.dot, today)
    val treadColor = when {
        set.treadMm == null -> C.text2
        set.treadMm < 3.0 -> C.red
        set.treadMm < 4.0 -> C.amber
        else -> C.green
    }
    ListRow(
        label, lines.joinToString("\n"), Labels.typeIcon(EntryType.TYRES),
        if (age != null && age >= 6) C.amber else Labels.typeColor(EntryType.TYRES),
        trailing = set.treadMm?.let { "${Fmt.dec(it, 1, lang)} mm" }, trailingColor = treadColor,
        divider = divider, onClick = onClick,
    )
}

@Composable
fun AdviceScreen(bottomPad: Dp, onItem: (String) -> Unit) {
    val lang = LocalLang.current
    ScrollScreen(title = tr("Advice", "Conseils"), subtitle = "BMW 320d · N47", bottomPad = bottomPad) {
        item {
            Text(Advice.intro.of(lang), style = T.sub, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 8.dp))
        }
        Advice.sections.forEach { s ->
            item(key = s.id) {
                Spacer(Modifier.height(12.dp))
                AdviceCard(s, lang, onItem)
            }
        }
    }
}

@Composable
private fun AdviceCard(s: AdviceSection, lang: String, onItem: (String) -> Unit) {
    var open by rememberSaveable(s.id) { mutableStateOf(s.severity == Severity.KEY && s.id == "chain") }
    val rot by animateFloatAsState(if (open) 180f else 0f, calm(), label = "chev")
    val (sevText, sevColor) = when (s.severity) {
        Severity.KEY -> tr("Key point", "Point clé") to C.red
        Severity.WATCH -> tr("Watch", "À surveiller") to C.amber
        Severity.ROUTINE -> tr("Routine", "Courant") to C.green
    }
    Card(Modifier.animateContentSize(calm())) {
        Column(Modifier.pressHighlight { open = !open }.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Pill(sevText, sevColor)
                    Spacer(Modifier.height(6.dp))
                    Text(s.title.of(lang), style = T.headline)
                }
                Icon(Icons.Rounded.ExpandMore, null, tint = C.text3, modifier = Modifier.size(24.dp).rotate(rot))
            }
            if (open) {
                Spacer(Modifier.height(10.dp))
                Text(s.summary.of(lang), style = T.callout.copy(color = C.text))
                if (s.signs.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text(tr("WARNING SIGNS", "SIGNES D'ALERTE"), style = T.caption.copy(color = C.text2))
                    Spacer(Modifier.height(6.dp))
                    Bullets(s.signs.map { it.of(lang) }, sevColor)
                }
                if (s.actions.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text(tr("WHAT TO DO", "QUE FAIRE"), style = T.caption.copy(color = C.text2))
                    Spacer(Modifier.height(6.dp))
                    Bullets(s.actions.map { it.of(lang) }, C.blueText)
                }
            }
        }
        if (open && s.relatedItem != null) {
            Hairline(0.dp)
            Row(Modifier.fillMaxWidth().pressHighlight { onItem(s.relatedItem) }.padding(16.dp)) {
                Text(tr("Open in maintenance schedule", "Ouvrir dans l'entretien"), style = T.callout.copy(color = C.blueText))
            }
        }
    }
}
