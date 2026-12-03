package com.thebugbusters.noriweatherapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thebugbusters.noriweatherapp.ui.HomeScreen
import com.thebugbusters.noriweatherapp.ui.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
            NoriWeatherAppTheme(themeMode = themeMode) {
                HomeScreen()
            }
        }
    }
}