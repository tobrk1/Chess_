package com.friendschess.engine

enum class EndReason {
    CHECKMATE, TIMEOUT, STALEMATE, REPETITION, FIFTY_MOVES, INSUFFICIENT_MATERIAL, TIMEOUT_NO_MATE
}

/** [winner] is null for a draw. */
data class GameResult(val reason: EndReason, val winner: PieceColor? = null)

object Rules {
    /** [history] holds every position of the game, the current one last. */
    fun result(history: List<Position>): GameResult? {
        val position = history.last()
        if (position.legalMoves().isEmpty()) {
            return if (position.inCheck()) GameResult(EndReason.CHECKMATE, position.turn.other)
            else GameResult(EndReason.STALEMATE)
        }
        if (isDeadPosition(position)) return GameResult(EndReason.INSUFFICIENT_MATERIAL)
        if (position.halfmoveClock >= 100) return GameResult(EndReason.FIFTY_MOVES)
        val key = position.repetitionKey()
        if (history.count { it.repetitionKey() == key } >= 3) return GameResult(EndReason.REPETITION)
        return null
    }

    private fun isLight(sq: Int) = (sq / 8 + sq % 8) % 2 == 1

    /** Neither side can ever mate: K v K, K+N v K, or only bishops on one square color. */
    fun isDeadPosition(position: Position): Boolean {
        val others = (0..63).filter { val p = position.board[it]; p != null && p.type != PieceType.KING }
        if (others.isEmpty()) return true
        val types = others.map { position.board[it]!!.type }
        if (others.size == 1 && types[0] == PieceType.KNIGHT) return true
        return types.all { it == PieceType.BISHOP } && others.map { isLight(it) }.distinct().size == 1
    }

    /** Whether [color] could still checkmate by some series of legal moves (used on timeout). */
    fun canEverMate(position: Position, color: PieceColor): Boolean {
        fun squaresOf(c: PieceColor) = (0..63).filter {
            val p = position.board[it]
            p != null && p.color == c && p.type != PieceType.KING
        }
        val mine = squaresOf(color)
        val theirs = squaresOf(color.other)
        if (mine.isEmpty()) return false
        val types = mine.map { position.board[it]!!.type }
        if (types.any { it == PieceType.PAWN || it == PieceType.ROOK || it == PieceType.QUEEN }) return true
        val knights = types.count { it == PieceType.KNIGHT }
        val bishopColors = mine.filter { position.board[it]!!.type == PieceType.BISHOP }.map { isLight(it) }.distinct()
        if (knights >= 2 || (knights == 1 && bishopColors.isNotEmpty()) || bishopColors.size == 2) return true
        // A lone knight or same-colored bishops need an enemy piece that can block its own king.
        return theirs.any { sq ->
            val type = position.board[sq]!!.type
            if (knights == 1) type != PieceType.QUEEN
            else type == PieceType.PAWN || type == PieceType.KNIGHT ||
                (type == PieceType.BISHOP && isLight(sq) != bishopColors[0])
        }
    }
}
