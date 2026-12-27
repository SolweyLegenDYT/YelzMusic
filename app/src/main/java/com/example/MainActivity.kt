package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.example.music.LzMusicApp
import com.example.music.util.DiscordIntegration

class MainActivity : ComponentActivity() {
    private val pendingDiscordToken = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDiscordDeepLink(intent)
        setContent {
            LzMusicApp(
                incomingDiscordToken = pendingDiscordToken.value,
                onConsumeDiscordToken = { pendingDiscordToken.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDiscordDeepLink(intent)
    }

    private fun handleDiscordDeepLink(intent: Intent?) {
        val token = DiscordIntegration.extractTokenFromCallbackUri(intent?.data)
        if (!token.isNullOrBlank()) {
            pendingDiscordToken.value = token
        }
    }
}
