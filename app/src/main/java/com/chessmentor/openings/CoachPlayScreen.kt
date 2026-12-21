package com.chessmentor.openings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.chessmentor.data.GameEntity

private const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

@Composable
fun CoachPlayScreen(onSaveGame: (GameEntity) -> Unit) {
    var fen by remember { mutableStateOf(START_FEN) }
    var elo by remember { mutableIntStateOf(1800) }
    var levelMenuExpanded by remember { mutableStateOf(false) }
    var thinking by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Твой ход за белых. Выбери фигуру на доске.") }
    var moves by remember { mutableStateOf(listOf<String>()) }
    var lastMove by remember { mutableStateOf<String?>(null) }
    var lastMoveLabel by remember { mutableStateOf<String?>(null) }
    var hintMove by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }
    var savedGameId by remember { mutableStateOf<String?>(null) }
    var undoFen by remember { mutableStateOf<String?>(null) }
    var undoMoves by remember { mutableStateOf<List<String>>(emptyList()) }
    var undoLastMove by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val position = remember(fen) { ChessPosition.fromFen(fen) }

    fun saveGame(pgnResult: String, resultLabel: String) {
        if (moves.isEmpty() || savedGameId != null) return
        val now = System.currentTimeMillis()
        val level = "$elo ЭЛО"
        val date = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy.MM.dd"))
        val movetext = moves.chunked(2).mapIndexed { index, pair -> "${index + 1}. " + pair.joinToString(" ") }.joinToString(" ")
        val pgn = """
            [Event "Chess Mentor Bot"]
            [Site "Chess Mentor"]
            [Date "$date"]
            [White "Ты"]
            [Black "Stockfish $level"]
            [Result "$pgnResult"]

            $movetext $pgnResult
        """.trimIndent()
        val id = "coach:$now"
        onSaveGame(GameEntity(id = id, source = "Chess Mentor Bot", playedAt = now,
            white = "Ты", black = "Stockfish · $level", result = resultLabel,
            timeControl = "Бот · Elo $elo", pgn = pgn))
        savedGameId = id
    }

    fun newGame() {
        if (!finished) saveGame("*", "Не завершена")
        fen = START_FEN
        moves = emptyList()
        lastMove = null
        lastMoveLabel = null
        hintMove = null
        savedGameId = null
        undoFen = null
        undoMoves = emptyList()
        undoLastMove = null
        thinking = false
        finished = false
        status = "Новая партия. Ты играешь белыми."
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Игра с тренером", style = MaterialTheme.typography.headlineMedium)
        Text("Сыграй полноценную партию против Stockfish. Партия сохранится автоматически; затем открой её во вкладке «Разбор», чтобы найти ошибки и попробовать лучшие ходы.",
            style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Тренер · чёрные", style = MaterialTheme.typography.titleMedium)
                Text(if (thinking) "Думает…" else "Офлайн · компьютер", style = MaterialTheme.typography.labelSmall)
            }
            AssistChip(onClick = {}, label = { Text(if (thinking) "Ход тренера" else "Твой ход") })
        }
        ChessBoard(fen, modifier = Modifier.fillMaxWidth(), enabled = !thinking && !finished && position.whiteToMove, lastMoveUci = lastMove, hintMoveUci = hintMove,
            onMove = { nextFen, uci ->
                undoFen = fen
                undoMoves = moves
                undoLastMove = lastMove
                val beforeUser = ChessPosition.fromFen(fen)
                val playedMove = beforeUser.allLegalMoves().firstOrNull { it.uci() == uci }
                val san = playedMove?.let { beforeUser.san(it) } ?: uci
                fen = nextFen
                hintMove = null
                moves = moves + san
                lastMove = uci
                lastMoveLabel = san
                val afterUser = ChessPosition.fromFen(nextFen)
                if (afterUser.allLegalMoves().isEmpty()) {
                    finished = true
                    val userWon = afterUser.isInCheck()
                    status = (if (userWon) "Мат! Ты победил тренера." else "Пат. Ничья.") + " Партия сохранена — смотри вкладку «Разбор»."
                    saveGame(if (userWon) "1-0" else "1/2-1/2", if (userWon) "Победа" else "Ничья")
                } else {
                    thinking = true
                    status = "Тренер анализирует позицию…"
                    scope.launch {
                        try {
                            val bestUci = withContext(Dispatchers.Default) { StockfishCoach.bestMove(nextFen, elo) }
                            val move = afterUser.allLegalMoves().firstOrNull { it.uci() == bestUci }
                            if (move == null) {
                                finished = true
                                status = "Тренер не смог продолжить партию. Начни новую."
                            } else {
                                val san = afterUser.san(move)
                                val next = afterUser.play(move)
                                fen = next.fen()
                                hintMove = null
                                moves = moves + san
                                lastMove = move.uci()
                                lastMoveLabel = san
                                if (next.allLegalMoves().isEmpty()) {
                                    finished = true
                                    val botWon = next.isInCheck()
                                    status = (if (botWon) "Мат! Тренер победил. Последний ход: $san." else "Пат. Ничья.") + " Партия сохранена — смотри вкладку «Разбор»."
                                    saveGame(if (botWon) "0-1" else "1/2-1/2", if (botWon) "Поражение" else "Ничья")
                                } else status = "Тренер сыграл $san. Твой ход."
                            }
                        } catch (e: Exception) {
                            status = "Не удалось запустить Stockfish: ${e.message ?: "ошибка"}. Начни новую партию."
                            finished = true
                        } finally {
                            thinking = false
                        }
                    }
                }
            })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(lastMoveLabel?.let { "Последний ход: $it" } ?: "Начальная позиция", style = MaterialTheme.typography.labelMedium)
            Text("${moves.size / 2 + 1}…", style = MaterialTheme.typography.labelMedium)
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(status, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                try {
                                    hintMove = withContext(Dispatchers.Default) { StockfishCoach.bestMove(fen, elo) }
                                    status = ""
                                } catch (e: Exception) {
                                    status = "Не удалось получить подсказку: " + (e.message ?: "ошибка")
                                }
                            }
                        },
                        enabled = !thinking && !finished,
                        modifier = Modifier.weight(1f)
                    ) { Text("Подсказка на доске") }
                    OutlinedButton(onClick = { hintMove = null }, enabled = hintMove != null) {
                        Text("Скрыть стрелку")
                    }
                }
                Text("Рейтинг соперника", style = MaterialTheme.typography.labelLarge)
                Box {
                    OutlinedButton(onClick = { levelMenuExpanded = true }, enabled = moves.isEmpty() && !thinking) {
                        Text("$elo ЭЛО")
                    }
                    DropdownMenu(expanded = levelMenuExpanded, onDismissRequest = { levelMenuExpanded = false }) {
                        (400..3100 step 100).forEach { rating ->
                            DropdownMenuItem(text = { Text("$rating ЭЛО") }, onClick = {
                                elo = rating
                                levelMenuExpanded = false
                            })
                        }
                    }
                }
                if (elo < 1320) Text("На уровнях ниже 1320 используется минимальная сила Stockfish.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (moves.isNotEmpty()) {
                    Text("Ходов сыграно: ${moves.size}", style = MaterialTheme.typography.labelSmall)
                    Text(moves.chunked(2).mapIndexed { i, pair ->
                        "${i + 1}. " + pair.joinToString(" ")
                    }.joinToString("  "), style = MaterialTheme.typography.bodySmall)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val restoreFen = undoFen
                            if (restoreFen != null && !thinking && !finished) {
                                fen = restoreFen
                                moves = undoMoves
                                lastMove = undoLastMove
                                lastMoveLabel = null
                                undoFen = null
                                undoMoves = emptyList()
                                undoLastMove = null
                                status = "Последний раунд отменён. Твой ход."
                            }
                        },
                        enabled = undoFen != null && !thinking && !finished,
                        modifier = Modifier.weight(1f)
                    ) { Text("Отменить ход") }
                    Button(onClick = { newGame() }, enabled = !thinking, modifier = Modifier.weight(1f)) {
                        Text("Новая партия")
                    }
                }
            }
        }
        Text("Управление: коснись фигуры, затем клетки назначения. Легальные ходы подсвечиваются на доске.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
