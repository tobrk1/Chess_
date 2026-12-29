package com.friendschess

import com.friendschess.engine.*
import org.junit.Assert.*
import org.junit.Test

class ChessTest {
    private var time = 0L
    private fun match(fen: String = Position.START_FEN, millis: Long = 60_000) =
        Match(millis, { time }, Position.fromFen(fen))

    private fun Match.go(vararg text: String) = text.forEach {
        val promotion = it.getOrNull(4)?.let { c -> PieceType.values()["pnbrqk".indexOf(c)] }
        assertTrue("illegal: $it", play(Move(square(it.take(2)), square(it.substring(2, 4)), promotion)))
    }

    private fun perft(p: Position, depth: Int): Long =
        if (depth == 0) 1 else p.legalMoves().sumOf { perft(p.apply(it), depth - 1) }

    private fun checkPerft(fen: String, vararg expected: Long) = expected.forEachIndexed { i, nodes ->
        assertEquals("$fen depth ${i + 1}", nodes, perft(Position.fromFen(fen), i + 1))
    }

    @Test fun perftStart() = checkPerft(Position.START_FEN, 20, 400, 8902, 197281, 4865609)
    @Test fun perftCastling() =
        checkPerft("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1", 48, 2039, 97862, 4085603)
    @Test fun perftEnPassant() = checkPerft("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1", 14, 191, 2812, 43238, 674624)
    @Test fun perftPromotion() =
        checkPerft("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1", 6, 264, 9467, 422333)
    @Test fun perftMixed() =
        checkPerft("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8", 44, 1486, 62379, 2103487)

    @Test fun castlingMovesTheRook() {
        val m = match("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        m.go("e1g1", "e8c8")
        assertEquals(PieceType.ROOK, m.position.board[square("f1")]?.type)
        assertEquals(PieceType.ROOK, m.position.board[square("d8")]?.type)
    }

    @Test fun enPassantRemovesPawnAndExpires() {
        val m = match()
        m.go("e2e4", "a7a6", "e4e5", "d7d5", "e5d6")
        assertNull(m.position.board[square("d5")])
        val late = match()
        late.go("e2e4", "a7a6", "e4e5", "d7d5", "h2h3", "a6a5")
        assertFalse(late.play(Move(square("e5"), square("d6"))))
    }

    @Test fun underPromotion() {
        val m = match("8/P6k/8/8/8/8/7K/8 w - - 0 1")
        assertFalse(m.play(Move(square("a7"), square("a8"))))
        m.go("a7a8n")
        assertEquals(PieceType.KNIGHT, m.position.board[square("a8")]?.type)
    }

    @Test fun checkmate() {
        val m = match()
        m.go("f2f3", "e7e5", "g2g4", "d8h4")
        assertTrue(m.position.inCheck())
        assertEquals(GameResult(EndReason.CHECKMATE, PieceColor.BLACK), m.result)
    }

    @Test fun stalemate() {
        val m = match("7k/8/5K2/8/8/8/8/6Q1 w - - 0 1")
        m.go("g1g6")
        assertEquals(GameResult(EndReason.STALEMATE), m.result)
    }

    @Test fun drawRules() {
        val rep = match()
        rep.go("g1f3", "g8f6", "f3g1", "f6g8", "g1f3", "g8f6", "f3g1")
        assertNull(rep.result)
        rep.go("f6g8")
        assertEquals(EndReason.REPETITION, rep.result?.reason)
        val fifty = match("4k3/8/8/8/8/8/8/R3K3 w - - 99 80")
        fifty.go("a1a2")
        assertEquals(EndReason.FIFTY_MOVES, fifty.result?.reason)
        assertEquals(EndReason.INSUFFICIENT_MATERIAL, match("4k3/8/8/8/8/8/8/4KB2 w - - 0 1").result?.reason)
    }

    @Test fun clocksSwitch() {
        val m = match()
        time = 5_000
        assertEquals(55_000, m.timeLeft(PieceColor.WHITE))
        assertEquals(60_000, m.timeLeft(PieceColor.BLACK))
        m.go("e2e4")
        time = 8_000
        assertEquals(55_000, m.timeLeft(PieceColor.WHITE))
        assertEquals(57_000, m.timeLeft(PieceColor.BLACK))
    }

    @Test fun illegalMoveKeepsTurnAndClock() {
        val m = match()
        time = 1_000
        assertFalse(m.play(Move(square("e2"), square("e5"))))
        assertFalse(m.play(Move(square("e7"), square("e5"))))
        time = 2_000
        assertEquals(58_000, m.timeLeft(PieceColor.WHITE))
    }

    @Test fun pauseStopsTimeAndBlocksMoves() {
        val m = match()
        time = 1_000
        m.pause()
        time = 100_000
        assertEquals(59_000, m.timeLeft(PieceColor.WHITE))
        assertFalse(m.play(Move(square("e2"), square("e4"))))
        m.resume()
        time = 101_000
        assertEquals(58_000, m.timeLeft(PieceColor.WHITE))
    }

    @Test fun timeoutWins() {
        val m = match()
        time = 60_000
        m.tick()
        assertEquals(GameResult(EndReason.TIMEOUT, PieceColor.BLACK), m.result)
        assertFalse(m.canUndo)
    }

    @Test fun lateMoveIsRejected() {
        val m = match()
        time = 60_001
        assertFalse(m.play(Move(square("e2"), square("e4"))))
        assertEquals(EndReason.TIMEOUT, m.result?.reason)
    }

    @Test fun timeoutAgainstBareKingIsDraw() {
        val m = match("4k3/8/8/8/8/8/8/R3K3 w - - 0 1")
        time = 60_000
        m.tick()
        assertEquals(GameResult(EndReason.TIMEOUT_NO_MATE), m.result)
    }

    @Test fun mateMaterialOnTimeout() {
        fun can(fen: String) = Rules.canEverMate(Position.fromFen(fen), PieceColor.BLACK)
        assertFalse(can("4k1n1/8/8/8/8/8/8/3QK3 w - - 0 1"))
        assertTrue(can("4k1n1/8/8/8/8/8/P7/4K3 w - - 0 1"))
        assertFalse(can("4kb2/8/8/8/8/8/8/R3K3 w - - 0 1"))
    }

    @Test fun undoRestoresPositionWithoutRefund() {
        val m = match()
        time = 2_000
        m.go("e2e4")
        time = 3_000
        assertTrue(m.undo())
        assertEquals(Position.start(), m.position)
        assertEquals(58_000, m.timeLeft(PieceColor.WHITE))
        assertEquals(59_000, m.timeLeft(PieceColor.BLACK))
        assertFalse(m.undo())
    }

    @Test fun restartResetsEverything() {
        val m = match()
        m.go("f2f3", "e7e5", "g2g4", "d8h4")
        time = 9_000
        m.restart()
        assertNull(m.result)
        assertEquals(0, m.moveCount)
        assertEquals(Position.start(), m.position)
        assertEquals(60_000, m.timeLeft(PieceColor.WHITE))
        assertEquals(60_000, m.timeLeft(PieceColor.BLACK))
    }

    @Test fun pausingAFinishedGameKeepsUndo() {
        val m = match()
        m.go("f2f3", "e7e5", "g2g4", "d8h4")
        m.pause()
        assertFalse(m.paused)
        assertTrue(m.undo())
        assertNull(m.result)
    }

    @Test fun clockText() {
        assertEquals("5:00", formatClock(300_000))
        assertEquals("0:10", formatClock(10_000))
        assertEquals("0:10", formatClock(9_950))
        assertEquals("9.4", formatClock(9_400))
        assertEquals("0.0", formatClock(0))
        assertEquals(90_000L, customMillis("1", "30"))
        assertNull(customMillis("0", "0"))
        assertNull(customMillis("1", "75"))
    }
}
