package com.carnet.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.carnet.app.data.AppData
import com.carnet.app.data.Entry
import com.carnet.app.data.EntryType
import com.carnet.app.logic.Engine
import com.carnet.app.logic.Fmt
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun SettingsScreen(data: AppData, actions: Actions, onBack: () -> Unit) {
    val lang = LocalLang.current
    var name by remember { mutableStateOf(data.settings.carName) }
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    ScrollScreen(title = tr("Settings", "Réglages"), bottomPad = bottom + 40.dp, onBack = onBack) {
        item { SectionHeader(tr("Language", "Langue")) }
        item { Segmented(listOf("English", "Français"), if (lang == "fr") 1 else 0, { actions.setLang(if (it == 1) "fr" else "en") }) }
        item { SectionHeader(tr("Car", "Voiture")) }
        item {
            Card {
                FieldRow(tr("Name", "Nom"), name, { name = it; if (it.isNotBlank()) actions.setCarName(it.trim()) }, divider = false)
            }
        }
        item { SectionHeader(tr("Notifications", "Notifications")) }
        item {
            Card {
                ListRow(
                    tr("Reminders", "Rappels"),
                    if (actions.notificationsAllowed) tr("Allowed", "Autorisés") else tr("Off — tap to allow", "Désactivés — touchez pour autoriser"),
                    Icons.Rounded.Notifications, if (actions.notificationsAllowed) C.green else C.amber,
                    divider = false,
                    onClick = if (actions.notificationsAllowed) null else ({ actions.requestNotifications() }),
                )
            }
            FootNote(tr(
                "Maintenance: 1,000, 500 and 200 km before due. Documents: 30, 7 and 1 day before expiry. A weekly reminder asks for your odometer when no reading was logged for 7 days.",
                "Entretien : 1 000, 500 et 200 km avant l'échéance. Documents : 30, 7 et 1 jour avant l'expiration. Un rappel hebdomadaire demande le kilométrage si aucun relevé n'a été saisi depuis 7 jours."
            ))
        }
        item { SectionHeader(tr("Backup", "Sauvegarde")) }
        item {
            Card {
                ListRow(tr("Add entries from file", "Ajouter des entrées depuis un fichier"), icon = Icons.Rounded.PlaylistAdd, tint = C.green, chevron = true, onClick = { actions.importEntries() })
                ListRow(tr("Export backup", "Exporter une sauvegarde"), icon = Icons.Rounded.Upload, tint = C.blueText, chevron = true, onClick = { actions.exportData() })
                ListRow(tr("Import backup", "Importer une sauvegarde"), icon = Icons.Rounded.Download, tint = C.blueText, chevron = true, divider = false, onClick = { actions.importData() })
            }
            FootNote(tr(
                "Adding entries from a file keeps everything already in the app; an entry imported again is updated, not duplicated. Backups are .zip files containing your data and photos, to keep in Drive, email or a USB key. Importing a backup replaces everything in the app.",
                "L'ajout d'entrées depuis un fichier conserve toutes les données existantes ; une entrée importée à nouveau est mise à jour, sans doublon. Les sauvegardes sont des fichiers .zip contenant vos données et photos, à garder sur Drive, par e-mail ou sur une clé USB. L'import d'une sauvegarde remplace toutes les données de l'application."
            ))
        }
        item {
            Spacer(Modifier.height(24.dp))
            Text("BMW Maintenance 1.6 · ${data.entries.count { it.type != EntryType.ODOMETER }} " + tr("entries", "entrées"), style = T.caption, modifier = Modifier.padding(start = 4.dp))
        }
    }
}

@Composable
fun HistoryScreen(data: AppData, today: LocalDate, onBack: () -> Unit, onEntry: (Entry) -> Unit) {
    val lang = LocalLang.current
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val entries = data.entries.filter { it.type != EntryType.ODOMETER }
        .sortedWith(compareByDescending<Entry> { it.date }.thenByDescending { it.km ?: 0 })
    val byMonth = entries.groupBy { Engine.date(it.date).withDayOfMonth(1) }
    val locale = Locale.forLanguageTag(lang)
    ScrollScreen(title = tr("History", "Historique"), bottomPad = bottom + 40.dp, onBack = onBack) {
        if (entries.isEmpty()) item { FootNote(tr("No entries yet.", "Aucune entrée.")) }
        byMonth.forEach { (month, list) ->
            item(key = "m$month") {
                val m = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }
                SectionHeader("$m ${month.year}")
            }
            item(key = "c$month") {
                Card { list.forEachIndexed { i, e -> EntryRow(e, data, lang, divider = i < list.lastIndex) { onEntry(e) } } }
            }
        }
    }
}

@Composable
fun OnboardingScreen(data: AppData, today: LocalDate, actions: Actions) {
    var langIdx by remember { mutableIntStateOf(if (data.settings.lang == "fr") 1 else 0) }
    val lang = if (langIdx == 1) "fr" else "en"
    var km by remember { mutableStateOf("") }
    var gearbox by remember { mutableStateOf("") }
    val last = Engine.lastReading(data)
    val kmVal = Fmt.parseInt(km)
    val tooLow = kmVal != null && last != null && kmVal < last.km
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    fun t(en: String, fr: String) = if (lang == "fr") fr else en

    Box(Modifier.fillMaxSize().background(C.bg).imePadding()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = top + 48.dp, bottom = bottom + 24.dp)
        ) {
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(com.carnet.app.R.drawable.ic_fg), null,
                modifier = Modifier.size(84.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).background(androidx.compose.ui.graphics.Color(0xFF0B1220)),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
            Spacer(Modifier.height(20.dp))
            Text("BMW Maintenance", style = T.largeTitle)
            Text(t("Maintenance log for your ${data.settings.carName}", "Carnet d'entretien de votre ${data.settings.carName}"), style = T.sub)
            Spacer(Modifier.height(28.dp))
            Segmented(listOf("English", "Français"), langIdx, { langIdx = it })
            Spacer(Modifier.height(24.dp))
            Card {
                Column(Modifier.fillMaxWidth()) {
                    FieldRow(
                        t("Odometer today", "Kilométrage actuel"), km, { km = it.filter(Char::isDigit).take(7) },
                        placeholder = Engine.currentKm(data, today)?.let { "≈ " + Fmt.num(it) } ?: "",
                        suffix = "km", keyboard = KeyboardType.Number,
                        error = if (tooLow) t("Lower than the last service (${Fmt.km(last!!.km)})", "Inférieur au dernier entretien (${Fmt.km(last!!.km)})") else null,
                    )
                    FieldRow(
                        t("Last gearbox service", "Dernière vidange boîte"), gearbox, { gearbox = it.filter(Char::isDigit).take(7) },
                        placeholder = t("optional", "facultatif"), suffix = "km", keyboard = KeyboardType.Number, divider = false,
                    )
                }
            }
            Text(
                t(
                    "After starting, log your most recent services with the + button. Each item's schedule starts from its last logged service.",
                    "Après le démarrage, saisissez vos derniers entretiens avec le bouton +. L'échéancier de chaque élément part de sa dernière intervention saisie."
                ),
                style = T.footnote, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
            Spacer(Modifier.height(28.dp))
            PrimaryButton(
                t("Start", "Commencer"),
                enabled = kmVal != null && !tooLow,
                onClick = { actions.finishOnboarding(lang, kmVal!!, Fmt.parseInt(gearbox)) },
            )
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().size(1.dp))
        }
    }
}
