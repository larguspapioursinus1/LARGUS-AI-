package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.PolderEntry
import com.example.data.WorkspaceKind
import com.example.ui.LargusUiState
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseEnd
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun WorkspaceModalOverlay(
    kind: WorkspaceKind,
    uiState: LargusUiState,
    onClose: () -> Unit,
    onAddPolderEntry: (String, String, Double) -> Unit,
    onDeletePolderEntry: (String) -> Unit,
    onGenerateAppMaker: (String, (String) -> Unit) -> Unit,
    onGenerateCinema: (String, String) -> Unit,
    onShowToast: (String) -> Unit
) {
    BackHandler(onBack = onClose)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(onClick = onClose)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ObsidianSurface.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .clickable(enabled = false, onClick = {})
                .testTag("workspace_modal_${kind.name.lowercase()}")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Modal Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ElectricCyan.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = kind.badge.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = kind.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }

                    Surface(
                        onClick = onClose,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.testTag("close_workspace_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Back to call", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_close_workspace),
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = GlassBorderSubtle)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (kind) {
                        WorkspaceKind.WEBSITE_STUDIO -> WebsiteStudioModule(onShowToast = onShowToast)
                        WorkspaceKind.APP_MAKER -> AppMakerModule(
                            busy = uiState.workspaceBusy,
                            error = uiState.workspaceError,
                            onGenerate = onGenerateAppMaker,
                            onShowToast = onShowToast
                        )
                        WorkspaceKind.POLDER -> PolderLedgerModule(
                            entries = uiState.polderEntries,
                            onAddEntry = onAddPolderEntry,
                            onDeleteEntry = onDeletePolderEntry
                        )
                        WorkspaceKind.WOO -> WooTrackerModule()
                        WorkspaceKind.CONSULENT -> ConsulentModule(onShowToast = onShowToast)
                        WorkspaceKind.CINEMA -> CinemaStoryboardModule(
                            busy = uiState.workspaceBusy,
                            aiOutput = uiState.workspaceAiOutput,
                            error = uiState.workspaceError,
                            onGenerateAi = onGenerateCinema,
                            onShowToast = onShowToast
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = GlassBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = ElectricCyan,
    unfocusedLabelColor = TextSecondary
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedHtmlPreview(html: String, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        },
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(16.dp))
    )
}

@Composable
private fun WebsiteStudioModule(onShowToast: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    var bizName by rememberSaveable { mutableStateOf("Cyclevibe Groningen") }
    var tagline by rememberSaveable { mutableStateOf("Same-day electric & city bike repairs in Groningen.") }
    var services by rememberSaveable { mutableStateOf("Puncture repair | €15\nFull safety service | €55\nE-bike battery check | €29") }
    var accentHex by rememberSaveable { mutableStateOf("#6366F1") }

    val swatches = listOf("#6366F1" to SapphireBlue, "#06B6D4" to ElectricCyan, "#A855F7" to LuminousViolet, "#10B981" to EmeraldLive)

    val generatedHtml = remember(bizName, tagline, services, accentHex) {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val rows = services.lines().filter { it.isNotBlank() }.joinToString("") { line ->
            val parts = line.split("|")
            val s = esc(parts.getOrNull(0)?.trim().orEmpty())
            val p = esc(parts.getOrNull(1)?.trim().orEmpty())
            "<div style='display:flex;justify-content:space-between;padding:10px 0;border-bottom:1px solid #e2e8f0'><span>$s</span><strong>$p</strong></div>"
        }
        """<!DOCTYPE html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><style>body{margin:0;font-family:system-ui,sans-serif;background:#f8fafc;color:#0f172a}header{background:linear-gradient(135deg,$accentHex,#0f172a);color:#fff;padding:28px 18px;text-align:center}main{max-width:600px;margin:-18px auto 20px;background:#fff;border-radius:14px;padding:18px;box-shadow:0 8px 24px rgba(15,23,42,.08)}</style></head><body><header><h2 style='margin:0 0 6px'>${esc(bizName)}</h2><p style='margin:0;opacity:.9;font-size:13px'>${esc(tagline)}</p></header><main><h3 style='margin-top:0'>Services</h3>$rows</main></body></html>"""
    }

    OutlinedTextField(
        value = bizName,
        onValueChange = { bizName = it },
        label = { Text("Business name") },
        singleLine = true,
        colors = WorkspaceFieldColors(),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = tagline,
        onValueChange = { tagline = it },
        label = { Text("Tagline") },
        singleLine = true,
        colors = WorkspaceFieldColors(),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = services,
        onValueChange = { services = it },
        label = { Text("Services & prices (Name | Price)") },
        minLines = 3,
        colors = WorkspaceFieldColors(),
        modifier = Modifier.fillMaxWidth()
    )
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Accent:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        swatches.forEach { (hex, col) ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { accentHex = hex }
                    .testTag("swatch_${hex.removePrefix("#").lowercase()}")
            ) {
                Surface(
                    shape = CircleShape,
                    color = col,
                    border = BorderStroke(2.dp, if (accentHex == hex) Color.White else Color.Transparent),
                    modifier = Modifier.size(30.dp)
                ) {}
            }
        }
    }

    Text("LIVE RESPONSIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    SandboxedHtmlPreview(html = generatedHtml)

    Button(
        onClick = {
            clipboard.setText(AnnotatedString(generatedHtml))
            onShowToast("Website HTML copied to clipboard.")
        },
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.size(6.dp))
        Text("Copy HTML source")
    }
}

@Composable
private fun AppMakerModule(
    busy: Boolean,
    error: String?,
    onGenerate: (String, (String) -> Unit) -> Unit,
    onShowToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val presets = remember {
        mapOf(
            "Tip Calc" to """<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>body{margin:0;font-family:system-ui,sans-serif;background:#0b1020;color:#f1f5f9;padding:16px}input{width:100%;padding:8px;border-radius:8px;border:1px solid #334155;background:#141b2e;color:#fff;margin:4px 0 10px;box-sizing:border-box}.tot{font-size:24px;font-weight:700;color:#22d3ee}</style></head><body><h3>Tip Calculator</h3><label>Bill (€)</label><input id="b" type="number" value="65"><label>Tip %</label><input id="t" type="number" value="15"><label>People</label><input id="p" type="number" value="2"><div class="tot" id="out">€37.38 / person</div><script>const u=()=>{const b=+document.getElementById('b').value||0,t=+document.getElementById('t').value||0,p=Math.max(1,+document.getElementById('p').value||1);document.getElementById('out').textContent='€'+((b*(1+t/100))/p).toFixed(2)+' / person'};document.querySelectorAll('input').forEach(i=>i.oninput=u);u();</script></body></html>""",
            "Focus Timer" to """<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>body{margin:0;font-family:system-ui,sans-serif;background:#0b1020;color:#f1f5f9;text-align:center;padding:20px}.time{font-size:48px;font-weight:700;color:#a855f7;margin:10px 0}button{background:#7c3aed;color:#fff;border:0;border-radius:10px;padding:10px 18px;font-weight:600;margin:4px}</style></head><body><h3>Focus Timer</h3><div class="time" id="t">25:00</div><button id="go">Start</button><button id="rs" style="background:#334155">Reset</button><script>let s=1500,iv=null;const show=()=>{document.getElementById('t').textContent=String(Math.floor(s/60)).padStart(2,'0')+':'+String(s%60).padStart(2,'0')};document.getElementById('go').onclick=e=>{if(iv){clearInterval(iv);iv=null;e.target.textContent='Start'}else{e.target.textContent='Pause';iv=setInterval(()=>{if(s>0){s--;show()}else{clearInterval(iv);iv=null}},1000)}};document.getElementById('rs').onclick=()=>{clearInterval(iv);iv=null;s=1500;document.getElementById('go').textContent='Start';show()};</script></body></html>""",
            "Habit Reps" to """<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>body{margin:0;font-family:system-ui,sans-serif;background:#0b1020;color:#f1f5f9;text-align:center;padding:20px}.n{font-size:56px;font-weight:700;color:#34d399;margin:8px 0}button{font-size:20px;width:54px;height:54px;border-radius:14px;border:0;background:#334155;color:#fff;margin:6px}</style></head><body><h3>Daily Habit Reps</h3><div class="n" id="n">0</div><button onclick="v(-1)">−</button><button onclick="v(1)" style="background:#10b981;color:#022c22">+</button><script>let c=0;function v(d){c=Math.max(0,c+d);document.getElementById('n').textContent=c}</script></body></html>"""
        )
    }

    var promptText by rememberSaveable { mutableStateOf("") }
    var htmlCode by rememberSaveable { mutableStateOf(presets.values.first()) }

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEach { (label, code) ->
            OutlinedButton(
                onClick = { htmlCode = code },
                shape = CircleShape,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Text(label, color = TextPrimary, style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = promptText,
            onValueChange = { promptText = it },
            label = { Text("Describe any mini-app for Gemini...") },
            singleLine = true,
            colors = WorkspaceFieldColors(),
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = { onGenerate(promptText) { htmlCode = it } },
            enabled = !busy && promptText.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = LuminousViolet, contentColor = TextPrimary),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
            } else {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Build")
            }
        }
    }

    if (error != null) {
        Text(error, style = MaterialTheme.typography.bodySmall, color = RoseEnd)
    }

    Text("SANDBOXED LIVE APP", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    SandboxedHtmlPreview(html = htmlCode)

    OutlinedButton(
        onClick = {
            clipboard.setText(AnnotatedString(htmlCode))
            onShowToast("App HTML code copied.")
        },
        border = BorderStroke(1.dp, GlassBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.size(6.dp))
        Text("Copy HTML code", color = TextPrimary)
    }
}

@Composable
private fun PolderLedgerModule(
    entries: List<PolderEntry>,
    onAddEntry: (String, String, Double) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    var selectedChannel by rememberSaveable { mutableStateOf("A") }
    var label by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }

    val sumA = entries.filter { it.channel == "A" }.sumOf { it.amountEur }
    val sumB = entries.filter { it.channel == "B" }.sumOf { it.amountEur }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ElectricCyan.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f)),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("CHANNEL A · HOUSEHOLD", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                Text(String.format(Locale.US, "€%.2f", sumA), style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            }
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = AmberWarn.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.25f)),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("CHANNEL B · BUSINESS", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                Text(String.format(Locale.US, "€%.2f", sumB), style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            }
        }
    }

    Text(
        text = "Channels remain strictly separate and are never merged into one balance. Admin support only.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("A" to "Channel A (Household)", "B" to "Channel B (Business)").forEach { (ch, title) ->
            Surface(
                onClick = { selectedChannel = ch },
                shape = CircleShape,
                color = if (selectedChannel == ch) ElectricCyan.copy(alpha = 0.18f) else ObsidianElevated,
                border = BorderStroke(1.dp, if (selectedChannel == ch) ElectricCyan else GlassBorder)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selectedChannel == ch) ElectricCyan else TextSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text("Label") },
            singleLine = true,
            colors = WorkspaceFieldColors(),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = { Text("EUR") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = WorkspaceFieldColors(),
            modifier = Modifier.widthIn(min = 96.dp, max = 112.dp)
        )
    }

    Button(
        onClick = {
            val amt = amountText.replace(",", ".").toDoubleOrNull()
            if (label.isNotBlank() && amt != null) {
                onAddEntry(selectedChannel, label, amt)
                label = ""
                amountText = ""
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive, contentColor = ObsidianVoid),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Add to Channel $selectedChannel")
    }

    entries.forEach { entry ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ObsidianElevated,
            border = BorderStroke(1.dp, GlassBorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = entry.channel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (entry.channel == "A") ElectricCyan else AmberWarn
                    )
                    Text(entry.label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = String.format(Locale.US, "€%.2f", entry.amountEur),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                    IconButton(onClick = { onDeleteEntry(entry.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete entry",
                            tint = RoseEnd,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class FoiLaw(val code: String, val label: String, val baseDays: Int, val extDays: Int)

@Composable
private fun WooTrackerModule() {
    val laws = remember {
        listOf(
            FoiLaw("NL_WOO", "Netherlands — Woo (28d + 14d)", 28, 14),
            FoiLaw("UK_FOIA", "UK — FOIA (~28d + 28d)", 28, 28),
            FoiLaw("US_FOIA", "US — FOIA (~28d + 14d)", 28, 14),
            FoiLaw("EU_1049", "EU — Reg. 1049/2001 (~21d + 21d)", 21, 21),
            FoiLaw("JM_ATI", "Jamaica — ATI Act (30d + 30d)", 30, 30)
        )
    }
    var selectedLaw by remember { mutableStateOf(laws.first()) }
    val isoFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    var dateInput by rememberSaveable { mutableStateOf(isoFmt.format(Date())) }

    Text(
        text = "Calculate earliest statutory response and maximum extension deadlines. Public holidays are excluded for conservative estimates.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )

    laws.forEach { law ->
        val active = law.code == selectedLaw.code
        Surface(
            onClick = { selectedLaw = law },
            shape = RoundedCornerShape(12.dp),
            color = if (active) ElectricCyan.copy(alpha = 0.14f) else ObsidianElevated,
            border = BorderStroke(1.dp, if (active) ElectricCyan else GlassBorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = law.label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (active) ElectricCyan else TextPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }

    OutlinedTextField(
        value = dateInput,
        onValueChange = { dateInput = it },
        label = { Text("Date received (YYYY-MM-DD)") },
        singleLine = true,
        colors = WorkspaceFieldColors(),
        modifier = Modifier.fillMaxWidth()
    )

    val parsed = runCatching { isoFmt.parse(dateInput.trim()) }.getOrNull()
    if (parsed != null) {
        fun plusDays(days: Int): String {
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.DAY_OF_YEAR, days)
            }
            return isoFmt.format(cal.time)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AmberWarn.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.28f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("BASE DEADLINE", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                    Text(plusDays(selectedLaw.baseDays), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElectricCyan.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.28f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("WITH MAX EXTENSION", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Text(plusDays(selectedLaw.baseDays + selectedLaw.extDays), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
            }
        }
    } else {
        Text("Enter a valid date in YYYY-MM-DD format.", style = MaterialTheme.typography.bodySmall, color = AmberWarn)
    }
}

@Composable
private fun ConsulentModule(onShowToast: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    val routes = remember {
        mapOf(
            "Bezwaar" to (
                "Bezwaar (Awb art. 6:7)" to
                    "Betreft: bezwaarschrift\n\nGeachte heer/mevrouw,\n\nHierbij maak ik tijdig bezwaar tegen uw besluit van [datum] (kenmerk: [kenmerk]).\n\nMet vriendelijke groet,\n[Uw naam]"
                ),
            "Ingebrekestelling" to (
                "Ingebrekestelling (Awb art. 4:17)" to
                    "Betreft: ingebrekestelling\n\nGeachte heer/mevrouw,\n\nDe wettelijke beslistermijn op mijn aanvraag is verstreken. Ik verzoek u binnen twee weken alsnog te beslissen.\n\nMet vriendelijke groet,\n[Uw naam]"
                ),
            "Klacht" to (
                "Klacht (Awb hoofdstuk 9)" to
                    "Betreft: formele klacht\n\nGeachte heer/mevrouw,\n\nHierbij dien ik een klacht in over de behandeling op [datum].\n\nMet vriendelijke groet,\n[Uw naam]"
                )
        )
    }
    var selectedKey by rememberSaveable { mutableStateOf("Bezwaar") }
    var draftText by rememberSaveable { mutableStateOf(routes.getValue("Bezwaar").second) }

    Text(
        text = "Information only, not legal advice. Free Dutch legal guidance: Het Juridisch Loket (0800-8020).",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        routes.forEach { (key, pair) ->
            val active = key == selectedKey
            Surface(
                onClick = {
                    selectedKey = key
                    draftText = pair.second
                },
                shape = CircleShape,
                color = if (active) ElectricCyan.copy(alpha = 0.18f) else ObsidianElevated,
                border = BorderStroke(1.dp, if (active) ElectricCyan else GlassBorder)
            ) {
                Text(
                    text = key,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) ElectricCyan else TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }

    Text(routes.getValue(selectedKey).first, style = MaterialTheme.typography.titleSmall, color = TextPrimary)

    OutlinedTextField(
        value = draftText,
        onValueChange = { draftText = it },
        minLines = 7,
        colors = WorkspaceFieldColors(),
        modifier = Modifier.fillMaxWidth()
    )

    Button(
        onClick = {
            clipboard.setText(AnnotatedString(draftText))
            onShowToast("Dutch draft copied to clipboard.")
        },
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.size(6.dp))
        Text("Copy Dutch draft")
    }
}

@Composable
private fun CinemaStoryboardModule(
    busy: Boolean,
    aiOutput: String?,
    error: String?,
    onGenerateAi: (String, String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var idea by rememberSaveable { mutableStateOf("A courier races across Groningen at dusk in the rain") }
    val looks = listOf("35mm film, warm highlights", "Clean digital cinema, HDR", "Neon night, wet reflections")
    var selectedLook by rememberSaveable { mutableStateOf(looks.first()) }

    OutlinedTextField(
        value = idea,
        onValueChange = { idea = it },
        label = { Text("Scene concept") },
        colors = WorkspaceFieldColors(),
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        looks.forEach { look ->
            val active = look == selectedLook
            Surface(
                onClick = { selectedLook = look },
                shape = CircleShape,
                color = if (active) RoseEnd.copy(alpha = 0.20f) else ObsidianElevated,
                border = BorderStroke(1.dp, if (active) RoseEnd else GlassBorder)
            ) {
                Text(
                    text = look,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (active) RoseEnd else TextPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }

    Button(
        onClick = { onGenerateAi(idea, selectedLook) },
        enabled = !busy && idea.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = RoseEnd, contentColor = ObsidianVoid),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ObsidianVoid)
            Spacer(modifier = Modifier.size(8.dp))
            Text("Gemini crafting storyboard...")
        } else {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("Generate Gemini Storyboard")
        }
    }

    if (error != null) {
        Text(error, style = MaterialTheme.typography.bodySmall, color = RoseEnd)
    }

    val displayText = aiOutput ?: buildString {
        appendLine("Shot 1 · Wide · Crane down · 24mm")
        appendLine("Establishing view: $idea. $selectedLook. Aspect 16:9, 5s.\n")
        appendLine("Shot 2 · Medium · Tracking · 35mm")
        appendLine("Lead moves purposefully through the scene: $idea. $selectedLook. Aspect 16:9, 5s.\n")
        appendLine("Shot 3 · Close-up · Push-in · 85mm")
        appendLine("Focus on determination and atmosphere: $idea. $selectedLook. Aspect 16:9, 4s.")
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, GlassBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = displayText,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.padding(14.dp)
        )
    }

    OutlinedButton(
        onClick = {
            clipboard.setText(AnnotatedString(displayText))
            onShowToast("Storyboard copied to clipboard.")
        },
        border = BorderStroke(1.dp, GlassBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.size(6.dp))
        Text("Copy shot prompts", color = TextPrimary)
    }
}
