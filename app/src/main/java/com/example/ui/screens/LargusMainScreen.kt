package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CallMode
import com.example.data.StageViewMode
import com.example.data.TranscriptTurn
import com.example.data.WorkspaceKind
import com.example.ui.LargusUiState
import com.example.ui.components.IridescentWaveCanvas
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseEnd
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LargusMainScreen(
    uiState: LargusUiState,
    micLevel: Float,
    outputLevel: Float,
    onRequestMicPermission: () -> Unit,
    onWaveformTap: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCall: () -> Unit,
    onSendMessage: (String) -> Unit,
    onTriggerBriefing: () -> Unit,
    onSetViewMode: (StageViewMode) -> Unit,
    onOpenTasks: () -> Unit,
    onClearChat: () -> Unit,
    onToggleTray: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWorkspace: (WorkspaceKind) -> Unit,
    onPickPhoto: () -> Unit,
    onPickFile: () -> Unit
) {
    var textDraft by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val openTaskCount = uiState.botTasks.count { !it.completed }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .drawBehind {
                // Atmospheric Siri-style glowing nebula behind the sine waves
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SapphireBlue.copy(alpha = 0.16f),
                            LuminousViolet.copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.50f),
                        radius = size.maxDimension * 0.58f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricCyan.copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.48f),
                        radius = size.maxDimension * 0.36f
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Ultra-Clean Minimal Top Bar
            MinimalSiriTopBar(
                botName = uiState.settings.botName,
                callMode = uiState.callMode,
                viewMode = uiState.viewMode,
                openTaskCount = openTaskCount,
                onToggleViewMode = {
                    val next = if (uiState.viewMode == StageViewMode.VOICE_STAGE) {
                        StageViewMode.BOT_CHAT
                    } else {
                        StageViewMode.VOICE_STAGE
                    }
                    onSetViewMode(next)
                },
                onOpenTasks = onOpenTasks,
                onOpenSettings = onOpenSettings
            )

            // Main Hero Stage: Pure Siri-Style Iridescent Sine Waves by default
            if (uiState.viewMode == StageViewMode.VOICE_STAGE) {
                SiriVoiceBotStage(
                    uiState = uiState,
                    micLevel = micLevel,
                    outputLevel = outputLevel,
                    onRequestMicPermission = onRequestMicPermission,
                    onWaveformTap = onWaveformTap,
                    onToggleCall = onToggleCall,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                BotHistoryOverlayStage(
                    uiState = uiState,
                    micLevel = micLevel,
                    outputLevel = outputLevel,
                    onWaveformTap = onWaveformTap,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                )
            }

            // Minimal Bottom Pill Bar (Zero extra text or chip rows)
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = uiState.trayExpanded,
                    enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 3 },
                    exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { it / 3 }
                ) {
                    QuickActionTray(
                        onOpenWorkspace = onOpenWorkspace,
                        onPickPhoto = onPickPhoto,
                        onPickFile = onPickFile
                    )
                }

                FloatingLivePillBar(
                    botName = uiState.settings.botName,
                    textDraft = textDraft,
                    onTextDraftChange = { textDraft = it },
                    callActive = uiState.callActive,
                    micMuted = uiState.micMuted,
                    hasMicPermission = uiState.hasMicPermission,
                    trayExpanded = uiState.trayExpanded,
                    onToggleTray = onToggleTray,
                    onToggleMic = {
                        if (!uiState.hasMicPermission) onRequestMicPermission()
                        else onToggleMic()
                    },
                    onToggleCall = onToggleCall,
                    onSubmitText = {
                        val trimmed = textDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onSendMessage(trimmed)
                            textDraft = ""
                            focusManager.clearFocus()
                        }
                    }
                )
            }
        }

        // Subtle Floating Toast
        AnimatedVisibility(
            visible = uiState.toastMessage != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(250)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = ObsidianSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.28f))
            ) {
                Text(
                    text = uiState.toastMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

/**
 * Pure Siri-inspired voice bot stage: massive mesmerizing iridescent sine waves,
 * ultra-minimal ephemeral caption, zero clutter.
 */
@Composable
private fun SiriVoiceBotStage(
    uiState: LargusUiState,
    micLevel: Float,
    outputLevel: Float,
    onRequestMicPermission: () -> Unit,
    onWaveformTap: () -> Unit,
    onToggleCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Hero Full-Bleed Iridescent Sine Wave Ribbon
            IridescentWaveCanvas(
                callActive = uiState.callActive,
                callMode = uiState.callMode,
                micLevel = micLevel,
                outputLevel = outputLevel,
                intensity = uiState.settings.waveIntensity,
                reducedMotion = uiState.settings.reducedMotion,
                onTap = onWaveformTap,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 270.dp, max = 380.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Minimal Siri-style 1-word status or live spoken whisper
            val caption = when {
                uiState.callMode == CallMode.ERROR -> uiState.errorMessage ?: "Connection lost"
                uiState.liveUserTranscript.isNotBlank() -> uiState.liveUserTranscript
                uiState.liveKodaTranscript.isNotBlank() -> uiState.liveKodaTranscript
                uiState.callMode == CallMode.CONNECTING -> "Connecting"
                uiState.callMode == CallMode.THINKING -> "Thinking"
                uiState.callMode == CallMode.SPEAKING -> uiState.settings.botName
                uiState.callMode == CallMode.MUTED -> "Muted"
                uiState.callMode == CallMode.ENDED -> "Offline"
                else -> "Listening"
            }

            Text(
                text = caption,
                style = if (uiState.liveKodaTranscript.isNotBlank() || uiState.liveUserTranscript.isNotBlank()) {
                    MaterialTheme.typography.bodyLarge
                } else {
                    MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp)
                },
                color = when {
                    uiState.callMode == CallMode.ERROR -> RoseEnd
                    uiState.liveUserTranscript.isNotBlank() -> ElectricCyan
                    uiState.liveKodaTranscript.isNotBlank() -> TextPrimary.copy(alpha = 0.88f)
                    uiState.callMode == CallMode.SPEAKING -> ElectricCyan
                    else -> TextSecondary.copy(alpha = 0.72f)
                },
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 28.dp)
                    .testTag("main_prompt_text")
            )

            if (!uiState.hasMicPermission && uiState.micPermissionChecked) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    onClick = onRequestMicPermission,
                    shape = CircleShape,
                    color = ElectricCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("enable_mic_cta")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Text("Enable Mic", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    }
                }
            } else if (uiState.callMode == CallMode.ERROR) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    onClick = onToggleCall,
                    shape = CircleShape,
                    color = ElectricCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("retry_call_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Text("Reconnect", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    }
                }
            }
        }
    }
}

/**
 * Optional clean transcript log when the user taps the chat icon in the top bar.
 */
@Composable
private fun BotHistoryOverlayStage(
    uiState: LargusUiState,
    micLevel: Float,
    outputLevel: Float,
    onWaveformTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val totalItems = uiState.transcriptHistory.size +
        (if (uiState.liveUserTranscript.isNotBlank()) 1 else 0) +
        (if (uiState.liveKodaTranscript.isNotBlank()) 1 else 0)

    LaunchedEffect(totalItems, uiState.liveKodaTranscript.length) {
        if (totalItems > 0) {
            listState.animateScrollToItem((totalItems - 1).coerceAtLeast(0))
        }
    }

    Column(modifier = modifier) {
        IridescentWaveCanvas(
            callActive = uiState.callActive,
            callMode = uiState.callMode,
            micLevel = micLevel,
            outputLevel = outputLevel,
            intensity = uiState.settings.waveIntensity,
            reducedMotion = uiState.settings.reducedMotion,
            onTap = onWaveformTap,
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("bot_chat_list")
        ) {
            items(uiState.transcriptHistory, key = { it.id }) { turn ->
                CompactTranscriptBubble(botName = uiState.settings.botName, turn = turn)
            }
            if (uiState.liveUserTranscript.isNotBlank()) {
                item(key = "live_user_streaming") {
                    CompactTranscriptBubble(
                        botName = uiState.settings.botName,
                        turn = TranscriptTurn("live_user", "user", uiState.liveUserTranscript, 0L)
                    )
                }
            }
            if (uiState.liveKodaTranscript.isNotBlank()) {
                item(key = "live_koda_streaming") {
                    CompactTranscriptBubble(
                        botName = uiState.settings.botName,
                        turn = TranscriptTurn("live_koda", "koda", uiState.liveKodaTranscript, 0L)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactTranscriptBubble(botName: String, turn: TranscriptTurn) {
    when (turn.role) {
        "system" -> {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = EmeraldLive.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, EmeraldLive.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = turn.text,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldLive,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
        "user" -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Surface(
                    shape = RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp),
                    color = SapphireBlue.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, SapphireBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.widthIn(max = 300.dp)
                ) {
                    Text(
                        text = turn.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
        else -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan.copy(alpha = 0.18f))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.SmartToy, contentDescription = botName, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                }
                Surface(
                    shape = RoundedCornerShape(6.dp, 18.dp, 18.dp, 18.dp),
                    color = ObsidianElevated.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, GlassBorderSubtle),
                    modifier = Modifier.widthIn(max = 310.dp)
                ) {
                    Text(
                        text = turn.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalSiriTopBar(
    botName: String,
    callMode: CallMode,
    viewMode: StageViewMode,
    openTaskCount: Int,
    onToggleViewMode: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "liveDotPulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Reverse),
        label = "dotAlpha"
    )

    val dotColor = when (callMode) {
        CallMode.CONNECTING -> AmberWarn
        CallMode.SPEAKING -> ElectricCyan
        CallMode.LISTENING, CallMode.THINKING -> EmeraldLive
        CallMode.MUTED -> AmberWarn
        CallMode.ENDED -> TextMuted
        CallMode.ERROR -> RoseEnd
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal Live Bot Indicator
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = if (callMode == CallMode.ENDED) 0.5f else dotAlpha))
            )
            Text(
                text = botName.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.6.sp),
                color = TextPrimary.copy(alpha = 0.90f)
            )
        }

        // Quiet Minimal Icon Actions (48.dp targets)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onToggleViewMode,
                modifier = Modifier
                    .testTag("toggle_transcript_view_button")
                    .clip(CircleShape)
                    .background(
                        if (viewMode == StageViewMode.BOT_CHAT) ElectricCyan.copy(alpha = 0.16f)
                        else Color.White.copy(alpha = 0.04f)
                    )
            ) {
                Icon(
                    imageVector = if (viewMode == StageViewMode.BOT_CHAT) Icons.Outlined.GraphicEq else Icons.Outlined.ChatBubbleOutline,
                    contentDescription = if (viewMode == StageViewMode.BOT_CHAT) "Return to Siri wave view" else "View bot transcript",
                    tint = if (viewMode == StageViewMode.BOT_CHAT) ElectricCyan else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onOpenTasks,
                modifier = Modifier
                    .testTag("open_tasks_button")
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.04f))
            ) {
                Icon(
                    imageVector = Icons.Outlined.Checklist,
                    contentDescription = "Open bot tasks",
                    tint = if (openTaskCount > 0) EmeraldLive else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .testTag("open_settings_button")
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.04f))
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings),
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickActionTray(
    onOpenWorkspace: (WorkspaceKind) -> Unit,
    onPickPhoto: () -> Unit,
    onPickFile: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = ObsidianElevated.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_action_tray")
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrayActionItem(Icons.Outlined.Web, "Website", SapphireBlue, "tray_website_studio") { onOpenWorkspace(WorkspaceKind.WEBSITE_STUDIO) }
            TrayActionItem(Icons.Outlined.Code, "App Maker", LuminousViolet, "tray_app_maker") { onOpenWorkspace(WorkspaceKind.APP_MAKER) }
            TrayActionItem(Icons.Outlined.ReceiptLong, "Polder", EmeraldLive, "tray_polder") { onOpenWorkspace(WorkspaceKind.POLDER) }
            TrayActionItem(Icons.Outlined.Balance, "Woo", AmberWarn, "tray_woo") { onOpenWorkspace(WorkspaceKind.WOO) }
            TrayActionItem(Icons.Outlined.Gavel, "Consulent", ElectricCyan, "tray_consulent") { onOpenWorkspace(WorkspaceKind.CONSULENT) }
            TrayActionItem(Icons.Outlined.Movie, "Cinema", RoseEnd, "tray_cinema") { onOpenWorkspace(WorkspaceKind.CINEMA) }
            TrayActionItem(Icons.Outlined.PhotoLibrary, "Photos", LuminousViolet, "tray_photos", onPickPhoto)
            TrayActionItem(Icons.Outlined.AttachFile, "Files", NeonPink, "tray_files", onPickFile)
        }
    }
}

@Composable
private fun TrayActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .testTag(tag)
            .widthIn(min = 66.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun FloatingLivePillBar(
    botName: String,
    textDraft: String,
    onTextDraftChange: (String) -> Unit,
    callActive: Boolean,
    micMuted: Boolean,
    hasMicPermission: Boolean,
    trayExpanded: Boolean,
    onToggleTray: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCall: () -> Unit,
    onSubmitText: () -> Unit
) {
    val plusRotation by animateFloatAsState(
        targetValue = if (trayExpanded) 45f else 0f,
        animationSpec = tween(200),
        label = "plusRotation"
    )

    val borderColor = if (callActive) CyanGlow.copy(alpha = 0.42f) else GlassBorder

    Surface(
        shape = CircleShape,
        color = ObsidianElevated.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (callActive) 12.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("floating_live_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onToggleTray,
                modifier = Modifier.testTag("plus_tray_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_toggle_tray),
                    tint = TextPrimary,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(plusRotation)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (textDraft.isEmpty()) {
                    Text(
                        text = "Ask $botName...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = textDraft,
                    onValueChange = onTextDraftChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                    cursorBrush = SolidColor(ElectricCyan),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSubmitText() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_largus_input")
                )
            }

            if (textDraft.isNotBlank()) {
                IconButton(
                    onClick = onSubmitText,
                    modifier = Modifier
                        .testTag("send_message_button")
                        .clip(CircleShape)
                        .background(ElectricCyan.copy(alpha = 0.18f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_message),
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                val micActiveVisual = callActive && !micMuted && hasMicPermission
                IconButton(
                    onClick = onToggleMic,
                    modifier = Modifier
                        .testTag("pill_mic_button")
                        .clip(CircleShape)
                        .background(
                            if (micActiveVisual) ElectricCyan.copy(alpha = 0.18f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                ) {
                    Icon(
                        imageVector = if (micActiveVisual) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = stringResource(R.string.cd_toggle_mic),
                        tint = if (micActiveVisual) ElectricCyan else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleCall,
                modifier = Modifier
                    .testTag("call_toggle_button")
                    .clip(CircleShape)
                    .background(
                        if (callActive) RoseEnd.copy(alpha = 0.18f)
                        else EmeraldLive.copy(alpha = 0.22f)
                    )
            ) {
                Icon(
                    imageVector = if (callActive) Icons.Rounded.CallEnd else Icons.Rounded.Call,
                    contentDescription = if (callActive) stringResource(R.string.cd_end_call)
                    else stringResource(R.string.cd_start_call),
                    tint = if (callActive) RoseEnd else EmeraldLive,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
