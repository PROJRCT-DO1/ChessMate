package com.example.chess

import kotlin.math.abs

enum class PieceColor {
    WHITE, BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val fenChar: Char, val sanSymbol: String, val value: Int) {
    PAWN('p', "", 100),
    KNIGHT('n', "N", 320),
    BISHOP('b', "B", 330),
    ROOK('r', "R", 500),
    QUEEN('q', "Q", 900),
    KING('k', "K", 20000);

    companion object {
        fun fromFenChar(c: Char): PieceType? = entries.firstOrNull {
            it.fenChar.equals(c, ignoreCase = true)
        }
    }
}

data class ChessPiece(
    val type: PieceType,
    val color: PieceColor
) {
    fun toFenChar(): Char =
        if (color == PieceColor.WHITE) type.fenChar.uppercaseChar() else type.fenChar
}

data class Square(val file: Int, val rank: Int) {
    val isValid: Boolean get() = file in 0..7 && rank in 0..7
    val algebraic: String get() = "${'a' + file}${'1' + rank}"

    companion object {
        fun fromAlgebraic(s: String): Square? {
            if (s.length != 2) return null
            val f = s[0] - 'a'
            val r = s[1] - '1'
            return Square(f, r).takeIf { it.isValid }
        }
    }
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun toFen(): String {
        val sb = StringBuilder()
        if (whiteKingSide) sb.append('K')
        if (whiteQueenSide) sb.append('Q')
        if (blackKingSide) sb.append('k')
        if (blackQueenSide) sb.append('q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }

    companion object {
        fun fromFen(s: String): CastlingRights {
            if (s == "-") return CastlingRights(false, false, false, false)
            return CastlingRights(
                whiteKingSide = 'K' in s,
                whiteQueenSide = 'Q' in s,
                blackKingSide = 'k' in s,
                blackQueenSide = 'q' in s
            )
        }
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastling: Boolean = false
) {
    val uci: String
        get() = "${from.algebraic}${to.algebraic}${promotion?.fenChar ?: ""}"
}

enum class GameStatus {
    PLAYING,
    CHECK,
    CHECKMATE,
    STALEMATE,
    DRAW_FIFTY_MOVE,
    DRAW_INSUFFICIENT_MATERIAL
}

data class ChessPosition(
    val board: List<ChessPiece?>, // 64 squares: index = rank * 8 + file (rank 0 = '1', rank 7 = '8')
    val activeColor: PieceColor = PieceColor.WHITE,
    val castlingRights: CastlingRights = CastlingRights(),
    val enPassantTarget: Square? = null,
    val halfmoveClock: Int = 0,
    val fullmoveNumber: Int = 1
) {
    fun pieceAt(square: Square): ChessPiece? =
        if (square.isValid) board[square.rank * 8 + square.file] else null

    fun pieceAt(file: Int, rank: Int): ChessPiece? =
        if (file in 0..7 && rank in 0..7) board[rank * 8 + file] else null

    fun toFen(): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = pieceAt(file, rank)
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.toFenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ').append(if (activeColor == PieceColor.WHITE) 'w' else 'b')
        sb.append(' ').append(castlingRights.toFen())
        sb.append(' ').append(enPassantTarget?.algebraic ?: "-")
        sb.append(' ').append(halfmoveClock)
        sb.append(' ').append(fullmoveNumber)
        return sb.toString()
    }

    companion object {
        const val STARTING_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun initial(): ChessPosition = fromFen(STARTING_FEN)

        fun fromFen(fen: String): ChessPosition {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.isNotEmpty()) { "Invalid FEN" }
            val board = MutableList<ChessPiece?>(64) { null }
            val ranks = parts[0].split('/')
            require(ranks.size == 8) { "Invalid FEN board ranks" }
            for ((idx, rankStr) in ranks.withIndex()) {
                val rank = 7 - idx
                var file = 0
                for (ch in rankStr) {
                    if (ch.isDigit()) {
                        file += ch.digitToInt()
                    } else {
                        val type = PieceType.fromFenChar(ch)
                            ?: error("Invalid FEN piece char: $ch")
                        val color = if (ch.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                        if (file in 0..7) {
                            board[rank * 8 + file] = ChessPiece(type, color)
                        }
                        file++
                    }
                }
            }
            val active = if (parts.getOrNull(1) == "b") PieceColor.BLACK else PieceColor.WHITE
            val castling = parts.getOrNull(2)?.let { CastlingRights.fromFen(it) } ?: CastlingRights()
            val ep = parts.getOrNull(3)?.let { Square.fromAlgebraic(it) }
            val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return ChessPosition(board, active, castling, ep, half, full)
        }
    }
}

object ChessRules {

    fun legalMoves(position: ChessPosition): List<ChessMove> {
        val pseudo = generatePseudoLegalMoves(position)
        val us = position.activeColor
        return pseudo.filter { move ->
            val next = applyMoveUnchecked(position, move)
            !isInCheck(next, us)
        }
    }

    fun legalMovesFrom(position: ChessPosition, from: Square): List<ChessMove> {
        val piece = position.pieceAt(from) ?: return emptyList()
        if (piece.color != position.activeColor) return emptyList()
        return legalMoves(position).filter { it.from == from }
    }

    fun isLegalMove(position: ChessPosition, move: ChessMove): Boolean {
        return legalMovesFrom(position, move.from).any {
            it.to == move.to && it.promotion == move.promotion
        }
    }

    fun makeMove(position: ChessPosition, move: ChessMove): ChessPosition? {
        val legal = legalMovesFrom(position, move.from).firstOrNull {
            it.to == move.to && (it.promotion == move.promotion ||
                (it.promotion == PieceType.QUEEN && move.promotion == null &&
                    position.pieceAt(move.from)?.type == PieceType.PAWN &&
                    (move.to.rank == 0 || move.to.rank == 7)))
        } ?: return null
        return applyMoveUnchecked(position, legal)
    }

    fun gameStatus(position: ChessPosition): GameStatus {
        val moves = legalMoves(position)
        val inCheck = isInCheck(position, position.activeColor)
        if (moves.isEmpty()) {
            return if (inCheck) GameStatus.CHECKMATE else GameStatus.STALEMATE
        }
        if (position.halfmoveClock >= 100) return GameStatus.DRAW_FIFTY_MOVE
        if (hasInsufficientMaterial(position)) return GameStatus.DRAW_INSUFFICIENT_MATERIAL
        return if (inCheck) GameStatus.CHECK else GameStatus.PLAYING
    }

    fun isInCheck(position: ChessPosition, color: PieceColor): Boolean {
        val kingSq = findKing(position, color) ?: return false
        return isSquareAttacked(position, kingSq, color.opposite())
    }

    fun findKing(position: ChessPosition, color: PieceColor): Square? {
        for (rank in 0..7) {
            for (file in 0..7) {
                val p = position.pieceAt(file, rank)
                if (p?.type == PieceType.KING && p.color == color) {
                    return Square(file, rank)
                }
            }
        }
        return null
    }

    fun toSan(position: ChessPosition, move: ChessMove): String {
        val piece = position.pieceAt(move.from) ?: return move.uci
        val next = applyMoveUnchecked(position, move)
        val status = gameStatus(next)
        val suffix = when (status) {
            GameStatus.CHECKMATE -> "#"
            GameStatus.CHECK -> "+"
            else -> ""
        }

        if (move.isCastling) {
            val base = if (move.to.file > move.from.file) "O-O" else "O-O-O"
            return base + suffix
        }

        val isCapture = position.pieceAt(move.to) != null || move.isEnPassant
        val sb = StringBuilder()
        if (piece.type == PieceType.PAWN) {
            if (isCapture) {
                sb.append(('a' + move.from.file)).append('x')
            }
            sb.append(move.to.algebraic)
            if (move.promotion != null) {
                sb.append('=').append(move.promotion.sanSymbol)
            }
        } else {
            sb.append(piece.type.sanSymbol)
            val peers = legalMoves(position).filter {
                it.to == move.to && it.from != move.from && position.pieceAt(it.from)?.type == piece.type
            }
            if (peers.isNotEmpty()) {
                val sameFile = peers.any { it.from.file == move.from.file }
                val sameRank = peers.any { it.from.rank == move.from.rank }
                if (!sameFile) {
                    sb.append(('a' + move.from.file))
                } else if (!sameRank) {
                    sb.append(('1' + move.from.rank))
                } else {
                    sb.append(move.from.algebraic)
                }
            }
            if (isCapture) sb.append('x')
            sb.append(move.to.algebraic)
        }
        sb.append(suffix)
        return sb.toString()
    }

    fun capturedMaterialDiff(position: ChessPosition): Pair<Int, List<ChessPiece>> {
        val startCounts = mapOf(
            PieceType.QUEEN to 1,
            PieceType.ROOK to 2,
            PieceType.BISHOP to 2,
            PieceType.KNIGHT to 2,
            PieceType.PAWN to 8
        )
        var whiteScore = 0
        var blackScore = 0
        val currentWhite = mutableMapOf<PieceType, Int>()
        val currentBlack = mutableMapOf<PieceType, Int>()
        for (p in position.board) {
            if (p != null && p.type != PieceType.KING) {
                if (p.color == PieceColor.WHITE) {
                    whiteScore += p.type.value
                    currentWhite[p.type] = (currentWhite[p.type] ?: 0) + 1
                } else {
                    blackScore += p.type.value
                    currentBlack[p.type] = (currentBlack[p.type] ?: 0) + 1
                }
            }
        }
        val capturedByWhite = mutableListOf<ChessPiece>()
        for ((type, maxCount) in startCounts) {
            val missing = (maxCount - (currentBlack[type] ?: 0)).coerceAtLeast(0)
            repeat(missing) { capturedByWhite.add(ChessPiece(type, PieceColor.BLACK)) }
        }
        return (whiteScore - blackScore) to capturedByWhite
    }

    private fun hasInsufficientMaterial(position: ChessPosition): Boolean {
        val nonKings = position.board.filterNotNull().filter { it.type != PieceType.KING }
        if (nonKings.isEmpty()) return true
        if (nonKings.size == 1 && (nonKings[0].type == PieceType.BISHOP || nonKings[0].type == PieceType.KNIGHT)) {
            return true
        }
        return false
    }

    fun isSquareAttacked(position: ChessPosition, target: Square, byColor: PieceColor): Boolean {
        // Pawn attacks
        val pawnDir = if (byColor == PieceColor.WHITE) -1 else 1
        for (df in listOf(-1, 1)) {
            val sq = Square(target.file + df, target.rank + pawnDir)
            val p = position.pieceAt(sq)
            if (p?.color == byColor && p.type == PieceType.PAWN) return true
        }

        // Knight attacks
        val knightOffsets = listOf(
            -2 to -1, -2 to 1, -1 to -2, -1 to 2,
            1 to -2, 1 to 2, 2 to -1, 2 to 1
        )
        for ((df, dr) in knightOffsets) {
            val p = position.pieceAt(target.file + df, target.rank + dr)
            if (p?.color == byColor && p.type == PieceType.KNIGHT) return true
        }

        // King attacks
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val p = position.pieceAt(target.file + df, target.rank + dr)
                if (p?.color == byColor && p.type == PieceType.KING) return true
            }
        }

        // Orthogonal rays (Rook / Queen)
        val orthDirs = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        for ((df, dr) in orthDirs) {
            var f = target.file + df
            var r = target.rank + dr
            while (f in 0..7 && r in 0..7) {
                val p = position.pieceAt(f, r)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += df
                r += dr
            }
        }

        // Diagonal rays (Bishop / Queen)
        val diagDirs = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
        for ((df, dr) in diagDirs) {
            var f = target.file + df
            var r = target.rank + dr
            while (f in 0..7 && r in 0..7) {
                val p = position.pieceAt(f, r)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += df
                r += dr
            }
        }
        return false
    }

    private fun generatePseudoLegalMoves(position: ChessPosition): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        val us = position.activeColor
        val them = us.opposite()

        for (rank in 0..7) {
            for (file in 0..7) {
                val piece = position.pieceAt(file, rank) ?: continue
                if (piece.color != us) continue
                val from = Square(file, rank)

                when (piece.type) {
                    PieceType.PAWN -> {
                        val dir = if (us == PieceColor.WHITE) 1 else -1
                        val startRank = if (us == PieceColor.WHITE) 1 else 6
                        val promoRank = if (us == PieceColor.WHITE) 7 else 0

                        val oneStep = Square(file, rank + dir)
                        if (oneStep.isValid && position.pieceAt(oneStep) == null) {
                            if (oneStep.rank == promoRank) {
                                for (promo in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                                    moves.add(ChessMove(from, oneStep, promotion = promo))
                                }
                            } else {
                                moves.add(ChessMove(from, oneStep))
                                if (rank == startRank) {
                                    val twoStep = Square(file, rank + 2 * dir)
                                    if (position.pieceAt(twoStep) == null) {
                                        moves.add(ChessMove(from, twoStep))
                                    }
                                }
                            }
                        }

                        for (df in listOf(-1, 1)) {
                            val capSq = Square(file + df, rank + dir)
                            if (!capSq.isValid) continue
                            val target = position.pieceAt(capSq)
                            if (target != null && target.color == them) {
                                if (capSq.rank == promoRank) {
                                    for (promo in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                                        moves.add(ChessMove(from, capSq, promotion = promo))
                                    }
                                } else {
                                    moves.add(ChessMove(from, capSq))
                                }
                            } else if (position.enPassantTarget == capSq) {
                                moves.add(ChessMove(from, capSq, isEnPassant = true))
                            }
                        }
                    }

                    PieceType.KNIGHT -> {
                        val offsets = listOf(
                            -2 to -1, -2 to 1, -1 to -2, -1 to 2,
                            1 to -2, 1 to 2, 2 to -1, 2 to 1
                        )
                        for ((df, dr) in offsets) {
                            val to = Square(file + df, rank + dr)
                            if (!to.isValid) continue
                            val target = position.pieceAt(to)
                            if (target == null || target.color == them) {
                                moves.add(ChessMove(from, to))
                            }
                        }
                    }

                    PieceType.BISHOP -> addSlidingMoves(position, from, us, listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1), moves)
                    PieceType.ROOK -> addSlidingMoves(position, from, us, listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1), moves)
                    PieceType.QUEEN -> addSlidingMoves(
                        position,
                        from,
                        us,
                        listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1, 1 to 0, -1 to 0, 0 to 1, 0 to -1),
                        moves
                    )

                    PieceType.KING -> {
                        for (df in -1..1) {
                            for (dr in -1..1) {
                                if (df == 0 && dr == 0) continue
                                val to = Square(file + df, rank + dr)
                                if (!to.isValid) continue
                                val target = position.pieceAt(to)
                                if (target == null || target.color == them) {
                                    moves.add(ChessMove(from, to))
                                }
                            }
                        }

                        // Castling
                        val homeRank = if (us == PieceColor.WHITE) 0 else 7
                        if (rank == homeRank && file == 4 && !isSquareAttacked(position, from, them)) {
                            val canKingSide = if (us == PieceColor.WHITE) position.castlingRights.whiteKingSide else position.castlingRights.blackKingSide
                            if (canKingSide &&
                                position.pieceAt(5, homeRank) == null &&
                                position.pieceAt(6, homeRank) == null &&
                                position.pieceAt(7, homeRank)?.let { it.type == PieceType.ROOK && it.color == us } == true &&
                                !isSquareAttacked(position, Square(5, homeRank), them) &&
                                !isSquareAttacked(position, Square(6, homeRank), them)
                            ) {
                                moves.add(ChessMove(from, Square(6, homeRank), isCastling = true))
                            }

                            val canQueenSide = if (us == PieceColor.WHITE) position.castlingRights.whiteQueenSide else position.castlingRights.blackQueenSide
                            if (canQueenSide &&
                                position.pieceAt(3, homeRank) == null &&
                                position.pieceAt(2, homeRank) == null &&
                                position.pieceAt(1, homeRank) == null &&
                                position.pieceAt(0, homeRank)?.let { it.type == PieceType.ROOK && it.color == us } == true &&
                                !isSquareAttacked(position, Square(3, homeRank), them) &&
                                !isSquareAttacked(position, Square(2, homeRank), them)
                            ) {
                                moves.add(ChessMove(from, Square(2, homeRank), isCastling = true))
                            }
                        }
                    }
                }
            }
        }
        return moves
    }

    private fun addSlidingMoves(
        position: ChessPosition,
        from: Square,
        us: PieceColor,
        dirs: List<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((df, dr) in dirs) {
            var f = from.file + df
            var r = from.rank + dr
            while (f in 0..7 && r in 0..7) {
                val to = Square(f, r)
                val target = position.pieceAt(to)
                if (target == null) {
                    out.add(ChessMove(from, to))
                } else {
                    if (target.color != us) out.add(ChessMove(from, to))
                    break
                }
                f += df
                r += dr
            }
        }
    }

    private fun applyMoveUnchecked(position: ChessPosition, move: ChessMove): ChessPosition {
        val board = position.board.toMutableList()
        val movingPiece = position.pieceAt(move.from)!!
        val capturedPiece = position.pieceAt(move.to)

        board[move.from.rank * 8 + move.from.file] = null

        if (move.isEnPassant) {
            val capturedRank = move.from.rank
            board[capturedRank * 8 + move.to.file] = null
        }

        if (move.isCastling) {
            val homeRank = move.from.rank
            if (move.to.file == 6) {
                val rook = board[homeRank * 8 + 7]
                board[homeRank * 8 + 7] = null
                board[homeRank * 8 + 5] = rook
            } else if (move.to.file == 2) {
                val rook = board[homeRank * 8 + 0]
                board[homeRank * 8 + 0] = null
                board[homeRank * 8 + 3] = rook
            }
        }

        val placedPiece = if (move.promotion != null) {
            ChessPiece(move.promotion, movingPiece.color)
        } else {
            movingPiece
        }
        board[move.to.rank * 8 + move.to.file] = placedPiece

        // Update castling rights
        var cr = position.castlingRights
        if (movingPiece.type == PieceType.KING) {
            cr = if (movingPiece.color == PieceColor.WHITE) {
                cr.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                cr.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) cr = cr.copy(whiteQueenSide = false)
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) cr = cr.copy(whiteKingSide = false)
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) cr = cr.copy(blackQueenSide = false)
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) cr = cr.copy(blackKingSide = false)

        // Update en passant square
        val newEp = if (movingPiece.type == PieceType.PAWN && abs(move.to.rank - move.from.rank) == 2) {
            Square(move.from.file, (move.from.rank + move.to.rank) / 2)
        } else {
            null
        }

        val newHalf = if (movingPiece.type == PieceType.PAWN || capturedPiece != null || move.isEnPassant) {
            0
        } else {
            position.halfmoveClock + 1
        }
        val newFull = if (position.activeColor == PieceColor.BLACK) {
            position.fullmoveNumber + 1
        } else {
            position.fullmoveNumber
        }

        return ChessPosition(
            board = board,
            activeColor = position.activeColor.opposite(),
            castlingRights = cr,
            enPassantTarget = newEp,
            halfmoveClock = newHalf,
            fullmoveNumber = newFull
        )
    }
}

enum class BotDifficulty(val label: String, val ratingLabel: String, val depth: Int) {
    BEGINNER("Pip (Beginner)", "700", 1),
    CLUB("Oxford Club", "1150", 2),
    MASTER("Grandmaster", "1550", 3)
}

object ChessBot {
    private val pawnTable = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        5, 10, 10, -20, -20, 10, 10, 5,
        5, -5, -10, 0, 0, -10, -5, 5,
        0, 0, 0, 20, 20, 0, 0, 0,
        5, 5, 10, 25, 25, 10, 5, 5,
        10, 10, 20, 30, 30, 20, 10, 10,
        50, 50, 50, 50, 50, 50, 50, 50,
        0, 0, 0, 0, 0, 0, 0, 0
    )

    private val knightTable = intArrayOf(
        -50, -40, -30, -30, -30, -30, -40, -50,
        -40, -20, 0, 5, 5, 0, -20, -40,
        -30, 5, 10, 15, 15, 10, 5, -30,
        -30, 0, 15, 20, 20, 15, 0, -30,
        -30, 5, 15, 20, 20, 15, 5, -30,
        -30, 0, 10, 15, 15, 10, 0, -30,
        -40, -20, 0, 0, 0, 0, -20, -40,
        -50, -40, -30, -30, -30, -30, -40, -50
    )

    fun chooseBestMove(position: ChessPosition, difficulty: BotDifficulty): ChessMove? {
        val moves = orderMoves(position, ChessRules.legalMoves(position))
        if (moves.isEmpty()) return null

        if (difficulty == BotDifficulty.BEGINNER && Math.random() < 0.25) {
            return moves.take(4).random()
        }

        val maximizing = position.activeColor == PieceColor.WHITE
        var bestMove = moves.first()
        var bestScore = if (maximizing) Int.MIN_VALUE else Int.MAX_VALUE

        for (move in moves) {
            val next = ChessRules.makeMove(position, move) ?: continue
            val score = alphabeta(
                position = next,
                depth = difficulty.depth - 1,
                alpha = Int.MIN_VALUE + 1,
                beta = Int.MAX_VALUE - 1,
                maximizing = !maximizing
            )
            if (maximizing) {
                if (score > bestScore) {
                    bestScore = score
                    bestMove = move
                }
            } else {
                if (score < bestScore) {
                    bestScore = score
                    bestMove = move
                }
            }
        }
        return bestMove
    }

    private fun alphabeta(
        position: ChessPosition,
        depth: Int,
        alpha: Int,
        beta: Int,
        maximizing: Boolean
    ): Int {
        val moves = ChessRules.legalMoves(position)
        if (moves.isEmpty()) {
            return if (ChessRules.isInCheck(position, position.activeColor)) {
                if (position.activeColor == PieceColor.WHITE) -100_000 - depth else 100_000 + depth
            } else {
                0
            }
        }
        if (depth <= 0) return evaluate(position)

        var a = alpha
        var b = beta
        val ordered = orderMoves(position, moves)

        if (maximizing) {
            var value = Int.MIN_VALUE
            for (move in ordered) {
                val next = ChessRules.makeMove(position, move) ?: continue
                value = maxOf(value, alphabeta(next, depth - 1, a, b, false))
                a = maxOf(a, value)
                if (a >= b) break
            }
            return value
        } else {
            var value = Int.MAX_VALUE
            for (move in ordered) {
                val next = ChessRules.makeMove(position, move) ?: continue
                value = minOf(value, alphabeta(next, depth - 1, a, b, true))
                b = minOf(b, value)
                if (a >= b) break
            }
            return value
        }
    }

    private fun orderMoves(position: ChessPosition, moves: List<ChessMove>): List<ChessMove> {
        return moves.sortedByDescending { move ->
            var score = 0
            val captured = position.pieceAt(move.to)
            val mover = position.pieceAt(move.from)
            if (captured != null && mover != null) {
                score += 10 * captured.type.value - mover.type.value
            }
            if (move.promotion != null) score += move.promotion.value
            if (move.isCastling) score += 60
            score
        }
    }

    private fun evaluate(position: ChessPosition): Int {
        var score = 0
        for (rank in 0..7) {
            for (file in 0..7) {
                val p = position.pieceAt(file, rank) ?: continue
                val tableIndex = if (p.color == PieceColor.WHITE) rank * 8 + file else (7 - rank) * 8 + file
                val positional = when (p.type) {
                    PieceType.PAWN -> pawnTable[tableIndex]
                    PieceType.KNIGHT -> knightTable[tableIndex]
                    else -> 0
                }
                val total = p.type.value + positional
                if (p.color == PieceColor.WHITE) score += total else score -= total
            }
        }
        return score
    }
}
