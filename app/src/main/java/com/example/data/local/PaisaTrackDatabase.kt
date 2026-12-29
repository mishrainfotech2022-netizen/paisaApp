package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.PaisaConstants

@Database(
    entities = [
        TransactionEntity::class,
        MonthlyBudgetEntity::class,
        AppConfigEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PaisaTrackDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun appConfigDao(): AppConfigDao

    companion object {
        const val DATABASE_NAME = "paisatrack_offline.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE app_config SET apkUpdateUrl = '${PaisaConstants.DEFAULT_APK_RELEASES_URL}' WHERE apkUpdateUrl = ''"
                )
            }
        }

        /**
         * Explicit migrations list so future schema upgrades preserve all user data.
         * Never use fallbackToDestructiveMigration().
         */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2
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
                                ) VALUES (1, 0, 'INR', '₹', 'LIGHT', 0, 0, '${PaisaConstants.DEFAULT_APK_RELEASES_URL}')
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
