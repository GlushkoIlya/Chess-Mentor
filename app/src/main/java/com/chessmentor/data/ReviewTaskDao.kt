package com.chessmentor.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewTaskDao {
    @Query("SELECT * FROM review_tasks WHERE dueAt <= :now ORDER BY dueAt ASC")
    fun observeDue(now: Long): Flow<List<ReviewTaskEntity>>

    @Query("SELECT * FROM review_tasks ORDER BY dueAt ASC")
    fun observeAll(): Flow<List<ReviewTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(task: ReviewTaskEntity)

    @Update
    suspend fun update(task: ReviewTaskEntity)

    @Query("SELECT COUNT(*) FROM review_tasks WHERE dueAt <= :now")
    suspend fun dueCount(now: Long): Int
}
