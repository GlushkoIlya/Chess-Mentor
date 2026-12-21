package com.chessmentor.openings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chessmentor.data.GameEntity

@Composable
fun AnalysisListScreen(games: List<GameEntity>, onAnalyse: (GameEntity) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Разбор партий", style = MaterialTheme.typography.headlineMedium)
            Text("Выбери свою партию, чтобы пройти её по ходам, найти переломные моменты и попробовать сыграть лучше.",
                style = MaterialTheme.typography.bodyMedium)
        }
        if (games.isEmpty()) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Пока нечего разбирать", style = MaterialTheme.typography.titleMedium)
                        Text("Сначала импортируй партии из Chess.com или Lichess во вкладке «Партии».")
                    }
                }
            }
        } else {
            items(games, key = { it.id }) { game ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(game.white + " — " + game.black, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(onClick = {}, label = { Text(game.result) })
                            AssistChip(onClick = {}, label = { Text(game.source) })
                        }
                        Text(game.timeControl, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { onAnalyse(game) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Разобрать с тренером")
                        }
                    }
                }
            }
        }
    }
}
