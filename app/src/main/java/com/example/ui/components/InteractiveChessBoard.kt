package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.chess.ChessMove
import com.example.chess.ChessPiece
import com.example.chess.ChessPosition
import com.example.chess.ChessRules
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BoardEmeraldDark
import com.example.ui.theme.BoardEmeraldLight
import com.example.ui.theme.BoardSlateDark
import com.example.ui.theme.BoardSlateLight
import com.example.ui.theme.BoardWalnutDark
import com.example.ui.theme.BoardWalnutLight
import com.example.ui.theme.Charcoal800
import com.example.ui.theme.Charcoal900
import com.example.ui.theme.CrimsonCheck
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.hypot

enum class BoardTheme(
    val id: String,
    val label: String,
    val lightSquare: Color,
    val darkSquare: Color
) {
    EMERALD("emerald", "Tournament Green", BoardEmeraldLight, BoardEmeraldDark),
    WALNUT("walnut", "Classic Walnut", BoardWalnutLight, BoardWalnutDark),
    SLATE("slate", "Slate Forest", BoardSlateLight, BoardSlateDark);

    companion object {
        fun fromId(id: String): BoardTheme =
            entries.firstOrNull { it.id == id } ?: EMERALD
    }
}

@Composable
fun InteractiveChessBoard(
    position: ChessPosition,
    onMoveAttempt: (ChessMove) -> Unit,
    modifier: Modifier = Modifier,
    boardTheme: BoardTheme = BoardTheme.EMERALD,
    flipped: Boolean = false,
    interactive: Boolean = true,
    allowedColors: Set<PieceColor> = setOf(PieceColor.WHITE, PieceColor.BLACK),
    lastMove: ChessMove? = null,
    hintSquare: Square? = null,
    showCoordinates: Boolean = true
) {
    var selectedSquare by remember(position) { mutableStateOf<Square?>(null) }
    var draggedFromSquare by remember { mutableStateOf<Square?>(null) }
    var dragPointerOffset by remember { mutableStateOf<Offset?>(null) }
    var isActuallyDragging by remember { mutableStateOf(false) }
    var pendingPromotionMove by remember { mutableStateOf<Pair<Square, Square>?>(null) }

    val activeSource = draggedFromSquare ?: selectedSquare
    val legalMovesForSource = remember(position, activeSource, interactive, allowedColors) {
        if (!interactive || activeSource == null) {
            emptyList()
        } else {
            val piece = position.pieceAt(activeSource)
            if (piece != null && piece.color in allowedColors) {
                ChessRules.legalMovesFrom(position, activeSource)
            } else {
                emptyList()
            }
        }
    }
    val legalTargets = remember(legalMovesForSource) {
        legalMovesForSource.map { it.to }.toSet()
    }
    val checkedKingSquare = remember(position) {
        if (ChessRules.isInCheck(position, position.activeColor)) {
            ChessRules.findKing(position, position.activeColor)
        } else {
            null
        }
    }

    val textMeasurer = rememberTextMeasurer()

    fun commitOrPromptMove(from: Square, to: Square) {
        val matching = ChessRules.legalMovesFrom(position, from).filter { it.to == to }
        if (matching.isEmpty()) return
        if (matching.any { it.promotion != null }) {
            pendingPromotionMove = from to to
        } else {
            onMoveAttempt(matching.first())
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .border(2.dp, Charcoal800, RoundedCornerShape(14.dp))
            .testTag("interactive_chessboard")
    ) {
        val boardPx = constraints.maxWidth.toFloat()
        val squarePx = boardPx / 8f

        fun offsetToSquare(offset: Offset): Square? {
            if (squarePx <= 0f) return null
            val col = (offset.x / squarePx).toInt().coerceIn(0, 7)
            val row = (offset.y / squarePx).toInt().coerceIn(0, 7)
            val file = if (flipped) 7 - col else col
            val rank = if (flipped) row else 7 - row
            return Square(file, rank)
        }

        val hoverSquare = remember(dragPointerOffset, isActuallyDragging, flipped, boardPx) {
            if (isActuallyDragging && dragPointerOffset != null) {
                offsetToSquare(dragPointerOffset!!)
            } else {
                null
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(position, flipped, interactive, allowedColors) {
                    if (!interactive) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        val downSq = offsetToSquare(downPos)
                        if (downSq == null) return@awaitEachGesture

                        val pieceOnDown = position.pieceAt(downSq)
                        val canControlPiece = pieceOnDown != null &&
                            pieceOnDown.color == position.activeColor &&
                            pieceOnDown.color in allowedColors

                        val prevSelected = selectedSquare
                        var movedBeyondSlop = false
                        var lastPos = downPos

                        if (canControlPiece) {
                            draggedFromSquare = downSq
                            dragPointerOffset = downPos
                            isActuallyDragging = false
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                break
                            }
                            lastPos = change.position
                            if (canControlPiece) {
                                val dist = hypot(
                                    (lastPos.x - downPos.x).toDouble(),
                                    (lastPos.y - downPos.y).toDouble()
                                )
                                if (dist > squarePx * 0.16f) {
                                    movedBeyondSlop = true
                                    isActuallyDragging = true
                                }
                                dragPointerOffset = lastPos
                                change.consume()
                            }
                        }

                        val upSq = offsetToSquare(lastPos)

                        if (canControlPiece && movedBeyondSlop) {
                            if (upSq != null && upSq != downSq &&
                                ChessRules.legalMovesFrom(position, downSq).any { it.to == upSq }
                            ) {
                                selectedSquare = null
                                commitOrPromptMove(downSq, upSq)
                            } else {
                                selectedSquare = downSq
                            }
                        } else {
                            // Tap interaction
                            if (prevSelected != null && prevSelected != downSq &&
                                ChessRules.legalMovesFrom(position, prevSelected).any { it.to == downSq }
                            ) {
                                selectedSquare = null
                                commitOrPromptMove(prevSelected, downSq)
                            } else if (canControlPiece) {
                                selectedSquare = if (prevSelected == downSq) null else downSq
                            } else {
                                selectedSquare = null
                            }
                        }

                        draggedFromSquare = null
                        dragPointerOffset = null
                        isActuallyDragging = false
                    }
                }
        ) {
            val sq = size.width / 8f

            // 1. Squares & highlights
            for (row in 0..7) {
                for (col in 0..7) {
                    val file = if (flipped) 7 - col else col
                    val rank = if (flipped) row else 7 - row
                    val square = Square(file, rank)
                    val isLight = (file + rank) % 2 == 1
                    val baseColor = if (isLight) boardTheme.lightSquare else boardTheme.darkSquare
                    val topLeft = Offset(col * sq, row * sq)

                    drawRect(
                        color = baseColor,
                        topLeft = topLeft,
                        size = Size(sq, sq)
                    )

                    if (lastMove != null && (square == lastMove.from || square == lastMove.to)) {
                        drawRect(
                            color = AmberGold.copy(alpha = 0.34f),
                            topLeft = topLeft,
                            size = Size(sq, sq)
                        )
                    }

                    if (square == hintSquare) {
                        drawRect(
                            color = EmeraldPrimary.copy(alpha = 0.42f),
                            topLeft = topLeft,
                            size = Size(sq, sq)
                        )
                    }

                    if (square == activeSource) {
                        drawRect(
                            color = EmeraldPrimary.copy(alpha = 0.48f),
                            topLeft = topLeft,
                            size = Size(sq, sq)
                        )
                    }

                    if (square == checkedKingSquare) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(CrimsonCheck.copy(alpha = 0.85f), Color.Transparent),
                                center = Offset(topLeft.x + sq / 2f, topLeft.y + sq / 2f),
                                radius = sq * 0.65f
                            ),
                            topLeft = topLeft,
                            size = Size(sq, sq)
                        )
                    }

                    if (hoverSquare == square && square in legalTargets) {
                        drawRect(
                            color = EmeraldPrimary.copy(alpha = 0.55f),
                            topLeft = topLeft,
                            size = Size(sq, sq),
                            style = Stroke(width = (sq * 0.08f).coerceAtLeast(2f))
                        )
                    }
                }
            }

            // 2. Coordinates (inside leftmost column & bottom row, Chess.com style)
            if (showCoordinates && sq > 24f) {
                val labelSizeSp = (sq * 0.19f / density).coerceIn(8f, 12f).sp
                for (row in 0..7) {
                    val rank = if (flipped) row else 7 - row
                    val file = if (flipped) 7 else 0
                    val isLight = (file + rank) % 2 == 1
                    val labelColor = if (isLight) boardTheme.darkSquare else boardTheme.lightSquare
                    val measured = textMeasurer.measure(
                        text = "${'1' + rank}",
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = labelSizeSp,
                            color = labelColor
                        )
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(sq * 0.07f, row * sq + sq * 0.05f)
                    )
                }
                for (col in 0..7) {
                    val file = if (flipped) 7 - col else col
                    val rank = if (flipped) 7 else 0
                    val isLight = (file + rank) % 2 == 1
                    val labelColor = if (isLight) boardTheme.darkSquare else boardTheme.lightSquare
                    val measured = textMeasurer.measure(
                        text = "${'a' + file}",
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = labelSizeSp,
                            color = labelColor
                        )
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            col * sq + sq - measured.size.width - sq * 0.07f,
                            7 * sq + sq - measured.size.height - sq * 0.05f
                        )
                    )
                }
            }

            // 3. Static pieces
            for (row in 0..7) {
                for (col in 0..7) {
                    val file = if (flipped) 7 - col else col
                    val rank = if (flipped) row else 7 - row
                    val square = Square(file, rank)
                    val piece = position.pieceAt(square)
                    if (piece != null && !(isActuallyDragging && square == draggedFromSquare)) {
                        drawChessPiece(
                            piece = piece,
                            topLeft = Offset(col * sq, row * sq),
                            squareSize = sq
                        )
                    }
                }
            }

            // 4. Legal move markers
            for (target in legalTargets) {
                val col = if (flipped) 7 - target.file else target.file
                val row = if (flipped) target.rank else 7 - target.rank
                val center = Offset(col * sq + sq / 2f, row * sq + sq / 2f)
                val hasCapture = position.pieceAt(target) != null
                if (hasCapture) {
                    drawCircle(
                        color = Color(0xFF1A1E23).copy(alpha = 0.28f),
                        radius = sq * 0.43f,
                        center = center,
                        style = Stroke(width = sq * 0.10f)
                    )
                } else {
                    drawCircle(
                        color = Color(0xFF1A1E23).copy(alpha = 0.26f),
                        radius = sq * 0.16f,
                        center = center
                    )
                }
            }

            // 5. Dragged piece lifted under finger
            if (isActuallyDragging && draggedFromSquare != null && dragPointerOffset != null) {
                val draggedPiece = position.pieceAt(draggedFromSquare!!)
                if (draggedPiece != null) {
                    val liftedSize = sq * 1.18f
                    val pos = dragPointerOffset!!
                    drawChessPiece(
                        piece = draggedPiece,
                        topLeft = Offset(pos.x - liftedSize / 2f, pos.y - liftedSize * 0.58f),
                        squareSize = liftedSize
                    )
                }
            }
        }
    }

    val promoPair = pendingPromotionMove
    if (promoPair != null) {
        val promoColor = position.pieceAt(promoPair.first)?.color ?: PieceColor.WHITE
        PromotionPickerDialog(
            color = promoColor,
            onSelect = { pieceType ->
                val legal = ChessRules.legalMovesFrom(position, promoPair.first).firstOrNull {
                    it.to == promoPair.second && it.promotion == pieceType
                }
                pendingPromotionMove = null
                if (legal != null) onMoveAttempt(legal)
            },
            onDismiss = { pendingPromotionMove = null }
        )
    }
}

@Composable
private fun PromotionPickerDialog(
    color: PieceColor,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Charcoal900,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Promote Pawn",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(
                        PieceType.QUEEN,
                        PieceType.ROOK,
                        PieceType.BISHOP,
                        PieceType.KNIGHT
                    ).forEach { type ->
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Charcoal800)
                                .clickable { onSelect(type) }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ChessPieceGraphic(piece = ChessPiece(type, color))
                        }
                    }
                }
            }
        }
    }
}
