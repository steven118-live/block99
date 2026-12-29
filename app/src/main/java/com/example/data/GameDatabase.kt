package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface ScoreDao {
    @Query("SELECT * FROM leaderboard_entries ORDER BY score DESC, level DESC, createdAtMillis DESC")
    fun observeTopScores(): Flow<List<LeaderboardEntry>>

    @Query(
        "SELECT * FROM leaderboard_entries " +
            "WHERE mode = :mode AND LOWER(TRIM(displayName)) = LOWER(TRIM(:displayName)) " +
            "ORDER BY score DESC, level DESC, createdAtMillis DESC",
    )
    suspend fun getEntriesForPlayerAndMode(mode: String, displayName: String): List<LeaderboardEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(entry: LeaderboardEntry): Long

    @Query("DELETE FROM leaderboard_entries WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT MAX(score) FROM leaderboard_entries")
    suspend fun getBestScore(): Long?

    @Query("DELETE FROM leaderboard_entries")
    suspend fun clearAll()
}

@Database(
    entities = [LeaderboardEntry::class],
    version = 3,
    exportSchema = false,
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun scoreDao(): ScoreDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE leaderboard_entries ADD COLUMN mode TEXT NOT NULL DEFAULT 'STAGE'")
                db.execSQL("ALTER TABLE leaderboard_entries ADD COLUMN targetLines INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE leaderboard_entries ADD COLUMN bonusMode INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var instance: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "neon_blocks_99.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
