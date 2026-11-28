package com.carnet.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Critically damped default spring (no overshoot). */
fun <T> calm() = spring<T>(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)

/** Scale feedback that starts on press-down, not on release. */
@Composable
fun Modifier.pressScale(onClick: () -> Unit, scale: Float = 0.96f, enabled: Boolean = true): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) scale else 1f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium), label = "press")
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

/** Row highlight that appears instantly on press. */
@Composable
fun Modifier.pressHighlight(onClick: (() -> Unit)?): Modifier {
    if (onClick == null) return this
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val bg by animateColorAsState(if (pressed) C.surface3 else Color.Transparent, spring(stiffness = if (pressed) 10_000f else Spring.StiffnessLow), label = "hl")
    return this.background(bg).clickable(interactionSource = src, indication = null, onClick = onClick)
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(C.surface),
        content = content,
    )
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 28.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(title, style = T.title3, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(action, style = T.callout.copy(color = C.blueText), modifier = Modifier.pressScale(onAction).padding(4.dp))
        }
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, size: Dp = 32.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.6f)) }
}

@Composable
fun Hairline(start: Dp = 16.dp) {
    Box(Modifier.padding(start = start).fillMaxWidth().height(0.5.dp).background(C.sep))
}

@Composable
fun ListRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tint: Color = C.blueText,
    trailing: String? = null,
    trailingColor: Color = C.text2,
    chevron: Boolean = false,
    divider: Boolean = true,
    titleColor: Color = C.text,
    extra: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth().pressHighlight(onClick)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) { IconBadge(icon, tint); Spacer(Modifier.width(12.dp)) }
            Column(Modifier.weight(1f)) {
                Text(title, style = T.body.copy(color = titleColor), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, style = T.footnote, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                Text(trailing, style = T.callout.copy(color = trailingColor, fontFeatureSettings = "tnum"), textAlign = TextAlign.End)
            }
            if (chevron) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = C.text3, modifier = Modifier.padding(start = 4.dp).size(20.dp))
            }
        }
        if (extra != null) Column(Modifier.padding(start = if (icon != null) 60.dp else 16.dp, end = 16.dp, bottom = 12.dp)) { extra() }
        if (divider) Hairline(if (icon != null) 60.dp else 16.dp)
    }
}

@Composable
fun ProgressLine(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), calm(), label = "prog")
    Box(modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(C.surface3)) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(CircleShape).background(color))
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true, color: Color = C.blue, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .pressScale(onClick, enabled = enabled)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) color else C.surface3),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.headline.copy(color = if (enabled) Color.White else C.text3)) }
}

@Composable
fun Pill(text: String, color: Color) {
    Text(
        text,
        style = T.caption.copy(color = color),
        modifier = Modifier.clip(CircleShape).background(color.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** iOS-style segmented control; the thumb slides on a critically damped spring. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(9.dp)).background(C.surface3.copy(alpha = 0.7f)).padding(2.dp)
    ) {
        val w = maxWidth / options.size
        val x by animateDpAsState(w * selected, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium), label = "seg")
        Box(Modifier.offset(x = x).width(w).fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(Color(0xFF5A5E66)))
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { i, o ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) { Text(o, style = T.footnote.copy(color = C.text, fontWeight = if (i == selected) androidx.compose.ui.text.font.FontWeight.SemiBold else null), maxLines = 1) }
            }
        }
    }
}

/** Inset-grouped form row: label on the left, editable value right-aligned. */
@Composable
fun FieldRow(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = "",
    suffix: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    error: String? = null,
    divider: Boolean = true,
) {
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = T.body, modifier = Modifier.padding(end = 12.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                if (value.isEmpty()) Text(placeholder, style = T.body.copy(color = C.text3), textAlign = TextAlign.End, maxLines = 1)
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = T.body.copy(color = C.text, textAlign = TextAlign.End),
                    cursorBrush = SolidColor(C.blueText),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (suffix != null) Text(" $suffix", style = T.body.copy(color = C.text2))
        }
        if (error != null) Text(error, style = T.footnote.copy(color = C.red), modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
        if (divider) Hairline()
    }
}

@Composable
fun MultilineField(value: String, onChange: (String) -> Unit, placeholder: String, divider: Boolean = false) {
    Column {
        Box(Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(16.dp)) {
            if (value.isEmpty()) Text(placeholder, style = T.body.copy(color = C.text3))
            BasicTextField(
                value = value, onValueChange = onChange,
                textStyle = T.body.copy(color = C.text),
                cursorBrush = SolidColor(C.blueText),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (divider) Hairline()
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, subtitle: String? = null, divider: Boolean = true) {
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = T.body)
                if (subtitle != null) Text(subtitle, style = T.footnote)
            }
            Switch(
                checked = checked, onCheckedChange = onChange,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = C.green, checkedThumbColor = Color.White, checkedBorderColor = C.green,
                    uncheckedTrackColor = C.surface3, uncheckedThumbColor = Color.White, uncheckedBorderColor = C.surface3,
                ),
            )
        }
        if (divider) Hairline()
    }
}

@Composable
fun TextAction(text: String, color: Color = C.blueText, style: TextStyle = T.body, enabled: Boolean = true, onClick: () -> Unit) {
    Text(
        text,
        style = style.copy(color = if (enabled) color else C.text3),
        modifier = Modifier.pressScale(onClick, enabled = enabled).padding(horizontal = 4.dp, vertical = 8.dp),
    )
}

@Composable
fun FootNote(text: String) {
    Text(text, style = T.footnote, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
}

@Composable
fun Bullets(items: List<String>, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach {
            Row {
                Box(Modifier.padding(top = 8.dp, end = 10.dp).size(5.dp).clip(CircleShape).background(color))
                Text(it, style = T.callout.copy(color = C.text))
            }
        }
    }
}
