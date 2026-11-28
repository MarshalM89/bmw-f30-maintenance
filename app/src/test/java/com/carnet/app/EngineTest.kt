package com.carnet.app

import com.carnet.app.data.AppData
import com.carnet.app.data.Axle
import com.carnet.app.data.Entry
import com.carnet.app.data.EntryType
import com.carnet.app.data.PaperKind
import com.carnet.app.data.Repo
import com.carnet.app.data.Seed
import com.carnet.app.data.TyreAction
import com.carnet.app.logic.Engine
import com.carnet.app.logic.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EngineTest {
    private val today = LocalDate.of(2026, 11, 27)
    private fun odo(km: Int, date: String = today.toString()) = Entry(id = "o$km", type = EntryType.ODOMETER, date = date, km = km)
    private fun AppData.plus(vararg e: Entry) = copy(entries = entries + e)
    private fun status(d: AppData, id: String) = Engine.itemStatus(d, d.items.first { it.id == id }, today)

    /** Fictional history: two visits 308 days and 16,000 km apart. */
    private fun withHistory(): AppData = Seed.initial().plus(
        Entry("v1", EntryType.OIL, "2025-09-10", km = 250_000,
            itemsDone = listOf("oil", "air_filter", "fuel_filter", "cabin_filter", "alignment", "rotation")),
        Entry("v2", EntryType.OIL, "2026-07-15", km = 266_000,
            itemsDone = listOf("oil", "air_filter", "silentblocs", "rear_pads", "alignment", "rotation")),
    )

    @Test fun freshInstallHasNoHistory() {
        val d = Seed.initial()
        assertTrue(d.entries.isEmpty())
        assertTrue(d.items.all { Engine.itemStatus(d, it, today).state == State.UNKNOWN })
        assertNull(Engine.currentKm(d, today))
    }

    @Test fun legacyPreloadedVisitsAreRemovedOnLoad() {
        val old = withHistory().plus(Entry("seed-legacy", EntryType.OIL, "2025-01-01", km = 1, itemsDone = listOf("oil")))
        val back = Repo.decode(Repo.json.encodeToString(AppData.serializer(), old))
        assertTrue(back.entries.none { it.id.startsWith("seed-") })
        assertEquals(old.entries.size - 1, back.entries.size)
    }

    @Test fun historyDrivesSchedule() {
        val d = withHistory()
        val oil = status(d, "oil")
        assertEquals(266_000, oil.lastKm)
        assertEquals(276_000, oil.dueKm)
        assertEquals(State.OK, oil.state)
        assertEquals(250_000, status(d, "fuel_filter").lastKm)
        assertEquals(250_000, status(d, "cabin_filter").lastKm)
        assertEquals(266_000, status(d, "silentblocs").lastKm)
        assertEquals(266_000, status(d, "rear_pads").lastKm)
        // Not logged yet
        assertEquals(State.UNKNOWN, status(d, "timing_chain").state)
        assertEquals(State.UNKNOWN, status(d, "gearbox").state)
    }

    @Test fun projectsMileageFromDrivingRate() {
        val d = withHistory()
        // 16,000 km over 308 days ≈ 51.9 km/day, 135 days since the last reading
        val km = Engine.currentKm(d, today)!!
        assertTrue(km in 272_900..273_150)
        assertTrue(Engine.isEstimated(d, today))
        val withReading = d.plus(odo(272_000))
        assertEquals(272_000, Engine.currentKm(withReading, today))
        assertFalse(Engine.isEstimated(withReading, today))
    }

    @Test fun kmHeadsUpsFireOnceEach() {
        var d = withHistory().plus(odo(275_600))
        assertEquals(State.SOON, status(d, "oil").state)
        val first = Engine.pendingAlerts(d, today).filter { it.keys.first().startsWith("i:oil") }
        assertEquals(1, first.size) // 1,000 and 500 crossed together → one notification
        assertTrue(first[0].titleEn.contains("400 km"))
        d = d.copy(firedAlerts = first.flatMap { it.keys })
        assertTrue(Engine.pendingAlerts(d, today).none { it.keys.first().startsWith("i:oil") })
        d = d.plus(odo(275_850))
        val third = Engine.pendingAlerts(d, today).filter { it.keys.first().startsWith("i:oil") }
        assertEquals(1, third.size)
        assertTrue(third[0].keys.any { it.endsWith(":200") })
        d = d.copy(firedAlerts = d.firedAlerts + third.flatMap { it.keys }).plus(odo(276_100))
        val due = Engine.pendingAlerts(d, today).filter { it.keys.first().startsWith("i:oil") }
        assertEquals("Engine oil & filter is due", due.single().titleEn)
        assertEquals(State.OVERDUE, status(d, "oil").state)
    }

    @Test fun newOilChangeResetsCycleAndAlerts() {
        var d = withHistory().plus(odo(276_100))
        d = d.copy(firedAlerts = Engine.pendingAlerts(d, today).flatMap { it.keys })
        d = d.plus(Entry(id = "x", type = EntryType.OIL, date = today.toString(), km = 276_150, itemsDone = listOf("oil")))
        val oil = status(d, "oil")
        assertEquals(286_150, oil.dueKm)
        assertEquals(State.OK, oil.state)
        assertTrue(Engine.pendingAlerts(d, today).none { it.keys.first().startsWith("i:oil") })
    }

    @Test fun manualBaseKmForPreLogWork() {
        val d = withHistory().let { s -> s.copy(items = s.items.map { if (it.id == "gearbox") it.copy(baseKm = 250_000) else it }) }
        assertEquals(330_000, status(d, "gearbox").dueKm)
    }

    @Test fun fullToFullConsumption() {
        val d = AppData(entries = listOf(
            Entry("a", EntryType.FUEL, "2026-01-01", km = 10_000, litres = 50.0, cost = 650.0, fullTank = true),
            Entry("b", EntryType.FUEL, "2026-01-05", km = 10_300, litres = 20.0, cost = 260.0, fullTank = false),
            Entry("c", EntryType.FUEL, "2026-01-10", km = 10_800, litres = 30.0, cost = 390.0, fullTank = true),
        ))
        val f = Engine.fuelStats(d)
        assertEquals(6.25, f.avgL100!!, 0.001) // (20 + 30) L over 800 km
        assertEquals(650.0 / 800, f.fuelCostPerKm!!, 0.0001)
        assertEquals(1, f.segments)
    }

    @Test fun consumptionNeedsTwoFullTanks() {
        val d = AppData(entries = listOf(Entry("a", EntryType.FUEL, "2026-01-01", km = 10_000, litres = 50.0)))
        assertNull(Engine.fuelStats(d).avgL100)
    }

    @Test fun paperworkDayThresholds() {
        fun paper(until: LocalDate) = AppData(
            settings = withHistory().settings,
            entries = listOf(Entry("p", EntryType.PAPER, "2026-01-01", paperKind = PaperKind.INSURANCE, validUntil = until.toString()))
        )
        assertTrue(Engine.pendingAlerts(paper(today.plusDays(45)), today).isEmpty())
        val in20 = Engine.pendingAlerts(paper(today.plusDays(20)), today).single()
        assertTrue(in20.titleEn.contains("20 days"))
        assertEquals(State.SOON, Engine.paperStatus(paper(today.plusDays(20)), PaperKind.INSURANCE, today).state)
        assertTrue(Engine.pendingAlerts(paper(today.plusDays(1)), today).single().titleEn.contains("tomorrow"))
        assertEquals(State.OVERDUE, Engine.paperStatus(paper(today.minusDays(2)), PaperKind.INSURANCE, today).state)
    }

    @Test fun tyreRotationSwapsAxles() {
        val d = AppData(entries = listOf(
            Entry("1", EntryType.TYRES, "2026-01-01", km = 270_000, tyreAction = TyreAction.NEW, axle = Axle.FRONT, tyreBrand = "Pirelli", tyreDot = "2423"),
            Entry("2", EntryType.TYRES, "2026-01-01", km = 270_000, tyreAction = TyreAction.NEW, axle = Axle.REAR, tyreBrand = "Michelin"),
            Entry("3", EntryType.TYRES, "2026-03-01", km = 275_000, tyreAction = TyreAction.ROTATION),
            Entry("4", EntryType.TYRES, "2026-04-01", tyreAction = TyreAction.TREAD, axle = Axle.FRONT, treadMm = 5.5),
        ))
        val (front, rear) = Engine.tyres(d)
        assertEquals("Michelin", front!!.brand)
        assertEquals(5.5, front.treadMm!!, 0.0)
        assertEquals("Pirelli", rear!!.brand)
        assertEquals(3.4, Engine.dotAgeYears("2423", today)!!, 0.1)
    }

    @Test fun weeklyOdometerNudge() {
        val d = withHistory().plus(odo(272_000, today.minusDays(3).toString()))
        assertFalse(Engine.needsNudge(d, today))
        val old = withHistory().plus(odo(272_000, today.minusDays(9).toString()))
        assertTrue(Engine.needsNudge(old, today))
        assertFalse(Engine.needsNudge(old.copy(lastNudge = today.minusDays(2).toString()), today))
    }

    @Test fun entriesFileMergesWithoutDuplicates() {
        val file = """
            {"format":"bmw-maintenance-entries","version":1,"entries":[
              {"id":"m1","type":"OIL","date":"2026-01-10","km":270000,"cost":900,"itemsDone":["oil","cabin_filter","not_an_item"],"oilBrand":"Motul"},
              {"id":"m2","type":"SERVICE","date":"2026-02-01","km":271000,"title":"Injector seals","itemsDone":["egr"]}
            ]}
        """.trimIndent()
        val list = Repo.parseEntries(file)!!
        assertEquals(2, list.size)
        val base = withHistory()
        val once = Repo.merge(base, list)
        assertEquals(base.entries.size + 2, once.entries.size)
        assertEquals(listOf("oil", "cabin_filter"), once.entries.first { it.id == "m1" }.itemsDone)
        assertEquals(271_000, Engine.itemStatus(once, once.items.first { it.id == "egr" }, today).lastKm)
        // Re-importing an edited file updates instead of duplicating
        val twice = Repo.merge(once, list.map { if (it.id == "m1") it.copy(cost = 950.0) else it })
        assertEquals(once.entries.size, twice.entries.size)
        assertEquals(950.0, twice.entries.first { it.id == "m1" }.cost!!, 0.0)
        // Bare arrays and full backups are accepted; junk is not
        assertEquals(2, Repo.parseEntries(Repo.json.encodeToString(kotlinx.serialization.builtins.ListSerializer(Entry.serializer()), list))!!.size)
        assertEquals(once.entries.size, Repo.parseEntries(Repo.json.encodeToString(AppData.serializer(), once))!!.size)
        assertNull(Repo.parseEntries("{\"hello\":1}"))
        assertNull(Repo.parseEntries("not json"))
    }

    @Test fun backupRoundTripRestoresMissingItems() {
        val d = withHistory().plus(odo(272_000))
        val text = Repo.json.encodeToString(AppData.serializer(), d.copy(items = d.items.drop(3)))
        val back = Repo.decode(text)
        assertEquals(d.items.size, back.items.size)
        assertEquals(d.entries, back.entries)
        assertNotNull(back.items.firstOrNull { it.id == "oil" })
    }
}
