package com.chessmentor.openings

data class ChessMove(val from: Int, val to: Int, val promotion: Char? = null, val enPassant: Boolean = false, val castle: Boolean = false) {
    fun uci(): String = squareName(from) + squareName(to) + (promotion?.lowercaseChar()?.toString() ?: "")
}

class ChessPosition private constructor(
    val board: Array<Char?>,
    val whiteToMove: Boolean,
    val castling: String,
    val enPassant: Int?,
    val halfmove: Int,
    val fullmove: Int
) {
    companion object {
        private val knightSteps = listOf(1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2)
        private val diagonal = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
        private val straight = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

        fun fromFen(fen: String): ChessPosition {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 4) { "Некорректная позиция FEN" }
            val board = arrayOfNulls<Char>(64)
            val rows = parts[0].split("/")
            require(rows.size == 8) { "В FEN должно быть 8 горизонталей" }
            rows.forEachIndexed { row, text ->
                var file = 0
                text.forEach { c ->
                    if (c.isDigit()) file += c.digitToInt()
                    else {
                        require(file in 0..7 && c in "KQRBNPkqrbnp") { "Некорректная фигура в FEN" }
                        board[(7 - row) * 8 + file] = c
                        file++
                    }
                }
                require(file == 8) { "Некорректная ширина позиции FEN" }
            }
            val ep = parts[3].takeIf { it != "-" }?.let(::parseSquare)
            return ChessPosition(board, parts[1] == "w", parts[2], ep,
                parts.getOrNull(4)?.toIntOrNull() ?: 0, parts.getOrNull(5)?.toIntOrNull() ?: 1)
        }
    }

    fun legalMoves(from: Int? = null): List<ChessMove> =
        pseudoMoves(from).filter { move ->
            val next = applyUnchecked(move)
            val king = next.board.indexOf(if (whiteToMove) 'K' else 'k')
            king >= 0 && !next.isAttacked(king, byWhite = !whiteToMove)
        }

    fun pieceAt(square: Int): Char? = board.getOrNull(square)

    fun isInCheck(): Boolean {
        val king = board.indexOf(if (whiteToMove) 'K' else 'k')
        return king >= 0 && isAttacked(king, byWhite = !whiteToMove)
    }

    fun play(move: ChessMove): ChessPosition {
        require(move in legalMoves(move.from)) { "Недопустимый ход" }
        return applyUnchecked(move)
    }

    fun fen(): String {
        val placement = (7 downTo 0).joinToString("/") { rank ->
            var empty = 0
            buildString {
                for (file in 0..7) {
                    val piece = board[rank * 8 + file]
                    if (piece == null) empty++ else {
                        if (empty > 0) { append(empty); empty = 0 }
                        append(piece)
                    }
                }
                if (empty > 0) append(empty)
            }
        }
        return "$placement ${if (whiteToMove) "w" else "b"} ${castling.ifEmpty { "-" }} ${enPassant?.let(::squareName) ?: "-"} $halfmove $fullmove"
    }

    fun allLegalMoves(): List<ChessMove> = legalMoves()

    fun san(move: ChessMove): String {
        require(move in legalMoves(move.from)) { "Недопустимый ход" }
        val piece = board[move.from] ?: error("Нет фигуры на исходной клетке")
        if (move.castle) return if (move.to > move.from) "O-O" else "O-O-O"
        val capture = board[move.to] != null || move.enPassant
        val alternatives = legalMoves().filter {
            it.from != move.from && it.to == move.to &&
                board[it.from]?.lowercaseChar() == piece.lowercaseChar()
        }
        val text = buildString {
            if (piece.lowercaseChar() != 'p') {
                append(piece.uppercaseChar())
                if (alternatives.isNotEmpty()) {
                    val sameFile = alternatives.any { it.from % 8 == move.from % 8 }
                    val sameRank = alternatives.any { it.from / 8 == move.from / 8 }
                    when {
                        !sameFile -> append('a' + move.from % 8)
                        !sameRank -> append('1' + move.from / 8)
                        else -> { append('a' + move.from % 8); append('1' + move.from / 8) }
                    }
                }
            } else if (capture) append('a' + move.from % 8)
            if (capture) append('x')
            append(squareName(move.to))
            move.promotion?.let { append('=').append(it.uppercaseChar()) }
        }
        val next = applyUnchecked(move)
        val enemyKing = next.board.indexOf(if (whiteToMove) 'k' else 'K')
        if (enemyKing >= 0 && next.isAttacked(enemyKing, byWhite = whiteToMove)) {
            return text + if (next.legalMoves().isEmpty()) "#" else "+"
        }
        return text
    }

    fun moveFromSan(token: String): ChessMove? {
        val normalized = token.trim().replace('0', 'O').replace(Regex("[!?]+$"), "")
            .removeSuffix("e.p.").trim()
        val target = normalized.removeSuffix("+").removeSuffix("#")
        return legalMoves().firstOrNull { candidate ->
            san(candidate).removeSuffix("+").removeSuffix("#") == target
        }
    }

    private fun pseudoMoves(from: Int? = null): List<ChessMove> {
        val result = mutableListOf<ChessMove>()
        val indices = if (from == null) 0..63 else from..from
        for (i in indices) {
            val p = board[i] ?: continue
            if (p.isUpperCase() != whiteToMove) continue
            val file = i % 8
            val rank = i / 8
            when (p.lowercaseChar()) {
                'p' -> {
                    val dir = if (whiteToMove) 1 else -1
                    val start = if (whiteToMove) 1 else 6
                    val one = i + dir * 8
                    if (one in 0..63 && board[one] == null) {
                        addPawnMove(result, i, one)
                        val two = i + dir * 16
                        if (rank == start && board[two] == null) result += ChessMove(i, two)
                    }
                    for (df in listOf(-1, 1)) {
                        val nf = file + df
                        val to = i + dir * 8 + df
                        if (nf !in 0..7 || to !in 0..63) continue
                        val target = board[to]
                        if (target != null && target.isUpperCase() != whiteToMove && target.lowercaseChar() != 'k') addPawnMove(result, i, to)
                        else if (to == enPassant) result += ChessMove(i, to, enPassant = true)
                    }
                }
                'n' -> for ((df, dr) in knightSteps) addStep(result, i, file + df, rank + dr)
                'k' -> {
                    for (df in -1..1) for (dr in -1..1) if (df != 0 || dr != 0) addStep(result, i, file + df, rank + dr)
                    addCastles(result, i)
                }
                'b' -> addRays(result, i, diagonal)
                'r' -> addRays(result, i, straight)
                'q' -> addRays(result, i, diagonal + straight)
            }
        }
        return result
    }

    private fun addPawnMove(out: MutableList<ChessMove>, from: Int, to: Int) {
        val lastRank = if (whiteToMove) 7 else 0
        if (to / 8 == lastRank) {
            val promotions = if (whiteToMove) listOf('Q', 'R', 'B', 'N') else listOf('q', 'r', 'b', 'n')
            promotions.forEach { out += ChessMove(from, to, it) }
        } else out += ChessMove(from, to)
    }

    private fun addStep(out: MutableList<ChessMove>, from: Int, file: Int, rank: Int) {
        if (file !in 0..7 || rank !in 0..7) return
        val to = rank * 8 + file
        val target = board[to]
        if (target == null || (target.isUpperCase() != whiteToMove && target.lowercaseChar() != 'k')) out += ChessMove(from, to)
    }

    private fun addRays(out: MutableList<ChessMove>, from: Int, directions: List<Pair<Int, Int>>) {
        val f = from % 8
        val r = from / 8
        directions.forEach { (df, dr) ->
            var nf = f + df
            var nr = r + dr
            while (nf in 0..7 && nr in 0..7) {
                val to = nr * 8 + nf
                val target = board[to]
                if (target == null) out += ChessMove(from, to)
                else {
                    if (target.isUpperCase() != whiteToMove && target.lowercaseChar() != 'k') out += ChessMove(from, to)
                    break
                }
                nf += df; nr += dr
            }
        }
    }

    private fun addCastles(out: MutableList<ChessMove>, from: Int) {
        val home = if (whiteToMove) 4 else 60
        if (from != home || isAttacked(home, !whiteToMove)) return
        val kingSide = if (whiteToMove) "K" else "k"
        val queenSide = if (whiteToMove) "Q" else "q"
        val rook = if (whiteToMove) 'R' else 'r'
        if (kingSide in castling && board[home + 1] == null && board[home + 2] == null &&
            board[home + 3] == rook && !isAttacked(home + 1, !whiteToMove) && !isAttacked(home + 2, !whiteToMove)) {
            out += ChessMove(home, home + 2, castle = true)
        }
        if (queenSide in castling && board[home - 1] == null && board[home - 2] == null && board[home - 3] == null &&
            board[home - 4] == rook && !isAttacked(home - 1, !whiteToMove) && !isAttacked(home - 2, !whiteToMove)) {
            out += ChessMove(home, home - 2, castle = true)
        }
    }

    private fun isAttacked(square: Int, byWhite: Boolean): Boolean {
        val f = square % 8; val r = square / 8
        val pawnRank = r + if (byWhite) -1 else 1
        for (df in listOf(-1, 1)) {
            val pf = f + df
            if (pf in 0..7 && pawnRank in 0..7 && board[pawnRank * 8 + pf] == (if (byWhite) 'P' else 'p')) return true
        }
        for ((df, dr) in knightSteps) {
            val nf = f + df; val nr = r + dr
            if (nf in 0..7 && nr in 0..7 && board[nr * 8 + nf] == (if (byWhite) 'N' else 'n')) return true
        }
        for (df in -1..1) for (dr in -1..1) {
            if (df == 0 && dr == 0) continue
            val nf = f + df; val nr = r + dr
            if (nf in 0..7 && nr in 0..7 && board[nr * 8 + nf] == (if (byWhite) 'K' else 'k')) return true
        }
        for ((df, dr) in diagonal + straight) {
            var nf = f + df; var nr = r + dr; var distance = 1
            while (nf in 0..7 && nr in 0..7) {
                val p = board[nr * 8 + nf]
                if (p != null) {
                    if (p.isUpperCase() == byWhite) {
                        val kind = p.lowercaseChar()
                        if (kind == 'q' || (distance == 1 && kind == 'k') ||
                            (df == 0 || dr == 0) && kind == 'r' ||
                            (df != 0 && dr != 0) && kind == 'b') return true
                    }
                    break
                }
                nf += df; nr += dr; distance++
            }
        }
        return false
    }

    private fun applyUnchecked(move: ChessMove): ChessPosition {
        val next = board.copyOf()
        val piece = next[move.from] ?: return this
        val target = next[move.to]
        next[move.from] = null
        if (move.enPassant) next[move.to + if (whiteToMove) -8 else 8] = null
        next[move.to] = move.promotion ?: piece
        if (move.castle) {
            val rookFrom = if (move.to > move.from) move.from + 3 else move.from - 4
            val rookTo = if (move.to > move.from) move.from + 1 else move.from - 1
            next[rookTo] = next[rookFrom]; next[rookFrom] = null
        }
        var rights = castling
        if (piece == 'K') rights = rights.replace("K", "").replace("Q", "")
        if (piece == 'k') rights = rights.replace("k", "").replace("q", "")
        mapOf(0 to "Q", 7 to "K", 56 to "q", 63 to "k").forEach { (sq, right) ->
            if (move.from == sq || (move.to == sq && target != null)) rights = rights.replace(right, "")
        }
        val ep = if (piece.lowercaseChar() == 'p' && kotlin.math.abs(move.to - move.from) == 16) (move.from + move.to) / 2 else null
        val half = if (piece.lowercaseChar() == 'p' || target != null || move.enPassant) 0 else halfmove + 1
        return ChessPosition(next, !whiteToMove, rights, ep, half, fullmove + if (!whiteToMove) 1 else 0)
    }

}

fun squareName(square: Int): String = "${'a' + square % 8}${square / 8 + 1}"
fun parseSquare(name: String): Int {
    require(name.length == 2 && name[0] in 'a'..'h' && name[1] in '1'..'8')
    return (name[1] - '1') * 8 + (name[0] - 'a')
}
