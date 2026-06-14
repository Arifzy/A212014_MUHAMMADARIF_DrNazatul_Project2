package com.example.a212014_muhammadarif_drnazatul_project2

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.a212014_muhammadarif_drnazatul_project2.data.*
import com.example.a212014_muhammadarif_drnazatul_project2.ui.ui.*
import com.example.a212014_muhammadarif_drnazatul_project2.ui.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    private lateinit var stepSensorManager: StepSensorManager

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            stepSensorManager.start()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val database = AppDatabase.getDatabase(this)
        val repository = UserRepository(database.userDao())
        
        val viewModel: AppViewModel by viewModels {
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppViewModel(repository) as T
                }
            }
        }

        stepSensorManager = StepSensorManager(this) { steps ->
            viewModel.addSteps(steps)
        }

        checkAndRequestPermissions()

        setContent {
            AppTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val navController = rememberNavController()

                    NavHost(navController = navController, startDestination = "setup") {
                        composable("setup") { SetupScreen(navController, viewModel) }
                        composable("home") { MainScreen(navController, viewModel) }
                        composable("account") { AccountScreen(navController, viewModel) }
                        composable("friends") { FriendScreen(navController, viewModel) }
                        composable("leaderboard") { LeaderboardScreen(navController, viewModel) }
                        composable("steps") { StepCounterScreen(navController, viewModel) }
                        composable("quiz/{levelId}") { backStackEntry ->
                            val id = backStackEntry.arguments?.getString("levelId") ?: "1"
                            QuizScreen(id, navController, viewModel)
                        }
                    }
                }
            }
        }
    }

    private fun checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            } else {
                stepSensorManager.start()
            }
        } else {
            stepSensorManager.start()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stepSensorManager.stop()
    }
}
