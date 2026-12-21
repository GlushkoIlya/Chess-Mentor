package com.chessmentor.openings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightSquare = Color(0xFFF0D9B5)
private val DarkSquare = Color(0xFFB58863)
private val SelectedSquare = Color(0xFFBACA44)

@Composable
fun ChessBoard(
    fen: String,
    modifier: Modifier = Modifier,
    flipped: Boolean = false,
    onSquareSelected: ((String) -> Unit)? = null
) {
    val board = remember(fen) { parseFenBoard(fen) }
    var selected by remember(fen) { mutableStateOf<String?>(null) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .border(2.dp, Color(0xFF594536), RoundedCornerShape(5.dp))
            .background(Color(0xFF594536), RoundedCornerShape(5.dp))
            .padding(3.dp)
    ) {
        for (displayRow in 0..7) {
            val rank = if (flipped) displayRow else 7 - displayRow
            Row(Modifier.weight(1f)) {
                for (displayCol in 0..7) {
                    val file = if (flipped) 7 - displayCol else displayCol
                    val piece = board[rank][file]
                    val square = "${'a' + file}${rank + 1}"
                    val isLight = (rank + file) % 2 == 1
                    val isSelected = selected == square
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (isSelected) SelectedSquare else if (isLight) LightSquare else DarkSquare)
                            .clickable {
                                selected = square
                                onSquareSelected?.invoke(square)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (piece != null) {
                            Text(
                                text = pieceGlyph(piece),
                                fontSize = 30.sp,
                                lineHeight = 32.sp,
                                color = if (piece.isUpperCase()) Color(0xFFFFFEF5) else Color(0xFF171717),
                                fontWeight = FontWeight.Normal
                            )
                        }
                        if (displayCol == 0) {
                            Text(
                                text = (rank + 1).toString(),
                                modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 1.dp),
                                fontSize = 8.sp,
                                color = if (isLight) DarkSquare else LightSquare
                            )
                        }
                        if (displayRow == 7) {
                            Text(
                                text = ('a' + file).toString(),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 0.dp),
                                fontSize = 8.sp,
                                color = if (isLight) DarkSquare else LightSquare
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseFenBoard(fen: String): List<List<Char?>> {
    val rows = fen.substringBefore(' ').split('/')
    if (rows.size != 8) return List(8) { List(8) { null } }
    return rows.map { row ->
        val squares = mutableListOf<Char?>()
        row.forEach { char ->
            if (char.isDigit()) repeat(char.digitToInt()) { squares.add(null) }
            else squares.add(char)
        }
        (squares + List((8 - squares.size).coerceAtLeast(0)) { null }).take(8)
    }.reversed()
}

private fun pieceGlyph(piece: Char): String = when (piece.lowercaseChar()) {
    'k' -> "♚"
    'q' -> "♛"
    'r' -> "♜"
    'b' -> "♝"
    'n' -> "♞"
    'p' -> "♟"
    else -> ""
}
