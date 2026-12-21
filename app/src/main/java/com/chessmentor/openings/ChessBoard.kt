package com.chessmentor.openings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val LightSquare = Color(0xFFF0F0DD)
private val DarkSquare = Color(0xFF769656)
private val SelectedSquare = Color(0xFFF6F669)
private val PreviousMove = Color(0x80F6F669)
private val LegalDot = Color(0x80505050)

@Composable
fun ChessBoard(
    fen: String,
    modifier: Modifier = Modifier,
    flipped: Boolean = false,
    enabled: Boolean = true,
    lastMoveUci: String? = null,
    hintMoveUci: String? = null,
    onSquareSelected: ((String) -> Unit)? = null,
    onMove: ((newFen: String, uci: String) -> Unit)? = null
) {
    var position by remember(fen) { mutableStateOf(ChessPosition.fromFen(fen)) }
    var selected by remember(fen) { mutableStateOf<Int?>(null) }
    val legalMoves = remember(position, selected) {
        selected?.let { from -> position.legalMoves(from) } ?: emptyList()
    }
    val legalTargets = remember(legalMoves) { legalMoves.map { it.to }.toSet() }
    val previousSquares = remember(lastMoveUci) { lastMoveUci?.takeIf { it.length >= 4 }?.let { setOf(parseSquare(it.substring(0, 2)), parseSquare(it.substring(2, 4))) }.orEmpty() }

    Box(
        modifier = modifier.fillMaxWidth().aspectRatio(1f)
            .border(2.dp, Color(0xFF594536), RoundedCornerShape(5.dp))
            .background(Color(0xFF594536), RoundedCornerShape(5.dp)).padding(3.dp)
    ) {
      Column(Modifier.fillMaxSize()) {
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
                            .background(if (isSelected) SelectedSquare else if (squareIndex in previousSquares) PreviousMove else if (isLight) LightSquare else DarkSquare)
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
                            }
                            .pointerInput(enabled, position, squareIndex) {
                                var dragDistance = Offset.Zero
                                detectDragGestures(
                                    onDragStart = {
                                        dragDistance = Offset.Zero
                                        if (piece != null && piece.isUpperCase() == position.whiteToMove) selected = squareIndex
                                    },
                                    onDrag = { change, amount ->
                                        dragDistance += amount
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        if (enabled && dragDistance.getDistance() > size.width * 0.15f &&
                                            piece != null && piece.isUpperCase() == position.whiteToMove) {
                                            val targetColDisplay = displayCol + kotlin.math.round(dragDistance.x / size.width).toInt()
                                            val targetRowDisplay = displayRow + kotlin.math.round(dragDistance.y / size.height).toInt()
                                            if (targetColDisplay in 0..7 && targetRowDisplay in 0..7) {
                                                val targetFile = if (flipped) 7 - targetColDisplay else targetColDisplay
                                                val targetRank = if (flipped) targetRowDisplay else 7 - targetRowDisplay
                                                val target = targetRank * 8 + targetFile
                                                val move = position.legalMoves(squareIndex).firstOrNull { it.to == target }
                                                if (move != null) {
                                                    position = position.play(move)
                                                    selected = null
                                                    onMove?.invoke(position.fen(), move.uci())
                                                } else {
                                                    selected = squareIndex
                                                }
                                            } else {
                                                selected = squareIndex
                                            }
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isTarget && piece == null) {
                            Box(Modifier.size(12.dp).background(LegalDot, CircleShape))
                        } else if (isTarget) {
                            Box(Modifier.fillMaxSize().padding(2.dp).border(3.dp, LegalDot, CircleShape))
                        }
                        AnimatedContent(
                            targetState = piece,
                            transitionSpec = {
                                (fadeIn(tween(120)) + scaleIn(initialScale = 0.82f, animationSpec = tween(120))) togetherWith fadeOut(tween(80))
                            },
                            label = "chess-piece"
                        ) { animatedPiece ->
                            if (animatedPiece != null) {
                                Text(pieceGlyph(animatedPiece), fontSize = 34.sp, lineHeight = 36.sp,
                                    color = if (animatedPiece.isUpperCase()) Color(0xFFFFFEF8) else Color(0xFF171B16),
                                    fontWeight = FontWeight.Normal, fontFamily = FontFamily.Serif,
                                    style = TextStyle(shadow = Shadow(color = if (animatedPiece.isUpperCase()) Color(0xFF252A22) else Color(0xFFB8C5A8), offset = Offset(1.2f, 1.8f), blurRadius = 1.5f)))
                            }
                        }
                        if (displayCol == 0) {
                            Text((rank + 1).toString(),
                                Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 1.dp),
                                fontSize = 8.sp, color = if (isLight) Color(0xFF769656) else Color(0xFFF0F0DD))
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
      if (hintMoveUci != null && hintMoveUci.length >= 4) {
          Canvas(Modifier.fillMaxSize()) {
              fun center(square: String): Offset {
                  val file = square[0] - 'a'
                  val rank = 8 - square[1].digitToInt()
                  val col = if (flipped) 7 - file else file
                  val row = if (flipped) rank else 7 - rank
                  return Offset((col + 0.5f) * size.width / 8f, (row + 0.5f) * size.height / 8f)
              }
              val start = center(hintMoveUci.substring(0, 2))
              val finish = center(hintMoveUci.substring(2, 4))
              val angle = atan2(finish.y - start.y, finish.x - start.x)
              val headLength = size.minDimension * 0.055f
              val left = Offset(finish.x - headLength * cos(angle - 0.55f), finish.y - headLength * sin(angle - 0.55f))
              val right = Offset(finish.x - headLength * cos(angle + 0.55f), finish.y - headLength * sin(angle + 0.55f))
              drawLine(Color(0xFFE6A83D), start, finish, strokeWidth = size.minDimension * 0.012f)
              drawLine(Color(0xFFE6A83D), finish, left, strokeWidth = size.minDimension * 0.018f)
              drawLine(Color(0xFFE6A83D), finish, right, strokeWidth = size.minDimension * 0.018f)
          }
      }
    }
}

// Use the filled black-piece Unicode silhouettes for both sides and tint them explicitly.
 // This avoids the hollow white-piece glyphs that vary between Android fonts.
private fun pieceGlyph(piece: Char): String = when (piece.lowercaseChar()) {
    'k' -> "♚"; 'q' -> "♛"; 'r' -> "♜"; 'b' -> "♝"; 'n' -> "♞"; 'p' -> "♟"
    else -> ""
}
