package com.chessmentor

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import com.chessmentor.data.AppDatabase
import com.chessmentor.data.GameEntity
import com.chessmentor.data.ReviewTaskEntity
import com.chessmentor.openings.OpeningTrainingScreen
import com.chessmentor.sync.SyncScheduler
import com.chessmentor.update.AppUpdate
import com.chessmentor.update.UpdateManager
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SyncScheduler.schedule(this)
        setContent {
            MaterialTheme {
                val prefs = remember { getSharedPreferences("settings", MODE_PRIVATE) }
                var chessCom by remember { mutableStateOf(prefs.getString("chesscom_username", "") ?: "") }
                var lichess by remember { mutableStateOf(prefs.getString("lichess_username", "") ?: "") }
                var selectedTab by remember { mutableIntStateOf(0) }
                var updateMessage by remember { mutableStateOf("Проверяй новые версии Chess Mentor.") }
                var availableUpdate by remember { mutableStateOf<AppUpdate?>(null) }
                var updateBusy by remember { mutableStateOf(false) }
                val database = remember { AppDatabase.get(this) }
                val games by database.games().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
                val tasks by database.reviewTasks().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
                val scope = rememberCoroutineScope()
                val gameById = remember(games) { games.associateBy { it.id } }
                val dueTasks = tasks.filter { it.dueAt <= System.currentTimeMillis() }

                Scaffold { padding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Chess Mentor", style = MaterialTheme.typography.headlineLarge)
                        Text("Твои партии. Твои ошибки. Твой прогресс.")
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Обновление приложения", style = MaterialTheme.typography.titleMedium)
                                Text(updateMessage, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        enabled = !updateBusy,
                                        onClick = {
                                            scope.launch {
                                                updateBusy = true
                                                updateMessage = "Проверяю GitHub Releases…"
                                                try {
                                                    availableUpdate = UpdateManager.check(this@MainActivity)
                                                    updateMessage = availableUpdate?.let { "Доступна версия ${it.version}." }
                                                        ?: "Установлена последняя версия."
                                                } catch (e: Exception) {
                                                    updateMessage = e.message ?: "Не удалось проверить обновления."
                                                } finally {
                                                    updateBusy = false
                                                }
                                            }
                                        }
                                    ) { Text(if (updateBusy) "Подожди…" else "Проверить") }
                                    if (availableUpdate != null) {
                                        Button(
                                            enabled = !updateBusy,
                                            onClick = {
                                                if (!packageManager.canRequestPackageInstalls()) {
                                                    val intent = Intent(
                                                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                        Uri.parse("package:$packageName")
                                                    )
                                                    startActivity(intent)
                                                    updateMessage = "Разреши установку из этого источника, вернись в приложение и нажми «Установить»."
                                                } else {
                                                    scope.launch {
                                                        updateBusy = true
                                                        updateMessage = "Скачиваю обновление…"
                                                        try {
                                                            val uri = UpdateManager.download(this@MainActivity, availableUpdate!!)
                                                            UpdateManager.install(this@MainActivity, uri)
                                                            updateMessage = "APK загружен. Подтверди установку в окне Android."
                                                        } catch (e: Exception) {
                                                            updateMessage = e.message ?: "Не удалось установить обновление."
                                                        } finally {
                                                            updateBusy = false
                                                        }
                                                    }
                                                }
                                            }
                                        ) { Text("Установить") }
                                    }
                                }
                            }
                        }
                        ElevatedCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Источники партий", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(
                                    value = chessCom,
                                    onValueChange = { chessCom = it },
                                    label = { Text("Ник на Chess.com") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = lichess,
                                    onValueChange = { lichess = it },
                                    label = { Text("Ник на Lichess") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        prefs.edit()
                                            .putString("chesscom_username", chessCom.trim().removePrefix("@"))
                                            .putString("lichess_username", lichess.trim().removePrefix("@"))
                                            .apply()
                                        SyncScheduler.syncNow(this@MainActivity)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Сохранить и синхронизировать") }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                label = { Text("Партии (${games.size})") }
                            )
                            FilterChip(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                label = { Text("Повторение (${dueTasks.size})") }
                            )
                            FilterChip(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                label = { Text("Дебюты") }
                            )
                        }
                        if (selectedTab == 0) {
                            Text("Добавляй завершённые партии в очередь повторения и возвращайся к ним по расписанию.")
                            if (games.isEmpty()) {
                                Text("Пока нет партий. Нажми синхронизацию, чтобы импортировать публичные партии.")
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(games, key = { it.id }) { game ->
                                        GameCard(
                                            game = game,
                                            isQueued = tasks.any { it.gameId == game.id },
                                            onReview = {
                                                scope.launch {
                                                    val now = System.currentTimeMillis()
                                                    database.reviewTasks().insert(
                                                        ReviewTaskEntity(gameId = game.id, dueAt = now, createdAt = now)
                                                    )
                                                    selectedTab = 1
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        } else if (selectedTab == 1) {
                            Text("Повторяй партии без интернета. После просмотра оцени, насколько легко было вспомнить ключевые моменты.")
                            if (dueTasks.isEmpty()) {
                                ElevatedCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text("На сегодня всё!", style = MaterialTheme.typography.titleMedium)
                                        Text("Новые партии можно добавить в очередь на вкладке «Партии».")
                                        Text("Следующие повторения: ${tasks.size - dueTasks.size}")
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(dueTasks, key = { it.gameId }) { task ->
                                        val game = gameById[task.gameId]
                                        if (game != null) {
                                            ReviewCard(task = task, game = game) { grade ->
                                                scope.launch { database.reviewTasks().update(task.nextReview(grade)) }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            OpeningTrainingScreen(prefs)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameCard(game: GameEntity, isQueued: Boolean, onReview: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${game.white} — ${game.black}", style = MaterialTheme.typography.titleMedium)
            Text("${game.source} · ${game.result} · ${game.timeControl}")
            Text(game.pgn.take(180).replace("\\n", " "), style = MaterialTheme.typography.bodySmall, maxLines = 2)
            OutlinedButton(onClick = onReview, enabled = !isQueued) {
                Text(if (isQueued) "Уже в повторении" else "Добавить в повторение")
            }
        }
    }
}

@Composable
private fun ReviewCard(task: ReviewTaskEntity, game: GameEntity, onGrade: (String) -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${game.white} — ${game.black}", style = MaterialTheme.typography.titleMedium)
            Text("${game.source} · ${game.result}")
            Text("Повторений: ${task.repetitions} · Интервал: ${task.intervalDays} дн.", style = MaterialTheme.typography.bodySmall)
            Text("Вспомни критические моменты партии, затем открой её PGN и проверь свои решения.")
            Text(game.pgn.take(700).replace("\\n", " "), style = MaterialTheme.typography.bodySmall, maxLines = 5)
            Text("Насколько легко было вспомнить?")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("AGAIN" to "Снова", "HARD" to "Трудно", "GOOD" to "Хорошо", "EASY" to "Легко")
                    .forEach { (grade, label) ->
                        TextButton(onClick = { onGrade(grade) }, contentPadding = PaddingValues(horizontal = 5.dp)) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
            }
        }
    }
}

private fun ReviewTaskEntity.nextReview(grade: String): ReviewTaskEntity {
    val nextInterval = when (grade) {
        "AGAIN" -> 1
        "HARD" -> if (intervalDays == 0) 1 else (intervalDays * 1.5).toInt().coerceAtLeast(1)
        "GOOD" -> when (repetitions) {
            0 -> 1
            1 -> 3
            else -> (intervalDays * 2.0).toInt().coerceAtLeast(2)
        }
        "EASY" -> if (intervalDays == 0) 4 else (intervalDays * 3.0).toInt().coerceAtLeast(4)
        else -> 1
    }
    val nextRepetitions = if (grade == "AGAIN") 0 else repetitions + 1
    return copy(
        dueAt = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(nextInterval.toLong()),
        intervalDays = nextInterval,
        repetitions = nextRepetitions,
        lastGrade = grade
    )
}
