package com.friendschess

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.friendschess.engine.GameResult
import com.friendschess.engine.Match
import com.friendschess.engine.Move
import com.friendschess.engine.PieceColor
import com.friendschess.engine.Position
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Everything the game screen draws. */
data class GameUi(
    val position: Position,
    val moveId: Int,
    val lastMove: Move?,
    val animate: Boolean,
    val whiteMillis: Long,
    val blackMillis: Long,
    val paused: Boolean,
    val result: GameResult?,
    val canUndo: Boolean,
    val selected: Int?,
    val targets: List<Move>,
    val promotion: List<Move>,
)

class GameViewModel : ViewModel() {
    private var match: Match? = null
    private var ticker: Job? = null
    private var moveId = 0
    private var animate = false
    private var selected: Int? = null
    private var promotion: List<Move> = emptyList()

    var ui by mutableStateOf<GameUi?>(null)
        private set
    var showGame by mutableStateOf(false)
        private set
    var autoRotate by mutableStateOf(true)

    fun start(millis: Long) {
        match = Match(millis, SystemClock::elapsedRealtime)
        resetSelection()
        showGame = true
        refresh()
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (true) {
                delay(50)
                val m = match ?: break
                if (!m.paused && m.result == null) {
                    m.tick()
                    if (m.result != null) clearSelection()
                    refresh()
                }
            }
        }
    }

    fun tap(square: Int) {
        val m = match ?: return
        if (m.paused || m.result != null || promotion.isNotEmpty()) return
        val from = selected
        val choices = if (from == null) emptyList() else m.legalMovesFrom(from).filter { it.to == square }
        when {
            choices.size > 1 -> promotion = choices
            choices.size == 1 -> play(choices[0])
            // Only the side to move can ever select a piece.
            square != from && m.position.board[square]?.color == m.position.turn -> selected = square
            else -> selected = null
        }
        refresh()
    }

    fun promote(move: Move) {
        if (move in promotion) play(move)
        refresh()
    }

    fun cancelPromotion() {
        clearSelection()
        refresh()
    }

    private fun play(move: Move) {
        if (match?.play(move) == true) {
            moveId++
            animate = true
        }
        clearSelection()
    }

    fun togglePause() {
        val m = match ?: return
        if (m.paused) m.resume() else m.pause()
        clearSelection()
        refresh()
    }

    fun pause() {
        val m = match ?: return
        m.pause()
        clearSelection()
        refresh()
    }

    fun undo() {
        if (match?.undo() == true) {
            moveId++
            animate = false
        }
        clearSelection()
        refresh()
    }

    fun restart() {
        match?.restart()
        resetSelection()
        refresh()
    }

    fun leaveGame() {
        pause()
        showGame = false
    }

    fun returnToGame() {
        showGame = true
    }

    private fun clearSelection() {
        selected = null
        promotion = emptyList()
    }

    private fun resetSelection() {
        clearSelection()
        moveId++
        animate = false
    }

    private fun refresh() {
        val m = match ?: return
        val from = selected
        ui = GameUi(
            position = m.position,
            moveId = moveId,
            lastMove = m.lastMove,
            animate = animate,
            whiteMillis = m.timeLeft(PieceColor.WHITE),
            blackMillis = m.timeLeft(PieceColor.BLACK),
            paused = m.paused,
            result = m.result,
            canUndo = m.canUndo,
            selected = from,
            targets = if (from == null) emptyList() else m.legalMovesFrom(from),
            promotion = promotion,
        )
    }
}
