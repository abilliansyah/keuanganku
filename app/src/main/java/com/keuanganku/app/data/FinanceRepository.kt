package com.keuanganku.app.data

import androidx.room.withTransaction
import com.keuanganku.app.formatting.IndonesianDateFormatter
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class FinanceRepository(private val db: KeuangankuDatabase) {
    private val categoryDao = db.categoryDao()
    private val transactionDao = db.transactionDao()

    suspend fun ensureSeeded() {
        db.seedDefaultCategoriesIfEmpty()
    }

    fun observeHomeSnapshot(yearMonth: YearMonth): Flow<HomeSnapshot> {
        val range = IndonesianDateFormatter.monthEpochDayRange(yearMonth)
        return combine(
            transactionDao.observeTotalBalance(),
            transactionDao.observeMonthlyTotals(range.first, range.last),
            transactionDao.observeMonthlyTransactions(range.first, range.last)
        ) { totalBalance, monthlyTotals, transactions ->
            val grouped = transactions
                .groupBy { it.dateEpochDay }
                .entries
                .sortedByDescending { it.key }
                .map { (day, items) -> DayTransactionsGroup(dateEpochDay = day, transactions = items) }
            HomeSnapshot(
                totalBalance = totalBalance,
                monthlyIncome = monthlyTotals.totalIncome,
                monthlyExpense = monthlyTotals.totalExpense,
                groupedTransactions = grouped
            )
        }
    }

    fun observeMonthlySummary(
        yearMonth: YearMonth,
        breakdownType: TransactionType
    ): Flow<MonthlySummarySnapshot> {
        val range = IndonesianDateFormatter.monthEpochDayRange(yearMonth)
        return combine(
            transactionDao.observeMonthlyTotals(range.first, range.last),
            transactionDao.observeCategoryTotals(breakdownType, range.first, range.last)
        ) { totals, rows ->
            val breakdownTotal = rows.sumOf { it.totalAmount }
            val items = rows.map { row ->
                val pct = if (breakdownTotal > 0L) {
                    row.totalAmount.toFloat() / breakdownTotal.toFloat()
                } else {
                    0f
                }
                CategorySummaryItem(
                    categoryId = row.categoryId,
                    categoryName = row.categoryName,
                    totalAmount = row.totalAmount,
                    percentage = pct
                )
            }
            MonthlySummarySnapshot(
                totalIncome = totals.totalIncome,
                totalExpense = totals.totalExpense,
                netAmount = totals.totalIncome - totals.totalExpense,
                categoryBreakdown = items
            )
        }
    }

    fun observeActiveCategories(type: TransactionType): Flow<List<CategoryEntity>> {
        return categoryDao.observeActiveByType(type)
    }

    suspend fun getTransactionById(id: Long): TransactionEntity? {
        return transactionDao.getById(id)
    }

    suspend fun getCategoryById(id: Long): CategoryEntity? {
        return categoryDao.getById(id)
    }

    suspend fun saveTransaction(
        id: Long = 0L,
        type: TransactionType,
        amount: Long,
        categoryId: Long,
        note: String,
        dateEpochDay: Long,
        createdAtMillis: Long = System.currentTimeMillis()
    ): Long {
        if (amount <= 0L) {
            throw InvalidTransactionException("Nominal harus lebih dari 0")
        }
        val category = categoryDao.getById(categoryId)
            ?: throw InvalidTransactionException("Kategori tidak ditemukan")
        if (category.type != type) {
            throw InvalidTransactionException("Jenis kategori tidak sesuai dengan jenis transaksi")
        }

        val existing = if (id != 0L) {
            transactionDao.getById(id)
                ?: throw InvalidTransactionException("Transaksi tidak ditemukan")
        } else {
            null
        }

        if (category.isArchived && existing?.categoryId != categoryId) {
            throw InvalidTransactionException("Kategori yang sudah diarsipkan tidak bisa dipilih untuk transaksi baru")
        }

        val trimmedNote = note.trim()
        return if (existing == null) {
            transactionDao.insert(
                TransactionEntity(
                    type = type,
                    amount = amount,
                    categoryId = categoryId,
                    note = trimmedNote,
                    dateEpochDay = dateEpochDay,
                    createdAtMillis = createdAtMillis
                )
            )
        } else {
            transactionDao.update(
                existing.copy(
                    type = type,
                    amount = amount,
                    categoryId = categoryId,
                    note = trimmedNote,
                    dateEpochDay = dateEpochDay
                )
            )
            existing.id
        }
    }

    suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteById(id)
    }

    suspend fun addCategory(name: String, type: TransactionType): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            throw CategoryRuleException("Nama kategori tidak boleh kosong")
        }
        val all = categoryDao.getAllOnce()
        val duplicate = all.any {
            it.type == type && !it.isArchived && it.name.equals(trimmed, ignoreCase = true)
        }
        if (duplicate) {
            throw CategoryRuleException("Kategori \"$trimmed\" sudah ada")
        }
        val nextOrder = (all.filter { it.type == type }.maxOfOrNull { it.sortOrder } ?: -1) + 1
        return categoryDao.insert(
            CategoryEntity(
                name = trimmed,
                type = type,
                isArchived = false,
                sortOrder = nextOrder
            )
        )
    }

    suspend fun renameCategory(id: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) {
            throw CategoryRuleException("Nama kategori tidak boleh kosong")
        }
        val existing = categoryDao.getById(id)
            ?: throw CategoryRuleException("Kategori tidak ditemukan")
        val all = categoryDao.getAllOnce()
        val duplicate = all.any {
            it.id != id && it.type == existing.type && !it.isArchived && it.name.equals(trimmed, ignoreCase = true)
        }
        if (duplicate) {
            throw CategoryRuleException("Kategori \"$trimmed\" sudah ada")
        }
        categoryDao.updateName(id, trimmed)
    }

    suspend fun deleteOrArchiveCategory(id: Long): DeleteCategoryResult {
        return db.withTransaction {
            val category = categoryDao.getById(id)
                ?: throw CategoryRuleException("Kategori tidak ditemukan")
            if (!category.isArchived && categoryDao.countActiveByType(category.type) <= 1) {
                throw CategoryRuleException("Minimal harus ada 1 kategori aktif")
            }
            val usageCount = transactionDao.countByCategoryId(id)
            if (usageCount > 0) {
                categoryDao.setArchived(id, true)
                DeleteCategoryResult.ARCHIVED
            } else {
                categoryDao.deleteById(id)
                DeleteCategoryResult.DELETED
            }
        }
    }

    suspend fun exportSnapshot(): Pair<List<CategoryEntity>, List<TransactionEntity>> {
        return db.withTransaction {
            categoryDao.getAllOnce() to transactionDao.getAllOnce()
        }
    }

    suspend fun restoreSnapshot(
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>
    ) {
        db.replaceAllData(categories, transactions)
    }
}
