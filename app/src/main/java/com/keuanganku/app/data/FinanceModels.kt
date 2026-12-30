package com.keuanganku.app.data

data class DayTransactionsGroup(
    val dateEpochDay: Long,
    val transactions: List<TransactionWithCategory>
)

data class HomeSnapshot(
    val totalBalance: Long,
    val monthlyIncome: Long,
    val monthlyExpense: Long,
    val groupedTransactions: List<DayTransactionsGroup>
)

data class CategorySummaryItem(
    val categoryId: Long,
    val categoryName: String,
    val totalAmount: Long,
    val percentage: Float
)

data class MonthlySummarySnapshot(
    val totalIncome: Long,
    val totalExpense: Long,
    val netAmount: Long,
    val categoryBreakdown: List<CategorySummaryItem>
)

enum class DeleteCategoryResult {
    DELETED,
    ARCHIVED
}

class InvalidTransactionException(message: String) : IllegalArgumentException(message)

class CategoryRuleException(message: String) : IllegalArgumentException(message)
