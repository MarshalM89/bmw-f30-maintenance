package com.carnet.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.carnet.app.data.AppData
import com.carnet.app.data.Axle
import com.carnet.app.data.Catalog
import com.carnet.app.data.Entry
import com.carnet.app.data.EntryType
import com.carnet.app.data.ItemKind
import com.carnet.app.data.TyreAction
import com.carnet.app.logic.Engine
import com.carnet.app.logic.Fmt
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object Labels {
    val purple = Color(0xFFBF5AF2)
    val teal = Color(0xFF64D2FF)

    fun typeIcon(t: EntryType): ImageVector = when (t) {
        EntryType.FUEL -> Icons.Rounded.LocalGasStation
        EntryType.OIL -> Icons.Rounded.OilBarrel
        EntryType.SERVICE -> Icons.Rounded.Build
        EntryType.TYRES -> Icons.Rounded.TireRepair
        EntryType.PAPER -> Icons.Rounded.Description
        EntryType.ODOMETER -> Icons.Rounded.Speed
    }

    fun typeColor(t: EntryType): Color = when (t) {
        EntryType.FUEL -> C.blueText
        EntryType.OIL -> C.amber
        EntryType.SERVICE -> purple
        EntryType.TYRES -> teal
        EntryType.PAPER -> C.green
        EntryType.ODOMETER -> C.text2
    }

    fun kindIcon(k: ItemKind): ImageVector = if (k == ItemKind.INSPECT) Icons.Rounded.ManageSearch else Icons.Rounded.Build

    fun typeName(t: EntryType, lang: String): String = when (t) {
        EntryType.FUEL -> if (lang == "fr") "Carburant" else "Fuel"
        EntryType.OIL -> if (lang == "fr") "Vidange" else "Oil change"
        EntryType.SERVICE -> if (lang == "fr") "Entretien / réparation" else "Service / repair"
        EntryType.TYRES -> if (lang == "fr") "Pneus" else "Tyres"
        EntryType.PAPER -> if (lang == "fr") "Papiers" else "Paperwork"
        EntryType.ODOMETER -> if (lang == "fr") "Relevé kilométrique" else "Odometer reading"
    }

    fun tyreAction(a: TyreAction, lang: String): String = when (a) {
        TyreAction.NEW -> if (lang == "fr") "Pneus neufs" else "New tyres"
        TyreAction.ROTATION -> if (lang == "fr") "Croisement" else "Rotation"
        TyreAction.ALIGNMENT -> if (lang == "fr") "Équilibrage & parallélisme" else "Balancing & alignment"
        TyreAction.TREAD -> if (lang == "fr") "Mesure d'usure" else "Tread check"
    }

    fun axle(a: Axle, lang: String): String = when (a) {
        Axle.FRONT -> if (lang == "fr") "Avant" else "Front"
        Axle.REAR -> if (lang == "fr") "Arrière" else "Rear"
        Axle.BOTH -> if (lang == "fr") "Avant + arrière" else "Front + rear"
    }

    fun entryTitle(e: Entry, d: AppData, lang: String): String = when (e.type) {
        EntryType.FUEL -> typeName(e.type, lang) + (e.litres?.let { " · ${Fmt.dec(it, 1, lang)} L" } ?: "")
        EntryType.OIL -> typeName(e.type, lang)
        EntryType.SERVICE -> e.title.ifBlank {
            e.itemsDone.joinToString(", ") { Catalog.nameById(it, d, lang) }.ifBlank { typeName(e.type, lang) }
        }
        EntryType.TYRES -> (e.tyreAction?.let { tyreAction(it, lang) } ?: typeName(e.type, lang)) +
            (e.axle?.takeIf { e.tyreAction == TyreAction.NEW || e.tyreAction == TyreAction.TREAD }?.let { " · ${axle(it, lang)}" } ?: "")
        EntryType.PAPER -> e.paperKind?.let { Engine.paperName(it, lang) } ?: typeName(e.type, lang)
        EntryType.ODOMETER -> typeName(e.type, lang)
    }

    /** Secondary details: work done besides the main item, oil spec, etc. */
    fun entryDetail(e: Entry, d: AppData, lang: String): String? = when (e.type) {
        EntryType.OIL -> {
            val extra = e.itemsDone.filter { it != "oil" }.map { Catalog.nameById(it, d, lang) }
            val oil = listOf(e.oilBrand, e.oilViscosity).filter { it.isNotBlank() }.joinToString(" ")
            listOfNotNull(oil.ifBlank { null }, extra.takeIf { it.isNotEmpty() }?.joinToString(", ", prefix = "+ ")).joinToString(" · ").ifBlank { null }
        }
        EntryType.SERVICE -> if (e.title.isNotBlank() && e.itemsDone.isNotEmpty()) e.itemsDone.joinToString(", ") { Catalog.nameById(it, d, lang) } else null
        EntryType.FUEL -> if (!e.fullTank) (if (lang == "fr") "Plein partiel" else "Partial fill") else null
        EntryType.PAPER -> e.validUntil?.let { (if (lang == "fr") "Valable jusqu'au " else "Valid until ") + Fmt.date(Engine.date(it)) }
        EntryType.TYRES -> listOf(e.tyreBrand, e.tyreSize).filter { it.isNotBlank() }.joinToString(" ").ifBlank { null }
        else -> null
    }

    fun dateKm(e: Entry): String =
        Fmt.date(Engine.date(e.date)) + (e.km?.let { " · ${Fmt.km(it)}" } ?: "")

    fun daysText(days: Int, lang: String): String = when {
        days < 0 -> if (lang == "fr") "expiré" else "expired"
        days == 0 -> if (lang == "fr") "aujourd'hui" else "today"
        days == 1 -> if (lang == "fr") "demain" else "tomorrow"
        else -> if (lang == "fr") "dans $days j" else "in $days days"
    }

    fun ago(date: LocalDate, today: LocalDate, lang: String): String {
        val days = ChronoUnit.DAYS.between(date, today)
        return when {
            days <= 0L -> if (lang == "fr") "aujourd'hui" else "today"
            days == 1L -> if (lang == "fr") "hier" else "yesterday"
            else -> Fmt.date(date)
        }
    }
}
