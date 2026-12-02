package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ChessMateRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(displayNameHint: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayNameHint
                    ?.trim()
                    ?.take(60)
                    ?.takeIf { it.isNotEmpty() }
                    ?: "ChessMate Player"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "rating" to 800L,
                    "puzzleRating" to 850L,
                    "gamesPlayed" to 0L,
                    "gamesWon" to 0L,
                    "puzzlesSolved" to 0L,
                    "lessonsCompleted" to 0L,
                    "streakDays" to 1L,
                    "dailyChallengeSolvedDate" to "",
                    "preferredBoardTheme" to "emerald",
                    "coachVoiceEnabled" to true,
                    "completedLessonIds" to emptyList<String>(),
                    "solvedPuzzleIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        displayName: String,
        boardTheme: String,
        coachVoiceEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val validName = displayName.trim().take(60).ifEmpty { "ChessMate Player" }
            val validTheme = if (boardTheme in setOf("emerald", "walnut", "slate")) {
                boardTheme
            } else {
                "emerald"
            }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to validName,
                    "preferredBoardTheme" to validTheme,
                    "coachVoiceEnabled" to coachVoiceEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordLessonCompleted(
        lessonId: String,
        currentProfile: UserProfile
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(lessonId.isNotBlank()) { "Lesson ID cannot be blank." }
            if (lessonId in currentProfile.completedLessonIds) {
                return Result.success(Unit)
            }
            val updatedList = (currentProfile.completedLessonIds + lessonId).distinct().take(50)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completedLessonIds" to updatedList,
                    "lessonsCompleted" to updatedList.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordPuzzleSolved(
        puzzleId: String,
        isDailyChallenge: Boolean,
        todayDate: String,
        currentProfile: UserProfile
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(puzzleId.isNotBlank()) { "Puzzle ID cannot be blank." }
            val alreadySolved = puzzleId in currentProfile.solvedPuzzleIds
            val updatedIds = (currentProfile.solvedPuzzleIds + puzzleId).distinct().take(100)
            val newPuzzlesSolved = if (alreadySolved) {
                currentProfile.puzzlesSolved
            } else {
                currentProfile.puzzlesSolved + 1L
            }
            val newPuzzleRating = if (alreadySolved) {
                currentProfile.puzzleRating
            } else {
                (currentProfile.puzzleRating + 14L).coerceAtMost(3500L)
            }
            val newDailyDate = if (isDailyChallenge) {
                todayDate.take(20)
            } else {
                currentProfile.dailyChallengeSolvedDate
            }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "solvedPuzzleIds" to updatedIds,
                    "puzzlesSolved" to newPuzzlesSolved,
                    "puzzleRating" to newPuzzleRating,
                    "dailyChallengeSolvedDate" to newDailyDate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCompletedGameAndStats(
        opponentName: String,
        mode: String,
        result: String,
        fen: String,
        pgnMoves: List<String>,
        playerColor: String,
        userWon: Boolean,
        isDraw: Boolean,
        currentProfile: UserProfile
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/games"
        return try {
            val uid = requireUserId()
            val gameRef = db.collection("users").document(uid).collection("games").document()
            docPath = gameRef.path
            val safeMode = if (mode in setOf("ai", "pass_and_play", "sandbox")) mode else "ai"
            val safeResult = if (result in setOf("in_progress", "white_win", "black_win", "draw")) result else "draw"
            val safeColor = if (playerColor in setOf("white", "black")) playerColor else "white"
            val safeMoves = pgnMoves.take(400)

            val gamePayload = mapOf(
                "userId" to uid,
                "opponentName" to opponentName.take(60).ifBlank { "ChessMate Opponent" },
                "mode" to safeMode,
                "result" to safeResult,
                "fen" to fen.take(120),
                "pgnMoves" to safeMoves,
                "moveCount" to safeMoves.size.toLong().coerceIn(0L, 500L),
                "playerColor" to safeColor,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            gameRef.set(gamePayload).await()

            if (safeMode == "ai" && safeResult != "in_progress") {
                val delta = when {
                    userWon -> 16L
                    isDraw -> 2L
                    else -> -10L
                }
                val newRating = (currentProfile.rating + delta).coerceIn(100L, 3500L)
                val newGamesPlayed = currentProfile.gamesPlayed + 1L
                val newGamesWon = currentProfile.gamesWon + if (userWon) 1L else 0L
                db.collection("users").document(uid).update(
                    mapOf(
                        "rating" to newRating,
                        "gamesPlayed" to newGamesPlayed,
                        "gamesWon" to newGamesWon,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeRecentGames(userId: String): Flow<List<SavedGame>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/games"
        emitAll(
            db.collection("users").document(uid).collection("games")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(15)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedGame::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCoachMessages(userId: String): Flow<List<CoachMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/coachMessages"
        emitAll(
            db.collection("users").document(uid).collection("coachMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CoachMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addCoachMessage(
        role: String,
        content: String,
        contextFen: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/coachMessages"
        return try {
            val uid = requireUserId()
            val cleanRole = if (role == "user") "user" else "coach"
            val cleanContent = content.trim().take(4000)
            require(cleanContent.isNotEmpty()) { "Message content cannot be blank." }
            val docRef = db.collection("users").document(uid)
                .collection("coachMessages").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "role" to cleanRole,
                "content" to cleanContent,
                "contextFen" to contextFen.take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearCoachMessages(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/coachMessages"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("coachMessages")
            docPath = colRef.path
            val snapshot = colRef.get().await()
            for (doc in snapshot.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
