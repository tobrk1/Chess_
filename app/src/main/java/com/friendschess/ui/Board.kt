package com.friendschess.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.friendschess.GameUi
import com.friendschess.engine.PieceType
import kotlin.math.abs

private fun column(sq: Int) = sq % 8
private fun row(sq: Int) = 7 - sq / 8

@Composable
fun Board(ui: GameUi, flipped: Boolean, onTap: (Int) -> Unit, modifier: Modifier = Modifier) {
    // A new Animatable per move, so the piece never flashes at its destination first.
    val progress = remember(ui.moveId) { Animatable(if (ui.animate) 0f else 1f) }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(220)) }

    val target = if (flipped) 180f else 0f
    val angle by animateFloatAsState(target, tween(durationMillis = 400, delayMillis = 260), label = "rotate")

    // Taps are ignored while a piece is moving or the board is turning.
    val ready by rememberUpdatedState(progress.value == 1f && angle == target)
    val tap by rememberUpdatedState(onTap)

    Canvas(
        modifier
            .graphicsLayer { rotationZ = angle }
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    if (!ready) return@detectTapGestures
                    val side = size.width / 8f
                    val c = (p.x / side).toInt().coerceIn(0, 7)
                    val r = (p.y / side).toInt().coerceIn(0, 7)
                    tap((7 - r) * 8 + c)
                }
            }
    ) {
        val side = size.width / 8f
        fun corner(sq: Int) = Offset(column(sq) * side, row(sq) * side)
        fun center(sq: Int) = corner(sq) + Offset(side / 2, side / 2)
        fun fill(sq: Int, color: Color) = drawRect(color, corner(sq), Size(side, side))

        for (sq in 0..63) fill(sq, if ((column(sq) + row(sq)) % 2 == 0) LightSquare else DarkSquare)
        ui.lastMove?.let {
            fill(it.from, Highlight.copy(alpha = 0.35f))
            fill(it.to, Highlight.copy(alpha = 0.35f))
        }
        ui.selected?.let { fill(it, Highlight) }
        if (ui.position.inCheck()) {
            val king = ui.position.kingSquare(ui.position.turn)
            drawCircle(Alert.copy(alpha = 0.75f), side * 0.48f, center(king))
        }

        // The moving piece, plus the rook when castling.
        val sliding = mutableMapOf<Int, Int>()
        val last = ui.lastMove
        if (ui.animate && last != null && progress.value < 1f) {
            sliding[last.to] = last.from
            if (ui.position.board[last.to]?.type == PieceType.KING && abs(last.to - last.from) == 2) {
                val short = last.to > last.from
                sliding[if (short) last.from + 1 else last.from - 1] = if (short) last.from + 3 else last.from - 4
            }
        }

        fun piece(sq: Int) {
            val piece = ui.position.board[sq] ?: return
            val from = sliding[sq]
            val at = if (from == null) corner(sq)
            else corner(from) + (corner(sq) - corner(from)) * progress.value
            rotate(-angle, pivot = at + Offset(side / 2, side / 2)) {
                drawPiece(piece, at.x, at.y, side)
            }
        }
        for (sq in 0..63) if (sq !in sliding) piece(sq)
        sliding.keys.forEach { piece(it) }

        ui.targets.map { it.to }.distinct().forEach { sq ->
            val capture = ui.position.board[sq] != null ||
                (sq == ui.position.enPassant && ui.position.board[ui.selected!!]?.type == PieceType.PAWN)
            val dot = Color(0xFF0F4640).copy(alpha = 0.55f)
            if (capture) drawCircle(dot, side * 0.45f, center(sq), style = Stroke(side * 0.08f))
            else drawCircle(dot, side * 0.16f, center(sq))
        }
    }
}
