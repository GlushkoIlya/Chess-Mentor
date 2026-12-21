package com.chessmentor.openings

import kotlin.math.abs

data class EngineChoice(val move: ChessMove, val score: Int, val nodes: Long)
data class MoveDiagnosis(
    val index: Int,
    val san: String,
    val fenBefore: String,
    val fenAfter: String,
    val evalBefore: Int,
    val evalAfter: Int,
    val bestMove: String?,
    val swing: Int,
    val label: String,
    val explanation: String
)

object CoachEngine {
    private const val MATE = 100_000
    private val values = mapOf('p' to 100, 'n' to 320, 'b' to 335, 'r' to 500, 'q' to 900, 'k' to 0)

    fun evaluate(position: ChessPosition): Int {
        var score = 0
        for (sq in 0..63) {
            val p = position.pieceAt(sq) ?: continue
            val file = sq % 8
            val rank = sq / 8
            val relativeRank = if (p.isUpperCase()) rank else 7 - rank
            val center = 7 - (abs(file * 2 - 7) + abs(rank * 2 - 7)) / 2
            val kind = p.lowercaseChar()
            var value = values[kind] ?: 0
            value += when (kind) {
                'p' -> relativeRank * 7 + center * 2
                'n' -> center * 9
                'b' -> center * 4
                'q' -> center * 2
                'k' -> if (relativeRank < 2) 8 else -center * 5
                else -> 0
            }
            score += if (p.isUpperCase()) value else -value
        }
        return score
    }

    fun bestMove(position: ChessPosition, depth: Int): EngineChoice? {
        var nodes = 0L
        val moves = position.allLegalMoves()
        if (moves.isEmpty()) return null
        var best: ChessMove? = null
        var bestScore = Int.MIN_VALUE
        val ordered = moves.sortedByDescending { move ->
            val target = position.pieceAt(move.to)
            (target?.let { (values[it.lowercaseChar()] ?: 0) } ?: 0) * 10 -
                (position.pieceAt(move.from)?.let { values[it.lowercaseChar()] } ?: 0)
        }
        for (move in ordered) {
            val next = position.play(move)
            val score = -search(next, depth - 1, -MATE, MATE, 1, ::incrementNodes)
            nodes = searchNodes
            if (score > bestScore) { bestScore = score; best = move }
        }
        return best?.let { EngineChoice(it, bestScore, nodes) }
    }

    private var searchNodes: Long = 0
    private fun incrementNodes() { searchNodes++ }

    private fun search(
        position: ChessPosition, depth: Int, alphaStart: Int, beta: Int, ply: Int,
        count: () -> Unit
    ): Int {
        count()
        val moves = position.allLegalMoves()
        if (moves.isEmpty()) {
            val king = position.board.indexOf(if (position.whiteToMove) 'K' else 'k')
            return if (king >= 0) -MATE + ply else 0
        }
        if (depth <= 0) {
            val whiteScore = evaluate(position)
            return if (position.whiteToMove) whiteScore else -whiteScore
        }
        var alpha = alphaStart
        val ordered = moves.sortedByDescending { move ->
            val captured = position.pieceAt(move.to)?.let { values[it.lowercaseChar()] } ?: 0
            captured
        }
        for (move in ordered) {
            val score = -search(position.play(move), depth - 1, -beta, -alpha, ply + 1, count)
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return alpha
    }

    fun analyse(pgn: String): List<MoveDiagnosis> {
        val replay = parsePgnReplay(pgn)
        val startFen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        var before = ChessPosition.fromFen(startFen)
        val out = mutableListOf<MoveDiagnosis>()
        replay.plies.forEachIndexed { i, ply ->
            val move = before.moveFromSan(ply.san) ?: return@forEachIndexed
            val beforeEval = evaluate(before)
            val best = bestMove(before, 2)
            val after = before.play(move)
            val afterEval = evaluate(after)
            val moverDelta = if (before.whiteToMove) afterEval - beforeEval else beforeEval - afterEval
            val bestUci = best?.move?.uci()
            val loss = when {
                bestUci == move.uci() -> 0
                moverDelta <= -300 -> -moverDelta
                else -> maxOf(0, (best?.score ?: 0) - (if (before.whiteToMove) afterEval else -afterEval))
            }
            val label = when {
                loss >= 500 -> "Зевок"
                loss >= 250 -> "Серьёзная ошибка"
                loss >= 100 -> "Неточность"
                loss >= 45 -> "Неточный ход"
                else -> "Хороший ход"
            }
            val explanation = when {
                loss >= 250 -> "Здесь ты существенно ухудшил позицию. Сравни сыгранный ход с вариантом $bestUci: проверь безопасность фигур, угрозы соперника и тактические удары."
                loss >= 100 -> "Этот ход упустил часть преимущества. Лучший кандидат был $bestUci. Перед ходом стоило проверить шахи, взятия и прямые угрозы."
                loss >= 45 -> "Небольшая неточность: $bestUci сохранял более комфортную позицию. Ищи активное развитие и улучшение худшей фигуры."
                else -> "Критической потери оценки на этом ходу нет. Продолжай искать угрозы соперника и улучшать расположение фигур."
            }
            out += MoveDiagnosis(i + 1, ply.san, before.fen(), after.fen(), beforeEval, afterEval,
                bestUci, loss, label, explanation)
            before = after
        }
        return out
    }
}
