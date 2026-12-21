package com.chessmentor.openings

import kotlin.math.abs

data class EngineChoice(val move: ChessMove, val score: Int, val nodes: Long)
data class MoveDiagnosis(
    val index: Int, val san: String, val fenBefore: String, val fenAfter: String,
    val evalBefore: Int, val evalAfter: Int, val bestMove: String?, val swing: Int,
    val label: String, val explanation: String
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
        fun search(pos: ChessPosition, remaining: Int, alphaIn: Int, beta: Int, ply: Int): Int {
            nodes++
            val moves = pos.allLegalMoves()
            if (moves.isEmpty()) {
                val king = pos.board.indexOf(if (pos.whiteToMove) 'K' else 'k')
                return if (king >= 0) -MATE + ply else 0
            }
            if (remaining <= 0) {
                val whiteScore = evaluate(pos)
                return if (pos.whiteToMove) whiteScore else -whiteScore
            }
            var alpha = alphaIn
            val ordered = moves.sortedByDescending { move ->
                pos.pieceAt(move.to)?.let { values[it.lowercaseChar()] } ?: 0
            }
            for (move in ordered) {
                val score = -search(pos.play(move), remaining - 1, -beta, -alpha, ply + 1)
                if (score > alpha) alpha = score
                if (alpha >= beta) break
            }
            return alpha
        }

        val moves = position.allLegalMoves()
        if (moves.isEmpty()) return null
        var best: ChessMove? = null
        var bestScore = Int.MIN_VALUE
        val ordered = moves.sortedByDescending { move ->
            position.pieceAt(move.to)?.let { values[it.lowercaseChar()] } ?: 0
        }
        for (move in ordered) {
            val score = -search(position.play(move), depth - 1, -MATE, MATE, 1)
            if (score > bestScore) { bestScore = score; best = move }
        }
        return best?.let { EngineChoice(it, bestScore, nodes) }
    }

    fun analyse(pgn: String): List<MoveDiagnosis> {
        val replay = parsePgnReplay(pgn)
        var before = ChessPosition.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
        val out = mutableListOf<MoveDiagnosis>()
        replay.plies.forEachIndexed { i, ply ->
            val move = before.moveFromSan(ply.san) ?: return@forEachIndexed
            val beforeEval = evaluate(before)
            val best = bestMove(before, 2)
            val after = before.play(move)
            val afterEval = evaluate(after)
            val playedScore = if (before.whiteToMove) afterEval else -afterEval
            val loss = if (best?.move?.uci() == move.uci()) 0 else maxOf(0, (best?.score ?: playedScore) - playedScore)
            val label = when {
                loss >= 500 -> "Зевок"
                loss >= 250 -> "Серьёзная ошибка"
                loss >= 100 -> "Неточность"
                loss >= 45 -> "Неточный ход"
                else -> "Хороший ход"
            }
            val explanation = when {
                loss >= 250 -> "На этом ходу оценка резко ухудшилась. Лучший кандидат — ${best?.move?.uci()}. Проверь, не оставил ли ты фигуру под боем и не пропустил ли тактическую угрозу."
                loss >= 100 -> "Ты упустил часть преимущества. Сравни сыгранный ход с ${best?.move?.uci()}; сначала проверь шахи, взятия и прямые угрозы соперника."
                loss >= 45 -> "Была более точная возможность: ${best?.move?.uci()}. Попробуй найти её на доске и сравнить планы."
                else -> "Существенной потери оценки на этом ходу не обнаружено."
            }
            out += MoveDiagnosis(i + 1, ply.san, before.fen(), after.fen(), beforeEval, afterEval,
                best?.move?.uci(), loss, label, explanation)
            before = after
        }
        return out
    }
}
