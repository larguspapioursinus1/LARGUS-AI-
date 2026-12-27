package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LargusManuals
import com.example.data.VoicePersona
import com.example.data.WorkspaceKind
import com.example.ui.LargusUiState
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseEnd
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

private enum class SettingsTab(val label: String) {
    GENERAL("General & Voice"),
    WORKSPACE("Workspace"),
    BILLING("Billing"),
    PRIVACY("Memory & Privacy"),
    HELP("Help & Manuals")
}

@Composable
fun SettingsSheetOverlay(
    uiState: LargusUiState,
    onClose: () -> Unit,
    onUpdateBotIdentity: (String, com.example.data.BotPreset, String, Boolean) -> Unit,
    onSelectPersona: (VoicePersona, Boolean) -> Unit,
    onToggleAutoCall: (Boolean) -> Unit,
    onToggleSpeak: (Boolean) -> Unit,
    onToggleProbing: (Boolean) -> Unit,
    onWaveIntensityChange: (Float) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onOpenWorkspace: (WorkspaceKind) -> Unit,
    onReconnectCall: () -> Unit,
    onAddFact: (String) -> Unit,
    onDeleteFact: (String) -> Unit,
    onResetProfile: () -> Unit,
    onClearAllData: () -> Unit,
    onSignOut: () -> Unit,
    onShowToast: (String) -> Unit
) {
    BackHandler(onBack = onClose)
    var selectedTab by rememberSaveable { mutableStateOf(SettingsTab.GENERAL) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            color = ObsidianSurface.copy(alpha = 0.97f),
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .clickable(enabled = false, onClick = {})
                .testTag("settings_drawer")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            ElectricCyan.copy(alpha = 0.22f),
                                            LuminousViolet.copy(alpha = 0.22f)
                                        )
                                    )
                                )
                                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.settings_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.settings_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close_settings),
                            tint = TextSecondary
                        )
                    }
                }

                HorizontalDivider(color = GlassBorderSubtle)

                // Segmented Horizontal Tab Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsTab.entries.forEach { tab ->
                        val active = tab == selectedTab
                        Surface(
                            onClick = { selectedTab = tab },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) Color.White.copy(alpha = 0.11f) else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (active) ElectricCyan.copy(alpha = 0.32f) else Color.Transparent
                            ),
                            modifier = Modifier.testTag("settings_tab_${tab.name.lowercase()}")
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) TextPrimary else TextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = GlassBorderSubtle)

                // Tab Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (selectedTab) {
                        SettingsTab.GENERAL -> GeneralVoiceTab(
                            uiState = uiState,
                            onUpdateBotIdentity = onUpdateBotIdentity,
                            onSelectPersona = onSelectPersona,
                            onToggleAutoCall = onToggleAutoCall,
                            onToggleSpeak = onToggleSpeak,
                            onToggleProbing = onToggleProbing,
                            onWaveIntensityChange = onWaveIntensityChange,
                            onToggleReducedMotion = onToggleReducedMotion
                        )
                        SettingsTab.WORKSPACE -> WorkspaceBuildersTab(
                            onOpenWorkspace = onOpenWorkspace
                        )
                        SettingsTab.BILLING -> BillingAccountTab(
                            onShowToast = onShowToast
                        )
                        SettingsTab.PRIVACY -> MemoryPrivacyTab(
                            uiState = uiState,
                            onAddFact = onAddFact,
                            onDeleteFact = onDeleteFact,
                            onResetProfile = onResetProfile,
                            onClearAllData = onClearAllData,
                            onSignOut = onSignOut
                        )
                        SettingsTab.HELP -> HelpManualsTab(
                            onOpenWorkspace = onOpenWorkspace,
                            onReconnectCall = {
                                onClose()
                                onReconnectCall()
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun GeneralVoiceTab(
    uiState: LargusUiState,
    onUpdateBotIdentity: (String, com.example.data.BotPreset, String, Boolean) -> Unit,
    onSelectPersona: (VoicePersona, Boolean) -> Unit,
    onToggleAutoCall: (Boolean) -> Unit,
    onToggleSpeak: (Boolean) -> Unit,
    onToggleProbing: (Boolean) -> Unit,
    onWaveIntensityChange: (Float) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit
) {
    var botNameDraft by rememberSaveable(uiState.settings.botName) { mutableStateOf(uiState.settings.botName) }
    var selectedPreset by remember(uiState.settings.botPreset) { mutableStateOf(uiState.settings.botPreset) }
    var customPromptDraft by rememberSaveable(uiState.settings.customBotPrompt) { mutableStateOf(uiState.settings.customBotPrompt) }

    // Firebase AI Logic Live Engine Status Banner
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EmeraldLive.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, EmeraldLive.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = EmeraldLive,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Gemini Live Voice Bot Active",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = "Secured via Firebase AI Logic & App Check · Model: ${uiState.activeModelName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }

    // Bot Identity & Behavior Card
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, LuminousViolet.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Bot Identity & Role", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            OutlinedTextField(
                value = botNameDraft,
                onValueChange = { botNameDraft = it },
                label = { Text("Bot Name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bot_name_input")
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.example.data.BotPreset.entries.forEach { preset ->
                    val active = preset == selectedPreset
                    Surface(
                        onClick = { selectedPreset = preset },
                        shape = CircleShape,
                        color = if (active) LuminousViolet.copy(alpha = 0.24f) else ObsidianCard,
                        border = BorderStroke(1.dp, if (active) LuminousViolet else GlassBorderSubtle),
                        modifier = Modifier.testTag("bot_preset_${preset.id}")
                    ) {
                        Text(
                            text = preset.shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) TextPrimary else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = customPromptDraft,
                onValueChange = { customPromptDraft = it },
                label = { Text("Custom Bot Instructions (optional)") },
                placeholder = { Text("e.g., Speak warmly, keep replies brief, help manage my business...") },
                minLines = 2,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LuminousViolet,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bot_custom_prompt_input")
            )

            Button(
                onClick = { onUpdateBotIdentity(botNameDraft, selectedPreset, customPromptDraft, true) },
                colors = ButtonDefaults.buttonColors(containerColor = LuminousViolet, contentColor = TextPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apply_bot_identity_button")
            ) {
                Text("Apply Bot Persona & Reconnect")
            }
        }
    }

    // Voice Persona Selector (Koda Default)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.24f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Voice Persona · Powered by Gemini",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = uiState.settings.voicePersona.profileSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            VoicePersona.entries.forEach { persona ->
                val selected = persona == uiState.settings.voicePersona
                Surface(
                    onClick = { onSelectPersona(persona, false) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) ElectricCyan.copy(alpha = 0.14f) else ObsidianCard.copy(alpha = 0.65f),
                    border = BorderStroke(
                        1.dp,
                        if (selected) ElectricCyan.copy(alpha = 0.45f) else GlassBorderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_persona_${persona.id.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = persona.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) ElectricCyan else TextPrimary
                            )
                            Text(
                                text = persona.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (selected) {
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onSelectPersona(uiState.settings.voicePersona, true) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianVoid
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_voice_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = "Reconnect & Audition ${uiState.settings.voicePersona.displayName}",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    // Call Behavior Switches
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, GlassBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingToggleRow(
                title = "Auto-start call on open",
                subtitle = "Koda opens the live audio stream automatically when Largus launches.",
                checked = uiState.settings.autoStartCall,
                tag = "switch_auto_call",
                onCheckedChange = onToggleAutoCall
            )
            HorizontalDivider(color = GlassBorderSubtle)
            SettingToggleRow(
                title = "Speak responses aloud",
                subtitle = "Stream Koda's real-time Gemini audio playback through speaker/earpiece.",
                checked = uiState.settings.speakResponses,
                tag = "switch_speak_responses",
                onCheckedChange = onToggleSpeak
            )
            HorizontalDivider(color = GlassBorderSubtle)
            SettingToggleRow(
                title = "Subtle 9-month check-ins",
                subtitle = "Allow Koda to ask occasional polite questions to learn your preferences.",
                checked = uiState.settings.probingEnabled,
                tag = "switch_probing",
                onCheckedChange = onToggleProbing
            )
        }
    }

    // Display & Motion
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, GlassBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Wave intensity", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    text = String.format(Locale.US, "%.2fx", uiState.settings.waveIntensity),
                    style = MaterialTheme.typography.labelMedium,
                    color = LuminousViolet
                )
            }
            Slider(
                value = uiState.settings.waveIntensity,
                onValueChange = onWaveIntensityChange,
                valueRange = 0.5f..1.6f,
                colors = SliderDefaults.colors(
                    thumbColor = LuminousViolet,
                    activeTrackColor = LuminousViolet,
                    inactiveTrackColor = ObsidianCard
                )
            )
            HorizontalDivider(color = GlassBorderSubtle)
            SettingToggleRow(
                title = "Reduced motion",
                subtitle = "Calm the iridescent ribbon waveform for accessibility or battery saving.",
                checked = uiState.settings.reducedMotion,
                tag = "switch_reduced_motion",
                onCheckedChange = onToggleReducedMotion
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = ObsidianCard
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun WorkspaceBuildersTab(
    onOpenWorkspace: (WorkspaceKind) -> Unit
) {
    Text(
        text = "Launch any interactive module inside an embedded modal while staying on your live call with Koda.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )
    WorkspaceKind.entries.forEach { kind ->
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianElevated,
            border = BorderStroke(1.dp, GlassBorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(kind.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(kind.badge, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                }
                Text(kind.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Button(
                    onClick = { onOpenWorkspace(kind) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SapphireBlue.copy(alpha = 0.25f),
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launch_workspace_${kind.name.lowercase()}")
                ) {
                    Text("Open ${kind.shortLabel}", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun BillingAccountTab(
    onShowToast: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElectricCyan.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = EmeraldLive.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, EmeraldLive.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "PRO · ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldLive,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text("Renews Jan 26, 2027", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Text("Largus Pro Workspace", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Text(
                text = "Real-time Gemini Live voice streaming, local-first workspaces, and 9-month adaptive memory.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text("€499 / mo  ·  Excl. BTW", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, GlassBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("CURRENT CYCLE USAGE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            UsageBarRow("Live voice minutes", "1,420 / 5,000 min", 0.28f, ElectricCyan)
            UsageBarRow("AI workspace generations", "612 / 2,500 calls", 0.24f, LuminousViolet)
            UsageBarRow("Active workspace modules", "6 / 12 modules", 0.50f, EmeraldLive)
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { onShowToast("Billing portal opens in hosted SaaS deployment.") },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.weight(1f)
        ) {
            Text("Manage billing", color = TextPrimary)
        }
        Button(
            onClick = { onShowToast("Enterprise upgrade inquiry noted.") },
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text("Upgrade", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun UsageBarRow(label: String, value: String, progress: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            Text(value, style = MaterialTheme.typography.labelSmall, color = color)
        }
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = ObsidianCard,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryPrivacyTab(
    uiState: LargusUiState,
    onAddFact: (String) -> Unit,
    onDeleteFact: (String) -> Unit,
    onResetProfile: () -> Unit,
    onClearAllData: () -> Unit,
    onSignOut: () -> Unit
) {
    var factDraft by rememberSaveable { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, GlassBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("9-Month Adaptive Learning Profile", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Day ${uiState.learningDaysElapsed} of 270", style = MaterialTheme.typography.labelMedium, color = NeonPink)
                Text("${uiState.facts.size} facts stored", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            LinearProgressIndicator(
                progress = { uiState.learningProgressFraction },
                color = NeonPink,
                trackColor = ObsidianCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )

            if (uiState.facts.isEmpty()) {
                Text(
                    text = "No preferences stored yet. Add a note below so Koda personalizes your live briefings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.facts.forEach { fact ->
                        Surface(
                            shape = CircleShape,
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(fact.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                IconButton(
                                    onClick = { onDeleteFact(fact.id) },
                                    modifier = Modifier.testTag("delete_fact_${fact.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Delete preference",
                                        tint = RoseEnd,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = factDraft,
                    onValueChange = { factDraft = it },
                    placeholder = { Text("Add a preference or priority...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonPink,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_fact_input")
                )
                Button(
                    onClick = {
                        if (factDraft.isNotBlank()) {
                            onAddFact(factDraft)
                            factDraft = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_fact_button")
                ) {
                    Text("Add")
                }
            }

            OutlinedButton(
                onClick = onResetProfile,
                border = BorderStroke(1.dp, RoseEnd.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Reset 9-month profile", color = RoseEnd)
            }
        }
    }

    // Firebase Cloud Sync & Account Privacy Summary
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, GlassBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = EmeraldLive)
                Column {
                    Text("Firebase Cloud Sync & Privacy", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(
                        text = buildString {
                            append("Synced privately to your Google account")
                            if (!uiState.userEmail.isNullOrBlank()) {
                                append(" (${uiState.userEmail})")
                            }
                            append(" via Firebase Firestore.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            if (uiState.cloudSyncError != null) {
                Text(
                    text = uiState.cloudSyncError,
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseEnd
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatChip("Turns", uiState.transcriptHistory.size.toString(), Modifier.weight(1f))
                StatChip("Facts", uiState.facts.size.toString(), Modifier.weight(1f))
                StatChip("Notes", uiState.notes.size.toString(), Modifier.weight(1f))
            }

            OutlinedButton(
                onClick = {
                    if (!confirmClear) {
                        confirmClear = true
                    } else {
                        confirmClear = false
                        onClearAllData()
                    }
                },
                border = BorderStroke(1.dp, RoseEnd.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (confirmClear) "Tap again to confirm clearing all cloud data" else "Clear all cloud data",
                    color = RoseEnd
                )
            }

            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, GlassBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Text("Sign out", color = TextPrimary)
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, GlassBorderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun HelpManualsTab(
    onOpenWorkspace: (WorkspaceKind) -> Unit,
    onReconnectCall: () -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    var expandedId by rememberSaveable { mutableStateOf("m1") }

    OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextSecondary) },
        placeholder = { Text("Search manuals (Koda, Polder, Woo, App Maker...)", style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = GlassBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("manual_search_input")
    )

    val q = search.trim().lowercase()
    val filtered = remember(q) {
        LargusManuals.all.filter {
            q.isEmpty() || it.title.lowercase().contains(q) || it.body.lowercase().contains(q) || it.tags.contains(q)
        }
    }

    if (filtered.isEmpty()) {
        Text(
            text = "No matching help articles found.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    } else {
        filtered.forEach { manual ->
            val open = expandedId == manual.id
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, if (open) ElectricCyan.copy(alpha = 0.28f) else GlassBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedId = if (open) "" else manual.id }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = manual.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    }
                    if (open) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(manual.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (manual.workspaceKind != null) onOpenWorkspace(manual.workspaceKind)
                                else onReconnectCall()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan.copy(alpha = 0.2f),
                                contentColor = ElectricCyan
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(manual.actionLabel, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
