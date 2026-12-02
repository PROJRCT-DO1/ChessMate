package com.example.chess

data class LessonStep(
    val title: String,
    val explanation: String,
    val fen: String,
    val highlightSquare: Square? = null,
    val suggestedMoveSan: String? = null
)

data class ChessLesson(
    val id: String,
    val title: String,
    val category: String,
    val difficulty: String,
    val durationMinutes: Int,
    val summary: String,
    val steps: List<LessonStep>
)

data class ChessPuzzle(
    val id: String,
    val title: String,
    val theme: String,
    val rating: Int,
    val isDailyChallenge: Boolean = false,
    val fen: String,
    val solutionUci: List<String>,
    val conceptualHint: String,
    val explanation: String
)

object ChessContentCatalog {

    val featuredLessons: List<ChessLesson> = listOf(
        ChessLesson(
            id = "lesson_center_control",
            title = "Control the Centre",
            category = "Opening Principles",
            difficulty = "Beginner",
            durationMinutes = 4,
            summary = "Discover why occupying e4, d4, e5, and d5 gives your pieces maximum mobility.",
            steps = listOf(
                LessonStep(
                    title = "1. Claim the Centre with Pawns",
                    explanation = "Pushing 1.e4 immediately stakes a claim in the centre and opens lines for both your bishop on f1 and your queen.",
                    fen = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
                    highlightSquare = Square.fromAlgebraic("e4"),
                    suggestedMoveSan = "1. e4"
                ),
                LessonStep(
                    title = "2. Develop Knights Toward the Centre",
                    explanation = "Knights on f3 and c3 control central squares and stay active, unlike knights placed on the edge of the board.",
                    fen = "rnbqkbnr/pppp1ppp/8/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2",
                    highlightSquare = Square.fromAlgebraic("f3"),
                    suggestedMoveSan = "2. Nf3"
                ),
                LessonStep(
                    title = "3. Bring Out Bishops Early",
                    explanation = "Developing your bishop to c4 targets the vulnerable f7 square while preparing kingside castling.",
                    fen = "r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R b KQkq - 3 3",
                    highlightSquare = Square.fromAlgebraic("c4"),
                    suggestedMoveSan = "3. Bc4"
                )
            )
        ),
        ChessLesson(
            id = "lesson_knight_forks",
            title = "Mastering Knight Forks",
            category = "Tactics",
            difficulty = "Beginner",
            durationMinutes = 5,
            summary = "Use the knight's unique jumping pattern to attack two high-value targets at once.",
            steps = listOf(
                LessonStep(
                    title = "1. Spot the Unprotected Targets",
                    explanation = "Look for kings, queens, and rooks placed on the same colour complex separated by a knight's leap.",
                    fen = "4k3/8/8/8/3N4/8/8/4K2q w - - 0 1",
                    highlightSquare = Square.fromAlgebraic("d4")
                ),
                LessonStep(
                    title = "2. Deliver the Royal Fork",
                    explanation = "Jumping to f5 attacks both the black king on e8 (Wait — c6 or f3? Here Nf5+ forks e7/g7, or Nc6!) Let's check Nf3+ or Ne6!",
                    fen = "r3k3/8/8/3N4/8/8/8/4K3 w - - 0 1",
                    highlightSquare = Square.fromAlgebraic("c7"),
                    suggestedMoveSan = "Nc7+"
                )
            )
        ),
        ChessLesson(
            id = "lesson_king_safety",
            title = "King Safety & Castling",
            category = "Fundamentals",
            difficulty = "Beginner",
            durationMinutes = 4,
            summary = "Tuck your king behind a pawn shield and connect your rooks before launching an attack.",
            steps = listOf(
                LessonStep(
                    title = "1. Clear the Back Rank",
                    explanation = "Develop your kingside knight and bishop first so the squares between your king and rook are empty.",
                    fen = "r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4",
                    highlightSquare = Square.fromAlgebraic("e1")
                ),
                LessonStep(
                    title = "2. Castle Early (O-O)",
                    explanation = "Castling moves your king safely to g1 behind three pawns and activates the rook toward the central files.",
                    fen = "r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQ1RK1 b kq - 5 4",
                    highlightSquare = Square.fromAlgebraic("g1"),
                    suggestedMoveSan = "O-O"
                )
            )
        ),
        ChessLesson(
            id = "lesson_back_rank",
            title = "Back-Rank Checkmate",
            category = "Endgame & Mating",
            difficulty = "Intermediate",
            durationMinutes = 6,
            summary = "Recognise when a king is trapped behind its own pawns and strike along the eighth rank.",
            steps = listOf(
                LessonStep(
                    title = "1. The Trapped King",
                    explanation = "When a castled king has no 'luft' (escape square) on the second rank, a rook or queen invasion on the back rank is lethal.",
                    fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
                    highlightSquare = Square.fromAlgebraic("d1")
                ),
                LessonStep(
                    title = "2. Strike on the 8th Rank",
                    explanation = "1.Rd8# delivers an immediate back-rank checkmate because the black pawns on f7, g7, and h7 block the king's escape.",
                    fen = "3R2k1/5ppp/8/8/8/8/5PPP/6K1 b - - 1 1",
                    highlightSquare = Square.fromAlgebraic("d8"),
                    suggestedMoveSan = "1. Rd8#"
                )
            )
        )
    )

    val puzzles: List<ChessPuzzle> = listOf(
        ChessPuzzle(
            id = "puzzle_daily_back_rank",
            title = "Daily Challenge: Back-Rank Strike",
            theme = "Mate in 1 • Back Rank",
            rating = 880,
            isDailyChallenge = true,
            fen = "6k1/5ppp/8/8/8/8/4QPPP/6K1 w - - 0 1",
            solutionUci = listOf("e2e8"),
            conceptualHint = "Look at the black king's escape squares—its own pawns form a wall on the seventh rank.",
            explanation = "Splendid! Qe8# delivers checkmate along the open eighth rank while the pawns trap the king."
        ),
        ChessPuzzle(
            id = "puzzle_knight_fork",
            title = "The Royal Knight Leap",
            theme = "Fork • Material Gain",
            rating = 940,
            fen = "r3k3/8/8/3N4/8/8/8/4K3 w - - 0 1",
            solutionUci = listOf("d5c7"),
            conceptualHint = "Knights excel at attacking two pieces separated by an L-shape—check both the king and the rook on a8.",
            explanation = "Brilliant! Nc7+ forks the king on e8 and the rook on a8, winning the rook cleanly."
        ),
        ChessPuzzle(
            id = "puzzle_scholar_defense",
            title = "Queen & Bishop Synergy",
            theme = "Mate in 1 • f7 Weakness",
            rating = 820,
            fen = "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
            solutionUci = listOf("h5f7"),
            conceptualHint = "The f7 pawn is only defended by the black king, and you have two attackers aimed right at it.",
            explanation = "Well spotted! Qxf7# is Scholar's Mate, supported by your bishop on c4."
        ),
        ChessPuzzle(
            id = "puzzle_skewer_rook",
            title = "Pin & Win on the File",
            theme = "Skewer • Rook Endgame",
            rating = 1050,
            fen = "4k3/8/4q3/8/8/8/4R3/4K3 w - - 0 1",
            solutionUci = listOf("e2e6"),
            conceptualHint = "Notice that your rook is already aligned with a high-value undefended piece on the e-file.",
            explanation = "Cleanly done! Rxe6+ captures the undefended queen with check."
        ),
        ChessPuzzle(
            id = "puzzle_ladder_mate",
            title = "Two-Rook Ladder Finish",
            theme = "Mate in 1 • Endgame",
            rating = 790,
            fen = "4k3/R7/1R6/8/8/8/8/4K3 w - - 0 1",
            solutionUci = listOf("b6b8"),
            conceptualHint = "One rook cuts off the seventh rank; bring your second rook up to the back rank to seal the mate.",
            explanation = "Textbook ladder mate! Rb8# finishes the game cleanly."
        )
    )

    val dailyChallenge: ChessPuzzle
        get() = puzzles.first { it.isDailyChallenge }
}
