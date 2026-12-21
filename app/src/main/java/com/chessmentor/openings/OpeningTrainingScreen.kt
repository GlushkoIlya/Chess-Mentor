package com.chessmentor.openings

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun OpeningTrainingScreen(prefs: SharedPreferences) {
    val course = OpeningCourses.courses.first()
    var mode by remember { mutableStateOf("theory") }
    var questionIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableIntStateOf(prefs.getInt("opening_correct", 0)) }
    var answeredCount by remember { mutableIntStateOf(prefs.getInt("opening_answered", 0)) }
    val scenarios = course.scenarios
    val current = scenarios[questionIndex % scenarios.size]
    val isCorrect = selectedAnswer == current.answer

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Школа дебютов", style = MaterialTheme.typography.headlineMedium)
        Text(course.name, style = MaterialTheme.typography.titleLarge)
        Text(course.goal, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == "theory",
                onClick = { mode = "theory"; selectedAnswer = null },
                label = { Text("Сначала теория") }
            )
            FilterChip(
                selected = mode == "practice",
                onClick = { mode = "practice"; selectedAnswer = null },
                label = { Text("Затем практика") }
            )
        }

        if (mode == "theory") {
            Text(
                "Изучи разные ответы соперника и планы белых. Варианты можно проходить без интернета.",
                style = MaterialTheme.typography.bodySmall
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(scenarios, key = { it.id }) { scenario ->
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(scenario.opening, style = MaterialTheme.typography.titleMedium)
                            Text("Позиция: ${scenario.position}")
                            Text("Ответ соперника: ${scenario.opponentMove}", color = MaterialTheme.colorScheme.primary)
                            Text("Твой ход: ${scenario.answer}", style = MaterialTheme.typography.titleSmall)
                            Text(scenario.explanation)
                            Text("Дальше: ${scenario.followUp}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Button(
                onClick = { mode = "practice"; questionIndex = 0; selectedAnswer = null },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Я изучил теорию — начать практику") }
        } else {
            Text(
                "Вопрос ${questionIndex % scenarios.size + 1} из ${scenarios.size} · Верно: $correctCount / $answeredCount",
                style = MaterialTheme.typography.labelLarge
            )
            LinearProgressIndicator(
                progress = { (questionIndex % scenarios.size + 1).toFloat() / scenarios.size },
                modifier = Modifier.fillMaxWidth()
            )
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(current.opening, style = MaterialTheme.typography.titleMedium)
                    Text("До хода соперника: ${current.position}")
                    Text("Соперник сыграл: ${current.opponentMove}", color = MaterialTheme.colorScheme.primary)
                    Text("Как лучше ответить белыми?", style = MaterialTheme.typography.titleLarge)
                    current.choices.forEach { choice ->
                        val chosen = selectedAnswer == choice
                        val correctChoice = choice == current.answer
                        val buttonColors = when {
                            selectedAnswer == null -> ButtonDefaults.outlinedButtonColors()
                            correctChoice -> ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                            chosen -> ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                            else -> ButtonDefaults.outlinedButtonColors()
                        }
                        OutlinedButton(
                            onClick = {
                                if (selectedAnswer == null) {
                                    selectedAnswer = choice
                                    answeredCount += 1
                                    if (correctChoice) correctCount += 1
                                    prefs.edit()
                                        .putInt("opening_answered", answeredCount)
                                        .putInt("opening_correct", correctCount)
                                        .apply()
                                }
                            },
                            enabled = selectedAnswer == null,
                            modifier = Modifier.fillMaxWidth(),
                            colors = buttonColors
                        ) {
                            Text(choice, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
            if (selectedAnswer != null) {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (isCorrect) "Верно! Отличный выбор." else "Правильный ответ: ${current.answer}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        Text(current.explanation)
                        Text("Продолжение: ${current.followUp}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(
                    onClick = {
                        questionIndex += 1
                        selectedAnswer = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (questionIndex % scenarios.size == scenarios.size - 1) "Повторить круг" else "Следующая позиция")
                }
            } else {
                Text(
                    "Выбери ход. После ответа разберём идею и типовой план.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedButton(
                onClick = { mode = "theory"; selectedAnswer = null },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Вернуться к теории") }
        }
    }
}
