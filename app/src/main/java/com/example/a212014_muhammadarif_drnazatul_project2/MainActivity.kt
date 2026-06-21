package com.example.a212014_muhammadarif_drnazatul_project2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.a212014_muhammadarif_drnazatul_project2.data.*
import com.example.a212014_muhammadarif_drnazatul_project2.ui.ui.*
import com.example.a212014_muhammadarif_drnazatul_project2.ui.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import android.provider.Settings

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val deviceId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown_device"
        val database = AppDatabase.getDatabase(this)
        val repository = UserRepository(database.userDao())
        
        val viewModel: AppViewModel by viewModels {
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppViewModel(repository, deviceId) as T
                }
            }
        }

        setContent {
            AppTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val navController = rememberNavController()
                    val userData by viewModel.userData.collectAsState()
                    val isLoading by viewModel.isLoading.collectAsState()

                    if (isLoading) {
                        // Simple Loading Screen
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        val startDest = when {
                            userData.lastSetupDate == currentDate -> "home"
                            userData.lastSetupDate.isEmpty() -> "intro"
                            else -> "setup"
                        }

                        NavHost(navController = navController, startDestination = startDest) {
                            composable("intro") { IntroScreen(navController) }
                            composable("setup") { SetupScreen(navController, viewModel) }
                            composable("home") { MainScreen(navController, viewModel) }
                            composable("account") { AccountScreen(navController, viewModel) }
                            composable("friends") { FriendScreen(navController, viewModel) }
                            composable("leaderboard") { LeaderboardScreen(navController, viewModel) }
                            composable("translate") { CameraTranslateScreen(navController, viewModel) }
                            composable("vocabulary") { VocabularyScreen(viewModel, navController) }
                            composable("quiz/{levelId}") { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("levelId") ?: "1"
                                QuizScreen(id, navController, viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
