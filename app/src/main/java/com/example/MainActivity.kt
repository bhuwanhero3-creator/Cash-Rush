package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.ui.auth.AuthScreen
import com.example.ui.components.AnimatedSplashScreen
import com.example.ui.player.PlayerApp
import com.example.ui.theme.FireArenaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FireArenaTheme(isAdminMode = false) {
                PlayerAppRoot()
            }
        }
    }
}

@Composable
private fun PlayerAppRoot() {
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    LaunchedEffect(Unit) {
        delay(1400L)
        showSplash = false
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        showSplash -> AnimatedSplashScreen(
            title = "FIRE ARENA NP",
            subtitle = "Full Map & Clash Squad Tournaments",
            isAdmin = false
        )
        user == null -> AuthScreen(
            isAdminPortal = false,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onSwitchApp = {
                context.startActivity(Intent(context, AdminActivity::class.java))
            }
        )
        else -> {
            key(user.uid) {
                PlayerApp(currentUserId = user.uid)
            }
        }
    }
}
