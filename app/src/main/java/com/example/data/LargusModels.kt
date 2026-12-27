package com.example.data

enum class VoicePersona(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val primaryGeminiVoice: String,
    val fallbackGeminiVoice: String,
    val profileSummary: String
) {
    KODA(
        id = "Koda",
        displayName = "Koda",
        subtitle = "African American Male · Deep Baritone",
        primaryGeminiVoice = "Koda",
        fallbackGeminiVoice = "Orus",
        profileSummary = "Koda · Warm, resonant deep baritone · Real-time Gemini Live"
    ),
    ORUS(
        id = "Orus",
        displayName = "Orus",
        subtitle = "Firm Composed Baritone",
        primaryGeminiVoice = "Orus",
        fallbackGeminiVoice = "Orus",
        profileSummary = "Orus · Firm, steady executive baritone · Real-time Gemini Live"
    ),
    CHARON(
        id = "Charon",
        displayName = "Charon",
        subtitle = "Warm Conversational Male",
        primaryGeminiVoice = "Charon",
        fallbackGeminiVoice = "Charon",
        profileSummary = "Charon · Smooth, reassuring conversational tone · Real-time Gemini Live"
    ),
    FENRIR(
        id = "Fenrir",
        displayName = "Fenrir",
        subtitle = "Executive Crisp Baritone",
        primaryGeminiVoice = "Fenrir",
        fallbackGeminiVoice = "Fenrir",
        profileSummary = "Fenrir · Crisp, measured executive delivery · Real-time Gemini Live"
    );

    companion object {
        fun fromId(id: String?): VoicePersona =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: KODA
    }
}

enum class BotPreset(
    val id: String,
    val title: String,
    val shortLabel: String,
    val roleDirective: String
) {
    MAJORDOMO(
        id = "majordomo",
        title = "Executive Concierge",
        shortLabel = "Concierge",
        roleDirective = "Act as a warm, loyal, composed personal majordomo and executive concierge bot. Anticipate needs, organize tasks, and speak with calm clarity."
    ),
    ASSISTANT(
        id = "assistant",
        title = "Daily Task Bot",
        shortLabel = "Task Bot",
        roleDirective = "Act as a crisp, proactive personal productivity bot. Help capture tasks, prioritize deadlines, run daily briefings, and keep answers concise and action-oriented."
    ),
    COMPANION(
        id = "companion",
        title = "Warm Companion",
        shortLabel = "Companion",
        roleDirective = "Act as a warm, charming, natural conversational voice bot. Listen deeply, respond with genuine warmth, wit, and relaxed human rhythm."
    ),
    BUILDER(
        id = "builder",
        title = "Tech & Builder Bot",
        shortLabel = "Builder",
        roleDirective = "Act as a pragmatic startup, software, and creative builder bot. Help brainstorm apps, websites, scripts, and business decisions step by step."
    );

    companion object {
        fun fromId(id: String?): BotPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MAJORDOMO
    }
}

enum class StageViewMode {
    BOT_CHAT,
    VOICE_STAGE
}

enum class CallMode {
    CONNECTING,
    LISTENING,
    THINKING,
    SPEAKING,
    MUTED,
    ENDED,
    ERROR
}

data class LargusSettings(
    val botName: String = "Koda",
    val botPreset: BotPreset = BotPreset.MAJORDOMO,
    val customBotPrompt: String = "",
    val voicePersona: VoicePersona = VoicePersona.KODA,
    val autoStartCall: Boolean = true,
    val speakResponses: Boolean = true,
    val probingEnabled: Boolean = true,
    val waveIntensity: Float = 1.0f,
    val reducedMotion: Boolean = false
)

data class BotTask(
    val id: String,
    val title: String,
    val completed: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class LearnedFact(
    val id: String,
    val text: String,
    val createdAtMs: Long
)

data class PolderEntry(
    val id: String,
    val channel: String, // "A" (Household) or "B" (Business)
    val label: String,
    val amountEur: Double
)

data class SessionNote(
    val id: String,
    val text: String,
    val createdAtMs: Long
)

data class TranscriptTurn(
    val id: String,
    val role: String, // "user", "koda", or "system"
    val text: String,
    val timestampMs: Long
)

enum class WorkspaceKind(
    val badge: String,
    val title: String,
    val shortLabel: String,
    val description: String
) {
    WEBSITE_STUDIO(
        badge = "Largus III",
        title = "Website Studio",
        shortLabel = "Website Studio",
        description = "Multi-section site planner & live HTML preview with custom accent colors and instant copy."
    ),
    APP_MAKER(
        badge = "Sandbox",
        title = "App Maker",
        shortLabel = "App Maker",
        description = "Prompt-to-app single-file generator with presets, Gemini code synthesis, and live preview."
    ),
    POLDER(
        badge = "Largus I",
        title = "Bbz Rules / Polder",
        shortLabel = "Polder",
        description = "Two-channel ledger (Channel A Household vs Channel B Business) kept strictly separate."
    ),
    WOO(
        badge = "Largus IV",
        title = "Woo / FOI Tracker",
        shortLabel = "Woo Tracker",
        description = "Statutory deadline calculator for Dutch Woo, UK/US FOIA, EU 1049/2001, and Jamaica ATI."
    ),
    CONSULENT(
        badge = "Largus V",
        title = "Consulent",
        shortLabel = "Consulent",
        description = "Awb bezwaar, ingebrekestelling, and complaint route selector with Dutch draft generator."
    ),
    CINEMA(
        badge = "Largus VI",
        title = "Cinema Storyboard",
        shortLabel = "Cinema",
        description = "Structured storyboard shot planner with lens, camera movement, lighting, and AI prompt crafting."
    )
}

data class ManualItem(
    val id: String,
    val title: String,
    val tags: String,
    val body: String,
    val actionLabel: String,
    val workspaceKind: WorkspaceKind? = null
)

object LargusManuals {
    val all = listOf(
        ManualItem(
            id = "m1",
            title = "1. Koda Voice Bot & Slash Commands",
            tags = "call voice bot gemini live koda baritone greeting streaming audio commands tasks remember",
            body = "Koda opens the live audio call automatically and logs your full conversation in Bot View. Use voice or commands like \"/task Call client\", \"/remember I prefer brief answers\", \"/briefing\", or switch to Stage View anytime.",
            actionLabel = "Reconnect Bot",
            workspaceKind = null
        ),
        ManualItem(
            id = "m2",
            title = "2. Website Studio (Largus III)",
            tags = "website studio html builder landing page preview",
            body = "Plan and generate a responsive multi-section business website with live preview, custom accent colors, pricing lines, and one-tap HTML copy directly inside the embedded workspace.",
            actionLabel = "Open Studio",
            workspaceKind = WorkspaceKind.WEBSITE_STUDIO
        ),
        ManualItem(
            id = "m3",
            title = "3. App Maker (Prompt-to-App)",
            tags = "app maker builder calculator pomodoro tracker sandbox gemini",
            body = "Pick a preset template or describe any utility app for Gemini to synthesize a single-file interactive HTML app running in a sandboxed live preview.",
            actionLabel = "Open App Maker",
            workspaceKind = WorkspaceKind.APP_MAKER
        ),
        ManualItem(
            id = "m4",
            title = "4. Bbz Rules / Polder Ledger",
            tags = "bbz btw polder bookkeeping household business ledger",
            body = "Strictly separates Channel A (Household & Benefits) from Channel B (Business) so household and business funds are never merged into one balance.",
            actionLabel = "Launch Polder",
            workspaceKind = WorkspaceKind.POLDER
        ),
        ManualItem(
            id = "m5",
            title = "5. Woo / FOI / ATI Deadline Tracker",
            tags = "woo foia ati deadline wet open overheid calculator",
            body = "Compute statutory earliest deadlines for Dutch Woo (28 + 14 days), UK/US FOIA, EU Regulation 1049/2001, and Jamaica ATI Act requests.",
            actionLabel = "Launch Tracker",
            workspaceKind = WorkspaceKind.WOO
        ),
        ManualItem(
            id = "m6",
            title = "6. Consulent (Dutch Bureaucracy Routes)",
            tags = "consulent awb bezwaar klacht ingebrekestelling dutch",
            body = "Select your Awb route—Bezwaar, Ingebrekestelling, or Klacht—and generate a ready-to-copy Dutch draft letter.",
            actionLabel = "Launch Consulent",
            workspaceKind = WorkspaceKind.CONSULENT
        ),
        ManualItem(
            id = "m7",
            title = "7. Cinema Storyboard & Prompts",
            tags = "cinema video storyboard prompt camera lens lighting",
            body = "Build a structured shot list with shot type, camera move, lens, lighting, and ready-to-paste prompts, optionally expanded by Gemini.",
            actionLabel = "Launch Cinema",
            workspaceKind = WorkspaceKind.CINEMA
        )
    )
}
