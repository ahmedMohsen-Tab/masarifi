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
        RecurringItemEntity::class,
        SavingsGoalEntity::class,
        DebtEntity::class,
        FavoriteTemplateEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun walletDao(): WalletDao
    abstract fun customCategoryDao(): CustomCategoryDao
    abstract fun recurringItemDao(): RecurringItemDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun debtDao(): DebtDao
    abstract fun favoriteTemplateDao(): FavoriteTemplateDao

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

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `savings_goals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `targetMinorUnits` INTEGER NOT NULL,
                        `savedMinorUnits` INTEGER NOT NULL,
                        `colorArgb` INTEGER NOT NULL,
                        `targetDateEpochDay` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `debts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `personName` TEXT NOT NULL,
                        `direction` TEXT NOT NULL,
                        `totalMinorUnits` INTEGER NOT NULL,
                        `paidMinorUnits` INTEGER NOT NULL,
                        `walletId` INTEGER NOT NULL,
                        `dueDateEpochDay` INTEGER,
                        `note` TEXT NOT NULL,
                        `isSettled` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN receiptPath TEXT")
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorite_templates` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amountMinorUnits` INTEGER NOT NULL,
                        `categoryKey` TEXT NOT NULL,
                        `walletId` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `tags` TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "personal_finance_tracker.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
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
