package com.example.sharedbudget.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.sharedbudget.data.local.dao.BudgetDao
import com.example.sharedbudget.data.local.entity.BudgetGroupEntity
import com.example.sharedbudget.data.local.entity.CategoryEntity
import com.example.sharedbudget.data.local.entity.CurrencyRateEntity
import com.example.sharedbudget.data.local.entity.TransactionEntity

@Database(
    entities = [
        BudgetGroupEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        CurrencyRateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun budgetDao(): BudgetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "shared_budget_local.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}