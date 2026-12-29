package com.friendschess.engine

/**
 * One timed game between two players: moves, clocks, pause, undo and restart.
 * [now] must be a monotonic millisecond clock. Time is always derived from it,
 * so the clocks stay exact however often (or rarely) the screen redraws.
 */
class Match(
    val initialMillis: Long,
    private val now: () -> Long,
    private val startPosition: Position = Position.start(),
) {
    private val positions = mutableListOf(startPosition)
    private val moves = mutableListOf<Move>()
    private val remaining = longArrayOf(initialMillis, initialMillis)
    private var turnStartedAt = now()

    var paused = false
        private set
    var result: GameResult? = Rules.result(positions)
        private set

    val position: Position get() = positions.last()
    val lastMove: Move? get() = moves.lastOrNull()
    val moveCount: Int get() = moves.size
    val canUndo: Boolean get() = moves.isNotEmpty() && !paused && result?.let {
        it.reason != EndReason.TIMEOUT && it.reason != EndReason.TIMEOUT_NO_MATE
    } != false

    private val running: Boolean get() = !paused && result == null

    fun timeLeft(color: PieceColor): Long {
        val used = if (running && color == position.turn) now() - turnStartedAt else 0L
        return (remaining[color.ordinal] - used).coerceAtLeast(0L)
    }

    fun legalMovesFrom(sq: Int): List<Move> =
        if (running) position.legalMoves().filter { it.from == sq } else emptyList()

    /** Charges the running time to the side to move and ends the game if the flag fell. */
    fun tick() {
        if (!running) return
        val side = position.turn
        val time = now()
        remaining[side.ordinal] = (remaining[side.ordinal] - (time - turnStartedAt)).coerceAtLeast(0L)
        turnStartedAt = time
        if (remaining[side.ordinal] == 0L) {
            result = if (Rules.canEverMate(position, side.other)) GameResult(EndReason.TIMEOUT, side.other)
            else GameResult(EndReason.TIMEOUT_NO_MATE)
        }
    }

    /** Returns false if the move is illegal, the game is paused or over, or time already ran out. */
    fun play(move: Move): Boolean {
        tick()
        if (!running || move !in position.legalMoves()) return false
        positions.add(position.apply(move))
        moves.add(move)
        result = Rules.result(positions)
        return true
    }

    fun pause() {
        tick()
        if (result == null) paused = true
    }

    fun resume() {
        if (!paused) return
        paused = false
        turnStartedAt = now()
    }

    /** Takes back one move. Time already used is not refunded. */
    fun undo(): Boolean {
        tick()
        if (!canUndo) return false
        positions.removeAt(positions.lastIndex)
        moves.removeAt(moves.lastIndex)
        result = null
        turnStartedAt = now()
        return true
    }

    fun restart() {
        positions.clear()
        positions.add(startPosition)
        moves.clear()
        remaining.fill(initialMillis)
        paused = false
        result = Rules.result(positions)
        turnStartedAt = now()
    }
}
