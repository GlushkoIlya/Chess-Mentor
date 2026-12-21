package com.chessmentor.openings

import fr.axl_lvy.stockfish_multiplatform.Score
import fr.axl_lvy.stockfish_multiplatform.StockfishEngine
import fr.axl_lvy.stockfish_multiplatform.getStockfish

data class MoveDiagnosis(
    val index: Int,
    val san: String,
    val uci: String,
    val fenBefore: String,
    val fenAfter: String,
    val evalBefore: Int,
    val evalAfter: Int,
    val bestMove: String?,
    val bestMoveSan: String?,
    val swing: Int,
    val label: String,
    val explanation: String
)

object StockfishCoach {
    suspend fun bestMove(fen: String, elo: Int): String {
        val engine = getStockfish()
        engine.setOption("Threads", "2")
        engine.setOption("Hash", "64")
        if (elo < 1320) {
            engine.setOption("UCI_LimitStrength", "false")
            engine.setOption("Skill Level", "0")
        } else {
            engine.setOption("UCI_LimitStrength", "true")
            engine.setOption("UCI_Elo", elo.toString())
        }
        engine.setPosition(fen = fen)
        return engine.search(depth = 14).bestMove
    }

    suspend fun analyse(
        pgn: String,
        depth: Int = 12,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): List<MoveDiagnosis> {
        val replay = parsePgnReplay(pgn)
        require(replay.plies.isNotEmpty()) { replay.error ?: "В PGN не найдены ходы партии." }
        val positions = mutableListOf(ChessPosition.fromFen(replay.startFen))
        replay.plies.forEach { ply ->
            val before = positions.last()
            val move = before.moveFromSan(ply.san)
                ?: throw IllegalArgumentException("Не удалось разобрать ход ${ply.san}.")
            positions += before.play(move)
        }

        val engine: StockfishEngine = getStockfish()
        engine.setOption("Threads", "2")
        engine.setOption("Hash", "96")
        engine.setOption("UCI_LimitStrength", "false")
        val whiteScores = mutableListOf<Int>()
        val bestMoves = mutableListOf<String>()
        positions.forEachIndexed { index, position ->
            engine.setPosition(fen = position.fen())
            val result = engine.search(depth = depth)
            val rawScore = result.info.lastOrNull { it.score != null }?.score
            val sideScore = when (rawScore) {
                is Score.Cp -> rawScore.centipawns
                is Score.Mate -> if (rawScore.moves >= 0) 100_000 - rawScore.moves else -100_000 - rawScore.moves
                else -> 0
            }
            whiteScores += if (position.whiteToMove) sideScore else -sideScore
            bestMoves += result.bestMove
            onProgress(index + 1, positions.size)
        }

        return replay.plies.mapIndexed { index, ply ->
            val before = positions[index]
            val after = positions[index + 1]
            val beforeScore = whiteScores[index]
            val afterScore = whiteScores[index + 1]
            val best = bestMoves[index]
            val bestSan = before.allLegalMoves().firstOrNull { it.uci() == best }?.let { before.san(it) }
            // Engine scores are reported from the side-to-move perspective.
            // Compare the played continuation with the mover's perspective in both positions.
            val moverScoreBefore = if (before.whiteToMove) beforeScore else -beforeScore
            val moverScoreAfter = if (before.whiteToMove) -afterScore else afterScore
            val rawLoss = moverScoreBefore - moverScoreAfter
            val loss = if (best == ply.uci) 0 else rawLoss.coerceAtLeast(0)
            val label = when {
                loss >= 500 -> "Зевок"
                loss >= 250 -> "Грубая ошибка"
                loss >= 100 -> "Ошибка"
                loss >= 50 -> "Неточность"
                else -> "Хороший ход"
            }
            val side = if (before.whiteToMove) "Белые" else "Чёрные"
            val explanation = when {
                loss >= 250 -> "$side потеряли примерно ${formatPawns(loss)} пешки оценки. Сыграно ${ply.san}, сильнее было ${bestSan ?: best}. Это критический момент партии: проверь угрозы соперника, незащищённые фигуры и тактические удары."
                loss >= 100 -> "$side ухудшили позицию примерно на ${formatPawns(loss)}. Вместо ${ply.san} движок предпочёл ${bestSan ?: best}. Сравни варианты на доске и найди, какая угроза осталась без ответа."
                loss >= 50 -> "Небольшая неточность: ${bestSan ?: best} сохранял более точную оценку. Посмотри, какую фигуру можно было улучшить или какую угрозу создать."
                else -> "Поиск Stockfish не обнаружил значимой потери оценки на этом ходу."
            }
            MoveDiagnosis(index + 1, ply.san, ply.uci, before.fen(), after.fen(),
                beforeScore, afterScore, best, bestSan, loss, label, explanation)
        }
    }

    private fun formatPawns(centipawns: Int): String =
        String.format(java.util.Locale.US, "%.1f", centipawns / 100.0)
}
