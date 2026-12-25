package com.personalfinance.tracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransactionEntity::class,
        BudgetEntity::class,
        WalletEntity::class,
        CustomCategoryEntity::class,
        RecurringItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun walletDao(): WalletDao
    abstract fun customCategoryDao(): CustomCategoryDao
    abstract fun recurringItemDao(): RecurringItemDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private fun seedDefaultWallets(db: SupportSQLiteDatabase) {
            db.execSQL(
                "INSERT OR IGNORE INTO wallets (id, name, iconKey, colorArgb) VALUES (1, 'Cash', 'CASH', 4281236786)"
            )
            db.execSQL(
                "INSERT OR IGNORE INTO wallets (id, name, iconKey, colorArgb) VALUES (2, 'Bank Card', 'CARD', 4279592384)"
            )
            db.execSQL(
                "INSERT OR IGNORE INTO wallets (id, name, iconKey, colorArgb) VALUES (3, 'E-Wallet', 'EWALLET', 4285143962)"
            )
        }

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN walletId INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN toWalletId INTEGER"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wallets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `colorArgb` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_categories` (
                        `categoryKey` TEXT PRIMARY KEY NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `colorArgb` INTEGER NOT NULL,
                        `scope` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amountMinorUnits` INTEGER NOT NULL,
                        `categoryKey` TEXT NOT NULL,
                        `walletId` INTEGER NOT NULL,
                        `dayOfMonth` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `lastLoggedYearMonth` TEXT
                    )
                    """.trimIndent()
                )
                seedDefaultWallets(db)
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "personal_finance_tracker.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedDefaultWallets(db)
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
