package com.example.data

import java.util.Locale

data class ParsedChatTransaction(
    val rawText: String,
    val note: String,
    val amount: Long,
    val detectedType: TransactionType,
    val suggestedCategoryId: String? = null
)

object QuickChatParser {

    private val incomeKeywords = listOf(
        "pulse", "plus", "pemasukan", "masuk", "pendapatan", "gaji",
        "bonus", "thr", "honor", "komisi", "terima", "dapat", "dpt",
        "jual", "hasil", "omset", "profit", "untung", "dividen",
        "bunga", "cashback", "refund", "kembalian", "hadiah", "sangu",
        "transfer masuk", "tf masuk", "inc", "income"
    )

    private val expenseKeywords = listOf(
        "keluar", "pengeluaran", "beli", "bayar", "belanja", "ngopi",
        "kopi", "makan", "minum", "jajan", "bensin", "bbm", "tol",
        "parkir", "listrik", "air", "pdam", "gas", "internet", "wifi",
        "pulsa", "kuota", "token", "cicilan", "tagihan", "sewa", "kontrakan",
        "obat", "dokter", "rs", "apotek", "spp", "sekolah", "kuliah",
        "sedekah", "zakat", "infaq", "donasi", "nonton", "liburan",
        "ongkir", "grab", "gojek", "ojol", "laundry", "minus", "exp"
    )

    private val categoryHints: List<Pair<List<String>, List<String>>> = listOf(
        listOf("ngopi", "kopi", "makan", "sarapan", "siang", "malam", "jajan", "snack", "bakso", "mie", "soto", "ayam", "minum", "cafe", "warkop", "resto", "kfc", "martabak", "nasi") to listOf("makan", "jajan", "kuliner"),
        listOf("sayur", "pasar", "sembako", "beras", "minyak", "telur", "dapur", "alfamart", "indomaret", "supermarket", "groceries", "belanja") to listOf("dapur", "belanja"),
        listOf("listrik", "pln", "token", "air", "pdam", "gas", "elpiji") to listOf("listrik", "air", "gas"),
        listOf("internet", "wifi", "indihome", "biznet", "pulsa", "kuota", "paket data", "telkom") to listOf("internet", "pulsa"),
        listOf("bensin", "bbm", "pertalite", "pertamax", "solar", "spbu", "tol", "parkir", "grab", "gojek", "ojol", "servis", "oli", "ban", "kereta", "buss") to listOf("transport", "bbm"),
        listOf("spp", "sekolah", "buku", "seragam", "les", "kursus", "kuliah", "anak", "tk", "sd", "smp") to listOf("pendidikan", "sekolah", "anak"),
        listOf("obat", "apotek", "dokter", "klinik", "rs", "rumah sakit", "vitamin", "kesehatan", "bpjs") to listOf("kesehatan"),
        listOf("cicilan", "kpr", "kredit", "angsuran", "tagihan", "sewa", "kontrakan", "asuransi", "pajak") to listOf("cicilan", "tagihan"),
        listOf("nonton", "bioskop", "liburan", "wisata", "hotel", "game", "netflix", "spotify", "hiburan", "main") to listOf("hiburan"),
        listOf("sedekah", "zakat", "infaq", "donasi", "sumbangan", "masjid", "amal") to listOf("sedekah", "zakat"),
        listOf("gaji", "payroll", "salary", "upah") to listOf("gaji"),
        listOf("bonus", "thr", "insentif", "hadiah", "angpao") to listOf("bonus", "thr"),
        listOf("usaha", "jualan", "omset", "bisnis", "toko", "dagang", "freelance", "project", "proyek", "klien") to listOf("usaha", "sampingan"),
        listOf("dividen", "investasi", "saham", "reksadana", "deposito", "kupon", "bunga") to listOf("dividen", "investasi")
    )

    /**
     * Parses free-form Indonesian chat input such as:
     * - "ngopi di warkop, 15000"
     * - "pulse gaji, 2000000"
     * - "belanja sayur 45rb"
     * - "bensin Rp 50.000"
     * - "masuk bonus 1,5jt"
     */
    fun parse(
        input: String,
        categories: List<CategoryEntity>
    ): ParsedChatTransaction? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null

        // Regex captures amounts with optional "Rp", thousands separators, decimals, and Indonesian suffixes
        val amountRegex = Regex(
            pattern = """(?i)(?:rp\.?\s*)?(\d{1,3}(?:[.\s]\d{3})+|\d+(?:[.,]\d+)?)\s*(miliar|juta|jt|ribu|rb|k)?\b"""
        )

        val matches = amountRegex.findAll(trimmed).toList()
        if (matches.isEmpty()) return null

        // Pick the last numeric match (handles "makan 2 orang, 50000")
        val amountMatch = matches.last()
        val numRaw = amountMatch.groupValues[1]
        val suffix = amountMatch.groupValues[2].lowercase(Locale.US)
        val amount = parseAmountToLong(numRaw, suffix)
        if (amount <= 0L) return null

        // Strip amount substring and leading/trailing punctuation
        val withoutAmount = (trimmed.substring(0, amountMatch.range.first) + " " + trimmed.substring(amountMatch.range.last + 1))
            .replace(Regex("""[,;:\-|]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val lower = trimmed.lowercase(Locale.US)
        val detectedType = detectType(lower)

        // Clean explicit prefix words like "pulse", "plus", "+", "masuk", "keluar" for a neat note
        val cleanNote = cleanLeadingPrefixes(withoutAmount).ifBlank {
            if (detectedType == TransactionType.INCOME) "Pemasukan" else "Pengeluaran"
        }

        val suggestedCatId = suggestCategoryId(cleanNote.lowercase(Locale.US), lower, detectedType, categories)

        return ParsedChatTransaction(
            rawText = trimmed,
            note = cleanNote,
            amount = amount,
            detectedType = detectedType,
            suggestedCategoryId = suggestedCatId
        )
    }

    private fun parseAmountToLong(rawNumber: String, suffix: String): Long {
        val cleaned = rawNumber.replace(" ", "")
        return if (suffix.isNotEmpty()) {
            // Decimal shorthand like 1,5jt or 2.5rb
            val normalized = cleaned.replace(",", ".")
            val value = normalized.toDoubleOrNull() ?: return 0L
            val multiplier = when (suffix) {
                "miliar" -> 1_000_000_000.0
                "juta", "jt" -> 1_000_000.0
                "ribu", "rb", "k" -> 1_000.0
                else -> 1.0
            }
            (value * multiplier).toLong()
        } else {
            // Treat dots/commas as thousand separators when followed by 3 digits (e.g. 15.000, 2,000,000)
            val digitsOnly = cleaned.replace(".", "").replace(",", "")
            digitsOnly.toLongOrNull() ?: 0L
        }
    }

    private fun detectType(lower: String): TransactionType {
        val trimmed = lower.trim()
        if (trimmed.startsWith("+")) return TransactionType.INCOME
        if (trimmed.startsWith("-")) return TransactionType.EXPENSE

        val tokens = trimmed.split(Regex("""[\s,;:\-]+""")).filter { it.isNotBlank() }
        // Strong leading trigger words (e.g., "pulse gaji", "plus bonus", "masuk transfer")
        if (tokens.firstOrNull() in setOf("pulse", "plus", "masuk", "pemasukan", "pendapatan", "terima", "dapat", "gaji", "bonus", "thr")) {
            return TransactionType.INCOME
        }
        if (tokens.firstOrNull() in setOf("keluar", "pengeluaran", "beli", "bayar", "belanja", "minus", "ngopi", "makan")) {
            return TransactionType.EXPENSE
        }

        val incomeScore = incomeKeywords.count { kw ->
            if (kw.contains(" ")) lower.contains(kw) else tokens.contains(kw)
        }
        val expenseScore = expenseKeywords.count { kw ->
            if (kw.contains(" ")) lower.contains(kw) else tokens.contains(kw)
        }
        return if (incomeScore > expenseScore) TransactionType.INCOME else TransactionType.EXPENSE
    }

    private fun cleanLeadingPrefixes(raw: String): String {
        val prefixes = listOf(
            "pulse ", "plus ", "+ ", "masuk ", "pemasukan ", "keluar ", "pengeluaran ",
            "catat ", "tambah ", "- "
        )
        var result = raw.trim()
        for (p in prefixes) {
            if (result.lowercase(Locale.US).startsWith(p)) {
                result = result.substring(p.length).trim()
                break
            }
        }
        return result.replaceFirstChar { it.titlecase(Locale.forLanguageTag("id-ID")) }
    }

    fun suggestCategoryId(
        noteLower: String,
        fullLower: String,
        type: TransactionType,
        categories: List<CategoryEntity>
    ): String? {
        val pool = categories.filter { TransactionType.fromRaw(it.type) == type }
        if (pool.isEmpty()) return null

        // 1. Direct match against user's category name
        pool.firstOrNull { cat ->
            val cname = cat.name.lowercase(Locale.US)
            noteLower.contains(cname) || cname.split(" ", "&", "/").any { word ->
                word.length >= 4 && noteLower.contains(word)
            }
        }?.let { return it.id }

        // 2. Keyword hint map
        for ((triggers, catTerms) in categoryHints) {
            if (triggers.any { t -> fullLower.contains(t) }) {
                pool.firstOrNull { cat ->
                    val cname = cat.name.lowercase(Locale.US)
                    catTerms.any { term -> cname.contains(term) }
                }?.let { return it.id }
            }
        }
        return null
    }
}
