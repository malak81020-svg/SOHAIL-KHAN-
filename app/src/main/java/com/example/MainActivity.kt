package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.data.AcademicRepository
import com.example.data.PreferencesManager
import com.example.ui.AppShell
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.SmsTheme
import com.example.viewmodel.SmsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkThemeOverride by remember { mutableStateOf(systemDark) }
            SmsTheme(darkTheme = darkThemeOverride) {
                AppContent(onThemeChanged = { darkThemeOverride = it })
            }
        }
    }
}

@Composable
fun AppContent(
    auth: FirebaseAuth = Firebase.auth,
    onThemeChanged: (Boolean) -> Unit
) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: SmsViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        SmsViewModel(
                            repository = AcademicRepository(db, auth),
                            prefs = PreferencesManager(app),
                            currentUserId = uid,
                            userDisplayName = user.displayName ?: "Administrator",
                            userEmail = user.email ?: "admin@campus.edu"
                        )
                    }
                }
            )
            AppShell(
                viewModel = viewModel,
                onThemeChanged = onThemeChanged
            )
        }
    }
}
