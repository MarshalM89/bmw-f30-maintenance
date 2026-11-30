package com.carnet.app.data

import kotlinx.serialization.Serializable

@Serializable
enum class EntryType { FUEL, OIL, SERVICE, TYRES, PAPER, ODOMETER }

@Serializable
enum class TyreAction { NEW, ROTATION, ALIGNMENT, TREAD }

@Serializable
enum class Axle { FRONT, REAR, BOTH }

@Serializable
enum class PaperKind { INSURANCE, INSPECTION, VIGNETTE }

@Serializable
enum class ItemKind { REPLACE, INSPECT }

/** One logged event. Dates are ISO yyyy-MM-dd. Costs are in MAD. */
@Serializable
data class Entry(
    val id: String,
    val type: EntryType,
    val date: String,
    val km: Int? = null,
    val cost: Double? = null,
    val title: String = "",
    val notes: String = "",
    val garage: String = "",
    /** Schedule item ids this entry completes. */
    val itemsDone: List<String> = emptyList(),
    // Fuel
    val litres: Double? = null,
    val fullTank: Boolean = true,
    // Oil change
    val oilBrand: String = "",
    val oilSpec: String = "",
    val oilViscosity: String = "",
    val oilLitres: Double? = null,
    val filterBrand: String = "",
    // Tyres
    val tyreAction: TyreAction? = null,
    val axle: Axle? = null,
    val tyreBrand: String = "",
    val tyreSize: String = "",
    val tyreDot: String = "",
    val treadMm: Double? = null,
    // Paperwork
    val paperKind: PaperKind? = null,
    val validUntil: String? = null,
    /** Photo file names in the app's photo folder. */
    val photos: List<String> = emptyList(),
)

/** A distance-based maintenance item. Built-in items take their name and tip from [Catalog]. */
@Serializable
data class ScheduleItem(
    val id: String,
    val customName: String? = null,
    val intervalKm: Int,
    val kind: ItemKind = ItemKind.REPLACE,
    val priority: Boolean = false,
    val enabled: Boolean = true,
    /** Last-done odometer set by hand, for work done before the log started. */
    val baseKm: Int? = null,
    val baseDate: String? = null,
)

@Serializable
data class Settings(
    val lang: String = "en",
    val onboarded: Boolean = false,
    val carName: String = "BMW 320d",
    val carDetails: String = "F30 · 2014 · N47 · ZF 8HP",
)

@Serializable
data class AppData(
    val version: Int = 1,
    val settings: Settings = Settings(),
    val entries: List<Entry> = emptyList(),
    val items: List<ScheduleItem> = emptyList(),
    val firedAlerts: List<String> = emptyList(),
    val lastNudge: String? = null,
)
