package com.ballsort.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ballsort.app.navigation.BallSortNavHost
import com.ballsort.core.designsystem.theme.BallSortTheme
import com.ballsort.core.domain.repository.GamePreferencesRepository
import com.ballsort.core.domain.repository.UserPreferences
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: GamePreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val prefs by preferencesRepository.userPreferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            BallSortTheme(useDynamicColor = prefs.useDynamicColor) {
                BallSortNavHost()
            }
        }
    }
}
