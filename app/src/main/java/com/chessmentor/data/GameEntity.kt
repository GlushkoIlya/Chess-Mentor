package com.chessmentor.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val id: String,
    val source: String,
    val playedAt: Long,
    val white: String,
    val black: String,
    val result: String,
    val timeControl: String,
    val pgn: String
)
