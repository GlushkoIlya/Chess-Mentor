package com.chessmentor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import com.chessmentor.data.AppDatabase
import com.chessmentor.data.GameEntity
import com.chessmentor.sync.SyncScheduler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SyncScheduler.schedule(this)
        setContent {
            MaterialTheme {
                val prefs = remember { getSharedPreferences("settings", MODE_PRIVATE) }
                var lichess by remember { mutableStateOf(prefs.getString("lichess_username", "") ?: "") }
                val gamesFlow = remember { AppDatabase.get(this).games().observeAll() }
                val games by gamesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                Scaffold { padding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Chess Mentor", style = MaterialTheme.typography.headlineLarge)
                        Text("Твои партии. Твои ошибки. Твой прогресс.")
                        ElevatedCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Источники партий", style = MaterialTheme.typography.titleMedium)
                                Text("Chess.com: ilgluss")
                                OutlinedTextField(
                                    value = lichess,
                                    onValueChange = { lichess = it },
                                    label = { Text("Ник на Lichess") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(onClick = {
                                    prefs.edit().putString("lichess_username", lichess.trim()).apply()
                                    SyncScheduler.syncNow(this@MainActivity)
                                }) { Text("Сохранить и синхронизировать") }
                            }
                        }
                        Text("Загружено партий: ${games.size}", style = MaterialTheme.typography.titleMedium)
                        if (games.isEmpty()) {
                            Text("Нажми синхронизацию, чтобы импортировать публичные партии.")
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(games, key = { it.id }) { game -> GameCard(game) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameCard(game: GameEntity) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${game.white} — ${game.black}", style = MaterialTheme.typography.titleMedium)
            Text("${game.source} · ${game.result} · ${game.timeControl}")
            Text(game.pgn.take(180).replace("\n", " "), style = MaterialTheme.typography.bodySmall, maxLines = 2)
        }
    }
}
