package com.friendschess.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.friendschess.GameViewModel
import com.friendschess.engine.Piece
import com.friendschess.engine.PieceColor
import com.friendschess.engine.PieceType
import com.friendschess.engine.customMillis

private val presets = listOf(1, 3, 5, 10, 15, 30)

@Composable
fun SetupScreen(model: GameViewModel) {
    var minutes by rememberSaveable { mutableStateOf("") }
    var seconds by rememberSaveable { mutableStateOf("") }
    val custom = customMillis(minutes, seconds)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .wrapContentWidth().widthIn(max = 480.dp).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PieceIcon(Piece(PieceColor.BLACK, PieceType.KNIGHT), Modifier.size(96.dp))
        Text("Chess", fontSize = 40.sp, fontWeight = FontWeight.Bold)

        val current = model.ui
        if (current != null && current.result == null) {
            Button(onClick = model::returnToGame, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("Back to current game")
            }
        }

        Text("Time per player", style = MaterialTheme.typography.titleMedium)
        presets.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { m ->
                    Button(onClick = { model.start(m * 60_000L) }, modifier = Modifier.weight(1f).height(56.dp)) {
                        Text("$m min")
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Custom time", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = minutes,
                onValueChange = { minutes = it.filter(Char::isDigit).take(3) },
                label = { Text("Minutes (0-180)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = seconds,
                onValueChange = { seconds = it.filter(Char::isDigit).take(2) },
                label = { Text("Seconds (0-59)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedButton(
            onClick = { custom?.let(model::start) },
            enabled = custom != null,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text("Start custom game") }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Rotate board after each move", Modifier.weight(1f))
            Switch(checked = model.autoRotate, onCheckedChange = { model.autoRotate = it })
        }
    }
}
