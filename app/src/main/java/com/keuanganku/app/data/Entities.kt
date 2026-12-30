package com.keuanganku.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val type: TransactionType,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["categoryId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val type: TransactionType,
    val amount: Long,
    val categoryId: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAtMillis: Long
)

data class TransactionWithCategory(
    val id: Long,
    val type: TransactionType,
    val amount: Long,
    val categoryId: Long,
    val categoryName: String,
    val categoryArchived: Boolean,
    val note: String,
    val dateEpochDay: Long,
    val createdAtMillis: Long
)

data class CategoryTotalRow(
    val categoryId: Long,
    val categoryName: String,
    val totalAmount: Long
)

data class MonthlyTotalsRow(
    val totalIncome: Long,
    val totalExpense: Long
)

object DefaultCategories {
    fun initialEntities(): List<CategoryEntity> {
        val expenseNames = listOf(
            "Makan",
            "Transport",
            "Belanja",
            "Tagihan",
            "Hiburan",
            "Kesehatan",
            "Lainnya"
        )
        val incomeNames = listOf(
            "Gaji",
            "Tambahan",
            "Saldo Awal",
            "Lainnya"
        )
        val expenses = expenseNames.mapIndexed { index, name ->
            CategoryEntity(name = name, type = TransactionType.EXPENSE, isArchived = false, sortOrder = index)
        }
        val incomes = incomeNames.mapIndexed { index, name ->
            CategoryEntity(name = name, type = TransactionType.INCOME, isArchived = false, sortOrder = index)
        }
        return expenses + incomes
    }
}
