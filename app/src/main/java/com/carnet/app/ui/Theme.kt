package com.carnet.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.carnet.app.logic.State

object C {
    val bg = Color(0xFF000000)
    val surface = Color(0xFF15171B)
    val surface2 = Color(0xFF1F2227)
    val surface3 = Color(0xFF2A2D33)
    val sep = Color(0xFF2B2F36)
    val text = Color(0xFFF5F5F7)
    val text2 = Color(0xFF9BA1AB)
    val text3 = Color(0xFF6A707A)
    val blue = Color(0xFF1C69D4)
    val blueText = Color(0xFF5B9DF2)
    val green = Color(0xFF30D158)
    val amber = Color(0xFFFF9F0A)
    val red = Color(0xFFFF453A)
    val bar = Color(0xFF111316).copy(alpha = 0.94f)

    fun state(s: State): Color = when (s) {
        State.OVERDUE -> red
        State.SOON -> amber
        State.OK -> green
        State.UNKNOWN -> text3
        State.OFF -> text3
    }
}

/** Type scale with size-specific tracking: tighter as text grows. */
object T {
    private val tnum = "tnum"
    val largeTitle = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = C.text)
    val hero = TextStyle(fontSize = 44.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.2).sp, color = C.text, fontFeatureSettings = tnum)
    val title2 = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, color = C.text)
    val title3 = TextStyle(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, color = C.text)
    val headline = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, color = C.text)
    val body = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.2).sp, color = C.text)
    val callout = TextStyle(fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = (-0.1).sp, color = C.text)
    val sub = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = (-0.1).sp, color = C.text2)
    val footnote = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, color = C.text2)
    val caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp, color = C.text3)
    val num = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, color = C.text, fontFeatureSettings = tnum)
}

val LocalLang = staticCompositionLocalOf { "en" }

@Composable
fun tr(en: String, fr: String): String = if (LocalLang.current == "fr") fr else en

@Composable
fun CarnetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.blue,
            onPrimary = Color.White,
            background = C.bg,
            onBackground = C.text,
            surface = C.surface,
            onSurface = C.text,
            surfaceVariant = C.surface2,
            onSurfaceVariant = C.text2,
            surfaceContainerHigh = C.surface2,
            surfaceContainerHighest = C.surface3,
            surfaceContainer = C.surface,
            outline = C.sep,
            secondaryContainer = C.blue.copy(alpha = 0.25f),
            onSecondaryContainer = C.text,
        ),
        typography = Typography(bodyLarge = T.body, bodyMedium = T.callout, titleLarge = T.title2, labelLarge = T.headline),
        content = content,
    )
}
