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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.chess.ChessContentCatalog
import com.example.chess.ChessMove
import com.example.chess.ChessPuzzle
import com.example.chess.PieceColor
import com.example.ui.components.BoardTheme
import com.example.ui.components.InteractiveChessBoard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.Charcoal700
import com.example.ui.theme.Charcoal850
import com.example.ui.theme.Charcoal950
import com.example.ui.theme.CrimsonCheck
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.MistGrey
import com.example.ui.viewmodel.PuzzleSessionState

@Composable
fun PuzzlesScreen(
    state: PuzzleSessionState,
    solvedPuzzleIds: List<String>,
    puzzleRating: Long,
    boardTheme: BoardTheme,
    onSelectPuzzle: (ChessPuzzle) -> Unit,
    onAttemptMove: (ChessMove) -> Unit,
    onToggleHint: () -> Unit,
    onResetPuzzle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePuzzle = state.activePuzzle
    val puzzles = ChessContentCatalog.puzzles
    val currentIndex = puzzles.indexOfFirst { it.id == activePuzzle.id }.coerceAtLeast(0)
    val nextPuzzle = puzzles[(currentIndex + 1) % puzzles.size]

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Tactical Puzzles",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryWhite
                    )
                    Text(
                        text = "Find the sharpest move on the board",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistGrey
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Charcoal850
                ) {
                    Text(
                        text = "Rating $puzzleRating",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGold,
                        modifier = Modifier
                            .border(1.dp, AmberGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Puzzle selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                puzzles.forEachIndexed { idx, puzzle ->
                    val selected = puzzle.id == activePuzzle.id
                    val solved = puzzle.id in solvedPuzzleIds
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPuzzle(puzzle) },
                        leadingIcon = if (solved || puzzle.isDailyChallenge) {
                            {
                                Icon(
                                    imageVector = if (solved) Icons.Default.CheckCircle else Icons.Default.Today,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = {
                            Text(if (puzzle.isDailyChallenge) "Daily" else "Puzzle ${idx + 1}")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Charcoal950,
                            selectedLeadingIconColor = Charcoal950,
                            containerColor = Charcoal850,
                            labelColor = IvoryWhite
                        )
                    )
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier.weight(1.05f),
                        contentAlignment = Alignment.Center
                    ) {
                        InteractiveChessBoard(
                            position = state.position,
                            onMoveAttempt = onAttemptMove,
                            boardTheme = boardTheme,
                            interactive = !state.isSolved,
                            allowedColors = setOf(state.position.activeColor),
                            lastMove = state.lastMove,
                            modifier = Modifier.widthIn(max = 500.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(0.95f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PuzzleDetailsCard(
                            state = state,
                            onToggleHint = onToggleHint,
                            onReset = onResetPuzzle,
                            onNextPuzzle = { onSelectPuzzle(nextPuzzle) }
                        )
                    }
                }
            } else {
                PuzzleDetailsCard(
                    state = state,
                    onToggleHint = onToggleHint,
                    onReset = onResetPuzzle,
                    onNextPuzzle = { onSelectPuzzle(nextPuzzle) }
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    InteractiveChessBoard(
                        position = state.position,
                        onMoveAttempt = onAttemptMove,
                        boardTheme = boardTheme,
                        interactive = !state.isSolved,
                        allowedColors = setOf(state.position.activeColor),
                        lastMove = state.lastMove,
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PuzzleDetailsCard(
    state: PuzzleSessionState,
    onToggleHint: () -> Unit,
    onReset: () -> Unit,
    onNextPuzzle: () -> Unit
) {
    val puzzle = state.activePuzzle
    val toMoveText = if (state.position.activeColor == PieceColor.WHITE) "White to move" else "Black to move"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Charcoal850
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, Charcoal700.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = puzzle.theme,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldVibrant
                )
                Text(
                    text = toMoveText,
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberGold
                )
            }

            Text(
                text = puzzle.title,
                style = MaterialTheme.typography.titleLarge,
                color = IvoryWhite
            )

            if (state.showHint && !state.isSolved) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberGold.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Coach Hint: ${puzzle.conceptualHint}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberGold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (state.feedbackMessage != null) {
                val fbColor = if (state.isSolved) EmeraldPrimary else CrimsonCheck
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = fbColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = state.feedbackMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fbColor,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleHint,
                    enabled = !state.isSolved,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("puzzle_hint_button")
                ) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.showHint) "Hide Hint" else "Hint")
                }

                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("puzzle_reset_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry")
                }
            }

            if (state.isSolved) {
                Button(
                    onClick = onNextPuzzle,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Charcoal950
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("puzzle_next_button")
                ) {
                    Text("Next Puzzle", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
