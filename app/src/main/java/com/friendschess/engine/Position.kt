package com.friendschess.engine

import kotlin.math.abs

private const val WHITE_SHORT = 1
private const val WHITE_LONG = 2
private const val BLACK_SHORT = 4
private const val BLACK_LONG = 8

private val KNIGHT_STEPS = listOf(1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2)
private val STRAIGHT = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
private val DIAGONAL = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
private val ALL_DIRECTIONS = STRAIGHT + DIAGONAL

private fun offset(from: Int, df: Int, dr: Int): Int? {
    val f = from % 8 + df
    val r = from / 8 + dr
    return if (f in 0..7 && r in 0..7) r * 8 + f else null
}

/** An immutable chess position. [apply] returns a new one, which makes undo trivial. */
data class Position(
    val board: List<Piece?>,
    val turn: PieceColor,
    val castling: Int,
    val enPassant: Int?,
    val halfmoveClock: Int,
) {
    fun isAttacked(target: Int, by: PieceColor): Boolean {
        fun has(sq: Int?, type: PieceType): Boolean {
            val p = sq?.let { board[it] } ?: return false
            return p.color == by && p.type == type
        }
        // A pawn of color `by` attacks from one rank behind the target.
        val back = if (by == PieceColor.WHITE) -1 else 1
        if (has(offset(target, -1, back), PieceType.PAWN) || has(offset(target, 1, back), PieceType.PAWN)) return true
        if (KNIGHT_STEPS.any { has(offset(target, it.first, it.second), PieceType.KNIGHT) }) return true
        if (ALL_DIRECTIONS.any { has(offset(target, it.first, it.second), PieceType.KING) }) return true

        fun slides(directions: List<Pair<Int, Int>>, type: PieceType): Boolean = directions.any { (df, dr) ->
            var sq = offset(target, df, dr)
            while (sq != null && board[sq] == null) sq = offset(sq, df, dr)
            has(sq, type) || has(sq, PieceType.QUEEN)
        }
        return slides(STRAIGHT, PieceType.ROOK) || slides(DIAGONAL, PieceType.BISHOP)
    }

    fun kingSquare(color: PieceColor): Int = board.indexOf(Piece(color, PieceType.KING))

    fun inCheck(color: PieceColor = turn): Boolean = isAttacked(kingSquare(color), color.other)

    fun legalMoves(): List<Move> = pseudoMoves().filter { !apply(it).inCheck(turn) }

    private fun pseudoMoves(): List<Move> {
        val moves = ArrayList<Move>(48)
        for (from in 0..63) {
            val piece = board[from] ?: continue
            if (piece.color != turn) continue
            when (piece.type) {
                PieceType.PAWN -> pawnMoves(from, moves)
                PieceType.KNIGHT -> stepMoves(from, KNIGHT_STEPS, moves)
                PieceType.BISHOP -> slideMoves(from, DIAGONAL, moves)
                PieceType.ROOK -> slideMoves(from, STRAIGHT, moves)
                PieceType.QUEEN -> slideMoves(from, ALL_DIRECTIONS, moves)
                PieceType.KING -> {
                    stepMoves(from, ALL_DIRECTIONS, moves)
                    castlingMoves(from, moves)
                }
            }
        }
        return moves
    }

    private fun pawnMoves(from: Int, out: MutableList<Move>) {
        val white = turn == PieceColor.WHITE
        val dir = if (white) 1 else -1
        val startRank = if (white) 1 else 6
        val lastRank = if (white) 7 else 0

        fun add(to: Int) {
            if (to / 8 == lastRank) {
                listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
                    .forEach { out.add(Move(from, to, it)) }
            } else {
                out.add(Move(from, to))
            }
        }

        val one = offset(from, 0, dir)
        if (one != null && board[one] == null) {
            add(one)
            val two = offset(from, 0, 2 * dir)
            if (from / 8 == startRank && two != null && board[two] == null) add(two)
        }
        for (df in intArrayOf(-1, 1)) {
            val to = offset(from, df, dir) ?: continue
            val target = board[to]
            if ((target != null && target.color != turn) || to == enPassant) add(to)
        }
    }

    private fun stepMoves(from: Int, steps: List<Pair<Int, Int>>, out: MutableList<Move>) {
        for ((df, dr) in steps) {
            val to = offset(from, df, dr) ?: continue
            if (board[to]?.color != turn) out.add(Move(from, to))
        }
    }

    private fun slideMoves(from: Int, directions: List<Pair<Int, Int>>, out: MutableList<Move>) {
        for ((df, dr) in directions) {
            var to = offset(from, df, dr)
            while (to != null) {
                val target = board[to]
                if (target?.color != turn) out.add(Move(from, to))
                if (target != null) break
                to = offset(to, df, dr)
            }
        }
    }

    private fun castlingMoves(from: Int, out: MutableList<Move>) {
        val white = turn == PieceColor.WHITE
        val home = if (white) 4 else 60
        if (from != home || inCheck()) return
        val rook = Piece(turn, PieceType.ROOK)
        val enemy = turn.other
        if (castling and (if (white) WHITE_SHORT else BLACK_SHORT) != 0 &&
            board[home + 3] == rook && board[home + 1] == null && board[home + 2] == null &&
            !isAttacked(home + 1, enemy) && !isAttacked(home + 2, enemy)
        ) out.add(Move(home, home + 2))
        if (castling and (if (white) WHITE_LONG else BLACK_LONG) != 0 &&
            board[home - 4] == rook && board[home - 1] == null && board[home - 2] == null && board[home - 3] == null &&
            !isAttacked(home - 1, enemy) && !isAttacked(home - 2, enemy)
        ) out.add(Move(home, home - 2))
    }

    /** Applies a move that is already known to be pseudo-legal. */
    fun apply(move: Move): Position {
        val next = board.toMutableList()
        val piece = next[move.from]!!
        var capture = next[move.to] != null
        next[move.from] = null
        next[move.to] = if (move.promotion != null) Piece(piece.color, move.promotion) else piece

        if (piece.type == PieceType.PAWN && move.to == enPassant) {
            next[move.to + if (turn == PieceColor.WHITE) -8 else 8] = null
            capture = true
        }
        if (piece.type == PieceType.KING && abs(move.to - move.from) == 2) {
            val short = move.to > move.from
            val rookFrom = if (short) move.from + 3 else move.from - 4
            val rookTo = if (short) move.from + 1 else move.from - 1
            next[rookTo] = next[rookFrom]
            next[rookFrom] = null
        }

        // Any move from or onto a king/rook home square removes the matching right.
        var rights = castling
        for (sq in intArrayOf(move.from, move.to)) {
            rights = rights and when (sq) {
                0 -> WHITE_LONG.inv()
                4 -> (WHITE_SHORT or WHITE_LONG).inv()
                7 -> WHITE_SHORT.inv()
                56 -> BLACK_LONG.inv()
                60 -> (BLACK_SHORT or BLACK_LONG).inv()
                63 -> BLACK_SHORT.inv()
                else -> -1
            }
        }
        val doubleStep = piece.type == PieceType.PAWN && abs(move.to - move.from) == 16
        return Position(
            board = next,
            turn = turn.other,
            castling = rights,
            enPassant = if (doubleStep) (move.from + move.to) / 2 else null,
            halfmoveClock = if (capture || piece.type == PieceType.PAWN) 0 else halfmoveClock + 1,
        )
    }

    /** Identity used for threefold repetition: en passant counts only if it can really be played. */
    fun repetitionKey(): String {
        val pieces = board.joinToString("") { p -> if (p == null) "." else "${p.color.ordinal}${p.type.ordinal}" }
        val ep = enPassant?.takeIf { target ->
            legalMoves().any { it.to == target && board[it.from]?.type == PieceType.PAWN }
        }
        return "$pieces|$turn|$castling|$ep"
    }

    companion object {
        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun start(): Position = fromFen(START_FEN)

        fun fromFen(fen: String): Position {
            val parts = fen.split(" ")
            val board = arrayOfNulls<Piece>(64)
            parts[0].split("/").forEachIndexed { row, text ->
                var file = 0
                for (c in text) {
                    if (c.isDigit()) {
                        file += c - '0'
                    } else {
                        val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                        val type = PieceType.values()["pnbrqk".indexOf(c.lowercaseChar())]
                        board[(7 - row) * 8 + file] = Piece(color, type)
                        file++
                    }
                }
            }
            var rights = 0
            if ('K' in parts[2]) rights = rights or WHITE_SHORT
            if ('Q' in parts[2]) rights = rights or WHITE_LONG
            if ('k' in parts[2]) rights = rights or BLACK_SHORT
            if ('q' in parts[2]) rights = rights or BLACK_LONG
            return Position(
                board = board.toList(),
                turn = if (parts[1] == "w") PieceColor.WHITE else PieceColor.BLACK,
                castling = rights,
                enPassant = parts[3].takeIf { it != "-" }?.let { square(it) },
                halfmoveClock = parts.getOrNull(4)?.toInt() ?: 0,
            )
        }
    }
}
