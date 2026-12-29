package com.friendschess.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.friendschess.GameUi
import com.friendschess.GameViewModel
import com.friendschess.engine.EndReason
import com.friendschess.engine.GameResult
import com.friendschess.engine.Piece
import com.friendschess.engine.PieceColor
import com.friendschess.engine.formatClock
import kotlinx.coroutines.delay

@Composable
fun GameScreen(model: GameViewModel) {
    val ui = model.ui ?: return
    var confirmRestart by rememberSaveable { mutableStateOf(false) }
    var hideResult by remember(ui.moveId) { mutableStateOf(false) }
    var resultReady by remember(ui.moveId) { mutableStateOf(false) }

    BackHandler(onBack = model::leaveGame)
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // Let the final move finish before covering the board.
    LaunchedEffect(ui.moveId, ui.result) {
        if (ui.result != null) {
            delay(500)
            resultReady = true
        }
    }

    // After the game ends, keep the view of whoever moved last.
    val reason = ui.result?.reason
    val endedByMove = reason != null && reason != EndReason.TIMEOUT && reason != EndReason.TIMEOUT_NO_MATE
    val viewer = if (endedByMove && ui.animate) ui.position.turn.other else ui.position.turn
    val bottom = if (model.autoRotate) viewer else PieceColor.WHITE

    BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
        val wide = maxWidth > maxHeight
        val boardSide = if (wide) min(maxHeight, maxWidth * 0.55f) else min(maxWidth, maxHeight - 250.dp)

        val board: @Composable () -> Unit = {
            Box(Modifier.size(boardSide), contentAlignment = Alignment.Center) {
                Board(ui, flipped = model.autoRotate && viewer == PieceColor.BLACK, onTap = model::tap,
                    modifier = Modifier.fillMaxSize())
                if (ui.paused && ui.result == null) {
                    // Covers the position so nobody can study it while the clocks are stopped.
                    Box(Modifier.fillMaxSize().background(PieceDark), contentAlignment = Alignment.Center) {
                        Button(onClick = model::togglePause) { Text("Resume") }
                    }
                }
            }
        }
        val controls: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Control("Menu", Modifier.weight(1f), onClick = model::leaveGame)
                Control(if (ui.paused) "Resume" else "Pause", Modifier.weight(1f), ui.result == null, model::togglePause)
                Control("Undo", Modifier.weight(1f), ui.canUndo, model::undo)
                Control("Restart", Modifier.weight(1f)) { confirmRestart = true }
            }
        }

        if (wide) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                board()
                Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    PlayerClock(ui, bottom.other)
                    controls()
                    PlayerClock(ui, bottom)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                PlayerClock(ui, bottom.other)
                board()
                PlayerClock(ui, bottom)
                controls()
            }
        }
    }

    if (ui.promotion.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = model::cancelPromotion,
            title = { Text("Promote pawn") },
            text = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ui.promotion.forEach { move ->
                        val type = move.promotion!!
                        TextButton(onClick = { model.promote(move) }, modifier = Modifier.weight(1f)) {
                            PieceIcon(Piece(ui.position.turn, type), Modifier.size(48.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = model::cancelPromotion) { Text("Cancel") } },
        )
    }

    if (confirmRestart) {
        AlertDialog(
            onDismissRequest = { confirmRestart = false },
            title = { Text("Restart the game?") },
            text = { Text("The board and both clocks will be reset.") },
            confirmButton = {
                TextButton(onClick = { confirmRestart = false; model.restart() }) { Text("Restart") }
            },
            dismissButton = { TextButton(onClick = { confirmRestart = false }) { Text("Cancel") } },
        )
    }

    val result = ui.result
    if (result != null && resultReady && !hideResult && !confirmRestart) {
        AlertDialog(
            onDismissRequest = { hideResult = true },
            title = { Text(title(result)) },
            text = { Text(detail(result.reason)) },
            confirmButton = { Button(onClick = model::restart) { Text("Rematch") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { hideResult = true }) { Text("View board") }
                    TextButton(onClick = model::leaveGame) { Text("New time") }
                }
            },
        )
    }
}

private fun name(color: PieceColor) = if (color == PieceColor.WHITE) "White" else "Black"

private fun title(result: GameResult) = result.winner?.let { "${name(it)} wins" } ?: "Draw"

private fun detail(reason: EndReason) = when (reason) {
    EndReason.CHECKMATE -> "By checkmate."
    EndReason.TIMEOUT -> "On time."
    EndReason.STALEMATE -> "Stalemate."
    EndReason.REPETITION -> "The same position appeared three times."
    EndReason.FIFTY_MOVES -> "Fifty moves without a capture or pawn move."
    EndReason.INSUFFICIENT_MATERIAL -> "Neither side has enough pieces to checkmate."
    EndReason.TIMEOUT_NO_MATE -> "Time ran out, but the opponent cannot checkmate."
}

@Composable
private fun Control(label: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp),
    ) { Text(label, maxLines = 1, fontSize = 13.sp) }
}

@Composable
private fun PlayerClock(ui: GameUi, color: PieceColor) {
    val millis = if (color == PieceColor.WHITE) ui.whiteMillis else ui.blackMillis
    val active = ui.result == null && ui.position.turn == color
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth()
            .background(Color.White, shape)
            .border(2.dp, if (active) Teal else Color.Transparent, shape)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .graphicsLayer { alpha = if (active || ui.result != null) 1f else 0.6f },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(14.dp).background(if (color == PieceColor.WHITE) Color.White else PieceDark, RoundedCornerShape(7.dp))
            .border(2.dp, PieceDark, RoundedCornerShape(7.dp)))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(name(color), fontWeight = FontWeight.SemiBold)
            if (active) {
                val status = when {
                    ui.paused -> "Paused"
                    ui.position.inCheck() -> "Your turn: check!"
                    else -> "Your turn"
                }
                Text(status, fontSize = 13.sp, color = Teal)
            }
        }
        Text(
            formatClock(millis),
            modifier = Modifier.width(120.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = if (millis < 10_000) Alert else Ink,
        )
    }
}
