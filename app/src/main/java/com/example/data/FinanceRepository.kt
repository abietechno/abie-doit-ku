package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

class FinanceRepository(
    private val db: AppDatabase,
    private val prefs: PreferencesManager,
    private val sheetsClient: GoogleSheetsClient = GoogleSheetsClient()
) {
    val pockets: Flow<List<PocketEntity>> = db.pocketDao().observeAll()
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val members: Flow<List<FamilyMemberEntity>> = db.memberDao().observeAll()
    val transactions: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val preferences: Flow<AppPreferences> = prefs.preferences

    private val _syncStatus = MutableStateFlow(SyncStatus())
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    suspend fun initializeDefaultsIfEmpty() {
        if (db.pocketDao().count() == 0) {
            db.pocketDao().upsertAll(AppDatabase.defaultPockets)
        }
        if (db.categoryDao().count() == 0) {
            db.categoryDao().upsertAll(AppDatabase.defaultCategories)
        }
        if (db.memberDao().count() == 0) {
            db.memberDao().upsertAll(AppDatabase.defaultMembers)
        }
        refreshInitialSyncStatus()
    }

    private suspend fun refreshInitialSyncStatus() {
        val p = prefs.preferences.first()
        _syncStatus.value = if (p.appsScriptUrl.isBlank()) {
            SyncStatus(
                state = SyncState.LOCAL_ONLY,
                message = "Mode Lokal — belum terhubung Google Sheets"
            )
        } else {
            SyncStatus(
                state = SyncState.IDLE_CONNECTED,
                message = if (p.lastSyncMillis > 0L) {
                    "Tersinkron ${FormatUtils.formatSyncTime(p.lastSyncMillis)}"
                } else {
                    "Siap disinkronkan ke Google Sheets"
                },
                spreadsheetName = p.spreadsheetName,
                lastSyncMillis = p.lastSyncMillis
            )
        }
    }

    // ---- Preferences ----
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setFamilyName(name: String) = prefs.setFamilyName(name)
    suspend fun setHideBalances(hide: Boolean) = prefs.setHideBalances(hide)
    suspend fun setAutoMonthlyReport(enabled: Boolean) = prefs.setAutoMonthlyReport(enabled)
    suspend fun setMonthlyBudget(amount: Long) = prefs.setMonthlyBudget(amount)

    suspend fun saveSheetsConfig(url: String, token: String, autoSync: Boolean) {
        prefs.setSheetsConfig(url, token, autoSync)
        refreshInitialSyncStatus()
    }

    // ---- Local CRUD + Optional Auto-Sync ----
    suspend fun upsertTransaction(tx: TransactionEntity) {
        val updated = tx.copy(updatedAt = System.currentTimeMillis())
        db.transactionDao().upsert(updated)
        val p = prefs.preferences.first()
        if (p.autoSync && p.appsScriptUrl.isNotBlank()) {
            sheetsClient.upsertTransactionRemote(p.appsScriptUrl, p.apiToken, updated)
                .onSuccess {
                    val now = System.currentTimeMillis()
                    prefs.recordSyncSuccess(p.spreadsheetName, now)
                    _syncStatus.value = SyncStatus(
                        state = SyncState.SUCCESS,
                        message = "Tersimpan ke Google Sheets (${FormatUtils.formatSyncTime(now)})",
                        spreadsheetName = p.spreadsheetName,
                        lastSyncMillis = now
                    )
                }
                .onFailure { e ->
                    _syncStatus.value = SyncStatus(
                        state = SyncState.ERROR,
                        message = "Tersimpan lokal. Gagal kirim ke Sheets: ${e.message}",
                        spreadsheetName = p.spreadsheetName,
                        lastSyncMillis = p.lastSyncMillis
                    )
                }
        }
    }

    suspend fun deleteTransaction(id: String) {
        db.transactionDao().deleteById(id)
        val p = prefs.preferences.first()
        if (p.autoSync && p.appsScriptUrl.isNotBlank()) {
            sheetsClient.deleteTransactionRemote(p.appsScriptUrl, p.apiToken, id)
                .onSuccess {
                    val now = System.currentTimeMillis()
                    prefs.recordSyncSuccess(p.spreadsheetName, now)
                    _syncStatus.value = SyncStatus(
                        state = SyncState.SUCCESS,
                        message = "Dihapus & sinkron ke Sheets",
                        spreadsheetName = p.spreadsheetName,
                        lastSyncMillis = now
                    )
                }
                .onFailure { e ->
                    _syncStatus.value = SyncStatus(
                        state = SyncState.ERROR,
                        message = "Dihapus lokal. Gagal sinkron: ${e.message}",
                        spreadsheetName = p.spreadsheetName,
                        lastSyncMillis = p.lastSyncMillis
                    )
                }
        }
    }

    suspend fun upsertCategory(category: CategoryEntity) {
        db.categoryDao().upsert(category)
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        db.categoryDao().delete(category)
    }

    suspend fun upsertPocket(pocket: PocketEntity) {
        db.pocketDao().upsert(pocket)
    }

    suspend fun deletePocket(pocket: PocketEntity) {
        db.pocketDao().delete(pocket)
    }

    suspend fun upsertMember(member: FamilyMemberEntity) {
        db.memberDao().upsert(member)
    }

    suspend fun deleteMember(member: FamilyMemberEntity) {
        db.memberDao().delete(member)
    }

    // ---- Google Sheets Sync Actions ----
    suspend fun testConnection(url: String, token: String): Result<PingResult> {
        _syncStatus.value = SyncStatus(SyncState.SYNCING, "Menguji koneksi ke Apps Script…")
        return sheetsClient.ping(url, token)
            .onSuccess { res ->
                val now = System.currentTimeMillis()
                prefs.recordSyncSuccess(res.spreadsheetName, now)
                _syncStatus.value = SyncStatus(
                    state = SyncState.SUCCESS,
                    message = "Terhubung ke \"${res.spreadsheetName}\"",
                    spreadsheetName = res.spreadsheetName,
                    lastSyncMillis = now
                )
            }
            .onFailure { e ->
                _syncStatus.value = SyncStatus(
                    state = SyncState.ERROR,
                    message = e.message ?: "Gagal menghubungi Apps Script"
                )
            }
    }

    suspend fun pushAllToSheets(): Result<String> {
        val p = prefs.preferences.first()
        if (p.appsScriptUrl.isBlank()) {
            val err = IllegalStateException("Masukkan URL Web App Apps Script terlebih dahulu")
            _syncStatus.value = SyncStatus(SyncState.ERROR, err.message.orEmpty())
            return Result.failure(err)
        }
        _syncStatus.value = SyncStatus(SyncState.SYNCING, "Mengunggah data & laporan ke Sheets…")
        val txs = db.transactionDao().getAll()
        val cats = db.categoryDao().getAll()
        val pockets = db.pocketDao().getAll()
        val members = db.memberDao().getAll()
        return sheetsClient.pushAll(p.appsScriptUrl, p.apiToken, txs, cats, pockets, members)
            .onSuccess { sheetName ->
                val now = System.currentTimeMillis()
                prefs.recordSyncSuccess(sheetName, now)
                _syncStatus.value = SyncStatus(
                    state = SyncState.SUCCESS,
                    message = "Sukses sync ${txs.size} transaksi ke \"$sheetName\"",
                    spreadsheetName = sheetName,
                    lastSyncMillis = now
                )
            }
            .onFailure { e ->
                _syncStatus.value = SyncStatus(
                    state = SyncState.ERROR,
                    message = e.message ?: "Gagal mengirim data ke Google Sheets",
                    spreadsheetName = p.spreadsheetName,
                    lastSyncMillis = p.lastSyncMillis
                )
            }
    }

    suspend fun pullAllFromSheets(): Result<Int> {
        val p = prefs.preferences.first()
        if (p.appsScriptUrl.isBlank()) {
            val err = IllegalStateException("Masukkan URL Web App Apps Script terlebih dahulu")
            _syncStatus.value = SyncStatus(SyncState.ERROR, err.message.orEmpty())
            return Result.failure(err)
        }
        _syncStatus.value = SyncStatus(SyncState.SYNCING, "Menarik data dari Google Sheets…")
        return sheetsClient.pullAll(p.appsScriptUrl, p.apiToken)
            .map { snapshot ->
                if (snapshot.pockets.isNotEmpty()) db.pocketDao().upsertAll(snapshot.pockets)
                if (snapshot.categories.isNotEmpty()) db.categoryDao().upsertAll(snapshot.categories)
                if (snapshot.members.isNotEmpty()) db.memberDao().upsertAll(snapshot.members)
                if (snapshot.transactions.isNotEmpty()) db.transactionDao().upsertAll(snapshot.transactions)
                val now = System.currentTimeMillis()
                prefs.recordSyncSuccess(snapshot.spreadsheetName, now)
                _syncStatus.value = SyncStatus(
                    state = SyncState.SUCCESS,
                    message = "Berhasil menarik ${snapshot.transactions.size} transaksi dari Sheets",
                    spreadsheetName = snapshot.spreadsheetName,
                    lastSyncMillis = now
                )
                snapshot.transactions.size
            }
            .onFailure { e ->
                _syncStatus.value = SyncStatus(
                    state = SyncState.ERROR,
                    message = e.message ?: "Gagal menarik data dari Google Sheets",
                    spreadsheetName = p.spreadsheetName,
                    lastSyncMillis = p.lastSyncMillis
                )
            }
    }

    suspend fun refreshMonthlyReportOnSheets(): Result<Unit> {
        val p = prefs.preferences.first()
        if (p.appsScriptUrl.isBlank()) return Result.failure(IllegalStateException("URL belum diatur"))
        _syncStatus.value = SyncStatus(SyncState.SYNCING, "Memperbarui tab Laporan_Bulanan…")
        return sheetsClient.generateMonthlyReport(p.appsScriptUrl, p.apiToken)
            .onSuccess {
                val now = System.currentTimeMillis()
                prefs.recordSyncSuccess(p.spreadsheetName, now)
                _syncStatus.value = SyncStatus(
                    state = SyncState.SUCCESS,
                    message = "Laporan_Bulanan diperbarui di Sheets",
                    spreadsheetName = p.spreadsheetName,
                    lastSyncMillis = now
                )
            }
            .onFailure { e ->
                _syncStatus.value = SyncStatus(
                    state = SyncState.ERROR,
                    message = e.message ?: "Gagal memperbarui laporan di Sheets"
                )
            }
    }

    fun buildMonthlyReportText(
        familyName: String,
        summary: MonthlySummary,
        breakdowns: List<CategoryBreakdown>
    ): String = buildString {
        appendLine("📊 Laporan Bulanan Do-IT abie")
        appendLine("Keluarga: $familyName")
        appendLine("Periode: ${summary.monthLabel}")
        appendLine("────────────────────────")
        appendLine("• Total Pemasukan  : ${FormatUtils.formatRupiah(summary.totalIncome)}")
        appendLine("• Total Pengeluaran: ${FormatUtils.formatRupiah(summary.totalExpense)}")
        appendLine("• Arus Kas Bersih  : ${FormatUtils.formatRupiah(summary.netCashFlow, showSign = true)}")
        appendLine("• Rasio Tabungan   : ${String.format(java.util.Locale.US, "%.1f", summary.savingRate)}%")
        appendLine("• Jumlah Transaksi : ${summary.transactionCount}")
        if (breakdowns.isNotEmpty()) {
            appendLine()
            appendLine("Rincian Kategori:")
            breakdowns.take(6).forEach {
                appendLine("- ${it.categoryName}: ${FormatUtils.formatRupiah(it.amount)} (${it.percentage.toInt()}%)")
            }
        }
        appendLine()
        append("Dibuat otomatis dengan Do-IT abie")
    }

    fun buildCsvExport(txs: List<TransactionEntity>): String = buildString {
        appendLine("ID,Tanggal,Bulan,Tipe,Nominal,Kategori,Kantong,Anggota,Catatan")
        txs.forEach { t ->
            fun esc(s: String) = "\"${s.replace("\"", "\"\"")}\""
            appendLine(
                listOf(
                    esc(t.id),
                    esc(t.dateIso),
                    esc(t.dateIso.take(7)),
                    esc(t.type),
                    t.amount.toString(),
                    esc(t.categoryName),
                    esc(t.pocketName),
                    esc(t.memberName),
                    esc(t.note)
                ).joinToString(",")
            )
        }
    }
}
