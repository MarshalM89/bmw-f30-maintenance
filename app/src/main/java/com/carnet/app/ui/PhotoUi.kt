package com.carnet.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.carnet.app.data.Photos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun rememberPhoto(name: String, px: Int): ImageBitmap? {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, name, px) {
        value = withContext(Dispatchers.IO) { Photos.load(ctx, name, px) }
    }
    return bmp
}

/** Square thumbnail; decodes off the main thread and fades in. */
@Composable
fun PhotoThumb(name: String, size: Dp, modifier: Modifier = Modifier, corner: Dp = 10.dp) {
    val px = with(LocalDensity.current) { (size * 2).roundToPx() }
    val bmp = rememberPhoto(name, px)
    val a by animateFloatAsState(if (bmp != null) 1f else 0f, tween(180), label = "thumb")
    Box(modifier.size(size).clip(RoundedCornerShape(corner)).background(C.surface3)) {
        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = a })
    }
}

/** Small row of thumbnails for list rows. */
@Composable
fun PhotoPreviewRow(names: List<String>) {
    if (names.isEmpty()) return
    Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        names.take(4).forEach { PhotoThumb(it, 40.dp, corner = 8.dp) }
        if (names.size > 4) Text("+${names.size - 4}", style = T.footnote)
    }
}

/** Form section: camera and gallery tiles, then photos, newest first. */
@Composable
fun PhotoStrip(names: List<String>, busy: Boolean, onCamera: () -> Unit, onGallery: () -> Unit, onOpen: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AddTile(Icons.Rounded.PhotoCamera, tr("Camera", "Appareil"), onCamera)
        AddTile(Icons.Rounded.PhotoLibrary, tr("Gallery", "Galerie"), onGallery)
        if (busy) Box(Modifier.size(88.dp).clip(RoundedCornerShape(14.dp)).background(C.surface), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = C.blueText, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        }
        names.asReversed().forEach { n -> PhotoThumb(n, 88.dp, Modifier.pressScale({ onOpen(names.indexOf(n)) }), corner = 14.dp) }
    }
}

@Composable
private fun AddTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.size(88.dp).pressScale(onClick).clip(RoundedCornerShape(14.dp)).background(C.surface),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = C.blueText, modifier = Modifier.size(26.dp))
        Text(label, style = T.caption.copy(color = C.blueText), modifier = Modifier.padding(top = 4.dp))
    }
}

/** Full-screen viewer: swipe between photos, pinch or double-tap to zoom, tap to show or hide controls. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoViewer(names: List<String>, start: Int, onDismiss: () -> Unit, onRemove: ((String) -> Unit)? = null) {
    if (names.isEmpty()) return
    val pager = rememberPagerState(initialPage = start.coerceIn(0, names.lastIndex)) { names.size }
    var chrome by remember { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)) {
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(160)) + scaleIn(spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.94f),
            exit = fadeOut(tween(120)),
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                HorizontalPager(state = pager, userScrollEnabled = !zoomed, modifier = Modifier.fillMaxSize(), key = { names[it] }) { page ->
                    ZoomableImage(names[page], onTap = { chrome = !chrome }, onZoomChange = { if (page == pager.currentPage) zoomed = it })
                }
                val ca by animateFloatAsState(if (chrome) 1f else 0f, tween(160), label = "chrome")
                Row(
                    Modifier.fillMaxWidth().graphicsLayer { alpha = ca }.background(Color.Black.copy(alpha = 0.55f))
                        .height(56.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).pressScale(onDismiss, enabled = chrome), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, tr("Close", "Fermer"), tint = Color.White)
                    }
                    Text("${pager.currentPage + 1} / ${names.size}", style = T.headline.copy(color = Color.White), modifier = Modifier.weight(1f).padding(start = 8.dp))
                    if (onRemove != null) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).pressScale({ onRemove(names[pager.currentPage]) }, enabled = chrome),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Delete, tr("Remove photo", "Retirer la photo"), tint = C.red) }
                    }
                }
                if (onRemove != null) {
                    Row(
                        Modifier.align(Alignment.BottomCenter)
                            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 96.dp)
                            .graphicsLayer { alpha = ca }
                            .clip(CircleShape).background(Color(0xFF2A2D33).copy(alpha = 0.9f))
                            .pressScale({ onRemove(names[pager.currentPage]) }, enabled = chrome)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Delete, null, tint = C.red, modifier = Modifier.size(20.dp))
                        Text(tr("Remove photo", "Retirer la photo"), style = T.callout.copy(color = C.red), modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableImage(name: String, onTap: () -> Unit, onZoomChange: (Boolean) -> Unit) {
    val px = with(LocalDensity.current) { 1600.dp.roundToPx() }.coerceAtMost(2048)
    val bmp = rememberPhoto(name, px)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var animate by remember { mutableStateOf(false) }
    val s by animateFloatAsState(scale, if (animate) spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow) else spring(stiffness = 100_000f), label = "z",
        finishedListener = { animate = false })
    val ox by animateFloatAsState(offset.x, if (animate) spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow) else spring(stiffness = 100_000f), label = "x")
    val oy by animateFloatAsState(offset.y, if (animate) spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow) else spring(stiffness = 100_000f), label = "y")
    Box(
        Modifier.fillMaxSize()
            .pointerInput(name) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { p ->
                        animate = true
                        if (scale > 1f) { scale = 1f; offset = Offset.Zero; onZoomChange(false) }
                        else {
                            scale = 2.5f
                            offset = Offset((size.width / 2f - p.x) * 1.5f, (size.height / 2f - p.y) * 1.5f)
                            onZoomChange(true)
                        }
                    },
                )
            }
            .pointerInput(name) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val ev = awaitPointerEvent()
                        if (ev.changes.size > 1 || scale > 1f) {
                            animate = false
                            scale = (scale * ev.calculateZoom()).coerceIn(1f, 5f)
                            val maxX = size.width * (scale - 1f) / 2f
                            val maxY = size.height * (scale - 1f) / 2f
                            val o = if (scale > 1f) offset + ev.calculatePan() else Offset.Zero
                            offset = Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
                            onZoomChange(scale > 1f)
                            ev.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (ev.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (bmp == null) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
        else Image(
            bmp, null, contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = s; scaleY = s; translationX = ox; translationY = oy },
        )
    }
}
