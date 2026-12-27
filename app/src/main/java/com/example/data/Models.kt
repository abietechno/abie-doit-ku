package com.example.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TransactionType(val labelId: String) {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            if (raw.equals("INCOME", ignoreCase = true)) INCOME else EXPENSE
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Mode Terang"),
    DARK("Mode Gelap")
}

enum class SyncState {
    LOCAL_ONLY,
    IDLE_CONNECTED,
    SYNCING,
    SUCCESS,
    ERROR
}

data class SyncStatus(
    val state: SyncState = SyncState.LOCAL_ONLY,
    val message: String = "Mode Lokal — belum terhubung Google Sheets",
    val spreadsheetName: String = "",
    val lastSyncMillis: Long = 0L
)

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val familyName: String = "Keluarga Abie",
    val appsScriptUrl: String = "",
    val apiToken: String = "",
    val autoSync: Boolean = true,
    val autoMonthlyReport: Boolean = true,
    val hideBalances: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val spreadsheetName: String = "",
    val monthlyBudget: Long = 0L
)

data class PocketBalance(
    val pocket: PocketEntity,
    val currentBalance: Long,
    val totalIncome: Long,
    val totalExpense: Long,
    val transactionCount: Int
)

data class CategoryBreakdown(
    val categoryId: String,
    val categoryName: String,
    val iconKey: String,
    val colorKey: String,
    val amount: Long,
    val percentage: Float,
    val count: Int,
    val monthlyBudget: Long = 0L
)

data class DailyTrendPoint(
    val dayOfMonth: Int,
    val income: Long,
    val expense: Long,
    val cumulativeExpense: Long,
    val cumulativeNet: Long
)

data class MonthlyBarPoint(
    val monthKey: String, // YYYY-MM
    val shortLabel: String, // e.g., "Des"
    val income: Long,
    val expense: Long
)

data class MonthlySummary(
    val monthKey: String,
    val monthLabel: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val netCashFlow: Long,
    val savingRate: Float,
    val transactionCount: Int,
    val prevMonthExpense: Long,
    val prevMonthIncome: Long,
    val expenseDeltaPercent: Float?,
    val topCategory: CategoryBreakdown?
)

object FormatUtils {
    private val indonesiaLocale = Locale.forLanguageTag("id-ID")
    private val currencyFormat: NumberFormat
        get() = NumberFormat.getNumberInstance(indonesiaLocale).apply {
            maximumFractionDigits = 0
        }

    fun formatRupiah(amount: Long, hide: Boolean = false, showSign: Boolean = false): String {
        if (hide) return "Rp ••••••"
        val prefix = when {
            showSign && amount > 0 -> "+Rp"
            amount < 0 -> "-Rp"
            else -> "Rp"
        }
        return "$prefix${currencyFormat.format(kotlin.math.abs(amount))}"
    }

    fun formatCompactRupiah(amount: Long): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 1_000_000_000L -> "${sign}${String.format(indonesiaLocale, "%.1f", abs / 1_000_000_000.0)}M"
            abs >= 1_000_000L -> "${sign}${String.format(indonesiaLocale, "%.1f", abs / 1_000_000.0)}jt"
            abs >= 1_000L -> "${sign}${abs / 1_000L}rb"
            else -> "${sign}$abs"
        }
    }

    fun formatNumberInput(digits: String): String {
        val clean = digits.filter { it.isDigit() }
        val value = clean.toLongOrNull() ?: return ""
        return currencyFormat.format(value)
    }

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun currentMonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    fun shiftMonth(monthKey: String, offsetMonths: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        val date = runCatching { sdf.parse(monthKey) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance().apply {
            time = date
            add(Calendar.MONTH, offsetMonths)
        }
        return sdf.format(cal.time)
    }

    fun monthLabel(monthKey: String): String {
        val inFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val outFmt = SimpleDateFormat("MMMM yyyy", indonesiaLocale)
        val date = runCatching { inFmt.parse(monthKey) }.getOrNull() ?: Date()
        return outFmt.format(date).replaceFirstChar { it.titlecase(indonesiaLocale) }
    }

    fun shortMonthLabel(monthKey: String): String {
        val inFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val outFmt = SimpleDateFormat("MMM", indonesiaLocale)
        val date = runCatching { inFmt.parse(monthKey) }.getOrNull() ?: Date()
        return outFmt.format(date)
    }

    fun dateDisplayLabel(dateIso: String): String {
        val today = todayIso()
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        return when (dateIso) {
            today -> "Hari ini"
            yesterday -> "Kemarin"
            else -> {
                val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val outFmt = SimpleDateFormat("dd MMM yyyy", indonesiaLocale)
                runCatching { outFmt.format(inFmt.parse(dateIso) ?: Date()) }.getOrDefault(dateIso)
            }
        }
    }

    fun formatSyncTime(millis: Long): String {
        if (millis <= 0L) return "Belum pernah"
        return SimpleDateFormat("dd MMM HH:mm", indonesiaLocale).format(Date(millis))
    }

    fun greetingForCurrentHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..17 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }
}
