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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.key
import com.chessmentor.data.GameEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GameReplayScreen(game: GameEntity, onBack: () -> Unit) {
    val replay = remember(game.id, game.pgn) { parsePgnReplay(game.pgn) }
    var plyIndex by remember(game.id) { mutableIntStateOf(0) }
    var analysis by remember(game.id) { mutableStateOf<List<MoveDiagnosis>?>(null) }
    var analysing by remember { mutableStateOf(false) }
    var analysisError by remember { mutableStateOf<String?>(null) }
    var analysisProgress by remember { mutableStateOf(0 to 0) }
    var trialMessage by remember { mutableStateOf("Выбери критический ход и попробуй найти лучший вариант на доске.") }
    var trialReset by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val currentFen = if (plyIndex == 0) replay.startFen else replay.plies[plyIndex - 1].fen
    val currentMove = if (plyIndex == 0) null else replay.plies[plyIndex - 1]
    val diagnosis = analysis?.getOrNull(plyIndex - 1)
    val currentEval = when {
        analysis == null -> null
        plyIndex == 0 -> analysis?.firstOrNull()?.evalBefore
        else -> analysis?.getOrNull(plyIndex - 1)?.evalAfter
    }
    val whiteAdvantage = currentEval?.let { (1.0 / (1.0 + kotlin.math.exp(-it / 350.0))).toFloat().coerceIn(0.02f, 0.98f) }
    val mistakes = analysis?.filter { it.swing >= 50 }.orEmpty()
    val openingNote = remember(game.id, game.pgn) { openingCoachNote(replay.plies) }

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
        ChessBoard(currentFen, modifier = Modifier.fillMaxWidth(), enabled = false, lastMoveUci = currentMove?.uci)
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Разбор дебюта", style = MaterialTheme.typography.titleLarge)
                Text(openingNote.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(openingNote.plan, style = MaterialTheme.typography.bodyMedium)
                Text("Твоя начальная последовательность", style = MaterialTheme.typography.labelLarge)
                Text(openingNote.moveLine.ifBlank { "Партия ещё не содержит ходов." }, style = MaterialTheme.typography.bodySmall)
                Text("Учебные ориентиры", style = MaterialTheme.typography.labelLarge)
                openingNote.focus.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.bodySmall)
                }
                Text("Это учебное определение дебюта по первым ходам; точность продолжений проверяется отдельным анализом Stockfish.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (currentEval != null && whiteAdvantage != null) {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Оценка позиции", style = MaterialTheme.typography.labelMedium)
                        Text(formatEval(currentEval), style = MaterialTheme.typography.titleMedium)
                    }
                    LinearProgressIndicator(
                        progress = { whiteAdvantage },
                        modifier = Modifier.fillMaxWidth().height(10.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        when {
                            currentEval >= 150 -> "Преимущество белых"
                            currentEval <= -150 -> "Преимущество чёрных"
                            else -> "Позиция примерно равная"
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (currentMove == null) "Начальная позиция" else "Ход $plyIndex · ${currentMove.san} · ${currentMove.uci}",
                    style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { plyIndex = 0 }, enabled = plyIndex > 0, modifier = Modifier.weight(1f)) { Text("⏮") }
                    OutlinedButton(onClick = { plyIndex = (plyIndex - 1).coerceAtLeast(0) }, enabled = plyIndex > 0, modifier = Modifier.weight(1f)) { Text("Назад") }
                    Button(onClick = { plyIndex = (plyIndex + 1).coerceAtMost(replay.plies.size) },
                        enabled = plyIndex < replay.plies.size, modifier = Modifier.weight(1f)) { Text("Вперёд") }
                    OutlinedButton(onClick = { plyIndex = replay.plies.size },
                        enabled = plyIndex < replay.plies.size, modifier = Modifier.weight(1f)) { Text("⏭") }
                }
                LinearProgressIndicator(progress = { if (replay.plies.isEmpty()) 1f else plyIndex.toFloat() / replay.plies.size },
                    modifier = Modifier.fillMaxWidth())
                Text("Ход $plyIndex из ${replay.plies.size}", style = MaterialTheme.typography.labelSmall)
            }
        }
        Text("Ходы партии", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            replay.plies.forEachIndexed { index, ply ->
                val label = (if (index % 2 == 0) "${index / 2 + 1}." else "") + ply.san
                FilterChip(selected = plyIndex == index + 1, onClick = { plyIndex = index + 1 },
                    label = { Text(label) })
            }
        }
        if (replay.error != null) Text(replay.error, color = MaterialTheme.colorScheme.error)
        Divider()
        Text("Разбор тренером", style = MaterialTheme.typography.titleLarge)
        Text("Stockfish 18 проверит позицию после каждого хода, отметит точные моменты потери преимущества и предложит лучший вариант для повторной попытки.",
            style = MaterialTheme.typography.bodySmall)
        Button(enabled = !analysing && replay.plies.isNotEmpty(), onClick = {
            analysing = true
            analysisError = null
            scope.launch {
                try {
                    analysisProgress = 0 to (replay.plies.size + 1)
                    analysis = withContext(Dispatchers.Default) { StockfishCoach.analyse(game.pgn, depth = 12) { done, total -> analysisProgress = done to total } }
                    plyIndex = analysis?.firstOrNull { it.swing >= 100 }?.index ?: 1
                    trialReset++
                    trialMessage = "Сыграй лучший ход в этой позиции."
                } catch (e: Exception) {
                    analysisError = e.message ?: "Не удалось разобрать партию."
                } finally { analysing = false }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (analysing) "Анализирую…" else if (analysis == null) "Проанализировать партию" else "Повторить анализ") }
        if (analysing) {
            LinearProgressIndicator(progress = { if (analysisProgress.second == 0) 0f else analysisProgress.first.toFloat() / analysisProgress.second }, modifier = Modifier.fillMaxWidth())
            Text("Stockfish анализирует позицию ${analysisProgress.first} из ${analysisProgress.second}", style = MaterialTheme.typography.labelSmall)
        }
        if (analysisError != null) Text(analysisError!!, color = MaterialTheme.colorScheme.error)
        if (analysis != null) {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ключевые моменты", style = MaterialTheme.typography.titleMedium)
                    Text("Найдено ходов для разбора: ${mistakes.size}", style = MaterialTheme.typography.bodyMedium)
                    mistakes.forEach { item ->
                        val side = if (item.index % 2 == 1) game.white else game.black
                        OutlinedButton(onClick = {
                            plyIndex = item.index
                            trialReset++
                            trialMessage = "Проверь, какой ход был сильнее."
                        }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth()) {
                                Text("Ход ${item.index} · $side · ${item.label}")
                                Text("Сыграно ${item.san} · кандидат ${item.bestMove ?: "—"}",
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (mistakes.isEmpty()) Text("Крупных потерь оценки не найдено.", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (diagnosis != null) {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ход ${diagnosis.index}: ${diagnosis.label}", style = MaterialTheme.typography.titleMedium)
                        Text("Сыграно: ${diagnosis.san} · Лучший ход: ${diagnosis.bestMoveSan ?: diagnosis.bestMove ?: "не найден"}")
                        Text("Оценка Stockfish: ${formatEval(diagnosis.evalBefore)} → ${formatEval(diagnosis.evalAfter)}",
                            style = MaterialTheme.typography.labelLarge)
                        Text("Потеря оценки на этом ходу: ${formatPawnsUi(diagnosis.swing)} пешки",
                            color = if (diagnosis.swing >= 100) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium)
                        Text(diagnosis.explanation)
                        Text("Попробуй найти более сильное продолжение:", style = MaterialTheme.typography.labelLarge)
                        key(plyIndex, trialReset) {
                            ChessBoard(diagnosis.fenBefore, modifier = Modifier.fillMaxWidth(), onMove = { _, uci ->
                                trialMessage = if (uci == diagnosis.bestMove) "Верно! Это ход, который тренер рекомендовал в этой позиции."
                                else "Этот ход легален, но движок предпочитает ${diagnosis.bestMoveSan ?: diagnosis.bestMove}. Попробуй ещё раз."
                            })
                        }
                        Text(trialMessage, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = { trialReset++; trialMessage = "Попробуй найти ${diagnosis.bestMoveSan ?: diagnosis.bestMove}." }) {
                            Text("Сбросить попытку")
                        }
                    }
                }
            }
        }
        Text("Анализ выполнен локальным Stockfish 18. Оценка зависит от глубины поиска; для особенно сложных позиций можно будет добавить более глубокий повторный анализ.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


private fun formatEval(cp: Int): String {
    val pawns = cp / 100.0
    val sign = if (pawns > 0) "+" else ""
    return sign + String.format(java.util.Locale.US, "%.2f", pawns)
}

private fun formatPawnsUi(cp: Int): String =
    String.format(java.util.Locale.US, "%.2f", cp / 100.0)
