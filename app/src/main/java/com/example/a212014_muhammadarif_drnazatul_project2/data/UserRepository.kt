package com.example.a212014_muhammadarif_drnazatul_project2.data

import kotlinx.coroutines.flow.Flow

class UserRepository(private val userDao: UserDao) {
    val user: Flow<UserEntity?> = userDao.getUser()
    val vocabulary: Flow<List<VocabularyEntity>> = userDao.getAllVocabulary()

    suspend fun updateUser(user: UserEntity) {
        userDao.insert(user)
    }

    suspend fun addVocabulary(word: VocabularyEntity) {
        userDao.insertVocabulary(word)
    }
}
