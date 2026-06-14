package com.example.a212014_muhammadarif_drnazatul_project2.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AppViewModel(private val repository: UserRepository) : ViewModel() {
    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: IllegalStateException) {
            // Firebase not initialized (missing google-services.json)
            null
        }
    }
    private val _userData = MutableStateFlow(UserSession())
    val userData: StateFlow<UserSession> = _userData.asStateFlow()

    private val apiService = LanguageApiService.create()
    private val _dailyFact = MutableStateFlow("Keep learning every day!")
    val dailyFact: StateFlow<String> = _dailyFact.asStateFlow()

    init {
        viewModelScope.launch {
            repository.user.collect { userEntity ->
                userEntity?.let {
                    _userData.value = _userData.value.copy(
                        name = it.name,
                        timeGoal = it.timeGoal,
                        totalScore = it.totalScore,
                        currentScore = it.currentScore,
                        steps = it.steps,
                        energy = it.energy,
                        unlockedLevels = it.unlockedLevelsJson.split(",").toSet()
                    )
                }
            }
        }
        fetchLanguageFact()
    }

    fun fetchLanguageFact() {
        viewModelScope.launch {
            try {
                val response = apiService.getFact()
                _dailyFact.value = response.fact
            } catch (e: Exception) {
                _dailyFact.value = "Connect to the internet for daily facts!"
            }
        }
    }

    private fun saveToDatabase() {
        viewModelScope.launch {
            val session = _userData.value
            repository.updateUser(
                UserEntity(
                    id = 0,
                    name = session.name,
                    timeGoal = session.timeGoal,
                    totalScore = session.totalScore,
                    currentScore = session.currentScore,
                    steps = session.steps,
                    energy = session.energy,
                    unlockedLevelsJson = session.unlockedLevels.joinToString(",")
                )
            )
            // Sync to Firebase for social features
            syncToFirebase(session)
        }
    }

    private fun syncToFirebase(session: UserSession) {
        val userMap = hashMapOf(
            "name" to session.name,
            "steps" to session.steps,
            "totalScore" to session.totalScore,
            "currentScore" to session.currentScore
        )
        firestore?.collection("users")?.document("user_0") // Use real user ID in production
            ?.set(userMap)
            ?.addOnSuccessListener { /* Handle success */ }
            ?.addOnFailureListener { /* Handle failure */ }
    }

    fun addSteps(newSteps: Int) {
        val currentSteps = _userData.value.steps
        val totalSteps = currentSteps + newSteps
        val currentEnergy = _userData.value.energy
        
        // Award 1 energy for every 1000 steps
        val newEnergyEarned = (totalSteps / 1000) - (currentSteps / 1000)
        
        _userData.value = _userData.value.copy(
            steps = totalSteps,
            energy = currentEnergy + newEnergyEarned
        )
        saveToDatabase()
    }

    fun spendEnergy(amount: Int): Boolean {
        if (_userData.value.energy >= amount) {
            _userData.value = _userData.value.copy(energy = _userData.value.energy - amount)
            saveToDatabase()
            return true
        }
        return false
    }

    fun setTimeGoal(time: String) {
        _userData.value = _userData.value.copy(timeGoal = time)
        saveToDatabase()
    }

    fun addScore(score: Int) {
        _userData.value = _userData.value.copy(
            totalScore = _userData.value.totalScore + score,
            currentScore = score
        )
        saveToDatabase()
    }

    fun unlockLevel(levelId: String) {
        val currentUnlocked = _userData.value.unlockedLevels.toMutableSet()
        currentUnlocked.add(levelId)
        _userData.value = _userData.value.copy(unlockedLevels = currentUnlocked)
        saveToDatabase()
    }

    fun updateName(newName: String) {
        _userData.value = _userData.value.copy(name = newName)
        saveToDatabase()
    }

    fun updateUserData(name: String, timeGoal: String, score: Int) {
        _userData.value = _userData.value.copy(
            name = name,
            timeGoal = timeGoal,
            totalScore = score
        )
        saveToDatabase()
    }
}
