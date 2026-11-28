package com.carnet.app

import android.Manifest
import android.app.Application
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.carnet.app.data.AppData
import com.carnet.app.data.Entry
import com.carnet.app.data.EntryType
import com.carnet.app.data.Repo
import com.carnet.app.data.ScheduleItem
import com.carnet.app.logic.Engine
import com.carnet.app.notify.Reminders
import com.carnet.app.ui.Actions
import com.carnet.app.ui.CarnetRoot
import com.carnet.app.ui.ConfirmDialog
import com.carnet.app.ui.LocalLang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class CarnetApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Reminders.setup(this)
    }
}

class MainActivity : ComponentActivity() {
    private var openOdometer by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        openOdometer = intent?.getBooleanExtra(Reminders.EXTRA_ODOMETER, false) == true
        val repo = Repo.get(this)
        setContent { Root(repo) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(Reminders.EXTRA_ODOMETER, false)) openOdometer = true
    }

    private fun checkReminders() {
        lifecycleScope.launch(Dispatchers.IO) { Reminders.check(applicationContext) }
    }

    @Composable
    private fun Root(repo: Repo) {
        val data by repo.data.collectAsStateWithLifecycle()
        var today by remember { mutableStateOf(LocalDate.now()) }
        var notifAllowed by remember { mutableStateOf(Reminders.canPost(this)) }
        var pendingImport by remember { mutableStateOf<AppData?>(null) }
        var pendingMerge by remember { mutableStateOf<List<Entry>?>(null) }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            today = LocalDate.now()
            notifAllowed = Reminders.canPost(this@MainActivity)
            checkReminders()
        }

        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            notifAllowed = Reminders.canPost(this)
            checkReminders()
        }
        val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                val ok = runCatching { repo.exportTo(uri) }.isSuccess
                toast(data.settings.lang, if (ok) "Backup saved" else "Export failed", if (ok) "Sauvegarde enregistrée" else "Échec de l'export")
            }
        }
        val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val d = repo.readBackup(uri)
                if (d == null) toast(data.settings.lang, "Not a valid backup file", "Fichier de sauvegarde invalide")
                else pendingImport = d
            }
        }

        val entriesImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val list = repo.readEntries(uri)
                if (list == null) toast(data.settings.lang, "No entries found in this file", "Aucune entrée trouvée dans ce fichier")
                else pendingMerge = list
            }
        }

        val actions = remember {
            object : Actions {
                override val notificationsAllowed: Boolean get() = notifAllowed
                override fun saveEntry(e: Entry) {
                    repo.update { d -> d.copy(entries = d.entries.filter { it.id != e.id } + e) }
                    checkReminders()
                }
                override fun deleteEntry(id: String) = repo.update { d -> d.copy(entries = d.entries.filter { it.id != id }) }
                override fun saveItem(item: ScheduleItem) {
                    repo.update { d ->
                        val exists = d.items.any { it.id == item.id }
                        d.copy(items = if (exists) d.items.map { if (it.id == item.id) item else it } else d.items + item)
                    }
                    checkReminders()
                }
                override fun deleteItem(id: String) = repo.update { d -> d.copy(items = d.items.filter { it.id != id }) }
                override fun setLang(lang: String) = repo.update { d -> d.copy(settings = d.settings.copy(lang = lang)) }
                override fun setCarName(name: String) = repo.update { d -> d.copy(settings = d.settings.copy(carName = name)) }
                override fun setOdometer(km: Int) = saveEntry(
                    Entry(id = Engine.newId(), type = EntryType.ODOMETER, date = LocalDate.now().toString(), km = km)
                )
                override fun finishOnboarding(lang: String, km: Int, gearboxKm: Int?) {
                    repo.update { d ->
                        d.copy(
                            settings = d.settings.copy(lang = lang, onboarded = true),
                            entries = d.entries + Entry(id = Engine.newId(), type = EntryType.ODOMETER, date = LocalDate.now().toString(), km = km),
                            items = d.items.map { if (it.id == "gearbox" && gearboxKm != null) it.copy(baseKm = gearboxKm) else it },
                        )
                    }
                    if (!Reminders.canPost(this@MainActivity)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                override fun exportData() = exporter.launch("bmw-maintenance-backup-${LocalDate.now()}.json")
                override fun importData() = importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                override fun importEntries() = entriesImporter.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                override fun requestNotifications() = permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        CarnetRoot(data, today, actions, openOdometer = openOdometer, onOdometerHandled = { openOdometer = false })

        pendingMerge?.let { list ->
            androidx.compose.runtime.CompositionLocalProvider(LocalLang provides data.settings.lang) {
                com.carnet.app.ui.CarnetTheme {
                    val fr = data.settings.lang == "fr"
                    val existing = data.entries.map { it.id }.toSet()
                    val updated = list.count { it.id in existing }
                    val added = list.size - updated
                    ConfirmDialog(
                        title = if (fr) "Ajouter ${list.size} entrées ?" else "Add ${list.size} entries?",
                        text = if (fr) "$added nouvelles, $updated mises à jour. Les autres données sont conservées."
                        else "$added new, $updated updated. Everything else is kept.",
                        confirm = if (fr) "Ajouter" else "Add",
                        confirmColor = com.carnet.app.ui.C.blueText,
                        onConfirm = {
                            repo.mergeEntries(list)
                            pendingMerge = null
                            checkReminders()
                            toast(data.settings.lang, "Entries added", "Entrées ajoutées")
                        },
                        onDismiss = { pendingMerge = null },
                    )
                }
            }
        }

        pendingImport?.let { incoming ->
            androidx.compose.runtime.CompositionLocalProvider(LocalLang provides data.settings.lang) {
                com.carnet.app.ui.CarnetTheme {
                    val fr = data.settings.lang == "fr"
                    val n = incoming.entries.count { it.type != EntryType.ODOMETER }
                    ConfirmDialog(
                        title = if (fr) "Remplacer toutes les données ?" else "Replace all data?",
                        text = if (fr) "La sauvegarde contient $n entrées. Les données actuelles de l'application seront remplacées."
                        else "The backup has $n entries. Everything currently in the app will be replaced.",
                        confirm = if (fr) "Remplacer" else "Replace",
                        onConfirm = {
                            repo.replaceWith(incoming.copy(settings = incoming.settings.copy(onboarded = true)))
                            pendingImport = null
                            toast(data.settings.lang, "Backup restored", "Sauvegarde restaurée")
                        },
                        onDismiss = { pendingImport = null },
                    )
                }
            }
        }
    }

    private fun toast(lang: String, en: String, fr: String) =
        Toast.makeText(this, if (lang == "fr") fr else en, Toast.LENGTH_SHORT).show()
}

