package com.example.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object TurkishFormatters {
    private val trLocale = Locale("tr", "TR")
    private val symbols = DecimalFormatSymbols(trLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val wholeFormat = DecimalFormat("#,##0", symbols)
    private val decimalFormat = DecimalFormat("#,##0.00", symbols)
    private val singleDecimalFormat = DecimalFormat("#,##0.0", symbols)
    private val shortDateFormat = SimpleDateFormat("d MMM yyyy", trLocale)
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", trLocale)
    private val timeFormat = SimpleDateFormat("HH:mm", trLocale)

    fun formatTry(amount: Double, showDecimals: Boolean = false): String {
        val sign = if (amount < 0) "-" else ""
        val formatted = if (showDecimals) {
            decimalFormat.format(abs(amount))
        } else {
            wholeFormat.format(abs(amount))
        }
        return "${sign}₺$formatted"
    }

    fun formatCompactTry(amount: Double): String {
        val sign = if (amount < 0) "-" else ""
        val v = abs(amount)
        return when {
            v >= 1_000_000 -> "${sign}₺${singleDecimalFormat.format(v / 1_000_000.0)} Mn"
            v >= 1_000 -> "${sign}₺${singleDecimalFormat.format(v / 1_000.0)} B"
            else -> "${sign}₺${wholeFormat.format(v)}"
        }
    }

    fun formatNumber(value: Double, decimals: Int = 2): String {
        return when (decimals) {
            0 -> wholeFormat.format(value)
            1 -> singleDecimalFormat.format(value)
            else -> decimalFormat.format(value)
        }
    }

    fun formatPercent(value: Double, includeSign: Boolean = true): String {
        val sign = when {
            !includeSign -> ""
            value > 0 -> "+"
            value < 0 -> "-"
            else -> ""
        }
        return "$sign%${singleDecimalFormat.format(abs(value))}"
    }

    fun formatDate(epochMs: Long): String {
        return shortDateFormat.format(Date(epochMs))
    }

    fun formatTime(epochMs: Long): String {
        return timeFormat.format(Date(epochMs))
    }

    fun formatFutureMonthYear(monthsFromNow: Int): String {
        if (monthsFromNow <= 0) return "Hedefe Ulaşıldı"
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, monthsFromNow)
        val raw = monthYearFormat.format(cal.time)
        return raw.replaceFirstChar { it.titlecase(trLocale) }
    }
}
