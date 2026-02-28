package com.irala.epubirala.data.db.dao

import androidx.room.*
import com.irala.epubirala.data.db.entities.ReadingPosition
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingPositionDao {

    @Query("SELECT * FROM reading_positions WHERE bookId = :bookId")
    suspend fun getPosition(bookId: String): ReadingPosition?

    @Query("SELECT * FROM reading_positions WHERE bookId = :bookId")
    fun observePosition(bookId: String): Flow<ReadingPosition?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPosition(position: ReadingPosition)

    @Query("DELETE FROM reading_positions WHERE bookId = :bookId")
    suspend fun deletePosition(bookId: String)
}
