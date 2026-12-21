package com.chessmentor.openings

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val bestMoveUci = mapOf(
    "open-e5" to "g1f3",
    "italian-main" to "f1c4",
    "italian-guioco" to "c2c3",
    "two-knights" to "f3g5",
    "sicilian" to "g1f3",
    "sicilian-open" to "d2d4",
    "french" to "d2d4",
    "french-classical" to "b1c3",
    "caro" to "d2d4",
    "caro-classical" to "b1c3",
    "scandinavian" to "e4d5",
    "scandinavian-queen" to "b1c3"
)

@Composable
fun OpeningTrainingScreen(prefs: SharedPreferences) {
    val course = OpeningCourses.courses.first()
    var mode by remember { mutableStateOf("practice") }
    var questionIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var boardFen by remember { mutableStateOf("") }
    var playedUci by remember { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableIntStateOf(prefs.getInt("opening_correct", 0)) }
    var answeredCount by remember { mutableIntStateOf(prefs.getInt("opening_answered", 0)) }
    val scenarios = course.scenarios
    val current = scenarios[questionIndex % scenarios.size]
    val isCorrect = selectedAnswer == current.answer

    LaunchedEffect(current.id) {
        boardFen = current.fen
        playedUci = null
        selectedAnswer = null
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Школа дебютов", style = MaterialTheme.typography.headlineMedium)
            Text(course.name, style = MaterialTheme.typography.titleLarge)
            Text(course.goal, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(mode == "practice", { mode = "practice"; selectedAnswer = null }, label = { Text("Тренировка") })
                FilterChip(mode == "theory", { mode = "theory"; selectedAnswer = null }, label = { Text("Уроки") })
            }
        }

        if (mode == "theory") {
            item { Text("Выбери урок. На доске можно передвигать фигуры по правилам шахмат.", style = MaterialTheme.typography.bodySmall) }
            items(scenarios, key = { it.id }) { scenario ->
                var lessonFen by remember(scenario.id) { mutableStateOf(scenario.fen) }
                var lastMove by remember(scenario.id) { mutableStateOf<String?>(null) }
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(scenario.opening, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
                        ChessBoard(lessonFen, modifier = Modifier.fillMaxWidth(), onMove = { next, uci ->
                            lessonFen = next
                            lastMove = uci
                        })
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(lastMove?.let { "Последний ход: $it" } ?: "Позиция урока", style = MaterialTheme.typography.labelMedium)
                            TextButton(onClick = { lessonFen = scenario.fen; lastMove = null }) { Text("Сбросить") }
                        }
                        Text("Соперник: ${scenario.opponentMove}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.fillMaxWidth())
                        Text("Идея: ${scenario.explanation}", modifier = Modifier.fillMaxWidth())
                        Text("Продолжение: ${scenario.followUp}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(onClick = {
                            questionIndex = scenarios.indexOf(scenario)
                            selectedAnswer = null
                            mode = "practice"
                        }, modifier = Modifier.fillMaxWidth()) { Text("Тренировать эту позицию") }
                    }
                }
            }
        } else {
            item {
                Text("Позиция ${questionIndex % scenarios.size + 1} из ${scenarios.size}", style = MaterialTheme.typography.labelLarge)
                LinearProgressIndicator(progress = { (questionIndex % scenarios.size + 1).toFloat() / scenarios.size }, modifier = Modifier.fillMaxWidth())
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(current.opening, style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth())
                        Text("Соперник сыграл: ${current.opponentMove}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.fillMaxWidth())
                        ChessBoard(boardFen.ifBlank { current.fen }, modifier = Modifier.fillMaxWidth(),
                            enabled = selectedAnswer == null,
                            onMove = { nextFen, uci ->
                                boardFen = nextFen
                                playedUci = uci
                                if (selectedAnswer == null) {
                                    selectedAnswer = if (uci == bestMoveUci[current.id]) current.answer else "__wrong__"
                                    answeredCount++
                                    if (selectedAnswer == current.answer) correctCount++
                                    prefs.edit().putInt("opening_answered", answeredCount)
                                        .putInt("opening_correct", correctCount).apply()
                                }
                            })
                        Text("Твой ход за белых — коснись фигуры, затем клетки назначения.", style = MaterialTheme.typography.titleSmall)
                        Text(playedUci?.let { "Твой ход: $it" } ?: "Подсказка: зелёные точки показывают легальные ходы.",
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth())
                        Text("Или выбери ход из списка:", modifier = Modifier.fillMaxWidth())
                        current.choices.forEach { choice ->
                            val correctChoice = choice == current.answer
                            val color = when {
                                selectedAnswer == null -> MaterialTheme.colorScheme.primary
                                correctChoice -> MaterialTheme.colorScheme.primary
                                selectedAnswer == choice -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            OutlinedButton(onClick = {
                                if (selectedAnswer == null) {
                                    selectedAnswer = choice
                                    answeredCount++
                                    if (choice == current.answer) correctCount++
                                    prefs.edit().putInt("opening_answered", answeredCount)
                                        .putInt("opening_correct", correctCount).apply()
                                }
                            }, enabled = selectedAnswer == null, modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = color)) {
                                Text(choice, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
            if (selectedAnswer != null) {
                item {
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (isCorrect) "Верно! Отличный выбор." else "Правильный ответ: ${current.answer}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Text(current.explanation)
                            Text("Продолжение: ${current.followUp}", style = MaterialTheme.typography.bodySmall)
                            Text("Точность: $correctCount из $answeredCount", style = MaterialTheme.typography.labelLarge)
                            Button(onClick = {
                                questionIndex++
                                selectedAnswer = null
                                boardFen = ""
                                playedUci = null
                            }, modifier = Modifier.fillMaxWidth()) { Text("Следующая позиция") }
                        }
                    }
                }
            } else {
                item { Text("Точность: $correctCount из $answeredCount", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
