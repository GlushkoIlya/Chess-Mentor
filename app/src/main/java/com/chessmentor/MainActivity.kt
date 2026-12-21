package com.chessmentor

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.chessmentor.data.AppDatabase
import com.chessmentor.data.GameEntity
import com.chessmentor.data.ReviewTaskEntity
import com.chessmentor.openings.CoachPlayScreen
import com.chessmentor.openings.AnalysisListScreen
import com.chessmentor.openings.GameReplayScreen
import com.chessmentor.sync.SyncScheduler
import com.chessmentor.update.AppUpdate
import com.chessmentor.update.UpdateManager
import com.chessmentor.update.NoPublishedReleaseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private val labels = listOf("Играть", "Партии", "Разбор", "Профиль")
private val symbols = listOf("♟", "▤", "⌕", "⚙")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SyncScheduler.schedule(this)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = androidx.compose.ui.graphics.Color(0xFF28634B),
                secondary = androidx.compose.ui.graphics.Color(0xFFB58863),
                background = androidx.compose.ui.graphics.Color(0xFFF6F5F0),
                surface = androidx.compose.ui.graphics.Color(0xFFFFFEFA)
            )) {
                val prefs = remember { getSharedPreferences("settings", MODE_PRIVATE) }
                val db = remember { AppDatabase.get(this) }
                val games by db.games().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
                val tasks by db.reviewTasks().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
                var tab by remember { mutableIntStateOf(0) }
                var openedGame by remember { mutableStateOf<GameEntity?>(null) }
                var analysisGame by remember { mutableStateOf<GameEntity?>(null) }
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("CHESS MENTOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(labels[tab], style = MaterialTheme.typography.headlineSmall)
                                }
                                Text("♞", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                    bottomBar = {
                        NavigationBar {
                            labels.forEachIndexed { i, label ->
                                NavigationBarItem(
                                    selected = tab == i, onClick = { tab = i },
                                    icon = { Text(symbols[i], style = MaterialTheme.typography.titleLarge) },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                ) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) {
                        when (tab) {
                            0 -> CoachPlayScreen(onSaveGame = { game ->
                                lifecycleScope.launch(Dispatchers.IO) { db.games().insertAll(listOf(game)) }
                            })
                            1 -> if (openedGame != null) {
                                GameReplayScreen(openedGame!!) { openedGame = null }
                            } else {
                                GamesScreen(games, tasks, onSync = { SyncScheduler.syncNow(this@MainActivity) },
                                    onOpen = { openedGame = it }, onReview = { game ->
                                        lifecycleScope.launch(Dispatchers.IO) {
                                            val now = System.currentTimeMillis()
                                            db.reviewTasks().insert(ReviewTaskEntity(gameId = game.id, dueAt = now, createdAt = now))
                                        }
                                    })
                            }
                            2 -> if (analysisGame != null) {
                                GameReplayScreen(analysisGame!!) { analysisGame = null }
                            } else {
                                AnalysisListScreen(games) { analysisGame = it }
                            }
                            else -> ProfileScreen(prefs, onSync = { SyncScheduler.syncNow(this@MainActivity) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GamesScreen(games: List<GameEntity>, tasks: List<ReviewTaskEntity>, onSync: () -> Unit, onOpen: (GameEntity) -> Unit, onReview: (GameEntity) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Твой шахматный дневник", style = MaterialTheme.typography.titleLarge)
                    Text("Партии из твоих аккаунтов — в одном месте. Возвращайся к ним и учись на своих решениях.")
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Metric(games.size.toString(), "партий")
                        Metric(tasks.size.toString(), "в повторении")
                    }
                    Button(onClick = onSync, modifier = Modifier.fillMaxWidth()) { Text("Синхронизировать") }
                }
            }
        }
        item { Text("Последние партии", style = MaterialTheme.typography.titleLarge) }
        if (games.isEmpty()) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Пока нет партий", style = MaterialTheme.typography.titleMedium)
                        Text("Добавь Chess.com или Lichess во вкладке «Профиль», затем запусти синхронизацию.")
                    }
                }
            }
        } else {
            items(games, key = { it.id }) { game ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(game.white + "  —  " + game.black, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(onClick = {}, label = { Text(game.result) })
                            AssistChip(onClick = {}, label = { Text(game.source) })
                        }
                        Text(game.timeControl, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { onOpen(game) }, modifier = Modifier.fillMaxWidth()) { Text("Открыть на доске") }
                        OutlinedButton(onClick = { onReview(game) }, enabled = tasks.none { it.gameId == game.id }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (tasks.any { it.gameId == game.id }) "Уже в повторении" else "Добавить в повторение")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(value: String, label: String) {
    Column {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ReviewScreen(tasks: List<ReviewTaskEntity>, games: List<GameEntity>, db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val gameMap = remember(games) { games.associateBy { it.id } }
    val due = tasks.filter { it.dueAt <= System.currentTimeMillis() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Тренировка памяти", style = MaterialTheme.typography.titleLarge)
                    Text("Возвращайся к своим партиям через интервалы — так планы и решения лучше закрепляются.")
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Metric(due.size.toString(), "на сегодня")
                        Metric((tasks.size - due.size).toString(), "позже")
                    }
                }
            }
        }
        if (due.isEmpty()) {
            item { ElevatedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp)) {
                Text("На сегодня всё!", style = MaterialTheme.typography.titleMedium)
                Text("Добавь новую партию или возвращайся завтра.")
            } } }
        } else {
            items(due, key = { it.gameId }) { task ->
                val game = gameMap[task.gameId]
                if (game != null) {
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(game.white + "  —  " + game.black, style = MaterialTheme.typography.titleMedium)
                            Text(game.source + " · " + game.result, style = MaterialTheme.typography.bodySmall)
                            Text("Повторений: ${task.repetitions} · Интервал: ${task.intervalDays} дн.")
                            Text("Вспомни ключевые решения партии, затем оцени, насколько легко это удалось.")
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                listOf("AGAIN" to "Снова", "HARD" to "Трудно", "GOOD" to "Хорошо", "EASY" to "Легко").forEach { (grade, title) ->
                                    TextButton(onClick = { scope.launch { db.reviewTasks().update(task.nextReview(grade)) } },
                                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 1.dp)) {
                                        Text(title, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(prefs: android.content.SharedPreferences, onSync: () -> Unit) {
    var chessCom by remember { mutableStateOf(prefs.getString("chesscom_username", "") ?: "") }
    var lichess by remember { mutableStateOf(prefs.getString("lichess_username", "") ?: "") }
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var message by remember { mutableStateOf("Проверяй новые версии Chess Mentor.") }
    var busy by remember { mutableStateOf(false) }
    var releaseMissing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Мои аккаунты", style = MaterialTheme.typography.titleLarge)
                    Text("Укажи ники, чтобы импортировать публичные партии.")
                    OutlinedTextField(chessCom, { chessCom = it }, label = { Text("Chess.com") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(lichess, { lichess = it }, label = { Text("Lichess") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        prefs.edit().putString("chesscom_username", chessCom.trim().removePrefix("@"))
                            .putString("lichess_username", lichess.trim().removePrefix("@")).apply()
                        onSync()
                    }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить и синхронизировать") }
                }
            }
        }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Обновление приложения", style = MaterialTheme.typography.titleLarge)
                    Text(message, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(enabled = !busy, onClick = {
                        scope.launch {
                            busy = true
                            message = "Проверяю GitHub Releases…"
                            try {
                                update = withContext(Dispatchers.IO) { UpdateManager.check(context) }
                                releaseMissing = false
                                message = update?.let { "Доступна версия ${it.version}." } ?: "Установлена последняя опубликованная версия."
                            } catch (e: NoPublishedReleaseException) {
                                update = null
                                releaseMissing = true
                                message = "GitHub доступен, но опубликованного APK-релиза пока нет. Это не ошибка сети: сборки Actions пока не опубликованы как Release."
                            } catch (e: Exception) {
                                releaseMissing = false
                                message = e.message ?: "Не удалось проверить обновления."
                            } finally { busy = false }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Проверяю…" else "Проверить обновления") }
                    if (releaseMissing) {
                        OutlinedButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/GlushkoIlya/Chess-Mentor/releases")))
                        }, modifier = Modifier.fillMaxWidth()) { Text("Открыть страницу релизов GitHub") }
                    }
                    if (update != null) {
                        Button(enabled = !busy, onClick = {
                            if (!context.packageManager.canRequestPackageInstalls()) {
                                context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                                message = "Разреши установку из этого источника, вернись и нажми «Установить»."
                            } else {
                                scope.launch {
                                    busy = true
                                    try {
                                        val apk = withContext(Dispatchers.IO) { UpdateManager.download(context, update!!) }
                                        UpdateManager.install(context, apk)
                                        message = "Подтверди установку в системном окне Android."
                                    } catch (e: Exception) {
                                        message = e.message ?: "Не удалось скачать APK."
                                    } finally { busy = false }
                                }
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Установить ${update!!.version}") }
                    }
                }
            }
        }
        item { Text("Chess Mentor · Бесплатный шахматный тренер", style = MaterialTheme.typography.bodySmall) }
    }
}

private fun ReviewTaskEntity.nextReview(grade: String): ReviewTaskEntity {
    val interval = when (grade) {
        "AGAIN" -> 1
        "HARD" -> if (intervalDays == 0) 1 else (intervalDays * 1.5).toInt().coerceAtLeast(1)
        "GOOD" -> when (repetitions) { 0 -> 1; 1 -> 3; else -> (intervalDays * 2.0).toInt().coerceAtLeast(2) }
        "EASY" -> if (intervalDays == 0) 4 else (intervalDays * 3.0).toInt().coerceAtLeast(4)
        else -> 1
    }
    return copy(
        dueAt = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(interval.toLong()),
        intervalDays = interval,
        repetitions = if (grade == "AGAIN") 0 else repetitions + 1,
        lastGrade = grade
    )
}
