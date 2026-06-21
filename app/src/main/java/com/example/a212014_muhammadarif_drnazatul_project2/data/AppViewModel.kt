package com.example.a212014_muhammadarif_drnazatul_project2.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import com.google.firebase.firestore.FirebaseFirestore

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import android.util.Log

class AppViewModel(private val repository: UserRepository, private val deviceId: String) : ViewModel() {
    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: IllegalStateException) {
            Log.e("FirebaseSync", "Firebase not initialized", e)
            null
        }
    }
    private val _userData = MutableStateFlow(UserSession())
    val userData: StateFlow<UserSession> = _userData.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val apiService = LanguageApiService.create()

    private val _scannedVocabulary = MutableStateFlow<List<VocabularyEntity>>(emptyList())
    val scannedVocabulary: StateFlow<List<VocabularyEntity>> = _scannedVocabulary.asStateFlow()

    private val _currentTranslation = MutableStateFlow<String?>(null)
    val currentTranslation: StateFlow<String?> = _currentTranslation.asStateFlow()

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    init {
        viewModelScope.launch {
            repository.vocabulary.collect {
                _scannedVocabulary.value = it
            }
        }
        viewModelScope.launch {
            repository.user.collect { userEntity ->
                userEntity?.let {
                    _userData.value = _userData.value.copy(
                        name = it.name,
                        timeGoal = it.timeGoal,
                        totalScore = it.totalScore,
                        energy = it.energy,
                        unlockedLevels = if (it.unlockedLevelsJson.isEmpty()) setOf("1") else it.unlockedLevelsJson.split(",").toSet(),
                        lastSetupDate = it.lastSetupDate
                    )
                    _isLoading.value = false
                    // Automatically sync to Firebase when local data changes
                    syncToFirebase(_userData.value)
                } ?: run {
                    // Create initial user if none exists
                    repository.updateUser(UserEntity(id = 0, name = "User", timeGoal = "0", totalScore = 0, energy = 0, unlockedLevelsJson = "1", lastSetupDate = ""))
                    _isLoading.value = false
                }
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
                    energy = session.energy,
                    unlockedLevelsJson = session.unlockedLevels.joinToString(","),
                    lastSetupDate = session.lastSetupDate
                )
            )
        }
    }

    private fun syncToFirebase(session: UserSession) {
        val userMap = hashMapOf(
            "name" to session.name,
            "totalScore" to session.totalScore,
            "energy" to session.energy,
            "unlockedLevels" to session.unlockedLevels.toList(),
            "lastSync" to com.google.firebase.Timestamp.now()
        )
        
        if (firestore == null) {
            Log.e("FirebaseSync", "Firestore instance is NULL. Check if google-services.json is correct.")
            _userData.value = _userData.value.copy(syncMessage = "Error: Firebase Not Initialized")
            return
        }
        
        _userData.value = _userData.value.copy(syncMessage = "Syncing to Cloud...")
        
        firestore?.collection("users")?.document(deviceId)
            ?.set(userMap)
            ?.addOnSuccessListener { 
                Log.d("FirebaseSync", "Successfully synced data to Firestore: $userMap")
                _userData.value = _userData.value.copy(syncMessage = "Synced Successfully ✅")
            }
            ?.addOnFailureListener { e -> 
                Log.e("FirebaseSync", "Failed to sync to Firestore. Possible reasons: No Internet, Wrong Rules, or Missing Config.", e)
                val errorMsg = when {
                    e.message?.contains("PERMISSION_DENIED") == true -> "Sync Failed: Check Firestore Rules"
                    e.message?.contains("UNAVAILABLE") == true -> "Sync Failed: No Internet Connection"
                    else -> "Sync Failed: ${e.localizedMessage}"
                }
                _userData.value = _userData.value.copy(syncMessage = errorMsg)
            }
    }

    fun manualSync() {
        saveToDatabase()
    }

    fun addEnergyFromScan(amount: Int = 1) {
        _userData.value = _userData.value.copy(
            energy = _userData.value.energy + amount
        )
        saveToDatabase()
     }

    fun translateAndSave(text: String) {
        if (text.isBlank()) return
        
        viewModelScope.launch {
            _isTranslating.value = true
            try {
                val response = apiService.translate(text)
                val translated = response.responseData.translatedText
                _currentTranslation.value = translated
                
                // Save locally to Room
                val entity = VocabularyEntity(
                    originalText = text,
                    translatedText = translated
                )
                repository.addVocabulary(entity)
                
                // Award energy
                addEnergyFromScan(1)
                
                // Sync the discovery to Firebase for the community
                syncDiscoveryToFirebase(entity)
                
            } catch (e: Exception) {
                Log.e("Translation", "Failed to translate: $text", e)
                _currentTranslation.value = "Error: Could not translate"
            } finally {
                _isTranslating.value = false
            }
        }
    }

    fun clearTranslation() {
        _currentTranslation.value = null
    }

    private fun syncDiscoveryToFirebase(item: VocabularyEntity) {
        val discovery = hashMapOf(
            "original" to item.originalText,
            "translated" to item.translatedText,
            "timestamp" to item.timestamp,
            "user" to _userData.value.name
        )
        firestore?.collection("community_discoveries")?.add(discovery)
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
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        _userData.value = _userData.value.copy(timeGoal = time, lastSetupDate = currentDate)
        saveToDatabase()
    }

    fun addScore(score: Int) {
        _userData.value = _userData.value.copy(
            totalScore = _userData.value.totalScore + score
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
