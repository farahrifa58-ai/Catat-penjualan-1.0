package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.model.BusinessColorOption
import com.example.model.BusinessIconOption
import com.example.model.BusinessProfile
import com.example.model.UserProfileDoc
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

sealed interface SessionCheckResult {
    data class Verified(val profile: UserProfileDoc) : SessionCheckResult
    data class NeedsActivation(val email: String, val displayName: String) : SessionCheckResult
    data object DeviceMismatch : SessionCheckResult
    data object AccountDisabled : SessionCheckResult
    data class Error(val message: String) : SessionCheckResult
}

sealed interface ActivationResult {
    data class Success(val profile: UserProfileDoc) : ActivationResult
    data object InvalidOrUsedCode : ActivationResult
    data class Error(val message: String) : ActivationResult
}

class AuthLicenseRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    )

    private val usersCol get() = db.collection("users")
    private val codesCol get() = db.collection("activation_codes")

    private suspend fun getDocumentWithNetworkRetry(ref: DocumentReference): DocumentSnapshot {
        return try {
            ref.get().await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                try {
                    db.enableNetwork().await()
                } catch (_: Exception) {
                    // Best-effort network re-enable before single retry
                }
                ref.get().await()
            } else {
                throw e
            }
        }
    }

    private fun formatFirestoreError(e: Exception, fallback: String): String {
        if (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
            return "Gagal terhubung ke server database. Pastikan koneksi internet aktif atau periksa konfigurasi database Firebase."
        }
        return e.message ?: fallback
    }

    suspend fun checkAndBindSession(
        user: FirebaseUser,
        currentDeviceId: String
    ): SessionCheckResult {
        val uid = user.uid
        val docPath = "users/$uid"
        val safeDeviceId = currentDeviceId.trim().take(128)
        val userEmail = user.email?.trim().orEmpty().ifEmpty { "$uid@user.local" }.take(160)
        val defaultBusinessName = user.displayName?.trim()?.takeIf { it.isNotBlank() }?.take(100)
            ?: BusinessProfile.DEFAULT_NAME

        return try {
            val snap = getDocumentWithNetworkRetry(usersCol.document(uid))
            if (!snap.exists()) {
                if (!com.example.util.AppConfig.REQUIRE_LICENSE_ACTIVATION) {
                    val userRef = usersCol.document(uid)
                    val userData = mapOf(
                        "userId" to uid,
                        "email" to userEmail,
                        "businessName" to defaultBusinessName,
                        "tagline" to "",
                        "iconKey" to BusinessIconOption.UTENSILS.key,
                        "colorKey" to BusinessColorOption.EMERALD.key,
                        "licenseCode" to OPEN_ACCESS_CODE,
                        "registeredDeviceId" to safeDeviceId,
                        "active" to true,
                        "seededDefaults" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    userRef.set(userData).await()
                    val freshSnap = getDocumentWithNetworkRetry(userRef)
                    val createdProfile = freshSnap.toObject(
                        UserProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserProfileDoc(
                        id = uid,
                        userId = uid,
                        email = userEmail,
                        businessName = defaultBusinessName,
                        licenseCode = OPEN_ACCESS_CODE,
                        registeredDeviceId = safeDeviceId,
                        active = true
                    )
                    return SessionCheckResult.Verified(createdProfile)
                }

                return SessionCheckResult.NeedsActivation(
                    email = user.email ?: "",
                    displayName = user.displayName ?: ""
                )
            }

            val profile = snap.toObject(
                UserProfileDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return SessionCheckResult.Error("Profil akun tidak valid.")

            if (!com.example.util.AppConfig.REQUIRE_LICENSE_ACTIVATION) {
                return SessionCheckResult.Verified(profile)
            }

            if (!profile.active) {
                return SessionCheckResult.AccountDisabled
            }

            val boundDevice = profile.registeredDeviceId.trim()
            if (boundDevice.isEmpty()) {
                // Device lock was cleared -> auto-bind to current device
                usersCol.document(uid).update(
                    mapOf(
                        "registeredDeviceId" to safeDeviceId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return SessionCheckResult.Verified(profile.copy(registeredDeviceId = safeDeviceId))
            }

            if (boundDevice != safeDeviceId) {
                return SessionCheckResult.DeviceMismatch
            }

            SessionCheckResult.Verified(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            SessionCheckResult.Error(formatFirestoreError(e, "Gagal memverifikasi sesi akun."))
        }
    }

    suspend fun activateBuyerAccount(
        user: FirebaseUser,
        businessName: String,
        rawCode: String,
        currentDeviceId: String
    ): ActivationResult {
        val uid = user.uid
        val normalizedCode = rawCode.trim().uppercase()
        val normalizedName = businessName.trim().ifEmpty {
            user.displayName?.takeIf { it.isNotBlank() } ?: BusinessProfile.DEFAULT_NAME
        }.take(100)
        val safeDeviceId = currentDeviceId.trim().take(128)
        val userEmail = user.email?.trim().orEmpty().ifEmpty { "$uid@user.local" }.take(160)

        if (normalizedCode.isEmpty() || !CODE_REGEX.matches(normalizedCode)) {
            return ActivationResult.InvalidOrUsedCode
        }

        val codePath = "activation_codes/$normalizedCode"
        return try {
            val userRef = usersCol.document(uid)
            val userData = mapOf(
                "userId" to uid,
                "email" to userEmail,
                "businessName" to normalizedName,
                "tagline" to "",
                "iconKey" to BusinessIconOption.UTENSILS.key,
                "colorKey" to BusinessColorOption.EMERALD.key,
                "licenseCode" to normalizedCode,
                "registeredDeviceId" to safeDeviceId,
                "active" to true,
                "seededDefaults" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (normalizedCode == ADMIN_OWNER_CODE) {
                // Server-side firestore.rules enforces isAdmin() for ADMIN-OWNER self-activation
                userRef.set(userData).await()
            } else {
                // 1. Verify activation code exists and is available
                val codeSnap = try {
                    getDocumentWithNetworkRetry(codesCol.document(normalizedCode))
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        // Already redeemed by another buyer (denied by rules for PII safety)
                        return ActivationResult.InvalidOrUsedCode
                    }
                    throw e
                }

                if (!codeSnap.exists()) {
                    return ActivationResult.InvalidOrUsedCode
                }

                val status = codeSnap.getString("status")?.trim()?.lowercase()
                if (status != "available") {
                    return ActivationResult.InvalidOrUsedCode
                }

                // 2. Atomically create users/{uid} AND mark activation_codes/{code} as used
                val codeRef = codesCol.document(normalizedCode)
                val codeUpdate = mapOf(
                    "status" to "used",
                    "usedByUid" to uid,
                    "usedByEmail" to userEmail,
                    "usedByBusinessName" to normalizedName,
                    "usedAt" to FieldValue.serverTimestamp()
                )

                db.batch()
                    .set(userRef, userData)
                    .update(codeRef, codeUpdate)
                    .commit()
                    .await()
            }

            val freshSnap = getDocumentWithNetworkRetry(userRef)
            val profile = freshSnap.toObject(
                UserProfileDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfileDoc(
                id = uid,
                userId = uid,
                email = userEmail,
                businessName = normalizedName,
                licenseCode = normalizedCode,
                registeredDeviceId = safeDeviceId,
                active = true
            )
            ActivationResult.Success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.WRITE, codePath)
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                e.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION
            ) {
                ActivationResult.InvalidOrUsedCode
            } else {
                ActivationResult.Error(formatFirestoreError(e, "Gagal mengaktifkan kode lisensi."))
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, codePath)
            ActivationResult.Error(formatFirestoreError(e, "Gagal mengaktifkan kode lisensi."))
        }
    }

    companion object {
        private val CODE_REGEX = Regex("^[A-Z0-9_\\-]{4,64}$")
        private const val ADMIN_OWNER_CODE = "ADMIN-OWNER"
        private const val OPEN_ACCESS_CODE = "OPEN-ACCESS"
    }
}
