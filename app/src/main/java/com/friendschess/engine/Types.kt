package com.friendschess.engine

enum class PieceColor {
    WHITE, BLACK;

    val other: PieceColor get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceType { PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING }

data class Piece(val color: PieceColor, val type: PieceType)

/** Squares are 0..63: a1 = 0, h1 = 7, a8 = 56, h8 = 63. */
data class Move(val from: Int, val to: Int, val promotion: PieceType? = null)

fun square(name: String): Int = (name[1] - '1') * 8 + (name[0] - 'a')
