package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.BotDifficulty
import com.example.chess.ChessMove
import com.example.chess.ChessRules
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.ui.components.BoardTheme
import com.example.ui.components.ChessPieceGraphic
import com.example.ui.components.InteractiveChessBoard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.Charcoal700
import com.example.ui.theme.Charcoal800
import com.example.ui.theme.Charcoal850
import com.example.ui.theme.Charcoal950
import com.example.ui.theme.CrimsonCheck
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MistGrey
import com.example.ui.viewmodel.PlayGameState
import com.example.ui.viewmodel.PlayMode

@Composable
fun PlayScreen(
    state: PlayGameState,
    boardTheme: BoardTheme,
    onMoveAttempt: (ChessMove) -> Unit,
    onStartNewGame: (PlayMode, BotDifficulty, PieceColor) -> Unit,
    onFlipBoard: () -> Unit,
    onUndoMove: () -> Unit,
    onResign: () -> Unit,
    onAskCoachHint: (fen: String, moves: List<String>, competitive: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val allowedColors = when (state.mode) {
        PlayMode.VS_BOT -> setOf(state.playerColor)
        PlayMode.PASS_AND_PLAY, PlayMode.SANDBOX -> setOf(PieceColor.WHITE, PieceColor.BLACK)
    }

    val (materialDiff, capturedByWhite) = ChessRules.capturedMaterialDiff(state.position)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Charcoal950)
    ) {
        val isWide = maxWidth >= 820.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isWide) 28.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode & Difficulty Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Play Chess",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryWhite
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayMode.entries.forEach { mode ->
                        val selected = state.mode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onStartNewGame(mode, state.botDifficulty, state.playerColor) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = Charcoal950,
                                containerColor = Charcoal850,
                                labelColor = IvoryWhite
                            )
                        )
                    }
                }

                if (state.mode == PlayMode.VS_BOT) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BotDifficulty.entries.forEach { diff ->
                            val selected = state.botDifficulty == diff
                            FilterChip(
                                selected = selected,
                                onClick = { onStartNewGame(state.mode, diff, state.playerColor) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.SmartToy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("${diff.label} (${diff.ratingLabel})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Charcoal700,
                                    selectedLabelColor = EmeraldPrimary,
                                    containerColor = Charcoal850,
                                    labelColor = MistGrey
                                )
                            )
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier.weight(1.1f),
                        contentAlignment = Alignment.Center
                    ) {
                        InteractiveChessBoard(
                            position = state.position,
                            onMoveAttempt = onMoveAttempt,
                            boardTheme = boardTheme,
                            flipped = state.flipped,
                            interactive = state.resultSummary == null && !state.isBotThinking,
                            allowedColors = allowedColors,
                            lastMove = state.lastMove,
                            modifier = Modifier.widthIn(max = 520.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(0.9f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        StatusBanner(state = state, materialDiff = materialDiff, capturedByWhite = capturedByWhite)
                        MoveHistoryCard(sanMoves = state.sanMoves)
                        PlayControlsBar(
                            state = state,
                            onUndo = onUndoMove,
                            onFlip = onFlipBoard,
                            onNewGame = { onStartNewGame(state.mode, state.botDifficulty, state.playerColor) },
                            onResign = onResign,
                            onAskCoach = {
                                onAskCoachHint(
                                    state.position.toFen(),
                                    state.sanMoves,
                                    state.mode == PlayMode.VS_BOT && state.resultSummary == null
                                )
                            }
                        )
                    }
                }
            } else {
                StatusBanner(state = state, materialDiff = materialDiff, capturedByWhite = capturedByWhite)

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    InteractiveChessBoard(
                        position = state.position,
                        onMoveAttempt = onMoveAttempt,
                        boardTheme = boardTheme,
                        flipped = state.flipped,
                        interactive = state.resultSummary == null && !state.isBotThinking,
                        allowedColors = allowedColors,
                        lastMove = state.lastMove,
                        modifier = Modifier.widthIn(max = 480.dp)
                    )
                }

                MoveHistoryCard(sanMoves = state.sanMoves)

                PlayControlsBar(
                    state = state,
                    onUndo = onUndoMove,
                    onFlip = onFlipBoard,
                    onNewGame = { onStartNewGame(state.mode, state.botDifficulty, state.playerColor) },
                    onResign = onResign,
                    onAskCoach = {
                        onAskCoachHint(
                            state.position.toFen(),
                            state.sanMoves,
                            state.mode == PlayMode.VS_BOT && state.resultSummary == null
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusBanner(
    state: PlayGameState,
    materialDiff: Int,
    capturedByWhite: List<com.example.chess.ChessPiece>
) {
    val bannerColor = when {
        state.resultSummary != null -> EmeraldPrimary.copy(alpha = 0.18f)
        state.status == GameStatus.CHECK -> CrimsonCheck.copy(alpha = 0.18f)
        else -> Charcoal850
    }
    val statusText = when {
        state.resultSummary != null -> state.resultSummary
        state.isBotThinking -> "${state.botDifficulty.label} is thinking..."
        state.status == GameStatus.CHECK -> {
            val side = if (state.position.activeColor == PieceColor.WHITE) "White" else "Black"
            "Check! $side to respond"
        }
        state.position.activeColor == PieceColor.WHITE -> "White to move"
        else -> "Black to move"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = bannerColor
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, Charcoal700.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.isBotThinking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = EmeraldPrimary,
                        strokeWidth = 2.dp
                    )
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryWhite
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                capturedByWhite.take(6).forEach { piece ->
                    Box(modifier = Modifier.size(18.dp)) {
                        ChessPieceGraphic(piece = piece)
                    }
                }
                if (materialDiff != 0) {
                    val sign = if (materialDiff > 0) "+" else ""
                    Text(
                        text = "$sign${materialDiff / 100}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MoveHistoryCard(sanMoves: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Charcoal850
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, Charcoal700.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Move Notation",
                style = MaterialTheme.typography.labelMedium,
                color = MistGrey
            )
            if (sanMoves.isEmpty()) {
                Text(
                    text = "Make the opening move by dragging or tapping any piece.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistGrey
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val pairs = sanMoves.chunked(2)
                    pairs.forEachIndexed { idx, pair ->
                        val moveLabel = buildString {
                            append("${idx + 1}. ")
                            append(pair[0])
                            if (pair.size > 1) append(" ${pair[1]}")
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Charcoal800
                        ) {
                            Text(
                                text = moveLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = IvoryWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayControlsBar(
    state: PlayGameState,
    onUndo: () -> Unit,
    onFlip: () -> Unit,
    onNewGame: () -> Unit,
    onResign: () -> Unit,
    onAskCoach: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onUndo,
                enabled = state.historyPositions.size > 1 && !state.isBotThinking,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("play_undo_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Undo")
            }
            OutlinedButton(
                onClick = onFlip,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("play_flip_button")
            ) {
                Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Flip")
            }
            OutlinedButton(
                onClick = onNewGame,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("play_new_game_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.mode == PlayMode.VS_BOT && state.resultSummary == null && state.sanMoves.isNotEmpty()) {
                OutlinedButton(
                    onClick = onResign,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("play_resign_button")
                ) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = CrimsonCheck, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resign", color = CrimsonCheck)
                }
            }

            Button(
                onClick = onAskCoach,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Charcoal950
                ),
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("play_ask_coach_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Coach Hint",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
