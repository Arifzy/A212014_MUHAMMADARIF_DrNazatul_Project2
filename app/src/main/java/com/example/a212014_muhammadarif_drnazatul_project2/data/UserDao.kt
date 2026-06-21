package com.example.a212014_muhammadarif_drnazatul_project2.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@androidx.room.Dao
interface UserDao {
    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insert(user: UserEntity)

    @androidx.room.Query("SELECT * FROM user_table WHERE id = 0")
    fun getUser(): Flow<UserEntity?>

    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertVocabulary(word: VocabularyEntity)

    @androidx.room.Query("SELECT * FROM vocabulary_table ORDER BY timestamp DESC")
    fun getAllVocabulary(): Flow<List<VocabularyEntity>>
}