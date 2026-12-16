package com.aistudio.nightpatrol

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.aistudio.nightpatrol.ui.navigation.NightPatrolNavHost
import com.aistudio.nightpatrol.ui.theme.NightPatrolTheme
import com.aistudio.nightpatrol.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NightPatrolTheme {
                NightPatrolNavHost(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppForegroundChanged(foreground = true)
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppForegroundChanged(foreground = false)
    }
}
