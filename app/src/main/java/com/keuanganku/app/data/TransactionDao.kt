package com.keuanganku.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query(
        """
        SELECT COALESCE(
            SUM(CASE WHEN type = 'INCOME' THEN amount ELSE -amount END),
            0
        ) FROM transactions
        """
    )
    fun observeTotalBalance(): Flow<Long>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0) AS totalIncome,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0) AS totalExpense
        FROM transactions
        WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        """
    )
    fun observeMonthlyTotals(startEpochDay: Long, endEpochDay: Long): Flow<MonthlyTotalsRow>

    @Query(
        """
        SELECT
            t.id AS id,
            t.type AS type,
            t.amount AS amount,
            t.categoryId AS categoryId,
            c.name AS categoryName,
            c.isArchived AS categoryArchived,
            t.note AS note,
            t.dateEpochDay AS dateEpochDay,
            t.createdAtMillis AS createdAtMillis
        FROM transactions t
        INNER JOIN categories c ON t.categoryId = c.id
        WHERE t.dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        ORDER BY t.dateEpochDay DESC, t.createdAtMillis DESC, t.id DESC
        """
    )
    fun observeMonthlyTransactions(startEpochDay: Long, endEpochDay: Long): Flow<List<TransactionWithCategory>>

    @Query(
        """
        SELECT
            c.id AS categoryId,
            c.name AS categoryName,
            SUM(t.amount) AS totalAmount
        FROM transactions t
        INNER JOIN categories c ON t.categoryId = c.id
        WHERE t.type = :type AND t.dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        GROUP BY c.id, c.name
        ORDER BY totalAmount DESC, c.name ASC
        """
    )
    fun observeCategoryTotals(
        type: TransactionType,
        startEpochDay: Long,
        endEpochDay: Long
    ): Flow<List<CategoryTotalRow>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllOnce(): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countByCategoryId(categoryId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
