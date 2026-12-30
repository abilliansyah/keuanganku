package com.keuanganku.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.withTransaction

class TransactionTypeConverter {
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)
}

@Database(
    entities = [CategoryEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(TransactionTypeConverter::class)
abstract class KeuangankuDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao

    suspend fun seedDefaultCategoriesIfEmpty() {
        withTransaction {
            if (categoryDao().countAll() == 0) {
                categoryDao().insertAll(DefaultCategories.initialEntities())
            }
        }
    }

    suspend fun replaceAllData(
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>
    ) {
        withTransaction {
            transactionDao().deleteAll()
            categoryDao().deleteAll()
            categoryDao().insertAll(categories)
            transactionDao().insertAll(transactions)
        }
    }

    companion object {
        private const val DATABASE_NAME = "keuanganku.db"

        fun create(context: Context): KeuangankuDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                KeuangankuDatabase::class.java,
                DATABASE_NAME
            ).build()
        }

        fun createInMemory(context: Context): KeuangankuDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                KeuangankuDatabase::class.java
            ).allowMainThreadQueries().build()
        }
    }
}
