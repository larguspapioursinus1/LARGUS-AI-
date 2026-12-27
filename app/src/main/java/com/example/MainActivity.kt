package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
import com.example.auth.signOutWithCleanup
import com.example.data.LargusFirestoreRepository
import com.example.ui.LargusViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BotTasksOverlay
import com.example.ui.screens.LargusMainScreen
import com.example.ui.screens.SettingsSheetOverlay
import com.example.ui.screens.WorkspaceModalOverlay
import com.example.ui.theme.LargusTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI or ViewModels.
        configureAppCheck(this, intent)

        // STEP 2: Enable dark edge-to-edge system bars matching obsidian stage.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        // STEP 3: Auth-gated root composition for Largus AI + Koda Voice Bot.
        setContent {
            LargusTheme {
                val auth = Firebase.auth
                val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
                val user = currentUser

                if (user == null) {
                    AuthScreen(onAuthSuccess = { /* authStateFlow updates automatically */ })
                } else {
                    val uid = user.uid
                    key(uid) {
                        AuthenticatedLargusApp(
                            currentUserId = uid,
                            userEmail = user.email,
                            resolveDisplayName = ::resolveDisplayName
                        )
                    }
                }
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        var cursor: Cursor? = null
        return try {
            cursor = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            cursor?.close()
        }
    }
}

@Composable
private fun AuthenticatedLargusApp(
    currentUserId: String,
    userEmail: String?,
    resolveDisplayName: (Uri) -> String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Keyed by currentUserId so signing out or switching Google accounts instantiates a clean ViewModel
    val viewModel: LargusViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LargusViewModel(
                    repository = LargusFirestoreRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val micLevel by viewModel.micLevel.collectAsStateWithLifecycle()
    val outputLevel by viewModel.outputLevel.collectAsStateWithLifecycle()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionResolved(granted)
    }

    // Zero-permission Android Photo Picker for Photos attachment
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.recordAttachmentNote(resolveDisplayName(uri) ?: "photo_attachment.jpg")
        }
    }

    // Storage Access Framework document picker for Files attachment
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.recordAttachmentNote(resolveDisplayName(uri) ?: "attached_document")
        }
    }

    // Check or request RECORD_AUDIO once authenticated so Koda opens the live bot call automatically.
    LaunchedEffect(currentUserId) {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (alreadyGranted) {
            viewModel.onMicPermissionResolved(true)
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LargusMainScreen(
            uiState = uiState,
            micLevel = micLevel,
            outputLevel = outputLevel,
            onRequestMicPermission = {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onWaveformTap = viewModel::onWaveformTap,
            onToggleMic = viewModel::toggleMicMute,
            onToggleCall = viewModel::toggleCall,
            onSendMessage = viewModel::sendTextMessage,
            onTriggerBriefing = viewModel::triggerDailyBriefing,
            onSetViewMode = viewModel::setViewMode,
            onOpenTasks = viewModel::openTasksPanel,
            onClearChat = viewModel::clearChatHistory,
            onToggleTray = viewModel::toggleTray,
            onOpenSettings = viewModel::openSettings,
            onOpenWorkspace = viewModel::openWorkspace,
            onPickPhoto = {
                viewModel.closeTray()
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onPickFile = {
                viewModel.closeTray()
                filePickerLauncher.launch(arrayOf("text/*", "application/pdf", "application/json", "image/*"))
            }
        )

        AnimatedVisibility(
            visible = uiState.tasksOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            BotTasksOverlay(
                botName = uiState.settings.botName,
                tasks = uiState.botTasks,
                onAddTask = { title -> viewModel.addBotTask(title, announceViaBot = false) },
                onToggleTask = viewModel::toggleBotTask,
                onDeleteTask = viewModel::deleteBotTask,
                onBriefAloud = viewModel::briefOnTasks,
                onClose = viewModel::closeTasksPanel
            )
        }

        AnimatedVisibility(
            visible = uiState.settingsOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SettingsSheetOverlay(
                uiState = uiState,
                onClose = viewModel::closeSettings,
                onUpdateBotIdentity = viewModel::updateBotIdentity,
                onSelectPersona = viewModel::selectVoicePersona,
                onToggleAutoCall = viewModel::updateAutoStartCall,
                onToggleSpeak = viewModel::updateSpeakResponses,
                onToggleProbing = viewModel::updateProbingEnabled,
                onWaveIntensityChange = viewModel::updateWaveIntensity,
                onToggleReducedMotion = viewModel::updateReducedMotion,
                onOpenWorkspace = viewModel::openWorkspace,
                onReconnectCall = { viewModel.startLiveCall() },
                onAddFact = viewModel::addLearnedFact,
                onDeleteFact = viewModel::deleteLearnedFact,
                onResetProfile = viewModel::resetLearningProfile,
                onClearAllData = viewModel::clearAllLocalData,
                onSignOut = {
                    signOutWithCleanup(
                        credentialManager = credentialManager,
                        scope = scope,
                        beforeSignOut = { viewModel.prepareForSignOut() }
                    )
                },
                onShowToast = viewModel::showToast
            )
        }

        val activeWorkspace = uiState.activeWorkspace
        AnimatedVisibility(
            visible = activeWorkspace != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (activeWorkspace != null) {
                WorkspaceModalOverlay(
                    kind = activeWorkspace,
                    uiState = uiState,
                    onClose = viewModel::closeWorkspace,
                    onAddPolderEntry = viewModel::addPolderEntry,
                    onDeletePolderEntry = viewModel::deletePolderEntry,
                    onGenerateAppMaker = viewModel::generateAppMakerCode,
                    onGenerateCinema = viewModel::generateCinemaStoryboard,
                    onShowToast = viewModel::showToast
                )
            }
        }
    }
}
