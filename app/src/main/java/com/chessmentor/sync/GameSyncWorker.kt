package com.chessmentor.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.chessmentor.data.AppDatabase
import com.chessmentor.data.GameEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GameSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()

    override suspend fun doWork() = withContext(Dispatchers.IO) {
        try {
            val prefs = applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
            val chessComUser = prefs.getString("chesscom_username", "")?.trim()?.removePrefix("@").orEmpty()
            val lichessUser = prefs.getString("lichess_username", "")?.trim()?.removePrefix("@").orEmpty()
            val games = mutableListOf<GameEntity>()
            if (chessComUser.isNotBlank()) games += chessComGames(chessComUser)
            if (lichessUser.isNotBlank()) games += lichessGames(lichessUser)
            AppDatabase.get(applicationContext).games().insertAll(games)
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < 4) Result.retry() else Result.failure()
        }
    }

    private fun get(url: String, accept: String = "application/json"): String {
        val request = Request.Builder().url(url)
            .header("User-Agent", "ChessMentorAndroid/0.1")
            .header("Accept", accept).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body?.string().orEmpty()
        }
    }

    private fun chessComGames(username: String): List<GameEntity> {
        val archiveList = JSONObject(get("https://api.chess.com/pub/player/$username/games/archives"))
            .optJSONArray("archives") ?: return emptyList()
        val result = mutableListOf<GameEntity>()
        for (i in 0 until archiveList.length()) {
            val archiveUrl = archiveList.getString(i)
            val games = JSONObject(get(archiveUrl)).optJSONArray("games") ?: continue
            for (j in 0 until games.length()) {
                val game = games.getJSONObject(j)
                val pgn = game.optString("pgn")
                if (pgn.isBlank()) continue
                result += GameEntity(
                    id = "chesscom:" + game.optString("url", "$archiveUrl#$j"),
                    source = "Chess.com",
                    playedAt = game.optLong("end_time") * 1000L,
                    white = tag(pgn, "White"),
                    black = tag(pgn, "Black"),
                    result = tag(pgn, "Result"),
                    timeControl = game.optString("time_control"),
                    pgn = pgn
                )
            }
        }
        return result
    }

    private fun lichessGames(username: String): List<GameEntity> {
        val raw = get("https://lichess.org/api/games/user/$username?max=300", "application/x-chess-pgn")
        val chunks = Regex("(?m)(?=^\\[Event )").split(raw).filter { it.contains("[Event ") }
        return chunks.mapIndexed { index, pgn ->
            GameEntity(
                id = "lichess:" + tag(pgn, "Site").ifBlank { "$username-$index" },
                source = "Lichess",
                playedAt = parseDate(tag(pgn, "UTCDate"), tag(pgn, "UTCTime")),
                white = tag(pgn, "White"),
                black = tag(pgn, "Black"),
                result = tag(pgn, "Result"),
                timeControl = tag(pgn, "TimeControl"),
                pgn = pgn.trim()
            )
        }
    }

    private fun tag(pgn: String, name: String): String =
        Regex("""(?m)^\[$name\s+"([^"]*)"\]""").find(pgn)?.groupValues?.getOrNull(1).orEmpty()

    private fun parseDate(date: String, time: String): Long = try {
        val d = date.replace(".", "-")
        val t = time.ifBlank { "00:00:00" }
        java.time.LocalDateTime.parse("${d}T$t").toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
    } catch (_: Exception) { 0L }
}
