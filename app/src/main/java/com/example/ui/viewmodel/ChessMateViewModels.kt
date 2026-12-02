package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.BotDifficulty
import com.example.chess.ChessBot
import com.example.chess.ChessContentCatalog
import com.example.chess.ChessLesson
import com.example.chess.ChessMove
import com.example.chess.ChessPosition
import com.example.chess.ChessPuzzle
import com.example.chess.ChessRules
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.data.BritishCoachService
import com.example.data.ChessMateRepository
import com.example.data.CoachMessage
import com.example.data.SavedGame
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PlayMode(val id: String, val label: String) {
    VS_BOT("ai", "vs ChessMate Bot"),
    PASS_AND_PLAY("pass_and_play", "Pass & Play"),
    SANDBOX("sandbox", "Free Practice")
}

data class PlayGameState(
    val position: ChessPosition = ChessPosition.initial(),
    val historyPositions: List<ChessPosition> = listOf(ChessPosition.initial()),
    val sanMoves: List<String> = emptyList(),
    val lastMove: ChessMove? = null,
    val mode: PlayMode = PlayMode.VS_BOT,
    val botDifficulty: BotDifficulty = BotDifficulty.CLUB,
    val playerColor: PieceColor = PieceColor.WHITE,
    val flipped: Boolean = false,
    val isBotThinking: Boolean = false,
    val status: GameStatus = GameStatus.PLAYING,
    val resultSummary: String? = null,
    val savedToCloud: Boolean = false
)

data class PuzzleSessionState(
    val activePuzzle: ChessPuzzle = ChessContentCatalog.dailyChallenge,
    val position: ChessPosition = ChessPosition.fromFen(ChessContentCatalog.dailyChallenge.fen),
    val lastMove: ChessMove? = null,
    val showHint: Boolean = false,
    val feedbackMessage: String? = null,
    val isSolved: Boolean = false,
    val isIncorrectAttempt: Boolean = false
)

data class LearnSessionState(
    val activeLesson: ChessLesson = ChessContentCatalog.featuredLessons.first(),
    val stepIndex: Int = 0
)

sealed interface CoachStreamState {
    data object Idle : CoachStreamState
    data object Thinking : CoachStreamState
    data class Streaming(val partialText: String) : CoachStreamState
    data class Error(val message: String) : CoachStreamState
}

class ChessMateViewModel(
    private val repository: ChessMateRepository,
    private val currentUserId: String,
    initialDisplayName: String?,
    private val coachService: BritishCoachService = BritishCoachService()
) : ViewModel() {

    private companion object {
        const val TAG = "ChessMateVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(initialDisplayName)
        }
    }

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            UiState.Success(profile ?: UserProfile(userId = currentUserId))
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val recentGamesState: StateFlow<UiState<List<SavedGame>>> = repository.observeRecentGames(currentUserId)
        .map<List<SavedGame>, UiState<List<SavedGame>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing games", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load recent games"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val coachMessagesState: StateFlow<UiState<List<CoachMessage>>> = repository.observeCoachMessages(currentUserId)
        .map<List<CoachMessage>, UiState<List<CoachMessage>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing coach messages", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load coach messages"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // --- Home Interactive Preview Board ---
    private val _homePreviewPosition = MutableStateFlow(ChessPosition.initial())
    val homePreviewPosition: StateFlow<ChessPosition> = _homePreviewPosition.asStateFlow()

    private val _homePreviewLastMove = MutableStateFlow<ChessMove?>(null)
    val homePreviewLastMove: StateFlow<ChessMove?> = _homePreviewLastMove.asStateFlow()

    private val _homePreviewFlipped = MutableStateFlow(false)
    val homePreviewFlipped: StateFlow<Boolean> = _homePreviewFlipped.asStateFlow()

    fun makeHomePreviewMove(move: ChessMove) {
        val next = ChessRules.makeMove(_homePreviewPosition.value, move) ?: return
        _homePreviewPosition.value = next
        _homePreviewLastMove.value = move
    }

    fun resetHomePreview() {
        _homePreviewPosition.value = ChessPosition.initial()
        _homePreviewLastMove.value = null
    }

    fun flipHomePreview() {
        _homePreviewFlipped.update { !it }
    }

    // --- Play Screen State ---
    private val _playState = MutableStateFlow(PlayGameState())
    val playState: StateFlow<PlayGameState> = _playState.asStateFlow()

    fun startNewGame(
        mode: PlayMode = _playState.value.mode,
        difficulty: BotDifficulty = _playState.value.botDifficulty,
        playerColor: PieceColor = _playState.value.playerColor
    ) {
        val initial = ChessPosition.initial()
        _playState.value = PlayGameState(
            position = initial,
            historyPositions = listOf(initial),
            sanMoves = emptyList(),
            lastMove = null,
            mode = mode,
            botDifficulty = difficulty,
            playerColor = playerColor,
            flipped = (mode == PlayMode.VS_BOT && playerColor == PieceColor.BLACK),
            isBotThinking = false,
            status = GameStatus.PLAYING,
            resultSummary = null,
            savedToCloud = false
        )
        if (mode == PlayMode.VS_BOT && playerColor == PieceColor.BLACK) {
            triggerBotMove()
        }
    }

    fun flipPlayBoard() {
        _playState.update { it.copy(flipped = !it.flipped) }
    }

    fun undoPlayMove() {
        _playState.update { state ->
            if (state.isBotThinking || state.historyPositions.size <= 1) return@update state
            val stepsBack = if (state.mode == PlayMode.VS_BOT && state.historyPositions.size >= 3) 2 else 1
            val newHistory = state.historyPositions.dropLast(stepsBack)
            val newSans = state.sanMoves.dropLast(stepsBack)
            val restored = newHistory.last()
            state.copy(
                position = restored,
                historyPositions = newHistory,
                sanMoves = newSans,
                lastMove = null,
                status = ChessRules.gameStatus(restored),
                resultSummary = null
            )
        }
    }

    fun makePlayMove(move: ChessMove) {
        val current = _playState.value
        if (current.isBotThinking || current.resultSummary != null) return
        if (current.mode == PlayMode.VS_BOT && current.position.activeColor != current.playerColor) return

        val san = ChessRules.toSan(current.position, move)
        val next = ChessRules.makeMove(current.position, move) ?: return
        val status = ChessRules.gameStatus(next)
        val summary = buildResultSummary(status, next.activeColor)

        _playState.value = current.copy(
            position = next,
            historyPositions = current.historyPositions + next,
            sanMoves = current.sanMoves + san,
            lastMove = move,
            status = status,
            resultSummary = summary
        )

        if (summary != null) {
            persistCompletedGame()
        } else if (current.mode == PlayMode.VS_BOT && next.activeColor != current.playerColor) {
            triggerBotMove()
        }
    }

    fun resignPlayGame() {
        val current = _playState.value
        if (current.resultSummary != null || current.sanMoves.isEmpty()) return
        val winner = current.playerColor.opposite()
        val summary = if (winner == PieceColor.WHITE) "White wins by resignation" else "Black wins by resignation"
        _playState.value = current.copy(
            resultSummary = summary,
            isBotThinking = false
        )
        persistCompletedGame(forcedWinner = winner)
    }

    private fun triggerBotMove() {
        viewModelScope.launch {
            _playState.update { it.copy(isBotThinking = true) }
            delay(320L)
            val snapshot = _playState.value
            if (snapshot.resultSummary != null) {
                _playState.update { it.copy(isBotThinking = false) }
                return@launch
            }
            val botMove = withContext(Dispatchers.Default) {
                ChessBot.chooseBestMove(snapshot.position, snapshot.botDifficulty)
            }
            if (botMove == null) {
                _playState.update { it.copy(isBotThinking = false) }
                return@launch
            }
            val san = ChessRules.toSan(snapshot.position, botMove)
            val next = ChessRules.makeMove(snapshot.position, botMove)
            if (next != null) {
                val status = ChessRules.gameStatus(next)
                val summary = buildResultSummary(status, next.activeColor)
                _playState.update {
                    it.copy(
                        position = next,
                        historyPositions = it.historyPositions + next,
                        sanMoves = it.sanMoves + san,
                        lastMove = botMove,
                        isBotThinking = false,
                        status = status,
                        resultSummary = summary
                    )
                }
                if (summary != null) {
                    persistCompletedGame()
                }
            } else {
                _playState.update { it.copy(isBotThinking = false) }
            }
        }
    }

    private fun buildResultSummary(status: GameStatus, sideToMove: PieceColor): String? {
        return when (status) {
            GameStatus.CHECKMATE -> {
                val winner = if (sideToMove == PieceColor.WHITE) "Black" else "White"
                "Checkmate! $winner wins."
            }
            GameStatus.STALEMATE -> "Draw by stalemate."
            GameStatus.DRAW_FIFTY_MOVE -> "Draw by 50-move rule."
            GameStatus.DRAW_INSUFFICIENT_MATERIAL -> "Draw by insufficient material."
            else -> null
        }
    }

    private fun persistCompletedGame(forcedWinner: PieceColor? = null) {
        val state = _playState.value
        if (state.savedToCloud) return
        val profile = (profileState.value as? UiState.Success)?.data ?: return

        val winnerColor = forcedWinner ?: if (state.status == GameStatus.CHECKMATE) {
            state.position.activeColor.opposite()
        } else {
            null
        }
        val resultKey = when (winnerColor) {
            PieceColor.WHITE -> "white_win"
            PieceColor.BLACK -> "black_win"
            null -> "draw"
        }
        val userWon = winnerColor == state.playerColor
        val isDraw = winnerColor == null
        val opponentLabel = when (state.mode) {
            PlayMode.VS_BOT -> state.botDifficulty.label
            PlayMode.PASS_AND_PLAY -> "Pass & Play"
            PlayMode.SANDBOX -> "Practice Board"
        }

        _playState.update { it.copy(savedToCloud = true) }
        viewModelScope.launch {
            repository.saveCompletedGameAndStats(
                opponentName = opponentLabel,
                mode = state.mode.id,
                result = resultKey,
                fen = state.position.toFen(),
                pgnMoves = state.sanMoves,
                playerColor = if (state.playerColor == PieceColor.WHITE) "white" else "black",
                userWon = userWon,
                isDraw = isDraw,
                currentProfile = profile
            )
        }
    }

    // --- Learn Screen State ---
    private val _learnState = MutableStateFlow(LearnSessionState())
    val learnState: StateFlow<LearnSessionState> = _learnState.asStateFlow()

    fun selectLesson(lesson: ChessLesson) {
        _learnState.value = LearnSessionState(activeLesson = lesson, stepIndex = 0)
    }

    fun nextLessonStep() {
        _learnState.update {
            val max = it.activeLesson.steps.lastIndex
            it.copy(stepIndex = (it.stepIndex + 1).coerceAtMost(max))
        }
    }

    fun previousLessonStep() {
        _learnState.update {
            it.copy(stepIndex = (it.stepIndex - 1).coerceAtLeast(0))
        }
    }

    fun completeActiveLesson() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val lessonId = _learnState.value.activeLesson.id
        viewModelScope.launch {
            repository.recordLessonCompleted(lessonId, profile)
        }
    }

    // --- Puzzles Screen State ---
    private val _puzzleState = MutableStateFlow(PuzzleSessionState())
    val puzzleState: StateFlow<PuzzleSessionState> = _puzzleState.asStateFlow()

    fun selectPuzzle(puzzle: ChessPuzzle) {
        _puzzleState.value = PuzzleSessionState(
            activePuzzle = puzzle,
            position = ChessPosition.fromFen(puzzle.fen)
        )
    }

    fun togglePuzzleHint() {
        _puzzleState.update { it.copy(showHint = !it.showHint) }
    }

    fun resetActivePuzzle() {
        val p = _puzzleState.value.activePuzzle
        _puzzleState.value = PuzzleSessionState(
            activePuzzle = p,
            position = ChessPosition.fromFen(p.fen)
        )
    }

    fun attemptPuzzleMove(move: ChessMove) {
        val current = _puzzleState.value
        if (current.isSolved) return
        val expectedUci = current.activePuzzle.solutionUci.firstOrNull() ?: return
        val next = ChessRules.makeMove(current.position, move) ?: return

        val isExactMatch = move.uci.equals(expectedUci, ignoreCase = true) ||
            ChessRules.gameStatus(next) == GameStatus.CHECKMATE

        if (isExactMatch) {
            _puzzleState.value = current.copy(
                position = next,
                lastMove = move,
                isSolved = true,
                isIncorrectAttempt = false,
                feedbackMessage = current.activePuzzle.explanation
            )
            val profile = (profileState.value as? UiState.Success)?.data
            if (profile != null) {
                viewModelScope.launch {
                    repository.recordPuzzleSolved(
                        puzzleId = current.activePuzzle.id,
                        isDailyChallenge = current.activePuzzle.isDailyChallenge,
                        todayDate = todayIsoDate(),
                        currentProfile = profile
                    )
                }
            }
        } else {
            _puzzleState.value = current.copy(
                isIncorrectAttempt = true,
                feedbackMessage = "Not quite the sharpest continuation—have another look or tap Hint for a nudge."
            )
        }
    }

    // --- AI Coach Screen State ---
    private val _coachStreamState = MutableStateFlow<CoachStreamState>(CoachStreamState.Idle)
    val coachStreamState: StateFlow<CoachStreamState> = _coachStreamState.asStateFlow()

    private val _competitiveFairPlay = MutableStateFlow(false)
    val competitiveFairPlay: StateFlow<Boolean> = _competitiveFairPlay.asStateFlow()

    fun setCompetitiveFairPlay(enabled: Boolean) {
        _competitiveFairPlay.value = enabled
    }

    fun sendCoachQuestion(
        question: String,
        boardFen: String,
        moveHistorySan: List<String>,
        onSpeakReply: ((String) -> Unit)? = null
    ) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        if (_coachStreamState.value is CoachStreamState.Thinking ||
            _coachStreamState.value is CoachStreamState.Streaming
        ) return

        val history = (coachMessagesState.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _coachStreamState.value = CoachStreamState.Thinking
            repository.addCoachMessage(
                role = "user",
                content = trimmed,
                contextFen = boardFen
            )

            var latestReply = ""
            try {
                coachService.streamCoachResponse(
                    userPrompt = trimmed,
                    boardFen = boardFen,
                    moveHistorySan = moveHistorySan,
                    isCompetitiveGameActive = _competitiveFairPlay.value,
                    recentHistory = history
                ).collect { partial ->
                    latestReply = partial
                    _coachStreamState.value = CoachStreamState.Streaming(partial)
                }
                _coachStreamState.value = CoachStreamState.Idle
                if (latestReply.isNotBlank()) {
                    repository.addCoachMessage(
                        role = "coach",
                        content = latestReply,
                        contextFen = boardFen
                    )
                    onSpeakReply?.invoke(latestReply)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach Alistair inference failed", e)
                _coachStreamState.value = CoachStreamState.Error(
                    e.localizedMessage ?: "Coach Alistair could not respond right now."
                )
            }
        }
    }

    fun clearCoachConversation() {
        viewModelScope.launch {
            repository.clearCoachMessages()
            _coachStreamState.value = CoachStreamState.Idle
        }
    }

    // --- Preferences ---
    fun updateProfilePreferences(
        displayName: String,
        boardTheme: BoardThemePreference,
        coachVoiceEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updatePreferences(
                displayName = displayName,
                boardTheme = boardTheme.id,
                coachVoiceEnabled = coachVoiceEnabled
            )
        }
    }

    fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

enum class BoardThemePreference(val id: String, val label: String) {
    EMERALD("emerald", "Tournament Green"),
    WALNUT("walnut", "Classic Walnut"),
    SLATE("slate", "Slate Forest")
}
