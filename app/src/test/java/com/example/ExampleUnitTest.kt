package com.example

import com.example.chess.BotDifficulty
import com.example.chess.ChessBot
import com.example.chess.ChessContentCatalog
import com.example.chess.ChessMove
import com.example.chess.ChessPosition
import com.example.chess.ChessRules
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineUnitTest {

    @Test
    fun initialPositionHas20LegalMoves() {
        val pos = ChessPosition.initial()
        val moves = ChessRules.legalMoves(pos)
        assertEquals(20, moves.size)
        assertEquals(ChessPosition.STARTING_FEN, pos.toFen())
    }

    @Test
    fun foolsMateIsDetectedAsCheckmate() {
        var pos = ChessPosition.initial()
        pos = ChessRules.makeMove(pos, ChessMove(Square.fromAlgebraic("f2")!!, Square.fromAlgebraic("f3")!!))!!
        pos = ChessRules.makeMove(pos, ChessMove(Square.fromAlgebraic("e7")!!, Square.fromAlgebraic("e5")!!))!!
        pos = ChessRules.makeMove(pos, ChessMove(Square.fromAlgebraic("g2")!!, Square.fromAlgebraic("g4")!!))!!
        pos = ChessRules.makeMove(pos, ChessMove(Square.fromAlgebraic("d8")!!, Square.fromAlgebraic("h4")!!))!!
        assertEquals(GameStatus.CHECKMATE, ChessRules.gameStatus(pos))
    }

    @Test
    fun castlingWorksWhenClearAndNotInCheck() {
        val fen = "r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4"
        val pos = ChessPosition.fromFen(fen)
        val castleMove = ChessRules.legalMovesFrom(pos, Square.fromAlgebraic("e1")!!)
            .firstOrNull { it.to == Square.fromAlgebraic("g1")!! }
        assertNotNull(castleMove)
        assertTrue(castleMove!!.isCastling)
        val next = ChessRules.makeMove(pos, castleMove)!!
        assertEquals(PieceType.KING, next.pieceAt(Square.fromAlgebraic("g1")!!)?.type)
        assertEquals(PieceType.ROOK, next.pieceAt(Square.fromAlgebraic("f1")!!)?.type)
    }

    @Test
    fun enPassantCaptureRemovesPassedPawn() {
        val fen = "rnbqkbnr/ppp1pppp/8/3pP3/8/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 3"
        val pos = ChessPosition.fromFen(fen)
        val epMove = ChessRules.legalMovesFrom(pos, Square.fromAlgebraic("e5")!!)
            .firstOrNull { it.to == Square.fromAlgebraic("d6")!! }
        assertNotNull(epMove)
        assertTrue(epMove!!.isEnPassant)
        val next = ChessRules.makeMove(pos, epMove)!!
        assertNull(next.pieceAt(Square.fromAlgebraic("d5")!!))
        assertEquals(PieceType.PAWN, next.pieceAt(Square.fromAlgebraic("d6")!!)?.type)
    }

    @Test
    fun allCatalogPuzzlesHaveValidSolutionMoves() {
        for (puzzle in ChessContentCatalog.puzzles) {
            val pos = ChessPosition.fromFen(puzzle.fen)
            val expectedUci = puzzle.solutionUci.first()
            val matching = ChessRules.legalMoves(pos).firstOrNull {
                it.uci.equals(expectedUci, ignoreCase = true)
            }
            assertNotNull("Puzzle ${puzzle.id} solution $expectedUci must be legal", matching)
        }
    }

    @Test
    fun chessBotFindsLegalMove() {
        val pos = ChessPosition.initial()
        val move = ChessBot.chooseBestMove(pos, BotDifficulty.CLUB)
        assertNotNull(move)
        assertTrue(ChessRules.isLegalMove(pos, move!!))
        assertEquals(PieceColor.WHITE, pos.activeColor)
    }
}
