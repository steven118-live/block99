package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "leaderboard_entries")
data class LeaderboardEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val displayName: String,
    val score: Long,
    val level: Int,
    val lines: Int,
    val maxCombo: Int,
    val mode: String = "STAGE",
    val targetLines: Int = 0,
    val bonusMode: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
