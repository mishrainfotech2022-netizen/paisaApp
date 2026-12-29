package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransactionEntity::class,
        MonthlyBudgetEntity::class,
        AppConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PaisaTrackDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun appConfigDao(): AppConfigDao

    companion object {
        const val DATABASE_NAME = "paisatrack_offline.db"

        /**
         * Explicit migrations list so future schema upgrades preserve all user data.
         * Never use fallbackToDestructiveMigration().
         */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            // Example placeholder for future v1 -> v2 schema additions:
            // object : Migration(1, 2) { override fun migrate(db: SupportSQLiteDatabase) { ... } }
        )

        @Volatile
        private var INSTANCE: PaisaTrackDatabase? = null

        fun getInstance(context: Context): PaisaTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PaisaTrackDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            db.execSQL(
                                """
                                INSERT OR IGNORE INTO app_config (
                                    id, openingCapitalPaise, currencyCode, currencySymbol,
                                    themeMode, defaultMonthlyBudgetPaise, hasCompletedOnboarding, apkUpdateUrl
                                ) VALUES (1, 0, 'INR', '₹', 'LIGHT', 0, 0, '')
                                """.trimIndent()
                            )
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
