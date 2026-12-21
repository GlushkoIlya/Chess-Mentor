package com.chessmentor.openings

private const val STANDARD_START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

data class PgnPly(val san: String, val uci: String, val fen: String)
data class PgnReplayResult(
    val plies: List<PgnPly>,
    val error: String? = null,
    val startFen: String = STANDARD_START_FEN
)

fun parsePgnReplay(pgn: String): PgnReplayResult {
    val fenTag = Regex("""(?m)^\s*\[FEN\s+"([^"]+)"\]\s*$""")
        .find(pgn)?.groupValues?.getOrNull(1)
    val startFen = fenTag?.takeIf { it.isNotBlank() } ?: STANDARD_START_FEN
    val setupTag = Regex("""(?m)^\s*\[SetUp\s+"([^"]+)"\]\s*$""")
        .find(pgn)?.groupValues?.getOrNull(1)
    if (setupTag == "1" && fenTag.isNullOrBlank()) {
        return PgnReplayResult(emptyList(), "В PGN указан SetUp=1, но отсутствует тег FEN.", STANDARD_START_FEN)
    }

    val withoutHeaders = pgn.replace(Regex("""(?m)^\s*\[.*?]\s*$"""), " ")
    val withoutComments = withoutHeaders
        .replace(Regex("""\{[\s\S]*?}"""), " ")
        .replace(Regex("""(?m);[^\n]*"""), " ")
        .replace(Regex("""\$\d+"""), " ")

    // Remove nested PGN variations without accidentally leaving their inner moves.
    val movetext = buildString {
        var variationDepth = 0
        for (char in withoutComments) {
            when (char) {
                '(' -> variationDepth++
                ')' -> if (variationDepth > 0) variationDepth--
                else -> if (variationDepth == 0) append(char)
            }
        }
    }

    val tokens = movetext.split(Regex("""\s+""")).mapNotNull { raw ->
        var token = raw.trim()
        token = token.replace(Regex("""^\d+\.{1,3}"""), "")
        token = token.trim().trimEnd(',', ';')
        token = token.trimEnd('+', '#', '!', '?')
        token = token.replace("0-0-0", "O-O-O").replace("0-0", "O-O")
        if (token.isBlank() || token in setOf("1-0", "0-1", "1/2-1/2", "*", "e.p.", "ep")) null else token
    }

    val position = try {
        ChessPosition.fromFen(startFen)
    } catch (e: Exception) {
        return PgnReplayResult(emptyList(), "Некорректная стартовая позиция FEN: ${e.message}", STANDARD_START_FEN)
    }
    var current = position
    val plies = mutableListOf<PgnPly>()
    for (token in tokens) {
        val move = current.moveFromSan(token)
        if (move == null) {
            return PgnReplayResult(plies, "Не удалось разобрать ход «$token». Партия показана до этой позиции.", startFen)
        }
        val san = current.san(move)
        current = current.play(move)
        plies += PgnPly(san, move.uci(), current.fen())
    }
    return PgnReplayResult(plies, startFen = startFen)
}
