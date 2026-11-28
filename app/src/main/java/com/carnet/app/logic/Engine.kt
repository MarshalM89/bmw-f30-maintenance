package com.carnet.app.logic

import com.carnet.app.data.AppData
import com.carnet.app.data.Axle
import com.carnet.app.data.Catalog
import com.carnet.app.data.Entry
import com.carnet.app.data.EntryType
import com.carnet.app.data.PaperKind
import com.carnet.app.data.ScheduleItem
import com.carnet.app.data.TyreAction
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

enum class State { OVERDUE, SOON, OK, UNKNOWN, OFF }

data class KmPoint(val date: LocalDate, val km: Int)

data class ItemStatus(
    val item: ScheduleItem,
    val lastKm: Int?,
    val lastDate: LocalDate?,
    val dueKm: Int?,
    val remaining: Int?,
    val state: State,
    /** 0..1+ share of the interval used. */
    val progress: Float,
)

data class PaperStatus(
    val kind: PaperKind,
    val validUntil: LocalDate?,
    val daysLeft: Int?,
    val state: State,
)

data class FuelStats(
    val avgL100: Double?,
    val lastL100: Double?,
    val fuelCostPerKm: Double?,
    val segments: Int,
)

data class TyreSet(
    val brand: String,
    val size: String,
    val dot: String,
    val fitKm: Int?,
    val fitDate: LocalDate,
    val treadMm: Double?,
    val treadDate: LocalDate?,
)

data class Alert(
    val keys: List<String>,
    val titleEn: String,
    val titleFr: String,
    val bodyEn: String,
    val bodyFr: String,
)

object Engine {
    val KM_THRESHOLDS = listOf(1000, 500, 200, 0)
    val DAY_THRESHOLDS = listOf(30, 7, 1, 0)
    const val SOON_KM = 1000
    const val SOON_DAYS = 30

    fun date(s: String): LocalDate = LocalDate.parse(s)

    // ---------- Odometer ----------

    fun kmPoints(d: AppData): List<KmPoint> =
        d.entries.filter { it.km != null }
            .map { KmPoint(date(it.date), it.km!!) }
            .sortedWith(compareBy({ it.date }, { it.km }))

    /** Highest odometer reading logged, with its date. */
    fun lastReading(d: AppData): KmPoint? =
        kmPoints(d).maxWithOrNull(compareBy({ it.km }, { it.date }))

    /** Average km per day from readings over (up to) the last 400 days. */
    fun avgKmPerDay(d: AppData): Double? {
        val pts = kmPoints(d)
        val last = lastReading(d) ?: return null
        val window = pts.filter { !it.date.isAfter(last.date) && ChronoUnit.DAYS.between(it.date, last.date) <= 400 }
        val first = window.minByOrNull { it.date } ?: return null
        val days = ChronoUnit.DAYS.between(first.date, last.date)
        val dist = last.km - first.km
        if (days < 14 || dist <= 0) return null
        return dist.toDouble() / days
    }

    /** Current km estimate: last reading plus average daily distance since then. */
    fun currentKm(d: AppData, today: LocalDate): Int? {
        val last = lastReading(d) ?: return null
        val avg = avgKmPerDay(d) ?: return last.km
        val days = ChronoUnit.DAYS.between(last.date, today).coerceAtLeast(0)
        return last.km + (avg * days).roundToInt()
    }

    fun isEstimated(d: AppData, today: LocalDate): Boolean {
        val last = lastReading(d) ?: return false
        return currentKm(d, today) != last.km
    }

    // ---------- Schedule ----------

    fun lastDone(d: AppData, item: ScheduleItem): Pair<Int?, LocalDate?> {
        val fromEntries = d.entries.filter { item.id in it.itemsDone && it.km != null }
            .maxWithOrNull(compareBy({ it.km }, { it.date }))
        val eKm = fromEntries?.km
        val bKm = item.baseKm
        return when {
            eKm == null && bKm == null -> null to null
            eKm == null -> bKm to item.baseDate?.let(::date)
            bKm == null || eKm >= bKm -> eKm to date(fromEntries!!.date)
            else -> bKm to item.baseDate?.let(::date)
        }
    }

    fun itemStatus(d: AppData, item: ScheduleItem, today: LocalDate): ItemStatus {
        val (lastKm, lastDate) = lastDone(d, item)
        if (!item.enabled) return ItemStatus(item, lastKm, lastDate, null, null, State.OFF, 0f)
        if (lastKm == null) return ItemStatus(item, null, null, null, null, State.UNKNOWN, 0f)
        val now = currentKm(d, today) ?: lastKm
        val due = lastKm + item.intervalKm
        val rem = due - now
        val state = when {
            rem <= 0 -> State.OVERDUE
            rem <= SOON_KM -> State.SOON
            else -> State.OK
        }
        val prog = ((now - lastKm).toFloat() / item.intervalKm).coerceAtLeast(0f)
        return ItemStatus(item, lastKm, lastDate, due, rem, state, prog)
    }

    private val stateOrder = listOf(State.OVERDUE, State.SOON, State.OK, State.UNKNOWN, State.OFF)

    fun statuses(d: AppData, today: LocalDate): List<ItemStatus> =
        d.items.map { itemStatus(d, it, today) }
            .sortedWith(compareBy<ItemStatus>({ stateOrder.indexOf(it.state) }, { it.remaining ?: Int.MAX_VALUE }, { !it.item.priority }))

    // ---------- Paperwork ----------

    fun paperStatus(d: AppData, kind: PaperKind, today: LocalDate): PaperStatus {
        val latest = d.entries.filter { it.type == EntryType.PAPER && it.paperKind == kind && it.validUntil != null }
            .maxByOrNull { it.validUntil!! }
        val until = latest?.validUntil?.let(::date) ?: return PaperStatus(kind, null, null, State.UNKNOWN)
        val days = ChronoUnit.DAYS.between(today, until).toInt()
        val st = when {
            days < 0 -> State.OVERDUE
            days <= SOON_DAYS -> State.SOON
            else -> State.OK
        }
        return PaperStatus(kind, until, days, st)
    }

    fun paperStatuses(d: AppData, today: LocalDate) = PaperKind.entries.map { paperStatus(d, it, today) }

    // ---------- Fuel & costs ----------

    fun fuelStats(d: AppData): FuelStats {
        val fills = d.entries.filter { it.type == EntryType.FUEL && it.km != null && it.litres != null }
            .sortedWith(compareBy({ it.km }, { it.date }))
        var lastFullKm: Int? = null
        var accL = 0.0
        var accCost = 0.0
        var costKnown = true
        var totL = 0.0; var totKm = 0; var totCost = 0.0; var costKm = 0
        var lastL100: Double? = null
        var segs = 0
        for (f in fills) {
            accL += f.litres!!
            if (f.cost != null) accCost += f.cost else costKnown = false
            if (f.fullTank) {
                val prev = lastFullKm
                if (prev != null && f.km!! > prev) {
                    val km = f.km - prev
                    totL += accL; totKm += km; segs++
                    lastL100 = accL / km * 100
                    if (costKnown) { totCost += accCost; costKm += km }
                }
                lastFullKm = f.km
                accL = 0.0; accCost = 0.0; costKnown = true
            }
        }
        return FuelStats(
            avgL100 = if (totKm > 0) totL / totKm * 100 else null,
            lastL100 = lastL100,
            fuelCostPerKm = if (costKm > 0) totCost / costKm else null,
            segments = segs,
        )
    }

    fun spendInYear(d: AppData, year: Int): Double =
        d.entries.filter { date(it.date).year == year }.sumOf { it.cost ?: 0.0 }

    fun spendByType(d: AppData, year: Int): Map<EntryType, Double> =
        d.entries.filter { date(it.date).year == year && it.cost != null }
            .groupBy { it.type }.mapValues { (_, v) -> v.sumOf { it.cost!! } }

    /** All costs over the last 12 months divided by distance driven in that time. */
    fun costPerKm12m(d: AppData, today: LocalDate): Double? {
        val from = today.minusDays(365)
        val inWindow = d.entries.filter { !date(it.date).isBefore(from) && !date(it.date).isAfter(today) }
        val cost = inWindow.sumOf { it.cost ?: 0.0 }
        val kms = inWindow.mapNotNull { it.km }
        if (kms.size < 2 || cost <= 0) return null
        val dist = kms.max() - kms.min()
        if (dist < 500) return null
        return cost / dist
    }

    // ---------- Tyres ----------

    fun tyres(d: AppData): Pair<TyreSet?, TyreSet?> {
        var front: TyreSet? = null
        var rear: TyreSet? = null
        d.entries.filter { it.type == EntryType.TYRES }
            .sortedWith(compareBy({ it.date }, { it.km ?: 0 }))
            .forEach { e ->
                val axle = e.axle ?: Axle.BOTH
                when (e.tyreAction) {
                    TyreAction.NEW -> {
                        val set = TyreSet(e.tyreBrand, e.tyreSize, e.tyreDot, e.km, date(e.date), e.treadMm, e.treadMm?.let { date(e.date) })
                        if (axle != Axle.REAR) front = set
                        if (axle != Axle.FRONT) rear = set
                    }
                    TyreAction.ROTATION -> { val f = front; front = rear; rear = f }
                    TyreAction.TREAD -> {
                        val mm = e.treadMm
                        if (mm != null) {
                            if (axle != Axle.REAR) front = front?.copy(treadMm = mm, treadDate = date(e.date))
                            if (axle != Axle.FRONT) rear = rear?.copy(treadMm = mm, treadDate = date(e.date))
                        }
                    }
                    else -> {}
                }
            }
        return front to rear
    }

    /** Years since manufacture from a 4-digit DOT code (WWYY). */
    fun dotAgeYears(dot: String, today: LocalDate): Double? {
        val digits = dot.filter { it.isDigit() }.takeLast(4)
        if (digits.length != 4) return null
        val week = digits.take(2).toInt()
        val year = 2000 + digits.takeLast(2).toInt()
        if (week !in 1..53) return null
        val made = LocalDate.of(year, 1, 1).plusWeeks((week - 1).toLong())
        if (made.isAfter(today)) return null
        return ChronoUnit.DAYS.between(made, today) / 365.25
    }

    // ---------- Reminders ----------

    fun pendingAlerts(d: AppData, today: LocalDate): List<Alert> {
        val fired = d.firedAlerts.toSet()
        val out = mutableListOf<Alert>()
        for (s in statuses(d, today)) {
            val rem = s.remaining ?: continue
            val due = s.dueKm ?: continue
            val crossed = KM_THRESHOLDS.filter { rem <= it }
            if (crossed.isEmpty()) continue
            val keys = crossed.map { "i:${s.item.id}:$due:$it" }
            if (keys.all { it in fired }) continue
            val nameEn = Catalog.name(s.item, "en")
            val nameFr = Catalog.name(s.item, "fr")
            val dueTxt = Fmt.km(due)
            out += if (rem <= 0) Alert(
                keys, "$nameEn is due", "$nameFr : échéance atteinte",
                "Due at $dueTxt. Estimated odometer has reached it.",
                "Prévu à $dueTxt. Le kilométrage estimé l'a atteint.",
            ) else Alert(
                keys, "$nameEn in ${Fmt.km(rem)}", "$nameFr dans ${Fmt.km(rem)}",
                "Due at $dueTxt.", "Prévu à $dueTxt.",
            )
        }
        for (p in paperStatuses(d, today)) {
            val days = p.daysLeft ?: continue
            val crossed = DAY_THRESHOLDS.filter { days <= it }
            if (crossed.isEmpty()) continue
            val keys = crossed.map { "p:${p.kind}:${p.validUntil}:$it" }
            if (keys.all { it in fired }) continue
            val en = paperName(p.kind, "en"); val fr = paperName(p.kind, "fr")
            val until = Fmt.date(p.validUntil!!)
            out += when {
                days < 0 -> Alert(keys, "$en has expired", "$fr expiré(e)", "Expired on $until.", "Expiré(e) le $until.")
                days == 0 -> Alert(keys, "$en expires today", "$fr expire aujourd'hui", "Valid until $until.", "Valable jusqu'au $until.")
                days == 1 -> Alert(keys, "$en expires tomorrow", "$fr expire demain", "Valid until $until.", "Valable jusqu'au $until.")
                else -> Alert(keys, "$en expires in $days days", "$fr expire dans $days jours", "Valid until $until.", "Valable jusqu'au $until.")
            }
        }
        return out
    }

    /** True when no odometer reading has been logged for 7 days and no nudge was sent in the last 7 days. */
    fun needsNudge(d: AppData, today: LocalDate): Boolean {
        val last = d.entries.filter { it.km != null }.maxOfOrNull { date(it.date) } ?: return false
        if (ChronoUnit.DAYS.between(last, today) < 7) return false
        val n = d.lastNudge?.let(::date) ?: return true
        return ChronoUnit.DAYS.between(n, today) >= 7
    }

    fun paperName(k: PaperKind, lang: String): String = when (k) {
        PaperKind.INSURANCE -> if (lang == "fr") "Assurance" else "Insurance"
        PaperKind.INSPECTION -> if (lang == "fr") "Visite technique" else "Technical inspection"
        PaperKind.VIGNETTE -> if (lang == "fr") "Vignette" else "Vignette (road tax)"
    }

    fun newId(): String = java.util.UUID.randomUUID().toString()

    fun Entry.localDate(): LocalDate = date(date)
}
