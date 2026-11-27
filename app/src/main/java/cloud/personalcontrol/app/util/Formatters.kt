package cloud.personalcontrol.app.util

import androidx.compose.ui.graphics.Color
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ptBrLocale = Locale("pt", "BR")
private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(ptBrLocale)

fun formatCents(cents: Long): String = synchronized(currencyFormat) {
    currencyFormat.format(cents / 100.0)
}

fun formatSignedCents(cents: Long): String {
    val prefix = if (cents > 0) "+" else ""
    return "$prefix${formatCents(cents)}"
}

fun parseCurrencyToCents(input: String): Long? {
    val clean = input
        .replace("R$", "")
        .replace(" ", "")
        .trim()
    if (clean.isEmpty()) return null

    // Aceita "120,50", "1.200,50" ou "120.50"
    val normalized = if (clean.contains(",")) {
        clean.replace(".", "").replace(",", ".")
    } else {
        clean
    }

    val value = normalized.toDoubleOrNull() ?: return null
    val cents = Math.round(value * 100.0)
    return if (cents > 0) cents else null
}

fun currentYearMonth(): String = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))

fun todayIso(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

fun shiftMonth(yearMonth: String, deltaMonths: Long): String {
    val parsed = runCatching { YearMonth.parse(yearMonth) }.getOrElse { YearMonth.now() }
    return parsed.plusMonths(deltaMonths).format(DateTimeFormatter.ofPattern("yyyy-MM"))
}

fun formatMonthLabel(yearMonth: String): String {
    val parsed = runCatching { YearMonth.parse(yearMonth) }.getOrElse { YearMonth.now() }
    val raw = parsed.format(DateTimeFormatter.ofPattern("MMM yyyy", ptBrLocale))
    return raw.replaceFirstChar { it.titlecase(ptBrLocale) }
}

fun formatShortDate(isoDate: String): String {
    val parsed = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
    return parsed.format(DateTimeFormatter.ofPattern("dd/MM", ptBrLocale))
}

fun parseHexColor(hex: String?, fallback: Color = Color(0xFFA78BFA)): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex.trim()))
    }.getOrDefault(fallback)
}
