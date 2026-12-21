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

@Composable
fun OpeningTrainingScreen(prefs: SharedPreferences) {
    val course = OpeningCourses.courses.first()
    var mode by remember { mutableStateOf("practice") }
    var questionIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableIntStateOf(prefs.getInt("opening_correct", 0)) }
    var answeredCount by remember { mutableIntStateOf(prefs.getInt("opening_answered", 0)) }
    val scenarios = course.scenarios
    val current = scenarios[questionIndex % scenarios.size]
    val isCorrect = selectedAnswer == current.answer

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Школа дебютов", style = MaterialTheme.typography.headlineMedium)
            Text(course.name, style = MaterialTheme.typography.titleLarge)
            Text(course.goal, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == "practice",
                    onClick = { mode = "practice"; selectedAnswer = null },
                    label = { Text("Тренировка") }
                )
                FilterChip(
                    selected = mode == "theory",
                    onClick = { mode = "theory"; selectedAnswer = null },
                    label = { Text("Уроки") }
                )
            }
        }

        if (mode == "theory") {
            item {
                Text("Выбери урок и рассмотри позицию на доске.", style = MaterialTheme.typography.bodySmall)
            }
            items(scenarios, key = { it.id }) { scenario ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(scenario.opening, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
                        ChessBoard(scenario.fen, modifier = Modifier.fillMaxWidth())
                        Text("Соперник: ${scenario.opponentMove}", style = MaterialTheme.typography.labelLarge)
                        Text("Идея: ${scenario.explanation}", modifier = Modifier.fillMaxWidth())
                        Text("Продолжение: ${scenario.followUp}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(
                            onClick = {
                                questionIndex = scenarios.indexOf(scenario)
                                selectedAnswer = null
                                mode = "practice"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Тренировать эту позицию") }
                    }
                }
            }
        } else {
            item {
                Text(
                    "Позиция ${questionIndex % scenarios.size + 1} из ${scenarios.size}",
                    style = MaterialTheme.typography.labelLarge
                )
                LinearProgressIndicator(
                    progress = { (questionIndex % scenarios.size + 1).toFloat() / scenarios.size },
                    modifier = Modifier.fillMaxWidth()
                )
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(current.opening, style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth())
                        Text("Соперник сыграл: ${current.opponentMove}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.fillMaxWidth())
                        ChessBoard(current.fen, modifier = Modifier.fillMaxWidth())
                        Text("Твой ход за белых", style = MaterialTheme.typography.titleMedium)
                        Text("Выбери лучший ход:", modifier = Modifier.fillMaxWidth())
                        current.choices.forEach { choice ->
                            val chosen = selectedAnswer == choice
                            val correctChoice = choice == current.answer
                            val color = when {
                                selectedAnswer == null -> MaterialTheme.colorScheme.primary
                                correctChoice -> MaterialTheme.colorScheme.primary
                                chosen -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            OutlinedButton(
                                onClick = {
                                    if (selectedAnswer == null) {
                                        selectedAnswer = choice
                                        answeredCount += 1
                                        if (correctChoice) correctCount += 1
                                        prefs.edit().putInt("opening_answered", answeredCount)
                                            .putInt("opening_correct", correctCount).apply()
                                    }
                                },
                                enabled = selectedAnswer == null,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = color)
                            ) {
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
                            Button(
                                onClick = { questionIndex += 1; selectedAnswer = null },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Следующая позиция") }
                        }
                    }
                }
            } else {
                item {
                    Text("Точность: $correctCount из $answeredCount", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
