package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppPreferences
import com.example.data.CategoryBreakdown
import com.example.data.CategoryEntity
import com.example.data.DailyTrendPoint
import com.example.data.FamilyMemberEntity
import com.example.data.FinanceRepository
import com.example.data.FormatUtils
import com.example.data.MonthlyBarPoint
import com.example.data.MonthlySummary
import com.example.data.PocketBalance
import com.example.data.PocketEntity
import com.example.data.PreferencesManager
import com.example.data.SyncStatus
import com.example.data.ThemeMode
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

data class ReportFilterState(
    val selectedMonth: String = FormatUtils.currentMonthKey(),
    val typeFilter: TransactionType? = TransactionType.EXPENSE, // null = Semua
    val selectedCategoryId: String? = null,
    val selectedMemberName: String? = null,
    val selectedPocketId: String? = null
)

data class TransactionFilterState(
    val searchQuery: String = "",
    val selectedMonth: String? = null, // null = Semua bulan
    val typeFilter: TransactionType? = null,
    val pocketId: String? = null,
    val categoryId: String? = null,
    val memberName: String? = null
)

data class FinanceUiState(
    val isInitialized: Boolean = false,
    val preferences: AppPreferences = AppPreferences(),
    val syncStatus: SyncStatus = SyncStatus(),
    val pockets: List<PocketEntity> = emptyList(),
    val pocketBalances: List<PocketBalance> = emptyList(),
    val totalBalance: Long = 0L,
    val categories: List<CategoryEntity> = emptyList(),
    val members: List<FamilyMemberEntity> = emptyList(),
    val allTransactions: List<TransactionEntity> = emptyList(),
    val currentMonthSummary: MonthlySummary = MonthlySummary(
        monthKey = FormatUtils.currentMonthKey(),
        monthLabel = FormatUtils.monthLabel(FormatUtils.currentMonthKey()),
        totalIncome = 0L,
        totalExpense = 0L,
        netCashFlow = 0L,
        savingRate = 0f,
        transactionCount = 0,
        prevMonthExpense = 0L,
        prevMonthIncome = 0L,
        expenseDeltaPercent = null,
        topCategory = null
    ),
    val reportFilter: ReportFilterState = ReportFilterState(),
    val reportSummary: MonthlySummary = MonthlySummary(
        monthKey = FormatUtils.currentMonthKey(),
        monthLabel = FormatUtils.monthLabel(FormatUtils.currentMonthKey()),
        totalIncome = 0L,
        totalExpense = 0L,
        netCashFlow = 0L,
        savingRate = 0f,
        transactionCount = 0,
        prevMonthExpense = 0L,
        prevMonthIncome = 0L,
        expenseDeltaPercent = null,
        topCategory = null
    ),
    val reportBreakdowns: List<CategoryBreakdown> = emptyList(),
    val reportDailyTrend: List<DailyTrendPoint> = emptyList(),
    val sixMonthBars: List<MonthlyBarPoint> = emptyList(),
    val reportFilteredTransactions: List<TransactionEntity> = emptyList(),
    val txFilter: TransactionFilterState = TransactionFilterState(),
    val filteredTransactions: List<TransactionEntity> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val prefsManager = PreferencesManager(application)
    val repository = FinanceRepository(db, prefsManager)

    private val _reportFilter = MutableStateFlow(ReportFilterState())
    private val _txFilter = MutableStateFlow(TransactionFilterState())
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDefaultsIfEmpty()
        }
    }

    private val coreDataFlow = combine(
        repository.preferences,
        repository.syncStatus,
        repository.pockets,
        repository.categories,
        repository.members
    ) { prefs, sync, pockets, cats, members ->
        CoreBundle(prefs, sync, pockets, cats, members)
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        coreDataFlow,
        repository.transactions,
        _reportFilter,
        _txFilter
    ) { core, txs, repFilter, txFilter ->
        val pocketBalances = computePocketBalances(core.pockets, txs)
        val totalBalance = pocketBalances.sumOf { it.currentBalance }
        val thisMonth = FormatUtils.currentMonthKey()
        val currentMonthSummary = computeMonthlySummary(thisMonth, txs, core.categories, null, null)

        // Report computations
        val reportSummary = computeMonthlySummary(
            monthKey = repFilter.selectedMonth,
            allTxs = txs,
            categories = core.categories,
            memberFilter = repFilter.selectedMemberName,
            pocketFilter = repFilter.selectedPocketId
        )
        val reportBaseTxs = txs.filter { t ->
            t.dateIso.startsWith(repFilter.selectedMonth) &&
                (repFilter.selectedMemberName == null || t.memberName.equals(repFilter.selectedMemberName, true)) &&
                (repFilter.selectedPocketId == null || t.pocketId == repFilter.selectedPocketId)
        }
        val breakdownType = repFilter.typeFilter ?: TransactionType.EXPENSE
        val breakdowns = computeBreakdowns(reportBaseTxs, core.categories, breakdownType)
        val dailyTrend = computeDailyTrend(repFilter.selectedMonth, reportBaseTxs)
        val sixMonthBars = computeSixMonthBars(repFilter.selectedMonth, txs, repFilter.selectedMemberName, repFilter.selectedPocketId)
        val reportFilteredTxs = reportBaseTxs.filter { t ->
            (repFilter.typeFilter == null || TransactionType.fromRaw(t.type) == repFilter.typeFilter) &&
                (repFilter.selectedCategoryId == null || t.categoryId == repFilter.selectedCategoryId)
        }

        // Transactions tab filtering
        val q = txFilter.searchQuery.trim().lowercase()
        val filteredTxs = txs.filter { t ->
            (txFilter.selectedMonth == null || t.dateIso.startsWith(txFilter.selectedMonth)) &&
                (txFilter.typeFilter == null || TransactionType.fromRaw(t.type) == txFilter.typeFilter) &&
                (txFilter.pocketId == null || t.pocketId == txFilter.pocketId) &&
                (txFilter.categoryId == null || t.categoryId == txFilter.categoryId) &&
                (txFilter.memberName == null || t.memberName.equals(txFilter.memberName, true)) &&
                (q.isBlank() ||
                    t.categoryName.lowercase().contains(q) ||
                    t.note.lowercase().contains(q) ||
                    t.pocketName.lowercase().contains(q) ||
                    t.memberName.lowercase().contains(q))
        }

        FinanceUiState(
            isInitialized = true,
            preferences = core.prefs,
            syncStatus = core.sync,
            pockets = core.pockets,
            pocketBalances = pocketBalances,
            totalBalance = totalBalance,
            categories = core.categories,
            members = core.members,
            allTransactions = txs,
            currentMonthSummary = currentMonthSummary,
            reportFilter = repFilter,
            reportSummary = reportSummary,
            reportBreakdowns = breakdowns,
            reportDailyTrend = dailyTrend,
            sixMonthBars = sixMonthBars,
            reportFilteredTransactions = reportFilteredTxs,
            txFilter = txFilter,
            filteredTransactions = filteredTxs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FinanceUiState()
    )

    private data class CoreBundle(
        val prefs: AppPreferences,
        val sync: SyncStatus,
        val pockets: List<PocketEntity>,
        val categories: List<CategoryEntity>,
        val members: List<FamilyMemberEntity>
    )

    private fun computePocketBalances(
        pockets: List<PocketEntity>,
        txs: List<TransactionEntity>
    ): List<PocketBalance> = pockets.map { p ->
        val pTxs = txs.filter { it.pocketId == p.id }
        val income = pTxs.filter { TransactionType.fromRaw(it.type) == TransactionType.INCOME }.sumOf { it.amount }
        val expense = pTxs.filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }.sumOf { it.amount }
        PocketBalance(
            pocket = p,
            currentBalance = p.initialBalance + income - expense,
            totalIncome = income,
            totalExpense = expense,
            transactionCount = pTxs.size
        )
    }

    private fun computeMonthlySummary(
        monthKey: String,
        allTxs: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        memberFilter: String?,
        pocketFilter: String?
    ): MonthlySummary {
        fun matchFilters(t: TransactionEntity) =
            (memberFilter == null || t.memberName.equals(memberFilter, true)) &&
                (pocketFilter == null || t.pocketId == pocketFilter)

        val monthTxs = allTxs.filter { it.dateIso.startsWith(monthKey) && matchFilters(it) }
        val prevKey = FormatUtils.shiftMonth(monthKey, -1)
        val prevTxs = allTxs.filter { it.dateIso.startsWith(prevKey) && matchFilters(it) }

        val income = monthTxs.filter { TransactionType.fromRaw(it.type) == TransactionType.INCOME }.sumOf { it.amount }
        val expense = monthTxs.filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }.sumOf { it.amount }
        val prevIncome = prevTxs.filter { TransactionType.fromRaw(it.type) == TransactionType.INCOME }.sumOf { it.amount }
        val prevExpense = prevTxs.filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }.sumOf { it.amount }
        val net = income - expense
        val savingRate = if (income > 0L) (net.toFloat() / income.toFloat()) * 100f else 0f
        val deltaPercent = if (prevExpense > 0L) ((expense - prevExpense).toFloat() / prevExpense.toFloat()) * 100f else null
        val topCategory = computeBreakdowns(monthTxs, categories, TransactionType.EXPENSE).firstOrNull()

        return MonthlySummary(
            monthKey = monthKey,
            monthLabel = FormatUtils.monthLabel(monthKey),
            totalIncome = income,
            totalExpense = expense,
            netCashFlow = net,
            savingRate = savingRate,
            transactionCount = monthTxs.size,
            prevMonthExpense = prevExpense,
            prevMonthIncome = prevIncome,
            expenseDeltaPercent = deltaPercent,
            topCategory = topCategory
        )
    }

    private fun computeBreakdowns(
        monthTxs: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        type: TransactionType
    ): List<CategoryBreakdown> {
        val catMap = categories.associateBy { it.id }
        val typed = monthTxs.filter { TransactionType.fromRaw(it.type) == type }
        val total = typed.sumOf { it.amount }
        if (typed.isEmpty()) return emptyList()

        return typed.groupBy { it.categoryId.ifBlank { it.categoryName } }
            .map { (key, list) ->
                val cat = catMap[key]
                val amt = list.sumOf { it.amount }
                CategoryBreakdown(
                    categoryId = cat?.id ?: key,
                    categoryName = cat?.name ?: list.first().categoryName.ifBlank { "Lainnya" },
                    iconKey = cat?.iconKey ?: "TAG",
                    colorKey = cat?.colorKey ?: if (type == TransactionType.INCOME) "EMERALD" else "CORAL",
                    amount = amt,
                    percentage = if (total > 0L) (amt.toFloat() / total.toFloat()) * 100f else 0f,
                    count = list.size,
                    monthlyBudget = cat?.monthlyBudget ?: 0L
                )
            }
            .sortedByDescending { it.amount }
    }

    private fun computeDailyTrend(monthKey: String, monthTxs: List<TransactionEntity>): List<DailyTrendPoint> {
        val cal = Calendar.getInstance()
        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val monthIdx = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        cal.set(year, monthIdx, 1)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val dayIncome = LongArray(maxDay + 1)
        val dayExpense = LongArray(maxDay + 1)
        monthTxs.forEach { t ->
            val d = t.dateIso.takeLast(2).toIntOrNull() ?: return@forEach
            if (d in 1..maxDay) {
                if (TransactionType.fromRaw(t.type) == TransactionType.INCOME) {
                    dayIncome[d] += t.amount
                } else {
                    dayExpense[d] += t.amount
                }
            }
        }
        var cumExp = 0L
        var cumNet = 0L
        return (1..maxDay).map { day ->
            cumExp += dayExpense[day]
            cumNet += (dayIncome[day] - dayExpense[day])
            DailyTrendPoint(day, dayIncome[day], dayExpense[day], cumExp, cumNet)
        }
    }

    private fun computeSixMonthBars(
        anchorMonth: String,
        allTxs: List<TransactionEntity>,
        memberFilter: String?,
        pocketFilter: String?
    ): List<MonthlyBarPoint> {
        return (-5..0).map { offset ->
            val mKey = FormatUtils.shiftMonth(anchorMonth, offset)
            val mTxs = allTxs.filter { t ->
                t.dateIso.startsWith(mKey) &&
                    (memberFilter == null || t.memberName.equals(memberFilter, true)) &&
                    (pocketFilter == null || t.pocketId == pocketFilter)
            }
            MonthlyBarPoint(
                monthKey = mKey,
                shortLabel = FormatUtils.shortMonthLabel(mKey),
                income = mTxs.filter { TransactionType.fromRaw(it.type) == TransactionType.INCOME }.sumOf { it.amount },
                expense = mTxs.filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }.sumOf { it.amount }
            )
        }
    }

    // ---- User Actions ----
    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun saveTransaction(
        existingId: String?,
        dateIso: String,
        type: TransactionType,
        amount: Long,
        category: CategoryEntity,
        pocket: PocketEntity,
        memberName: String,
        note: String
    ) {
        viewModelScope.launch {
            val tx = TransactionEntity(
                id = existingId ?: UUID.randomUUID().toString(),
                dateIso = dateIso,
                type = type.name,
                amount = amount,
                categoryId = category.id,
                categoryName = category.name,
                pocketId = pocket.id,
                pocketName = pocket.name,
                memberName = memberName,
                note = note.trim()
            )
            repository.upsertTransaction(tx)
            _toastMessage.value = if (existingId == null) "Transaksi dicatat" else "Transaksi diperbarui"
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            _toastMessage.value = "Transaksi dihapus"
        }
    }

    fun saveCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.upsertCategory(category)
            _toastMessage.value = "Kategori \"${category.name}\" disimpan"
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            _toastMessage.value = "Kategori dihapus"
        }
    }

    fun savePocket(pocket: PocketEntity) {
        viewModelScope.launch {
            repository.upsertPocket(pocket)
            _toastMessage.value = "Kantong \"${pocket.name}\" disimpan"
        }
    }

    fun deletePocket(pocket: PocketEntity) {
        viewModelScope.launch {
            repository.deletePocket(pocket)
            _toastMessage.value = "Kantong dihapus"
        }
    }

    fun saveMember(member: FamilyMemberEntity) {
        viewModelScope.launch {
            repository.upsertMember(member)
            _toastMessage.value = "Anggota \"${member.name}\" disimpan"
        }
    }

    fun deleteMember(member: FamilyMemberEntity) {
        viewModelScope.launch {
            repository.deleteMember(member)
            _toastMessage.value = "Anggota dihapus"
        }
    }

    // ---- Preferences ----
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun toggleDarkModeQuick(currentlyDark: Boolean) {
        viewModelScope.launch {
            repository.setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
        }
    }

    fun setFamilyName(name: String) {
        viewModelScope.launch {
            repository.setFamilyName(name)
            _toastMessage.value = "Nama keluarga diperbarui"
        }
    }

    fun toggleHideBalances() {
        viewModelScope.launch {
            repository.setHideBalances(!uiState.value.preferences.hideBalances)
        }
    }

    fun setAutoMonthlyReport(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoMonthlyReport(enabled) }
    }

    fun setMonthlyBudget(amount: Long) {
        viewModelScope.launch {
            repository.setMonthlyBudget(amount)
            _toastMessage.value = "Target anggaran bulanan disimpan"
        }
    }

    fun saveSheetsConfig(url: String, token: String, autoSync: Boolean) {
        viewModelScope.launch {
            repository.saveSheetsConfig(url, token, autoSync)
            _toastMessage.value = "Pengaturan Google Sheets disimpan"
        }
    }

    // ---- Sync ----
    fun testSheetsConnection(url: String, token: String) {
        viewModelScope.launch {
            repository.testConnection(url, token)
                .onSuccess { _toastMessage.value = "Terhubung ke \"${it.spreadsheetName}\"" }
                .onFailure { _toastMessage.value = "Gagal: ${it.message}" }
        }
    }

    fun pushAllToSheets() {
        viewModelScope.launch {
            repository.pushAllToSheets()
                .onSuccess { _toastMessage.value = "Sinkronisasi ke Sheets selesai!" }
                .onFailure { _toastMessage.value = "Gagal sync: ${it.message}" }
        }
    }

    fun pullAllFromSheets() {
        viewModelScope.launch {
            repository.pullAllFromSheets()
                .onSuccess { count -> _toastMessage.value = "Berhasil tarik $count transaksi dari Sheets" }
                .onFailure { _toastMessage.value = "Gagal tarik: ${it.message}" }
        }
    }

    fun refreshMonthlyReportSheet() {
        viewModelScope.launch {
            repository.refreshMonthlyReportOnSheets()
                .onSuccess { _toastMessage.value = "Tab Laporan_Bulanan di Sheets diperbarui!" }
                .onFailure { _toastMessage.value = "Gagal: ${it.message}" }
        }
    }

    // ---- Filter Updates ----
    fun updateReportFilter(transform: (ReportFilterState) -> ReportFilterState) {
        _reportFilter.value = transform(_reportFilter.value)
    }

    fun updateTxFilter(transform: (TransactionFilterState) -> TransactionFilterState) {
        _txFilter.value = transform(_txFilter.value)
    }

    fun filterTransactionsByPocket(pocketId: String) {
        _txFilter.value = TransactionFilterState(pocketId = pocketId)
    }

    fun buildShareReportText(): String {
        val s = uiState.value
        return repository.buildMonthlyReportText(
            familyName = s.preferences.familyName,
            summary = s.reportSummary,
            breakdowns = s.reportBreakdowns
        )
    }

    fun buildCsvText(): String = repository.buildCsvExport(uiState.value.allTransactions)
}
