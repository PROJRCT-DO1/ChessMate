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
    val userId: String = "",
    val displayName: String = "ChessMate Player",
    val rating: Long = 800L,
    val puzzleRating: Long = 850L,
    val gamesPlayed: Long = 0L,
    val gamesWon: Long = 0L,
    val puzzlesSolved: Long = 0L,
    val lessonsCompleted: Long = 0L,
    val streakDays: Long = 1L,
    val dailyChallengeSolvedDate: String = "",
    val preferredBoardTheme: String = "emerald",
    val coachVoiceEnabled: Boolean = true,
    val completedLessonIds: List<String> = emptyList(),
    val solvedPuzzleIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedGame(
    @DocumentId val id: String = "",
    val userId: String = "",
    val opponentName: String = "ChessMate Club Bot",
    val mode: String = "ai",
    val result: String = "in_progress",
    val fen: String = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
    val pgnMoves: List<String> = emptyList(),
    val moveCount: Long = 0L,
    val playerColor: String = "white",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoachMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "coach",
    val content: String = "",
    val contextFen: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
