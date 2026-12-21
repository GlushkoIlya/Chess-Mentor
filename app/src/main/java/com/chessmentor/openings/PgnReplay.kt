package com.chessmentor.openings

data class PgnPly(val san: String, val uci: String, val fen: String)
data class PgnReplayResult(val plies: List<PgnPly>, val error: String? = null)

fun parsePgnReplay(pgn: String): PgnReplayResult {
    val movetext = pgn
        .replace(Regex("(?m)^\\s*\\[.*?]\\s*$"), " ")
        .replace(Regex("\\{[^}]*}"), " ")
        .replace(Regex(";[^\\n]*"), " ")
        .replace(Regex("\\([^()]*\\)"), " ")
        .replace(Regex("\\$\\d+"), " ")
    val tokens = movetext.split(Regex("\\s+")).mapNotNull { raw ->
        var token = raw.trim()
        token = token.replace(Regex("^\\d+\\.{1,3}"), "")
        token = token.trim().trimEnd(',', ';')
        if (token.isBlank() || token in setOf("1-0", "0-1", "1/2-1/2", "*", "e.p.", "ep")) null else token
    }

    var position = ChessPosition.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
    val plies = mutableListOf<PgnPly>()
    for (token in tokens) {
        val move = position.moveFromSan(token)
        if (move == null) {
            return PgnReplayResult(plies, "Не удалось разобрать ход «$token». Партия показана до этой позиции.")
        }
        val san = position.san(move)
        position = position.play(move)
        plies += PgnPly(san, move.uci(), position.fen())
    }
    return PgnReplayResult(plies)
}
