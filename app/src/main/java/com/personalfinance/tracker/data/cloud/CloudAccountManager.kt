package com.personalfinance.tracker.data.cloud

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.personalfinance.tracker.BuildConfig
import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.util.AuthValidator
import com.personalfinance.tracker.domain.util.BackupCompression
import com.personalfinance.tracker.domain.util.BackupJsonCodec
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Immutable
data class CloudAccountUser(
    val uid: String,
    val email: String,
    val displayName: String
)

@Immutable
data class CloudBackupMetadata(
    val updatedAtMillis: Long,
    val transactionCount: Int,
    val walletCount: Int,
    val schemaVersion: Int
)

@Immutable
data class CloudAccountState(
    val isFirebaseConfigured: Boolean = false,
    val user: CloudAccountUser? = null,
    val lastBackup: CloudBackupMetadata? = null,
    val isBusy: Boolean = false
)

/**
 * Manages Firebase Authentication (Email/Password) and per-user Cloud Firestore backups.
 * Gracefully detects whether app/google-services.json is configured so the app never crashes
 * when built offline or before Firebase Console setup.
 */
class CloudAccountManager(context: Context) {

    private val appContext = context.applicationContext
    private val localPrefs: SharedPreferences =
        appContext.getSharedPreferences(LOCAL_AUTH_PREFS, Context.MODE_PRIVATE)
    private val firebaseReady: Boolean = detectFirebaseReady()

    private val _state = MutableStateFlow(
        CloudAccountState(
            isFirebaseConfigured = firebaseReady,
            user = readCurrentUser(),
            lastBackup = readLocalAdminBackupMetaIfSignedIn()
        )
    )
    val state: StateFlow<CloudAccountState> = _state.asStateFlow()

    private fun detectFirebaseReady(): Boolean {
        return try {
            if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                true
            } else {
                FirebaseApp.initializeApp(appContext) != null
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun authOrNull(): FirebaseAuth? {
        if (!firebaseReady) return null
        return try {
            FirebaseAuth.getInstance()
        } catch (_: Throwable) {
            null
        }
    }

    private fun firestoreOrNull(): FirebaseFirestore? {
        if (!firebaseReady) return null
        return try {
            FirebaseFirestore.getInstance()
        } catch (_: Throwable) {
            null
        }
    }

    private fun readCurrentUser(): CloudAccountUser? {
        if (BuildConfig.DEBUG && localPrefs.getBoolean(KEY_LOCAL_ADMIN_SIGNED_IN, false)) {
            return LOCAL_ADMIN_USER
        }
        val fbUser = authOrNull()?.currentUser ?: return null
        return CloudAccountUser(
            uid = fbUser.uid,
            email = fbUser.email.orEmpty(),
            displayName = fbUser.displayName?.takeIf { it.isNotBlank() }
                ?: fbUser.email?.substringBefore('@').orEmpty()
        )
    }

    private fun localAdminBackupFile(): File {
        val dir = File(appContext.filesDir, "account_backups")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "local_admin_latest.json")
    }

    private fun readLocalAdminBackupMetaIfSignedIn(): CloudBackupMetadata? {
        if (!BuildConfig.DEBUG || !localPrefs.getBoolean(KEY_LOCAL_ADMIN_SIGNED_IN, false)) return null
        val file = localAdminBackupFile()
        if (!file.isFile) return null
        val updatedAt = localPrefs.getLong(KEY_LOCAL_BACKUP_UPDATED_AT, 0L)
        if (updatedAt <= 0L) return null
        return CloudBackupMetadata(
            updatedAtMillis = updatedAt,
            transactionCount = localPrefs.getInt(KEY_LOCAL_BACKUP_TX_COUNT, 0),
            walletCount = localPrefs.getInt(KEY_LOCAL_BACKUP_WALLET_COUNT, 0),
            schemaVersion = localPrefs.getInt(KEY_LOCAL_BACKUP_SCHEMA, BackupSnapshot.CURRENT_SCHEMA_VERSION)
        )
    }

    suspend fun refreshBackupMetadata() {
        val user = readCurrentUser()
        _state.value = _state.value.copy(user = user)
        if (user == null) {
            _state.value = _state.value.copy(lastBackup = null)
            return
        }
        if (user.uid == LOCAL_ADMIN_UID) {
            _state.value = _state.value.copy(lastBackup = readLocalAdminBackupMetaIfSignedIn())
            return
        }
        val db = firestoreOrNull() ?: return
        try {
            val doc = db.collection(COLLECTION_USERS)
                .document(user.uid)
                .collection(COLLECTION_BACKUPS)
                .document(DOC_LATEST)
                .get()
                .await()
            if (doc.exists()) {
                val meta = CloudBackupMetadata(
                    updatedAtMillis = doc.getLong(FIELD_UPDATED_AT) ?: 0L,
                    transactionCount = (doc.getLong(FIELD_TX_COUNT) ?: 0L).toInt(),
                    walletCount = (doc.getLong(FIELD_WALLET_COUNT) ?: 0L).toInt(),
                    schemaVersion = (doc.getLong(FIELD_SCHEMA_VERSION) ?: 1L).toInt()
                )
                _state.value = _state.value.copy(lastBackup = meta)
            } else {
                _state.value = _state.value.copy(lastBackup = null)
            }
        } catch (_: Exception) {
            // Offline or permission error; keep last known state cleanly.
        }
    }

    suspend fun register(
        displayName: String,
        email: String,
        password: String
    ): Result<CloudAccountUser> {
        val auth = authOrNull()
            ?: return Result.failure(IllegalStateException(FIREBASE_NOT_CONFIGURED_MSG))
        _state.value = _state.value.copy(isBusy = true)
        return try {
            val trimmedEmail = email.trim()
            val trimmedName = displayName.trim()
            val result = auth.createUserWithEmailAndPassword(trimmedEmail, password).await()
            val fbUser = result.user
                ?: error("Account creation succeeded but user session was empty")
            if (trimmedName.isNotEmpty()) {
                val profile = UserProfileChangeRequest.Builder()
                    .setDisplayName(trimmedName)
                    .build()
                runCatching { fbUser.updateProfile(profile).await() }
            }
            val account = CloudAccountUser(
                uid = fbUser.uid,
                email = fbUser.email ?: trimmedEmail,
                displayName = trimmedName.ifEmpty { trimmedEmail.substringBefore('@') }
            )
            _state.value = _state.value.copy(
                user = account,
                lastBackup = null,
                isBusy = false
            )
            Result.success(account)
        } catch (e: Exception) {
            _state.value = _state.value.copy(isBusy = false)
            Result.failure(e)
        }
    }

    suspend fun login(email: String, password: String): Result<CloudAccountUser> {
        if (AuthValidator.isAdminUsername(email, allowLocalAdmin = BuildConfig.DEBUG)) {
            if (!AuthValidator.isAdminCredentials(email, password, allowLocalAdmin = BuildConfig.DEBUG)) {
                return Result.failure(IllegalArgumentException("Invalid credential"))
            }
            localPrefs.edit().putBoolean(KEY_LOCAL_ADMIN_SIGNED_IN, true).apply()
            _state.value = _state.value.copy(
                user = LOCAL_ADMIN_USER,
                lastBackup = readLocalAdminBackupMetaIfSignedIn(),
                isBusy = false
            )
            return Result.success(LOCAL_ADMIN_USER)
        }

        val auth = authOrNull()
            ?: return Result.failure(IllegalStateException(FIREBASE_NOT_CONFIGURED_MSG))
        _state.value = _state.value.copy(isBusy = true)
        return try {
            val trimmedEmail = email.trim()
            val result = auth.signInWithEmailAndPassword(trimmedEmail, password).await()
            val fbUser = result.user
                ?: error("Sign-in succeeded but user session was empty")
            val account = CloudAccountUser(
                uid = fbUser.uid,
                email = fbUser.email ?: trimmedEmail,
                displayName = fbUser.displayName?.takeIf { it.isNotBlank() }
                    ?: trimmedEmail.substringBefore('@')
            )
            _state.value = _state.value.copy(user = account, isBusy = false)
            refreshBackupMetadata()
            Result.success(account)
        } catch (e: Exception) {
            _state.value = _state.value.copy(isBusy = false)
            Result.failure(e)
        }
    }

    suspend fun signInWithGoogleIdToken(idToken: String): Result<CloudAccountUser> {
        val auth = authOrNull()
            ?: return Result.failure(IllegalStateException(FIREBASE_NOT_CONFIGURED_MSG))
        _state.value = _state.value.copy(isBusy = true)
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val fbUser = result.user
                ?: error("Google Sign-In succeeded but user session was empty")
            localPrefs.edit().putBoolean(KEY_LOCAL_ADMIN_SIGNED_IN, false).apply()
            val account = CloudAccountUser(
                uid = fbUser.uid,
                email = fbUser.email.orEmpty(),
                displayName = fbUser.displayName?.takeIf { it.isNotBlank() }
                    ?: fbUser.email?.substringBefore('@').orEmpty()
            )
            _state.value = _state.value.copy(user = account, isBusy = false)
            refreshBackupMetadata()
            Result.success(account)
        } catch (e: Exception) {
            _state.value = _state.value.copy(isBusy = false)
            Result.failure(e)
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val auth = authOrNull()
            ?: return Result.failure(IllegalStateException(FIREBASE_NOT_CONFIGURED_MSG))
        _state.value = _state.value.copy(isBusy = true)
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            _state.value = _state.value.copy(isBusy = false)
            Result.success(Unit)
        } catch (e: Exception) {
            _state.value = _state.value.copy(isBusy = false)
            Result.failure(e)
        }
    }

    fun signOut() {
        localPrefs.edit().putBoolean(KEY_LOCAL_ADMIN_SIGNED_IN, false).apply()
        runCatching { authOrNull()?.signOut() }
        _state.value = _state.value.copy(
            user = null,
            lastBackup = null,
            isBusy = false
        )
    }

    /**
     * Permanently deletes the signed-in user's cloud backup document and Firebase Auth account
     * (required by Google Play account deletion policy). Local device data remains untouched.
     */
    suspend fun deleteAccountAndCloudData(): Result<Unit> {
        val user = readCurrentUser()
            ?: return Result.failure(IllegalStateException("No account is currently signed in."))
        _state.value = _state.value.copy(isBusy = true)
        if (BuildConfig.DEBUG && user.uid == LOCAL_ADMIN_UID) {
            return try {
                withContext(Dispatchers.IO) {
                    localAdminBackupFile().delete()
                }
                localPrefs.edit().clear().apply()
                _state.value = _state.value.copy(user = null, lastBackup = null, isBusy = false)
                Result.success(Unit)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isBusy = false)
                Result.failure(e)
            }
        }

        val auth = authOrNull()
        val fbUser = auth?.currentUser
            ?: run {
                _state.value = _state.value.copy(isBusy = false)
                return Result.failure(IllegalStateException(FIREBASE_NOT_CONFIGURED_MSG))
            }
        return try {
            firestoreOrNull()?.let { db ->
                runCatching {
                    db.collection(COLLECTION_USERS)
                        .document(fbUser.uid)
                        .collection(COLLECTION_BACKUPS)
                        .document(DOC_LATEST)
                        .delete()
                        .await()
                }
            }
            fbUser.delete().await()
            localPrefs.edit().putBoolean(KEY_LOCAL_ADMIN_SIGNED_IN, false).apply()
            _state.value = _state.value.copy(user = null, lastBackup = null, isBusy = false)
            Result.success(Unit)
        } catch (e: Exception) {
            _state.value = _state.value.copy(isBusy = false)
            Result.failure(e)
        }
    }

    suspend fun uploadBackup(jsonPayload: String, snapshot: BackupSnapshot): Result<CloudBackupMetadata> {
        val user = readCurrentUser()
            ?: return Result.failure(IllegalStateException("Please sign in before backing up."))
        if (BuildConfig.DEBUG && user.uid == LOCAL_ADMIN_UID) {
            _state.value = _state.value.copy(isBusy = true)
            return try {
                val nowMillis = System.currentTimeMillis()
                val compressed = withContext(Dispatchers.Default) {
                    BackupCompression.compressToBase64(jsonPayload)
                }
                withContext(Dispatchers.IO) {
                    localAdminBackupFile().writeText(compressed, Charsets.UTF_8)
                }
                localPrefs.edit()
                    .putLong(KEY_LOCAL_BACKUP_UPDATED_AT, nowMillis)
                    .putInt(KEY_LOCAL_BACKUP_TX_COUNT, snapshot.transactions.size)
                    .putInt(KEY_LOCAL_BACKUP_WALLET_COUNT, snapshot.wallets.size)
                    .putInt(KEY_LOCAL_BACKUP_SCHEMA, snapshot.schemaVersion)
                    .apply()
                val meta = CloudBackupMetadata(
                    updatedAtMillis = nowMillis,
                    transactionCount = snapshot.transactions.size,
                    walletCount = snapshot.wallets.size,
                    schemaVersion = snapshot.schemaVersion
                )
                _state.value = _state.value.copy(lastBackup = meta, isBusy = false)
                Result.success(meta)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isBusy = false)
                Result.failure(e)
            }
        }

        val db = firestoreOrNull()
            ?: return Result.failure(IllegalStateException(FIREBASE_NOT_CONFIGURED_MSG))
        _state.value = _state.value.copy(isBusy = true)
        return try {
            val compressedPayload = withContext(Dispatchers.Default) {
                BackupCompression.compressToBase64(jsonPayload)
            }
            if (compressedPayload.toByteArray(Charsets.UTF_8).size > BackupCompression.MAX_CLOUD_PAYLOAD_BYTES) {
                _state.value = _state.value.copy(isBusy = false)
                return Result.failure(
                    IllegalStateException("Backup exceeds cloud document limit (900 KB compressed). Use local JSON export.")
                )
            }
            val nowMillis = System.currentTimeMillis()
            val data = hashMapOf(
                FIELD_PAYLOAD_GZIP_B64 to compressedPayload,
                FIELD_COMPRESSION to "gzip",
                FIELD_UPDATED_AT to nowMillis,
                FIELD_TX_COUNT to snapshot.transactions.size.toLong(),
                FIELD_WALLET_COUNT to snapshot.wallets.size.toLong(),
                FIELD_SCHEMA_VERSION to snapshot.schemaVersion.toLong(),
                FIELD_EMAIL to user.email
            )
            db.collection(COLLECTION_USERS)
                .document(user.uid)
                .collection(COLLECTION_BACKUPS)
                .document(DOC_LATEST)
                .set(data)
                .await()

            val meta = CloudBackupMetadata(
                updatedAtMillis = nowMillis,
                transactionCount = snapshot.transactions.size,
                walletCount = snapshot.wallets.size,
                schemaVersion = snapshot.schemaVersion
            )
            _state.value = _state.value.copy(lastBackup = meta, isBusy = false)
            Result.success(meta)
        } catch (e: Exception) {
            _state.value = _state.value.copy(isBusy = false)
            Result.failure(e)
        }
    }

    suspend fun downloadBackup(): Result<BackupSnapshot> {
        val user = readCurrentUser()
            ?: return Result.failure(IllegalStateException("Please sign in to restore your backup."))
        if (BuildConfig.DEBUG && user.uid == LOCAL_ADMIN_UID) {
            _state.value = _state.value.copy(isBusy = true)
            return try {
                val file = localAdminBackupFile()
                if (!file.isFile) {
                    _state.value = _state.value.copy(isBusy = false)
                    return Result.failure(IllegalStateException("No backup saved for admin account yet."))
                }
                val rawStored = withContext(Dispatchers.IO) {
                    file.readText(Charsets.UTF_8)
                }
                val snapshot = withContext(Dispatchers.Default) {
                    val json = if (rawStored.trimStart().startsWith("{")) {
                        rawStored
                    } else {
                        BackupCompression.decompressFromBase64(rawStored)
                    }
                    BackupJsonCodec.decode(json)
                }
                _state.value = _state.value.copy(
                    lastBackup = readLocalAdminBackupMetaIfSignedIn(),
                    isBusy = false
                )
                Result.success(snapshot)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isBusy = false)
                Result.failure(e)
            }
        }

        val db = firestoreOrNull()
            ?: return Result.failure(IllegalStateException(FIREBASE_NOT_CONFIGURED_MSG))
        _state.value = _state.value.copy(isBusy = true)
        return try {
            val doc = db.collection(COLLECTION_USERS)
                .document(user.uid)
                .collection(COLLECTION_BACKUPS)
                .document(DOC_LATEST)
                .get()
                .await()
            if (!doc.exists()) {
                _state.value = _state.value.copy(isBusy = false)
                return Result.failure(IllegalStateException("No cloud backup found for this account yet."))
            }
            val compressedB64 = doc.getString(FIELD_PAYLOAD_GZIP_B64)
            val legacyJson = doc.getString(FIELD_PAYLOAD_JSON)
            val rawJson = when {
                !compressedB64.isNullOrBlank() -> withContext(Dispatchers.Default) {
                    BackupCompression.decompressFromBase64(compressedB64)
                }
                !legacyJson.isNullOrBlank() -> legacyJson
                else -> {
                    _state.value = _state.value.copy(isBusy = false)
                    return Result.failure(IllegalStateException("Cloud backup is empty or corrupted."))
                }
            }
            val snapshot = withContext(Dispatchers.Default) {
                BackupJsonCodec.decode(rawJson)
            }
            val meta = CloudBackupMetadata(
                updatedAtMillis = doc.getLong(FIELD_UPDATED_AT) ?: 0L,
                transactionCount = snapshot.transactions.size,
                walletCount = snapshot.wallets.size,
                schemaVersion = snapshot.schemaVersion
            )
            _state.value = _state.value.copy(lastBackup = meta, isBusy = false)
            Result.success(snapshot)
        } catch (e: Exception) {
            _state.value = _state.value.copy(isBusy = false)
            Result.failure(e)
        }
    }

    companion object {
        private const val LOCAL_AUTH_PREFS = "masarifi_local_auth"
        private const val KEY_LOCAL_ADMIN_SIGNED_IN = "local_admin_signed_in"
        private const val KEY_LOCAL_BACKUP_UPDATED_AT = "local_backup_updated_at"
        private const val KEY_LOCAL_BACKUP_TX_COUNT = "local_backup_tx_count"
        private const val KEY_LOCAL_BACKUP_WALLET_COUNT = "local_backup_wallet_count"
        private const val KEY_LOCAL_BACKUP_SCHEMA = "local_backup_schema"
        const val LOCAL_ADMIN_UID = "local_admin"
        val LOCAL_ADMIN_USER = CloudAccountUser(
            uid = LOCAL_ADMIN_UID,
            email = "admin",
            displayName = "Admin"
        )

        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_BACKUPS = "backups"
        private const val DOC_LATEST = "latest"
        private const val FIELD_PAYLOAD_JSON = "payloadJson"
        private const val FIELD_PAYLOAD_GZIP_B64 = "payloadGzipBase64"
        private const val FIELD_COMPRESSION = "compression"
        private const val FIELD_UPDATED_AT = "updatedAtMillis"
        private const val FIELD_TX_COUNT = "transactionCount"
        private const val FIELD_WALLET_COUNT = "walletCount"
        private const val FIELD_SCHEMA_VERSION = "schemaVersion"
        private const val FIELD_EMAIL = "email"

        const val FIREBASE_NOT_CONFIGURED_MSG =
            "Firebase is not configured yet. Add app/google-services.json from Firebase Console and rebuild."
    }
}
