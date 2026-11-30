package com.carnet.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.carnet.app.data.AppData
import com.carnet.app.data.Axle
import com.carnet.app.data.Entry
import com.carnet.app.data.EntryType
import com.carnet.app.data.PaperKind
import com.carnet.app.data.Seed
import com.carnet.app.data.TyreAction
import com.carnet.app.ui.C
import com.carnet.app.ui.CarnetMain
import com.carnet.app.ui.CarnetRoot
import com.carnet.app.ui.CarnetTheme
import com.carnet.app.ui.EntryForm
import com.carnet.app.ui.LocalLang
import com.carnet.app.ui.NoActions
import com.carnet.app.ui.Screen
import com.carnet.app.ui.Sheet
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h1700dp-xxhdpi", application = android.app.Application::class)
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()
    private val today = LocalDate.of(2026, 11, 27)

    private fun sample(lang: String = "en"): AppData {
        val s = Seed.initial()
        return s.copy(
            settings = s.settings.copy(onboarded = true, lang = lang),
            items = s.items.map { if (it.id == "gearbox") it.copy(baseKm = 250_000) else it },
            entries = listOf(
                Entry("v1", EntryType.OIL, "2025-11-05", km = 266_500, cost = 950.0, oilBrand = "Castrol Edge", oilViscosity = "5W-30",
                    itemsDone = listOf("oil", "air_filter", "fuel_filter", "cabin_filter", "alignment", "rotation")),
                Entry("v2", EntryType.OIL, "2026-06-20", km = 276_500, cost = 1650.0, oilBrand = "Castrol Edge", oilViscosity = "5W-30",
                    itemsDone = listOf("oil", "air_filter", "silentblocs", "rear_pads", "alignment", "rotation")),

                Entry("f1", EntryType.FUEL, "2026-10-30", km = 283_100, litres = 52.0, cost = 676.0),
                Entry("f2", EntryType.FUEL, "2026-11-10", km = 283_850, litres = 20.0, cost = 262.0, fullTank = false),
                Entry("f3", EntryType.FUEL, "2026-11-22", km = 284_480, litres = 36.5, cost = 474.5),
                Entry("o", EntryType.ODOMETER, "2026-11-24", km = 284_620),
                Entry("h", EntryType.SERVICE, "2026-11-25", km = 284_700, cost = 600.0, title = "Water hose replaced", photos = listOf("p1.jpg", "p2.jpg", "p3.jpg")),
                Entry("p1", EntryType.PAPER, "2026-01-02", cost = 4200.0, paperKind = PaperKind.INSURANCE, validUntil = "2026-12-18"),
                Entry("p2", EntryType.PAPER, "2026-01-20", cost = 700.0, paperKind = PaperKind.VIGNETTE, validUntil = "2027-01-31"),
                Entry("t1", EntryType.TYRES, "2025-06-10", km = 255_000, tyreAction = TyreAction.NEW, axle = Axle.BOTH, tyreBrand = "Pirelli Cinturato P7", tyreSize = "225/50 R17 RFT", tyreDot = "1225", treadMm = 8.0),
                Entry("t2", EntryType.TYRES, "2026-11-01", tyreAction = TyreAction.TREAD, axle = Axle.FRONT, treadMm = 4.6),
                Entry("t3", EntryType.TYRES, "2026-11-01", tyreAction = TyreAction.TREAD, axle = Axle.REAR, treadMm = 5.4),
            ),
        )
    }

    private fun samplePhotos() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        listOf("p1.jpg" to 0xFF8A9BB0.toInt(), "p2.jpg" to 0xFF3A4A5E.toInt(), "p3.jpg" to 0xFFD9D4C7.toInt()).forEach { (n, c) ->
            val b = android.graphics.Bitmap.createBitmap(800, 600, android.graphics.Bitmap.Config.ARGB_8888)
            val cv = android.graphics.Canvas(b); cv.drawColor(c)
            val pt = android.graphics.Paint().apply { color = 0xFF1C69D4.toInt(); strokeWidth = 40f }
            cv.drawLine(0f, 0f, 800f, 600f, pt)
            com.carnet.app.data.Photos.file(ctx, n).outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) }
        }
    }

    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/shots/$name.png")

    @Test fun photoForm() {
        samplePhotos()
        val e = sample().entries.first { it.id == "h" }
        form(Sheet.Form(EntryType.SERVICE, e)); shot("13-form-photos")
    }
    @Test fun photoViewer() {
        samplePhotos()
        rule.setContent { Wrap { com.carnet.app.ui.PhotoViewer(listOf("p1.jpg", "p2.jpg", "p3.jpg"), 1, onDismiss = {}, onRemove = {}) } }
        rule.waitForIdle()
        com.github.takahirom.roborazzi.captureScreenRoboImage("build/shots/14-viewer.png")
    }
    @Test fun overview() { samplePhotos(); rule.setContent { CarnetRoot(sample(), today, NoActions) }; shot("01-overview") }
    @Test fun overviewFr() { rule.setContent { CarnetRoot(sample("fr"), today, NoActions) }; shot("02-overview-fr") }
    @Test fun schedule() { rule.setContent { Wrap { CarnetMain(sample(), today, NoActions, startTab = 1) } }; shot("03-schedule") }
    @Test fun car() { rule.setContent { Wrap { CarnetMain(sample(), today, NoActions, startTab = 2) } }; shot("04-car") }
    @Test fun advice() { rule.setContent { Wrap { CarnetMain(sample(), today, NoActions, startTab = 3) } }; shot("05-advice") }
    @Test fun settings() { rule.setContent { Wrap { CarnetMain(sample(), today, NoActions, startScreen = Screen.SETTINGS) } }; shot("06-settings") }
    @Test fun history() { rule.setContent { Wrap { CarnetMain(sample(), today, NoActions, startScreen = Screen.HISTORY) } }; shot("07-history") }
    @Test fun onboarding() { rule.setContent { CarnetRoot(Seed.initial(), today, NoActions) }; shot("08-onboarding") }
    @Test fun oilForm() { form(Sheet.Form(EntryType.OIL)); shot("09-form-oil") }
    @Test fun fuelForm() { form(Sheet.Form(EntryType.FUEL)); shot("10-form-fuel") }
    @Test fun serviceForm() { form(Sheet.Form(EntryType.SERVICE, itemIds = listOf("timing_chain"))); shot("11-form-service") }
    @Test fun tyreForm() { form(Sheet.Form(EntryType.TYRES)); shot("12-form-tyres") }

    @Test fun icon() {
        rule.setContent {
            androidx.compose.foundation.layout.Row(Modifier.background(androidx.compose.ui.graphics.Color(0xFF3A3A3C))) {
                listOf(androidx.compose.foundation.shape.CircleShape, androidx.compose.foundation.shape.RoundedCornerShape(28)).forEach { sh ->
                    androidx.compose.foundation.Image(
                        androidx.compose.ui.res.painterResource(com.carnet.app.R.drawable.ic_fg), null,
                        modifier = Modifier.padding(16.dp).size(180.dp).clip(sh).background(androidx.compose.ui.graphics.Color(0xFF0B1220)),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    )
                }
            }
        }
        shot("00-icon")
    }

    private fun form(sh: Sheet.Form) = rule.setContent {
        Wrap { Column(Modifier.fillMaxSize().background(com.carnet.app.ui.SheetBg)) { EntryForm(sh, sample(), today, NoActions) {} } }
    }

    @androidx.compose.runtime.Composable
    private fun Wrap(content: @androidx.compose.runtime.Composable () -> Unit) {
        CompositionLocalProvider(LocalLang provides "en") { CarnetTheme { Column(Modifier.fillMaxSize().background(C.bg)) { content() } } }
    }
}
