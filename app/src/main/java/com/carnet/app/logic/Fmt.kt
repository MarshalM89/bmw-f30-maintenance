package com.carnet.app.logic

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Fmt {
    private const val NNBSP = ' '
    private val dmy = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    fun group(n: Long): String {
        val s = abs(n).toString().reversed().chunked(3).joinToString(NNBSP.toString()).reversed()
        return if (n < 0) "−$s" else s
    }

    fun num(n: Int): String = group(n.toLong())
    fun km(n: Int): String = "${group(n.toLong())} km"
    fun mad(v: Double): String = "${group(v.roundToLong())} MAD"
    fun dec(v: Double, places: Int, lang: String): String {
        val s = String.format(Locale.US, "%.${places}f", v)
        return if (lang == "fr") s.replace('.', ',') else s
    }
    fun date(d: LocalDate): String = d.format(dmy)

    fun parseDouble(s: String): Double? = s.trim().replace(',', '.').replace(" ", "").toDoubleOrNull()
    fun parseInt(s: String): Int? = s.filter { it.isDigit() }.takeIf { it.isNotEmpty() && it.length <= 9 }?.toInt()
}
