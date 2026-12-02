package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType

@Composable
fun ChessPieceGraphic(
    piece: ChessPiece,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawChessPiece(piece)
    }
}

fun DrawScope.drawChessPiece(
    piece: ChessPiece,
    topLeft: Offset = Offset.Zero,
    squareSize: Float = minOf(size.width, size.height)
) {
    val s = squareSize
    val ox = topLeft.x
    val oy = topLeft.y

    val isWhite = piece.color == PieceColor.WHITE
    val bodyBrush = if (isWhite) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFDF7), Color(0xFFECE7D6)),
            startY = oy + s * 0.1f,
            endY = oy + s * 0.9f
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF394048), Color(0xFF1D2126)),
            startY = oy + s * 0.1f,
            endY = oy + s * 0.9f
        )
    }
    val strokeColor = if (isWhite) Color(0xFF23272D) else Color(0xFF0E1013)
    val detailColor = if (isWhite) Color(0xFF2C3138) else Color(0xFFD5DCE4)
    val strokeWidth = (s * 0.042f).coerceAtLeast(1.4f)

    // Subtle ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.20f),
        topLeft = Offset(ox + s * 0.18f, oy + s * 0.83f),
        size = Size(s * 0.64f, s * 0.11f)
    )

    when (piece.type) {
        PieceType.PAWN -> drawPawn(ox, oy, s, bodyBrush, strokeColor, detailColor, strokeWidth)
        PieceType.ROOK -> drawRook(ox, oy, s, bodyBrush, strokeColor, detailColor, strokeWidth)
        PieceType.KNIGHT -> drawKnight(ox, oy, s, bodyBrush, strokeColor, detailColor, strokeWidth, isWhite)
        PieceType.BISHOP -> drawBishop(ox, oy, s, bodyBrush, strokeColor, detailColor, strokeWidth)
        PieceType.QUEEN -> drawQueen(ox, oy, s, bodyBrush, strokeColor, detailColor, strokeWidth)
        PieceType.KING -> drawKing(ox, oy, s, bodyBrush, strokeColor, detailColor, strokeWidth)
    }
}

private fun DrawScope.drawPawn(
    ox: Float,
    oy: Float,
    s: Float,
    fill: Brush,
    stroke: Color,
    detail: Color,
    sw: Float
) {
    val body = Path().apply {
        moveTo(ox + s * 0.26f, oy + s * 0.86f)
        lineTo(ox + s * 0.74f, oy + s * 0.86f)
        lineTo(ox + s * 0.69f, oy + s * 0.76f)
        cubicTo(
            ox + s * 0.60f, oy + s * 0.68f,
            ox + s * 0.58f, oy + s * 0.54f,
            ox + s * 0.56f, oy + s * 0.44f
        )
        lineTo(ox + s * 0.44f, oy + s * 0.44f)
        cubicTo(
            ox + s * 0.42f, oy + s * 0.54f,
            ox + s * 0.40f, oy + s * 0.68f,
            ox + s * 0.31f, oy + s * 0.76f
        )
        close()
    }
    drawPath(body, fill, style = Fill)
    drawPath(body, stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Collar
    drawRoundRect(
        brush = fill,
        topLeft = Offset(ox + s * 0.34f, oy + s * 0.40f),
        size = Size(s * 0.32f, s * 0.065f),
        cornerRadius = CornerRadius(s * 0.03f, s * 0.03f)
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(ox + s * 0.34f, oy + s * 0.40f),
        size = Size(s * 0.32f, s * 0.065f),
        cornerRadius = CornerRadius(s * 0.03f, s * 0.03f),
        style = Stroke(sw * 0.85f)
    )

    // Head
    val headCenter = Offset(ox + s * 0.50f, oy + s * 0.28f)
    val headRadius = s * 0.145f
    drawCircle(brush = fill, radius = headRadius, center = headCenter)
    drawCircle(color = stroke, radius = headRadius, center = headCenter, style = Stroke(sw))

    // Base accent line
    drawLine(
        color = detail,
        start = Offset(ox + s * 0.31f, oy + s * 0.79f),
        end = Offset(ox + s * 0.69f, oy + s * 0.79f),
        strokeWidth = sw * 0.65f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRook(
    ox: Float,
    oy: Float,
    s: Float,
    fill: Brush,
    stroke: Color,
    detail: Color,
    sw: Float
) {
    val rookPath = Path().apply {
        // Base
        moveTo(ox + s * 0.22f, oy + s * 0.86f)
        lineTo(ox + s * 0.78f, oy + s * 0.86f)
        lineTo(ox + s * 0.74f, oy + s * 0.75f)
        lineTo(ox + s * 0.66f, oy + s * 0.70f)
        lineTo(ox + s * 0.64f, oy + s * 0.36f)
        lineTo(ox + s * 0.72f, oy + s * 0.30f)
        // Battlements
        lineTo(ox + s * 0.72f, oy + s * 0.16f)
        lineTo(ox + s * 0.61f, oy + s * 0.16f)
        lineTo(ox + s * 0.61f, oy + s * 0.23f)
        lineTo(ox + s * 0.55f, oy + s * 0.23f)
        lineTo(ox + s * 0.55f, oy + s * 0.16f)
        lineTo(ox + s * 0.45f, oy + s * 0.16f)
        lineTo(ox + s * 0.45f, oy + s * 0.23f)
        lineTo(ox + s * 0.39f, oy + s * 0.23f)
        lineTo(ox + s * 0.39f, oy + s * 0.16f)
        lineTo(ox + s * 0.28f, oy + s * 0.16f)
        lineTo(ox + s * 0.28f, oy + s * 0.30f)
        lineTo(ox + s * 0.36f, oy + s * 0.36f)
        lineTo(ox + s * 0.34f, oy + s * 0.70f)
        lineTo(ox + s * 0.26f, oy + s * 0.75f)
        close()
    }
    drawPath(rookPath, fill, style = Fill)
    drawPath(rookPath, stroke, style = Stroke(sw, join = StrokeJoin.Round))

    drawLine(
        color = detail,
        start = Offset(ox + s * 0.35f, oy + s * 0.36f),
        end = Offset(ox + s * 0.65f, oy + s * 0.36f),
        strokeWidth = sw * 0.7f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = detail,
        start = Offset(ox + s * 0.29f, oy + s * 0.76f),
        end = Offset(ox + s * 0.71f, oy + s * 0.76f),
        strokeWidth = sw * 0.7f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawKnight(
    ox: Float,
    oy: Float,
    s: Float,
    fill: Brush,
    stroke: Color,
    detail: Color,
    sw: Float,
    isWhite: Boolean
) {
    val knightPath = Path().apply {
        moveTo(ox + s * 0.23f, oy + s * 0.86f)
        lineTo(ox + s * 0.77f, oy + s * 0.86f)
        lineTo(ox + s * 0.73f, oy + s * 0.75f)
        cubicTo(
            ox + s * 0.76f, oy + s * 0.54f,
            ox + s * 0.73f, oy + s * 0.31f,
            ox + s * 0.56f, oy + s * 0.18f
        )
        // Ear
        lineTo(ox + s * 0.52f, oy + s * 0.11f)
        lineTo(ox + s * 0.45f, oy + s * 0.18f)
        lineTo(ox + s * 0.40f, oy + s * 0.13f)
        lineTo(ox + s * 0.38f, oy + s * 0.22f)
        // Forehead & snout
        cubicTo(
            ox + s * 0.29f, oy + s * 0.29f,
            ox + s * 0.22f, oy + s * 0.38f,
            ox + s * 0.21f, oy + s * 0.46f
        )
        lineTo(ox + s * 0.27f, oy + s * 0.51f)
        lineTo(ox + s * 0.34f, oy + s * 0.48f)
        cubicTo(
            ox + s * 0.41f, oy + s * 0.45f,
            ox + s * 0.46f, oy + s * 0.43f,
            ox + s * 0.49f, oy + s * 0.48f
        )
        cubicTo(
            ox + s * 0.46f, oy + s * 0.59f,
            ox + s * 0.35f, oy + oy * 0f + oy + s * 0.66f,
            ox + s * 0.28f, oy + s * 0.75f
        )
        close()
    }

    // Re-build clean neck-chest curve without accidental oy double-add
    val cleanKnight = Path().apply {
        moveTo(ox + s * 0.23f, oy + s * 0.86f)
        lineTo(ox + s * 0.77f, oy + s * 0.86f)
        lineTo(ox + s * 0.73f, oy + s * 0.75f)
        cubicTo(
            ox + s * 0.76f, oy + s * 0.52f,
            ox + s * 0.72f, oy + s * 0.29f,
            ox + s * 0.55f, oy + s * 0.18f
        )
        lineTo(ox + s * 0.51f, oy + s * 0.11f)
        lineTo(ox + s * 0.44f, oy + s * 0.18f)
        lineTo(ox + s * 0.39f, oy + s * 0.13f)
        lineTo(ox + s * 0.37f, oy + s * 0.22f)
        cubicTo(
            ox + s * 0.28f, oy + s * 0.30f,
            ox + s * 0.21f, oy + s * 0.39f,
            ox + s * 0.21f, oy + s * 0.47f
        )
        lineTo(ox + s * 0.27f, oy + s * 0.52f)
        lineTo(ox + s * 0.35f, oy + s * 0.48f)
        cubicTo(
            ox + s * 0.42f, oy + s * 0.44f,
            ox + s * 0.48f, oy + s * 0.44f,
            ox + s * 0.49f, oy + s * 0.50f
        )
        cubicTo(
            ox + s * 0.44f, oy + s * 0.60f,
            ox + s * 0.35f, oy + s * 0.66f,
            ox + s * 0.28f, oy + s * 0.75f
        )
        close()
    }
    drawPath(cleanKnight, fill, style = Fill)
    drawPath(cleanKnight, stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Eye & mane accent
    drawCircle(
        color = if (isWhite) stroke else detail,
        radius = s * 0.024f,
        center = Offset(ox + s * 0.36f, oy + s * 0.32f)
    )
    val mane = Path().apply {
        moveTo(ox + s * 0.56f, oy + s * 0.26f)
        quadraticTo(ox + s * 0.66f, oy + s * 0.44f, ox + s * 0.64f, oy + s * 0.68f)
    }
    drawPath(mane, detail, style = Stroke(sw * 0.65f, cap = StrokeCap.Round))
    drawLine(
        color = detail,
        start = Offset(ox + s * 0.29f, oy + s * 0.78f),
        end = Offset(ox + s * 0.71f, oy + s * 0.78f),
        strokeWidth = sw * 0.65f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawBishop(
    ox: Float,
    oy: Float,
    s: Float,
    fill: Brush,
    stroke: Color,
    detail: Color,
    sw: Float
) {
    val mitre = Path().apply {
        moveTo(ox + s * 0.24f, oy + s * 0.86f)
        lineTo(ox + s * 0.76f, oy + s * 0.86f)
        lineTo(ox + s * 0.70f, oy + s * 0.76f)
        cubicTo(
            ox + s * 0.63f, oy + s * 0.67f,
            ox + s * 0.61f, oy + s * 0.56f,
            ox + s * 0.59f, oy + s * 0.48f
        )
        cubicTo(
            ox + s * 0.67f, oy + s * 0.37f,
            ox + s * 0.64f, oy + s * 0.22f,
            ox + s * 0.50f, oy + s * 0.16f
        )
        cubicTo(
            ox + s * 0.36f, oy + s * 0.22f,
            ox + s * 0.33f, oy + s * 0.37f,
            ox + s * 0.41f, oy + s * 0.48f
        )
        cubicTo(
            ox + s * 0.39f, oy + s * 0.56f,
            ox + s * 0.37f, oy + s * 0.67f,
            ox + s * 0.30f, oy + s * 0.76f
        )
        close()
    }
    drawPath(mitre, fill, style = Fill)
    drawPath(mitre, stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Top finial
    drawCircle(brush = fill, radius = s * 0.048f, center = Offset(ox + s * 0.50f, oy + s * 0.12f))
    drawCircle(color = stroke, radius = s * 0.048f, center = Offset(ox + s * 0.50f, oy + s * 0.12f), style = Stroke(sw * 0.85f))

    // Mitre slash & cross
    drawLine(
        color = detail,
        start = Offset(ox + s * 0.45f, oy + s * 0.37f),
        end = Offset(ox + s * 0.57f, oy + s * 0.25f),
        strokeWidth = sw * 0.75f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = detail,
        start = Offset(ox + s * 0.38f, oy + s * 0.50f),
        end = Offset(ox + s * 0.62f, oy + s * 0.50f),
        strokeWidth = sw * 0.7f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = detail,
        start = Offset(ox + s * 0.30f, oy + s * 0.78f),
        end = Offset(ox + s * 0.70f, oy + s * 0.78f),
        strokeWidth = sw * 0.65f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawQueen(
    ox: Float,
    oy: Float,
    s: Float,
    fill: Brush,
    stroke: Color,
    detail: Color,
    sw: Float
) {
    val crownPoints = listOf(
        Offset(ox + s * 0.17f, oy + s * 0.27f),
        Offset(ox + s * 0.33f, oy + s * 0.19f),
        Offset(ox + s * 0.50f, oy + s * 0.15f),
        Offset(ox + s * 0.67f, oy + s * 0.19f),
        Offset(ox + s * 0.83f, oy + s * 0.27f)
    )
    val queenPath = Path().apply {
        moveTo(ox + s * 0.23f, oy + s * 0.86f)
        lineTo(ox + s * 0.77f, oy + s * 0.86f)
        lineTo(ox + s * 0.71f, oy + s * 0.74f)
        lineTo(crownPoints[4].x, crownPoints[4].y)
        lineTo(ox + s * 0.66f, oy + s * 0.47f)
        lineTo(crownPoints[3].x, crownPoints[3].y)
        lineTo(ox + s * 0.56f, oy + s * 0.45f)
        lineTo(crownPoints[2].x, crownPoints[2].y)
        lineTo(ox + s * 0.44f, oy + s * 0.45f)
        lineTo(crownPoints[1].x, crownPoints[1].y)
        lineTo(ox + s * 0.34f, oy + s * 0.47f)
        lineTo(crownPoints[0].x, crownPoints[0].y)
        lineTo(ox + s * 0.29f, oy + s * 0.74f)
        close()
    }
    drawPath(queenPath, fill, style = Fill)
    drawPath(queenPath, stroke, style = Stroke(sw, join = StrokeJoin.Round))

    crownPoints.forEach { pt ->
        drawCircle(brush = fill, radius = s * 0.040f, center = pt)
        drawCircle(color = stroke, radius = s * 0.040f, center = pt, style = Stroke(sw * 0.85f))
    }

    drawLine(
        color = detail,
        start = Offset(ox + s * 0.31f, oy + s * 0.70f),
        end = Offset(ox + s * 0.69f, oy + s * 0.70f),
        strokeWidth = sw * 0.7f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = detail,
        start = Offset(ox + s * 0.28f, oy + s * 0.79f),
        end = Offset(ox + s * 0.72f, oy + s * 0.79f),
        strokeWidth = sw * 0.7f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawKing(
    ox: Float,
    oy: Float,
    s: Float,
    fill: Brush,
    stroke: Color,
    detail: Color,
    sw: Float
) {
    // Cross finial
    drawLine(
        color = stroke,
        start = Offset(ox + s * 0.50f, oy + s * 0.09f),
        end = Offset(ox + s * 0.50f, oy + s * 0.26f),
        strokeWidth = sw * 1.25f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = stroke,
        start = Offset(ox + s * 0.41f, oy + s * 0.16f),
        end = Offset(ox + s * 0.59f, oy + s * 0.16f),
        strokeWidth = sw * 1.25f,
        cap = StrokeCap.Round
    )

    val kingPath = Path().apply {
        moveTo(ox + s * 0.23f, oy + s * 0.86f)
        lineTo(ox + s * 0.77f, oy + s * 0.86f)
        lineTo(ox + s * 0.72f, oy + s * 0.74f)
        cubicTo(
            ox + s * 0.85f, oy + s * 0.52f,
            ox + s * 0.83f, oy + s * 0.30f,
            ox + s * 0.63f, oy + s * 0.33f
        )
        quadraticTo(ox + s * 0.54f, oy + s * 0.36f, ox + s * 0.50f, oy + s * 0.26f)
        quadraticTo(ox + s * 0.46f, oy + s * 0.36f, ox + s * 0.37f, oy + s * 0.33f)
        cubicTo(
            ox + s * 0.17f, oy + s * 0.30f,
            ox + s * 0.15f, oy + s * 0.52f,
            ox + s * 0.28f, oy + s * 0.74f
        )
        close()
    }
    drawPath(kingPath, fill, style = Fill)
    drawPath(kingPath, stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Crown arch & base bands
    drawArc(
        color = detail,
        startAngle = 190f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(ox + s * 0.31f, oy + s * 0.63f),
        size = Size(s * 0.38f, s * 0.12f),
        style = Stroke(sw * 0.65f, cap = StrokeCap.Round)
    )
    drawLine(
        color = detail,
        start = Offset(ox + s * 0.50f, oy + s * 0.30f),
        end = Offset(ox + s * 0.50f, oy + s * 0.64f),
        strokeWidth = sw * 0.65f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = detail,
        start = Offset(ox + s * 0.28f, oy + s * 0.79f),
        end = Offset(ox + s * 0.72f, oy + s * 0.79f),
        strokeWidth = sw * 0.7f,
        cap = StrokeCap.Round
    )
}
