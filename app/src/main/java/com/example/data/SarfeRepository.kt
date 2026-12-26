package com.example.data

import android.content.Context
import com.example.R
import com.example.security.CryptoUtils
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.concurrent.TimeUnit

class SarfeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(SARFE_ADMIN_EMAIL, ignoreCase = true)
    }

    // --- User Profile & Preferences ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; refusing cross-user profile write." }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Sarfe User" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "language" to AssistantLanguage.HINGLISH.code,
                    "speechRate" to 1.0,
                    "continuousMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        displayName: String,
        language: AssistantLanguage,
        voicePreference: String,
        speechRate: Double,
        continuousMode: Boolean,
        customPreferences: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; refusing cross-user update." }
            val ref = db.collection("users").document(uid)
            val safeName = displayName.trim().ifBlank { "Sarfe User" }.take(80)
            val safeRate = speechRate.coerceIn(0.5, 2.0)
            val updates = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "language" to language.code,
                "speechRate" to safeRate,
                "continuousMode" to continuousMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (voicePreference.isNotBlank()) {
                updates["voicePreference"] = voicePreference.take(120)
            }
            updates["customPreferences"] = customPreferences.take(600)
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Conversation History Messages ---

    fun observeMessages(userId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/messages"
        emitAll(
            db.collection("users").document(userId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(120)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addMessage(
        userId: String,
        role: String,
        text: String,
        language: String,
        actionSummary: String? = null
    ): Result<Unit> {
        val path = "users/$userId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; refusing cross-user message write." }
            val trimmed = text.trim().take(8000)
            require(trimmed.isNotEmpty()) { "Message text cannot be empty." }
            val safeRole = if (role == "assistant") "assistant" else "user"
            val safeLang = AssistantLanguage.fromCode(language).code
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "role" to safeRole,
                "text" to trimmed,
                "language" to safeLang,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (!actionSummary.isNullOrBlank()) {
                payload["actionSummary"] = actionSummary.take(400)
            }
            db.collection("users").document(uid).collection("messages")
                .document()
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearMessages(userId: String): Result<Unit> {
        val path = "users/$userId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = db.collection("users").document(uid).collection("messages")
                .limit(200)
                .get()
                .await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Activity Audit Logs ---

    fun observeActivityLogs(userId: String): Flow<List<ActivityLog>> = flow {
        val path = "users/$userId/activity_logs"
        emitAll(
            db.collection("users").document(userId).collection("activity_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun logActivity(
        userId: String,
        actionType: String,
        target: String,
        status: String,
        details: String
    ): Result<Unit> {
        val path = "users/$userId/activity_logs"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val allowedStatuses = setOf("CONFIRMED", "LAUNCHED", "CANCELLED", "FAILED", "STOPPED")
            val safeStatus = if (status in allowedStatuses) status else "LAUNCHED"
            val payload = mapOf(
                "userId" to uid,
                "actionType" to actionType.trim().ifBlank { "ACTION" }.take(60),
                "target" to target.trim().ifBlank { "System" }.take(160),
                "status" to safeStatus,
                "details" to details.trim().ifBlank { "Executed" }.take(600),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("activity_logs")
                .document()
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearActivityLogs(userId: String): Result<Unit> {
        val path = "users/$userId/activity_logs"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = db.collection("users").document(uid).collection("activity_logs")
                .limit(200)
                .get()
                .await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- License Activation, Verification & Admin Issuer ---

    fun observeActiveLicense(userId: String): Flow<LicenseBinding?> = flow {
        val path = "users/$userId/license_bindings/active"
        emitAll(
            db.collection("users").document(userId)
                .collection("license_bindings").document("active")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(LicenseBinding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun activateLicense(
        userId: String,
        rawLicenseKey: String,
        deviceHash: String
    ): Result<LicenseBinding> {
        val normalized = CryptoUtils.normalizeLicenseKey(rawLicenseKey)
        if (normalized.length < 8) {
            return Result.failure(IllegalArgumentException("Please enter a valid Sarfe AI license key."))
        }
        val keyHash = CryptoUtils.sha256Hex(normalized)
        val registryPath = "license_registry/$keyHash"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val registryRef = db.collection("license_registry").document(keyHash)
            val snap = registryRef.get().await()
            if (!snap.exists()) {
                return Result.failure(
                    IllegalStateException("License key not found. Please verify your key or issue one in the admin registry.")
                )
            }

            val record = snap.toObject(LicenseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Invalid license record format."))

            val expiresAt = record.expiresAt
                ?: return Result.failure(IllegalStateException("License expiration date missing."))

            if (record.status == "REVOKED") {
                return Result.failure(IllegalStateException("This license key has been revoked by the administrator."))
            }
            if (record.status == "EXPIRED" || expiresAt.toDate().before(Date())) {
                return Result.failure(IllegalStateException("This license key has expired."))
            }

            val currentDevices = record.boundDevices.toMutableList()
            if (!currentDevices.contains(deviceHash)) {
                if (currentDevices.size >= record.maxDevices.toInt()) {
                    return Result.failure(
                        IllegalStateException("Activation limit reached (${record.maxDevices} device(s) bound).")
                    )
                }
                currentDevices.add(deviceHash)
                registryRef.update(
                    mapOf(
                        "boundDevices" to currentDevices,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val bindingRef = db.collection("users").document(uid)
                .collection("license_bindings").document("active")
            val bindingSnap = bindingRef.get().await()

            if (bindingSnap.exists()) {
                val existingHash = bindingSnap.getString("licenseKeyHash")
                val existingDevice = bindingSnap.getString("deviceHash")
                if (existingHash == keyHash && existingDevice == deviceHash) {
                    bindingRef.update(
                        mapOf(
                            "status" to record.status,
                            "planName" to record.planName,
                            "maxDevices" to record.maxDevices,
                            "expiresAt" to expiresAt,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    bindingRef.delete().await()
                    bindingRef.set(
                        mapOf(
                            "userId" to uid,
                            "licenseKeyHash" to keyHash,
                            "planName" to record.planName,
                            "status" to record.status,
                            "deviceHash" to deviceHash,
                            "maxDevices" to record.maxDevices,
                            "expiresAt" to expiresAt,
                            "activatedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                bindingRef.set(
                    mapOf(
                        "userId" to uid,
                        "licenseKeyHash" to keyHash,
                        "planName" to record.planName,
                        "status" to record.status,
                        "deviceHash" to deviceHash,
                        "maxDevices" to record.maxDevices,
                        "expiresAt" to expiresAt,
                        "activatedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val resultBinding = LicenseBinding(
                id = "active",
                userId = uid,
                licenseKeyHash = keyHash,
                planName = record.planName,
                status = record.status,
                deviceHash = deviceHash,
                maxDevices = record.maxDevices,
                expiresAt = expiresAt,
                activatedAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            Result.success(resultBinding)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, registryPath)
            Result.failure(e)
        }
    }

    suspend fun verifyExistingLicense(
        userId: String,
        binding: LicenseBinding,
        currentDeviceHash: String
    ): Result<String> {
        val registryPath = "license_registry/${binding.licenseKeyHash}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = db.collection("license_registry").document(binding.licenseKeyHash).get().await()
            if (!snap.exists()) {
                return Result.success("REVOKED")
            }
            val record = snap.toObject(LicenseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.success("REVOKED")
            val expiresAt = record.expiresAt ?: return Result.success("EXPIRED")
            val computedStatus = when {
                record.status == "REVOKED" -> "REVOKED"
                expiresAt.toDate().before(Date()) -> "EXPIRED"
                !record.boundDevices.contains(currentDeviceHash) -> "REVOKED"
                else -> "ACTIVE"
            }

            val bindingRef = db.collection("users").document(uid)
                .collection("license_bindings").document("active")
            if (record.status != binding.status || record.planName != binding.planName) {
                bindingRef.update(
                    mapOf(
                        "status" to record.status,
                        "planName" to record.planName,
                        "maxDevices" to record.maxDevices,
                        "expiresAt" to expiresAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(computedStatus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, registryPath)
            Result.failure(e)
        }
    }

    // --- Admin-only License Registry Management (Enforced by firestore.rules) ---

    fun observeAdminLicenses(userId: String): Flow<List<LicenseRecord>> = flow {
        if (!isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "license_registry"
        emitAll(
            db.collection("license_registry")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LicenseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun issueLicenseAsAdmin(
        plainKey: String,
        planName: String,
        validDays: Int,
        maxDevices: Int,
        label: String
    ): Result<String> {
        val normalized = CryptoUtils.normalizeLicenseKey(plainKey)
        val keyHash = CryptoUtils.sha256Hex(normalized)
        val path = "license_registry/$keyHash"
        return try {
            val uid = requireUserId()
            check(isCurrentUserAdmin()) { "Only the verified Sarfe AI administrator can issue licenses." }
            val expiresAtDate = Date(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(validDays.coerceIn(1, 3650).toLong()))
            val payload = mutableMapOf<String, Any>(
                "planName" to planName.trim().ifBlank { "Sarfe AI Pro" }.take(80),
                "status" to "ACTIVE",
                "maxDevices" to maxDevices.coerceIn(1, 10),
                "boundDevices" to emptyList<String>(),
                "expiresAt" to Timestamp(expiresAtDate),
                "issuedBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (label.isNotBlank()) {
                payload["label"] = label.trim().take(120)
            }
            db.collection("license_registry").document(keyHash).set(payload).await()
            Result.success(normalized)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setLicenseStatusAsAdmin(keyHash: String, newStatus: String): Result<Unit> {
        val path = "license_registry/$keyHash"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Only the verified Sarfe AI administrator can update licenses." }
            val safeStatus = if (newStatus in listOf("ACTIVE", "REVOKED", "EXPIRED")) newStatus else "REVOKED"
            db.collection("license_registry").document(keyHash).update(
                mapOf(
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, op, path)
        }
    }
}
