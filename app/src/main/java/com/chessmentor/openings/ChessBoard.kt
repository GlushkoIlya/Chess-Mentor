package com.chessmentor.openings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import kotlinx.coroutines.launch

private val LightSquare = Color(0xFFF0D9B5)
private val DarkSquare = Color(0xFFB58863)
private val SelectedSquare = Color(0xFFBACA44)
private val LegalDot = Color(0x80505050)

@Composable
fun ChessBoard(
    fen: String,
    modifier: Modifier = Modifier,
    flipped: Boolean = false,
    enabled: Boolean = true,
    onSquareSelected: ((String) -> Unit)? = null,
    onMove: ((newFen: String, uci: String) -> Unit)? = null
) {
    var position by remember(fen) { mutableStateOf(ChessPosition.fromFen(fen)) }
    var selected by remember(fen) { mutableStateOf<Int?>(null) }
    val legalMoves = remember(position, selected) {
        selected?.let { from -> position.legalMoves(from) } ?: emptyList()
    }
    val legalTargets = remember(legalMoves) { legalMoves.map { it.to }.toSet() }

    Column(
        modifier = modifier.fillMaxWidth().aspectRatio(1f)
            .border(2.dp, Color(0xFF594536), RoundedCornerShape(5.dp))
            .background(Color(0xFF594536), RoundedCornerShape(5.dp)).padding(3.dp)
    ) {
        for (displayRow in 0..7) {
            val rank = if (flipped) displayRow else 7 - displayRow
            Row(Modifier.weight(1f)) {
                for (displayCol in 0..7) {
                    val file = if (flipped) 7 - displayCol else displayCol
                    val squareIndex = rank * 8 + file
                    val piece = position.pieceAt(squareIndex)
                    val isLight = (rank + file) % 2 == 1
                    val isSelected = selected == squareIndex
                    val isTarget = squareIndex in legalTargets
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight()
                            .background(if (isSelected) SelectedSquare else if (isLight) LightSquare else DarkSquare)
                            .clickable(enabled = enabled) {
                                val current = selected
                                if (current != null && squareIndex in legalTargets) {
                                    val move = legalMoves.first { it.to == squareIndex }
                                    position = position.play(move)
                                    selected = null
                                    onMove?.invoke(position.fen(), move.uci())
                                    onSquareSelected?.invoke(squareName(squareIndex))
                                } else if (piece != null && piece.isUpperCase() == position.whiteToMove) {
                                    selected = if (current == squareIndex) null else squareIndex
                                    onSquareSelected?.invoke(squareName(squareIndex))
                                } else {
                                    selected = null
                                    onSquareSelected?.invoke(squareName(squareIndex))
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isTarget && piece == null) {
                            Box(Modifier.size(12.dp).background(LegalDot, CircleShape))
                        } else if (isTarget) {
                            Box(Modifier.fillMaxSize().padding(2.dp).border(3.dp, LegalDot, CircleShape))
                        }
                        if (piece != null) {
                            Text(pieceGlyph(piece), fontSize = 31.sp, lineHeight = 33.sp,
                                color = Color(0xFF171717), fontWeight = FontWeight.Normal)
                        }
                        if (displayCol == 0) {
                            Text((rank + 1).toString(),
                                Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 1.dp),
                                fontSize = 8.sp, color = if (isLight) DarkSquare else LightSquare)
                        }
                        if (displayRow == 7) {
                            Text(('a' + file).toString(),
                                Modifier.align(Alignment.BottomEnd).padding(end = 2.dp),
                                fontSize = 8.sp, color = if (isLight) DarkSquare else LightSquare)
                        }
                    }
                }
            }
        }
    }
}

private fun pieceGlyph(piece: Char): String = when (piece) {
    'K' -> "♔"; 'Q' -> "♕"; 'R' -> "♖"; 'B' -> "♗"; 'N' -> "♘"; 'P' -> "♙"
    'k' -> "♚"; 'q' -> "♛"; 'r' -> "♜"; 'b' -> "♝"; 'n' -> "♞"; 'p' -> "♟"
    else -> ""
}
