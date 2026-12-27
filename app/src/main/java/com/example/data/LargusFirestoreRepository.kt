package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    val userId: String = "",
    val botName: String = "Koda",
    val botPreset: String = BotPreset.MAJORDOMO.id,
    val customBotPrompt: String = "",
    val voicePersona: String = VoicePersona.KODA.id,
    val autoStartCall: Boolean = true,
    val speakResponses: Boolean = true,
    val probingEnabled: Boolean = true,
    val waveIntensity: Double = 1.0,
    val reducedMotion: Boolean = false,
    val learningStartMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BotTaskDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearnedFactDoc(
    @DocumentId val id: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PolderEntryDoc(
    @DocumentId val id: String = "",
    val channel: String = "A",
    val label: String = "",
    val amountEur: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SessionNoteDoc(
    @DocumentId val id: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TranscriptTurnDoc(
    @DocumentId val id: String = "",
    val role: String = "koda",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class UserProfileSnapshot(
    val settings: LargusSettings,
    val learningStartMs: Long
)

class LargusFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    // Convenience constructor resolving the provisioned named database ID
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user Firestore access." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- REALTIME OBSERVERS (Scoped under /users/{uid}) ---

    fun observeProfile(userId: String): Flow<UserProfileSnapshot> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    val doc = snapshot.toObject(
                        UserProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (doc == null) {
                        UserProfileSnapshot(
                            settings = LargusSettings(),
                            learningStartMs = System.currentTimeMillis()
                        )
                    } else {
                        UserProfileSnapshot(
                            settings = LargusSettings(
                                botName = doc.botName.ifBlank { "Koda" },
                                botPreset = BotPreset.fromId(doc.botPreset),
                                customBotPrompt = doc.customBotPrompt,
                                voicePersona = VoicePersona.fromId(doc.voicePersona),
                                autoStartCall = doc.autoStartCall,
                                speakResponses = doc.speakResponses,
                                probingEnabled = doc.probingEnabled,
                                waveIntensity = doc.waveIntensity.toFloat().coerceIn(0.5f, 1.6f),
                                reducedMotion = doc.reducedMotion
                            ),
                            learningStartMs = if (doc.learningStartMs > 0L) doc.learningStartMs else System.currentTimeMillis()
                        )
                    }
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeTasks(userId: String): Flow<List<BotTask>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/tasks"
        emitAll(
            userDoc(uid).collection("tasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BotTaskDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { doc ->
                        BotTask(
                            id = doc.id,
                            title = doc.title,
                            completed = doc.completed,
                            createdAtMs = (doc.createdAt ?: Timestamp.now()).toDate().time
                        )
                    }
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeFacts(userId: String): Flow<List<LearnedFact>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/facts"
        emitAll(
            userDoc(uid).collection("facts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LearnedFactDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { doc ->
                        LearnedFact(
                            id = doc.id,
                            text = doc.text,
                            createdAtMs = (doc.createdAt ?: Timestamp.now()).toDate().time
                        )
                    }
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePolderEntries(userId: String): Flow<List<PolderEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/polder_entries"
        emitAll(
            userDoc(uid).collection("polder_entries")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PolderEntryDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { doc ->
                        PolderEntry(
                            id = doc.id,
                            channel = if (doc.channel == "B") "B" else "A",
                            label = doc.label,
                            amountEur = doc.amountEur
                        )
                    }
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeNotes(userId: String): Flow<List<SessionNote>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/notes"
        emitAll(
            userDoc(uid).collection("notes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SessionNoteDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { doc ->
                        SessionNote(
                            id = doc.id,
                            text = doc.text,
                            createdAtMs = (doc.createdAt ?: Timestamp.now()).toDate().time
                        )
                    }
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTranscripts(userId: String): Flow<List<TranscriptTurn>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transcripts"
        emitAll(
            userDoc(uid).collection("transcripts")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TranscriptTurnDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { doc ->
                        TranscriptTurn(
                            id = doc.id,
                            role = if (doc.role in setOf("user", "koda", "system")) doc.role else "koda",
                            text = doc.text,
                            timestampMs = (doc.createdAt ?: Timestamp.now()).toDate().time
                        )
                    }
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logScopedStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: error
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    // --- PROFILE & SETTINGS MUTATIONS ---

    suspend fun ensureProfileExists(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(buildFullProfilePayload(uid, LargusSettings(), System.currentTimeMillis())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSettings(
        userId: String,
        settings: LargusSettings,
        learningStartMs: Long
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val sanitized = sanitizeSettings(settings)
            val safeLearningStart = if (learningStartMs > 0L) learningStartMs else System.currentTimeMillis()
            val ref = userDoc(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "botName" to sanitized.botName,
                        "botPreset" to sanitized.botPreset.id,
                        "customBotPrompt" to sanitized.customBotPrompt,
                        "voicePersona" to sanitized.voicePersona.id,
                        "autoStartCall" to sanitized.autoStartCall,
                        "speakResponses" to sanitized.speakResponses,
                        "probingEnabled" to sanitized.probingEnabled,
                        "waveIntensity" to sanitized.waveIntensity.toDouble(),
                        "reducedMotion" to sanitized.reducedMotion,
                        "learningStartMs" to safeLearningStart,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(buildFullProfilePayload(uid, sanitized, safeLearningStart)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun sanitizeSettings(settings: LargusSettings): LargusSettings = settings.copy(
        botName = settings.botName.trim().ifBlank { "Koda" }.take(40),
        customBotPrompt = settings.customBotPrompt.trim().take(500),
        waveIntensity = settings.waveIntensity.coerceIn(0.5f, 1.6f)
    )

    private fun buildFullProfilePayload(
        uid: String,
        settings: LargusSettings,
        learningStartMs: Long
    ): Map<String, Any> {
        val safe = sanitizeSettings(settings)
        return mapOf(
            "userId" to uid,
            "botName" to safe.botName,
            "botPreset" to safe.botPreset.id,
            "customBotPrompt" to safe.customBotPrompt,
            "voicePersona" to safe.voicePersona.id,
            "autoStartCall" to safe.autoStartCall,
            "speakResponses" to safe.speakResponses,
            "probingEnabled" to safe.probingEnabled,
            "waveIntensity" to safe.waveIntensity.toDouble(),
            "reducedMotion" to safe.reducedMotion,
            "learningStartMs" to learningStartMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    // --- BOT TASKS MUTATIONS ---

    suspend fun addTask(userId: String, rawTitle: String): Result<BotTask> {
        var docPath = "users/$userId/tasks"
        return try {
            val uid = requireUserId(userId)
            val title = rawTitle.trim().take(200)
            require(title.isNotEmpty()) { "Task title must not be blank." }
            val ref = userDoc(uid).collection("tasks").document()
            docPath = ref.path
            val payload = mapOf(
                "title" to title,
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(BotTask(id = ref.id, title = title, completed = false, createdAtMs = System.currentTimeMillis()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTask(userId: String, taskId: String, nextCompleted: Boolean): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID must not be blank." }
            userDoc(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "completed" to nextCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID must not be blank." }
            userDoc(uid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 9-MONTH ADAPTIVE MEMORY FACTS ---

    suspend fun addFact(userId: String, rawText: String): Result<Unit> {
        var docPath = "users/$userId/facts"
        return try {
            val uid = requireUserId(userId)
            val text = rawText.trim().take(300)
            require(text.isNotEmpty()) { "Preference text must not be blank." }
            val ref = userDoc(uid).collection("facts").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "text" to text,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFact(userId: String, factId: String): Result<Unit> {
        val docPath = "users/$userId/facts/$factId"
        return try {
            val uid = requireUserId(userId)
            require(factId.isNotBlank()) { "Fact ID must not be blank." }
            userDoc(uid).collection("facts").document(factId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetLearningProfile(userId: String): Result<Unit> {
        val docPath = "users/$userId/facts"
        return try {
            val uid = requireUserId(userId)
            deleteAllInSubcollection(uid, "facts")
            val ref = userDoc(uid)
            val snap = ref.get().await()
            val nowMs = System.currentTimeMillis()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "learningStartMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(buildFullProfilePayload(uid, LargusSettings(), nowMs)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- POLDER TWO-CHANNEL LEDGER ---

    suspend fun addPolderEntry(
        userId: String,
        channel: String,
        rawLabel: String,
        amountEur: Double
    ): Result<Unit> {
        var docPath = "users/$userId/polder_entries"
        return try {
            val uid = requireUserId(userId)
            val safeChannel = if (channel == "B") "B" else "A"
            val label = rawLabel.trim().take(120)
            require(label.isNotEmpty()) { "Ledger label must not be blank." }
            val safeAmount = amountEur.coerceIn(0.0, 10_000_000.0)
            val ref = userDoc(uid).collection("polder_entries").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "channel" to safeChannel,
                    "label" to label,
                    "amountEur" to safeAmount,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePolderEntry(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/polder_entries/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Entry ID must not be blank." }
            userDoc(uid).collection("polder_entries").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- SESSION NOTES ---

    suspend fun addNote(userId: String, rawText: String): Result<Unit> {
        var docPath = "users/$userId/notes"
        return try {
            val uid = requireUserId(userId)
            val text = rawText.trim().take(500)
            require(text.isNotEmpty()) { "Note text must not be blank." }
            val ref = userDoc(uid).collection("notes").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "text" to text,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- VOICE & BOT TRANSCRIPTS ---

    suspend fun addTranscriptTurn(userId: String, role: String, rawText: String): Result<Unit> {
        var docPath = "users/$userId/transcripts"
        return try {
            val uid = requireUserId(userId)
            val safeRole = if (role in setOf("user", "koda", "system")) role else "koda"
            val text = rawText.trim().take(4000)
            if (text.isEmpty()) return Result.success(Unit)
            val ref = userDoc(uid).collection("transcripts").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "role" to safeRole,
                    "text" to text,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearTranscripts(userId: String): Result<Unit> {
        val docPath = "users/$userId/transcripts"
        return try {
            val uid = requireUserId(userId)
            deleteAllInSubcollection(uid, "transcripts")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllUserData(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            deleteAllInSubcollection(uid, "tasks")
            deleteAllInSubcollection(uid, "facts")
            deleteAllInSubcollection(uid, "polder_entries")
            deleteAllInSubcollection(uid, "notes")
            deleteAllInSubcollection(uid, "transcripts")
            saveSettings(uid, LargusSettings(), System.currentTimeMillis()).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun deleteAllInSubcollection(uid: String, subcollection: String) {
        val snapshot = userDoc(uid).collection(subcollection).get().await()
        if (snapshot.isEmpty) return
        val docs = snapshot.documents
        docs.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }
}
