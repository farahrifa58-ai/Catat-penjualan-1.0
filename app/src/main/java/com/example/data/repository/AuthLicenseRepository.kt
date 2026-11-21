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

    suspend fun checkAndBindSession(
        user: FirebaseUser,
        currentDeviceId: String
    ): SessionCheckResult {
        val uid = user.uid
        val docPath = "users/$uid"
        return try {
            val snap = usersCol.document(uid).get().await()
            if (!snap.exists()) {
                return SessionCheckResult.NeedsActivation(
                    email = user.email ?: "",
                    displayName = user.displayName ?: ""
                )
            }

            val profile = snap.toObject(
                UserProfileDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return SessionCheckResult.Error("Profil akun tidak valid.")

            if (!profile.active) {
                return SessionCheckResult.AccountDisabled
            }

            val boundDevice = profile.registeredDeviceId.trim()
            if (boundDevice.isEmpty()) {
                // Device lock was cleared -> auto-bind to current device
                usersCol.document(uid).update(
                    mapOf(
                        "registeredDeviceId" to currentDeviceId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return SessionCheckResult.Verified(profile.copy(registeredDeviceId = currentDeviceId))
            }

            if (boundDevice != currentDeviceId) {
                return SessionCheckResult.DeviceMismatch
            }

            SessionCheckResult.Verified(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            SessionCheckResult.Error(e.message ?: "Gagal memverifikasi sesi akun.")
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
        }
        val userEmail = user.email?.trim().orEmpty().ifEmpty { "$uid@user.local" }

        if (normalizedCode.isEmpty() || !CODE_REGEX.matches(normalizedCode)) {
            return ActivationResult.InvalidOrUsedCode
        }

        val codePath = "activation_codes/$normalizedCode"
        return try {
            // 1. Verify activation code exists and is available
            val codeSnap = try {
                codesCol.document(normalizedCode).get().await()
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

            val status = codeSnap.getString("status")
            if (status != "available") {
                return ActivationResult.InvalidOrUsedCode
            }

            // 2. Atomically create users/{uid} AND mark activation_codes/{code} as used
            val userRef = usersCol.document(uid)
            val codeRef = codesCol.document(normalizedCode)

            val userData = mapOf(
                "userId" to uid,
                "email" to userEmail,
                "businessName" to normalizedName,
                "tagline" to "",
                "iconKey" to BusinessIconOption.UTENSILS.key,
                "colorKey" to BusinessColorOption.EMERALD.key,
                "licenseCode" to normalizedCode,
                "registeredDeviceId" to currentDeviceId,
                "active" to true,
                "seededDefaults" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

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

            val freshSnap = userRef.get().await()
            val profile = freshSnap.toObject(
                UserProfileDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfileDoc(
                id = uid,
                userId = uid,
                email = userEmail,
                businessName = normalizedName,
                licenseCode = normalizedCode,
                registeredDeviceId = currentDeviceId,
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
                ActivationResult.Error(e.message ?: "Gagal mengaktifkan kode lisensi.")
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, codePath)
            ActivationResult.Error(e.message ?: "Gagal mengaktifkan kode lisensi.")
        }
    }

    companion object {
        private val CODE_REGEX = Regex("^[A-Z0-9_\\-]{4,64}$")
    }
}
