package com.yesmin.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.yesmin.ai.ui.YesminTheme
import com.yesmin.ai.ui.navigation.YesminNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            YesminTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    YesminNavHost()
                }
            }
        }
    }
}
