package com.chessmentor.openings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chessmentor.data.GameEntity

@Composable
fun GameReplayScreen(game: GameEntity, onBack: () -> Unit) {
    val replay = remember(game.id, game.pgn) { parsePgnReplay(game.pgn) }
    var plyIndex by remember(game.id) { mutableIntStateOf(0) }
    val initialFen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    val currentFen = if (plyIndex == 0) initialFen else replay.plies[plyIndex - 1].fen
    val currentMove = if (plyIndex == 0) null else replay.plies[plyIndex - 1]

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← К партиям") }
            Spacer(Modifier.weight(1f))
            AssistChip(onClick = {}, label = { Text(game.result) })
        }
        Text(game.white + " — " + game.black, style = MaterialTheme.typography.titleLarge)
        Text(game.source + " · " + game.timeControl, style = MaterialTheme.typography.bodySmall)
        ChessBoard(currentFen, modifier = Modifier.fillMaxWidth(), enabled = false)
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (currentMove == null) "Начальная позиция" else "Ход $plyIndex · ${currentMove.san} · ${currentMove.uci}",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { plyIndex = 0 }, enabled = plyIndex > 0, modifier = Modifier.weight(1f)) { Text("⏮") }
                    OutlinedButton(onClick = { plyIndex = (plyIndex - 1).coerceAtLeast(0) }, enabled = plyIndex > 0, modifier = Modifier.weight(1f)) { Text("Назад") }
                    Button(onClick = { plyIndex = (plyIndex + 1).coerceAtMost(replay.plies.size) },
                        enabled = plyIndex < replay.plies.size, modifier = Modifier.weight(1f)) { Text("Вперёд") }
                    OutlinedButton(onClick = { plyIndex = replay.plies.size },
                        enabled = plyIndex < replay.plies.size, modifier = Modifier.weight(1f)) { Text("⏭") }
                }
                LinearProgressIndicator(
                    progress = { if (replay.plies.isEmpty()) 1f else plyIndex.toFloat() / replay.plies.size },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Ход ${plyIndex} из ${replay.plies.size}", style = MaterialTheme.typography.labelSmall)
            }
        }
        Text("Запись ходов", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            replay.plies.forEachIndexed { index, ply ->
                val moveNumber = index / 2 + 1
                val label = (if (index % 2 == 0) "$moveNumber." else "") + ply.san
                FilterChip(
                    selected = plyIndex == index + 1,
                    onClick = { plyIndex = index + 1 },
                    label = { Text(label) }
                )
            }
        }
        if (replay.error != null) {
            Text(replay.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        } else {
            Text("Партия загружена полностью. Переключай ходы, чтобы проследить развитие позиции.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}
