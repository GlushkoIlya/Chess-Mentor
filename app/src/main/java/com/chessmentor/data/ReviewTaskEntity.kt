package com.chessmentor.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Offline spaced-repetition schedule for reviewing one of the user's own games.
 * A later engine milestone can create position-level tasks using the same schedule.
 */
@Entity(tableName = "review_tasks")
data class ReviewTaskEntity(
    @PrimaryKey val gameId: String,
    val dueAt: Long,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val lastGrade: String = "NEW",
    val createdAt: Long
)
