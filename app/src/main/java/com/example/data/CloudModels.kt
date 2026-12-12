package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val displayName: String = "لاعب الشطرنج",
    val puzzleRating: Long = 1200L,
    val puzzlesSolvedCount: Long = 0L,
    val puzzleStreak: Long = 0L,
    val gamesPlayed: Long = 0L,
    val gamesWon: Long = 0L,
    val preferredBoardTheme: String = "WALNUT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedGame(
    @DocumentId val id: String = "",
    val title: String = "",
    val whitePlayer: String = "",
    val blackPlayer: String = "",
    val result: String = "IN_PROGRESS",
    val difficultyLevel: Long = 3L,
    val pgnMoves: List<String> = emptyList(),
    val finalFen: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PuzzleProgress(
    @DocumentId val id: String = "",
    val puzzleId: String = "",
    val solved: Boolean = false,
    val attempts: Long = 1L,
    val bestTimeSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkedOpening(
    @DocumentId val id: String = "",
    val ecoCode: String = "",
    val openingName: String = "",
    val personalNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val guestUid: String? = null,
    val guestName: String? = null,
    val status: String = "WAITING",
    val currentFen: String = "",
    val pgnMoves: List<String> = emptyList(),
    val uciMoves: List<String> = emptyList(),
    val lastMoveUci: String? = null,
    val turnColor: String = "WHITE",
    val winnerUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}
