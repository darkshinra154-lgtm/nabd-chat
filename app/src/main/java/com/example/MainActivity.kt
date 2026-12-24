package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import com.example.core.ArabicStrings
import com.example.core.EnglishStrings
import com.example.core.LocalNabdhStrings
import com.example.core.LocalPrefs
import com.example.core.PreferencesStore
import com.example.core.UiState
import com.example.core.configureAppCheck
import com.example.data.local.NabdhDatabase
import com.example.data.repository.AiRepository
import com.example.data.repository.NabdhRepository
import com.example.data.repository.authStateFlow
import com.example.data.repository.signOutUser
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.ProfileSetupScreen
import com.example.ui.home.NabdhMainScaffold
import com.example.ui.theme.NabdhTheme
import com.example.ui.viewmodel.NabdhViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // CRITICAL: Initialize Firebase App Check BEFORE setContent, ViewModels, or Firebase API calls.
        configureAppCheck(this, intent)

        val appContext = applicationContext
        val prefsStore = PreferencesStore(appContext)
        val database = NabdhDatabase.getInstance(appContext)
        val firestoreDb = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        val aiRepository = AiRepository()

        setContent {
            val prefs by prefsStore.prefsFlow.collectAsStateWithLifecycle(initialValue = LocalPrefs())
            val strings = if (prefs.language == "en") EnglishStrings else ArabicStrings
            val layoutDirection = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            val scope = rememberCoroutineScope()
            val context = LocalContext.current
            val credentialManager = remember(context) { CredentialManager.create(context) }

            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            CompositionLocalProvider(
                LocalNabdhStrings provides strings,
                LocalLayoutDirection provides layoutDirection
            ) {
                NabdhTheme(themeMode = prefs.themeMode) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        val user = currentUser
                        if (user == null) {
                            AuthScreen(
                                language = prefs.language,
                                onToggleLanguage = { lang ->
                                    scope.launch { prefsStore.setLanguage(lang) }
                                },
                                onAuthSuccess = { /* authStateFlow updates automatically */ }
                            )
                        } else {
                            val uid = user.uid
                            val nabdhViewModel: NabdhViewModel = viewModel(
                                key = uid,
                                factory = viewModelFactory {
                                    initializer {
                                        val repo = NabdhRepository(
                                            db = firestoreDb,
                                            localDao = database.dao()
                                        )
                                        NabdhViewModel(
                                            repository = repo,
                                            aiRepository = aiRepository,
                                            prefsStore = prefsStore,
                                            currentUserId = uid
                                        )
                                    }
                                }
                            )
                            val accountState by nabdhViewModel.accountState.collectAsStateWithLifecycle()

                            when (val acc = accountState) {
                                UiState.Loading -> Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                                is UiState.Error -> NabdhMainScaffold(
                                    viewModel = nabdhViewModel,
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onBeforeSignOut = { nabdhViewModel.clearLocalOnSignOut() }
                                        )
                                    }
                                )
                                is UiState.Success -> {
                                    if (acc.data == null) {
                                        ProfileSetupScreen(
                                            initialName = user.displayName.orEmpty(),
                                            initialEmail = user.email,
                                            onSave = { displayName, username, countryCode, phoneE164, about ->
                                                nabdhViewModel.saveUserProfile(
                                                    displayName = displayName,
                                                    username = username,
                                                    countryCode = countryCode,
                                                    phoneE164 = phoneE164,
                                                    about = about,
                                                    onSuccess = {}
                                                )
                                            }
                                        )
                                    } else {
                                        NabdhMainScaffold(
                                            viewModel = nabdhViewModel,
                                            onSignOut = {
                                                signOutUser(
                                                    credentialManager = credentialManager,
                                                    scope = scope,
                                                    onBeforeSignOut = { nabdhViewModel.clearLocalOnSignOut() }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
