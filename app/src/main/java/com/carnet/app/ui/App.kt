package com.carnet.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carnet.app.data.AppData
import com.carnet.app.data.Entry
import com.carnet.app.data.EntryType
import com.carnet.app.data.PaperKind
import com.carnet.app.data.ScheduleItem
import java.time.LocalDate

interface Actions {
    val notificationsAllowed: Boolean
    fun saveEntry(e: Entry)
    fun deleteEntry(id: String)
    fun saveItem(item: ScheduleItem)
    fun deleteItem(id: String)
    fun setLang(lang: String)
    fun setCarName(name: String)
    fun setOdometer(km: Int)
    fun finishOnboarding(lang: String, km: Int, gearboxKm: Int?)
    fun exportData()
    fun importData()
    fun importEntries()
    fun requestNotifications()
}

object NoActions : Actions {
    override val notificationsAllowed = true
    override fun saveEntry(e: Entry) {}
    override fun deleteEntry(id: String) {}
    override fun saveItem(item: ScheduleItem) {}
    override fun deleteItem(id: String) {}
    override fun setLang(lang: String) {}
    override fun setCarName(name: String) {}
    override fun setOdometer(km: Int) {}
    override fun finishOnboarding(lang: String, km: Int, gearboxKm: Int?) {}
    override fun exportData() {}
    override fun importData() {}
    override fun importEntries() {}
    override fun requestNotifications() {}
}

sealed interface Sheet {
    data object Picker : Sheet
    data class Form(
        val type: EntryType,
        val existing: Entry? = null,
        val paperKind: PaperKind? = null,
        val itemIds: List<String> = emptyList(),
    ) : Sheet
    data class Item(val id: String) : Sheet
    data object Odometer : Sheet
    data object NewItem : Sheet
}

enum class Screen { MAIN, HISTORY, SETTINGS }

val TAB_BAR = 56.dp

@Composable
fun CarnetRoot(data: AppData, today: LocalDate, actions: Actions, openOdometer: Boolean = false, onOdometerHandled: () -> Unit = {}) {
    androidx.compose.runtime.CompositionLocalProvider(LocalLang provides data.settings.lang) {
        CarnetTheme {
            Box(Modifier.fillMaxSize().background(C.bg)) {
                Crossfade(data.settings.onboarded, animationSpec = tween(300), label = "onb") { done ->
                    if (!done) OnboardingScreen(data, today, actions)
                    else CarnetMain(data, today, actions, openOdometer = openOdometer, onOdometerHandled = onOdometerHandled)
                }
            }
        }
    }
}

@Composable
fun CarnetMain(
    data: AppData,
    today: LocalDate,
    actions: Actions,
    startTab: Int = 0,
    startScreen: Screen = Screen.MAIN,
    openOdometer: Boolean = false,
    onOdometerHandled: () -> Unit = {},
) {
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    var screen by remember { mutableStateOf(startScreen) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    androidx.compose.runtime.LaunchedEffect(openOdometer) {
        if (openOdometer) { sheet = Sheet.Odometer; onOdometerHandled() }
    }

    BackHandler(enabled = screen != Screen.MAIN) { screen = Screen.MAIN }
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentBottom = TAB_BAR + bottomInset + 96.dp

    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            val spec = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)
            if (targetState != Screen.MAIN) {
                (slideInHorizontally(spec) { it } + fadeIn(tween(150))) togetherWith (slideOutHorizontally(spec) { -it / 4 } + fadeOut(tween(200)))
            } else {
                (slideInHorizontally(spec) { -it / 4 } + fadeIn(tween(200))) togetherWith (slideOutHorizontally(spec) { it } + fadeOut(tween(150)))
            }
        },
        label = "screen",
    ) { s ->
        when (s) {
            Screen.HISTORY -> HistoryScreen(data, today, onBack = { screen = Screen.MAIN }, onEntry = { sheet = Sheet.Form(it.type, it) })
            Screen.SETTINGS -> SettingsScreen(data, actions, onBack = { screen = Screen.MAIN })
            Screen.MAIN -> Box(Modifier.fillMaxSize().background(C.bg)) {
                Crossfade(tab, animationSpec = tween(160), label = "tab") { t ->
                    when (t) {
                        0 -> OverviewScreen(
                            data, today, contentBottom,
                            onSettings = { screen = Screen.SETTINGS },
                            onOdometer = { sheet = Sheet.Odometer },
                            onSchedule = { tab = 1 },
                            onHistory = { screen = Screen.HISTORY },
                            onItem = { sheet = Sheet.Item(it) },
                            onPaper = { sheet = Sheet.Form(EntryType.PAPER, paperKind = it) },
                            onEntry = { sheet = Sheet.Form(it.type, it) },
                        )
                        1 -> ScheduleScreen(data, today, contentBottom, onItem = { sheet = Sheet.Item(it) }, onNewItem = { sheet = Sheet.NewItem })
                        2 -> CarScreen(
                            data, today, contentBottom,
                            onTyres = { sheet = Sheet.Form(EntryType.TYRES) },
                            onPaper = { sheet = Sheet.Form(EntryType.PAPER, paperKind = it) },
                            onOdometer = { sheet = Sheet.Odometer },
                        )
                        else -> AdviceScreen(contentBottom, onItem = { sheet = Sheet.Item(it) })
                    }
                }
                AddButton(Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = TAB_BAR + bottomInset + 16.dp)) { sheet = Sheet.Picker }
                TabBar(tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    when (val sh = sheet) {
        null -> {}
        Sheet.Picker -> TypePickerSheet(onDismiss = { sheet = null }, onPick = { sheet = Sheet.Form(it) })
        is Sheet.Form -> EntryFormSheet(sh, data, today, actions, onDismiss = { sheet = null })
        is Sheet.Item -> ItemSheet(sh.id, data, today, actions, onDismiss = { sheet = null }, onMarkDone = { sheet = Sheet.Form(EntryType.SERVICE, itemIds = listOf(sh.id)) })
        Sheet.Odometer -> OdometerSheet(data, today, actions, onDismiss = { sheet = null })
        Sheet.NewItem -> NewItemSheet(actions, onDismiss = { sheet = null })
    }
}

@Composable
private fun AddButton(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(58.dp)
            .pressScale(onClick, scale = 0.9f)
            .shadow(16.dp, CircleShape, ambientColor = C.blue, spotColor = C.blue)
            .clip(CircleShape)
            .background(C.blue),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.Add, contentDescription = tr("New entry", "Nouvelle entrée"), tint = Color.White, modifier = Modifier.size(30.dp)) }
}

@Composable
private fun TabBar(tab: Int, onTab: (Int) -> Unit, modifier: Modifier) {
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tabs = listOf(
        Icons.Rounded.Speed to tr("Overview", "Aperçu"),
        Icons.Rounded.Build to tr("Maintenance", "Entretien"),
        Icons.Rounded.DirectionsCar to tr("My car", "Ma voiture"),
        Icons.Rounded.Lightbulb to tr("Advice", "Conseils"),
    )
    Column(modifier.fillMaxWidth().background(C.bar)) {
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(C.sep))
        Row(Modifier.fillMaxWidth().height(TAB_BAR)) {
            tabs.forEachIndexed { i, (icon, label) ->
                val sel = i == tab
                val tint = if (sel) C.blueText else C.text3
                Column(
                    Modifier.weight(1f).height(TAB_BAR).pressScale({ onTab(i) }, scale = 0.9f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(25.dp))
                    Text(label, style = T.caption.copy(color = tint, fontSize = 10.sp, letterSpacing = 0.15.sp))
                }
            }
        }
        Spacer(Modifier.height(bottom))
    }
}

/** Large-title page: the title scrolls away and a compact translucent bar fades in. */
@Composable
fun ScrollScreen(
    title: String,
    bottomPad: Dp,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val state = rememberLazyListState()
    val collapsed by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 70 } }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val a by animateFloatAsState(if (collapsed) 1f else 0f, calm(), label = "bar")
    Box(Modifier.fillMaxSize().background(C.bg)) {
        LazyColumn(
            state = state,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 44.dp, bottom = bottomPad),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "title") {
                Column(Modifier.padding(start = 4.dp, bottom = 4.dp)) {
                    Text(title, style = T.largeTitle)
                    if (subtitle != null) Text(subtitle, style = T.sub)
                }
            }
            content()
        }
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(top + 44.dp).background(C.bar.copy(alpha = 0.94f * a))) {
                Box(Modifier.fillMaxWidth().padding(top = top).height(44.dp)) {
                    if (onBack != null) {
                        Row(
                            Modifier.align(Alignment.CenterStart).padding(start = 6.dp).pressScale(onBack),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = C.blueText, modifier = Modifier.size(32.dp))
                            Text(tr("Back", "Retour"), style = T.body.copy(color = C.blueText))
                        }
                    }
                    Text(title, style = T.headline, modifier = Modifier.align(Alignment.Center).graphicsLayer { alpha = a })
                    if (trailing != null) Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) { trailing() }
                }
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(C.sep.copy(alpha = a)))
        }
    }
}
