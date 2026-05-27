package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.ui.screens.ActiveCallScreen
import com.example.ui.screens.MainAppScreen
import com.example.ui.screens.BotCallProgressScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.CallState
import com.example.viewmodel.PrankViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val viewModel = ViewModelProvider(this)[PrankViewModel::class.java]
        
        setContent {
            MyApplicationTheme {
                val callState by viewModel.callState.collectAsState()
                val botCallInProgress by viewModel.botCallInProgress.collectAsState()
                
                Box(modifier = Modifier.fillMaxSize()) {
                    MainAppScreen(viewModel = viewModel)
                    
                    if (callState != CallState.IDLE) {
                        ActiveCallScreen(viewModel = viewModel)
                    }

                    if (botCallInProgress) {
                        BotCallProgressScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
