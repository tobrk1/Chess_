package com.friendschess.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import com.friendschess.engine.Piece
import com.friendschess.engine.PieceColor
import com.friendschess.engine.PieceType

/** Original piece silhouettes in a 45 x 45 box. */
private val pathData = mapOf(
    PieceType.PAWN to "M22.5 8a6 6 0 1 1 0 12a6 6 0 1 1 0-12Z M17 21H28L27 23C27 29 30 32 32 35H13C15 32 18 29 18 23Z M11 36H34V40H11Z",
    PieceType.ROOK to "M11 9H16V13H20V9H25V13H29V9H34V17L30 20V31L33 35H12L15 31V20L11 17Z M10 36H35V40H10Z",
    PieceType.KNIGHT to "M13 35C13 27 18 24 21 21L13 24L9 21L11 17L19 9L20 5L24 9C32 11 35 19 33 35Z M10 36H35V40H10Z",
    PieceType.BISHOP to "M22.5 5a3 3 0 1 1 0 6a3 3 0 1 1 0-6Z M22.5 11C28 15 31 20 31 24C31 28 28 30 27 31L29 35H16L18 31C17 30 14 28 14 24C14 20 17 15 22.5 11Z M11 36H34V40H11Z",
    PieceType.QUEEN to "M8 13L15 24L17 10L22.5 23L28 10L30 24L37 13L33 35H12Z M10 36H35V40H10Z",
    PieceType.KING to "M20.5 4H24.5V8H28V12H24.5V15H20.5V12H17V8H20.5Z M22.5 16C26 13 37 14 36 22C35 28 31 30 31 35H14C14 30 10 28 9 22C8 14 19 13 22.5 16Z M11 36H34V40H11Z",
)

private val paths: Map<PieceType, Path> by lazy {
    pathData.mapValues { PathParser().parsePathString(it.value).toPath() }
}

fun DrawScope.drawPiece(piece: Piece, x: Float, y: Float, side: Float) {
    val white = piece.color == PieceColor.WHITE
    val path = paths.getValue(piece.type)
    translate(x, y) {
        scale(side / 45f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, if (white) Color.White else PieceDark)
            drawPath(path, if (white) PieceDark else LightSquare, style = Stroke(1.4f, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun PieceIcon(piece: Piece, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawPiece(piece, 0f, 0f, size.minDimension) }
}
