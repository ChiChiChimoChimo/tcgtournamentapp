package com.example.buscapelea.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.buscapelea.data.db.dao.AchievementDao
import com.example.buscapelea.data.db.dao.NfcTagDao
import com.example.buscapelea.data.db.dao.TournamentDao
import com.example.buscapelea.data.db.dao.TrainerDao
import com.example.buscapelea.data.db.entities.AchievementEntity
import com.example.buscapelea.data.db.entities.NfcTagEntity
import com.example.buscapelea.data.db.entities.TournamentEntity
import com.example.buscapelea.data.db.entities.TournamentParticipant
import com.example.buscapelea.data.db.entities.TrainerEntity

@Database(
    entities = [
        TrainerEntity::class,
        TournamentEntity::class,
        TournamentParticipant::class,
        NfcTagEntity::class,
        AchievementEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun trainerDao(): TrainerDao
    abstract fun tournamentDao(): TournamentDao
    abstract fun nfcTagDao(): NfcTagDao
    abstract fun achievementDao(): AchievementDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        /** Migración 1→2: crea la tabla de logros cacheados. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS achievements (
                        id INTEGER NOT NULL PRIMARY KEY,
                        key TEXT NOT NULL,
                        name_es TEXT NOT NULL,
                        description_es TEXT NOT NULL,
                        icon_name TEXT NOT NULL,
                        reward_type TEXT NOT NULL,
                        reward_value TEXT NOT NULL,
                        is_active INTEGER NOT NULL,
                        unlocked_at TEXT
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pklogin_database"
                )
                .addMigrations(MIGRATION_1_2)
                .build()
                .also { INSTANCE = it }
            }
        }
    }
}
