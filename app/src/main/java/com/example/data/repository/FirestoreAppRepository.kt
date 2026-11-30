package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.dao.AppDao
import com.example.data.local.entity.DepositEntity
import com.example.data.local.entity.DepositItemEntity
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.MenuItemEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.StallEntity
import com.example.data.local.entity.StallMenuPriceEntity
import com.example.data.preferences.UserPreferences
import com.example.model.BusinessProfile
import com.example.model.DepositDoc
import com.example.model.DepositItemDoc
import com.example.model.DepositWithDetails
import com.example.model.ExpenseDoc
import com.example.model.MenuItemDoc
import com.example.model.PaymentDoc
import com.example.model.StallDoc
import com.example.model.StallMenuPriceDoc
import com.example.model.UserProfileDoc
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

class FirestoreAppRepository(
    private val db: FirebaseFirestore,
    private val userId: String,
    private val auth: FirebaseAuth = Firebase.auth,
    private val appDao: AppDao? = null,
    private val preferences: UserPreferences? = null
) {
    constructor(
        context: Context,
        userId: String,
        appDao: AppDao = AppDatabase.getDatabase(
            context.applicationContext,
            CoroutineScope(SupervisorJob() + Dispatchers.IO)
        ).appDao(),
        preferences: UserPreferences = UserPreferences.getInstance(context.applicationContext)
    ) : this(
        db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)),
        userId = userId,
        auth = Firebase.auth,
        appDao = appDao,
        preferences = preferences
    )

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val idCounter = AtomicLong(System.currentTimeMillis() * 100L)
    private val seedMutex = Mutex()
    private val syncMutex = Mutex()

    private fun nextLocalId(): Long = idCounter.incrementAndGet().coerceAtLeast(1L)

    private fun requireOwnerUid(): String {
        val current = auth.currentUser?.uid
        check(current != null && current == userId) {
            "User session mismatch or signed out"
        }
        return current
    }

    private val userDoc get() = db.collection("users").document(userId)
    private val menusCol get() = userDoc.collection("menus")
    private val stallsCol get() = userDoc.collection("stalls")
    private val pricesCol get() = userDoc.collection("stall_prices")
    private val depositsCol get() = userDoc.collection("deposits")
    private val depositItemsCol get() = userDoc.collection("deposit_items")
    private val paymentsCol get() = userDoc.collection("payments")
    private val expensesCol get() = userDoc.collection("expenses")

    /**
     * Queues a Firestore write safely for offline-first behavior.
     * When online, awaits confirmation briefly (up to 1.8s) and records lastSyncTime.
     * When offline or slow, marks pending sync and returns immediately while Firestore SDK
     * persists & delivers the mutation automatically upon reconnection.
     */
    private suspend fun <T> awaitOfflineSafeWrite(task: Task<T>) {
        preferences?.setHasPendingSync(true)
        task.addOnSuccessListener {
            preferences?.setHasPendingSync(false)
            preferences?.setLastSyncTime(System.currentTimeMillis())
        }
        val completed = withTimeoutOrNull(1800L) {
            task.await()
            true
        }
        if (completed == true) {
            preferences?.setHasPendingSync(false)
            preferences?.setLastSyncTime(System.currentTimeMillis())
        }
    }

    private suspend fun getQueryDocsOfflineSafe(query: Query): List<DocumentSnapshot> {
        val serverOrDefault = withTimeoutOrNull(1800L) {
            query.get().await().documents
        }
        if (serverOrDefault != null) return serverOrDefault
        return try {
            query.get(Source.CACHE).await().documents
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun markSnapshotSyncState(fromCache: Boolean, hasPendingWrites: Boolean) {
        if (hasPendingWrites) {
            preferences?.setHasPendingSync(true)
        } else if (!fromCache) {
            preferences?.setHasPendingSync(false)
            preferences?.setLastSyncTime(System.currentTimeMillis())
        }
    }

    // === User Business Profile Flow ===
    val userProfile: Flow<UserProfileDoc?> = userDoc
        .snapshots()
        .map { snap ->
            snap.toObject(
                UserProfileDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        }

    suspend fun updateBusinessProfile(profile: BusinessProfile): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireOwnerUid()
            val normalizedName = profile.name.trim().ifEmpty { BusinessProfile.DEFAULT_NAME }
            awaitOfflineSafeWrite(
                userDoc.update(
                    mapOf(
                        "businessName" to normalizedName,
                        "tagline" to profile.tagline.trim(),
                        "iconKey" to profile.iconKey,
                        "colorKey" to profile.colorKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // === Stalls ===
    val allStalls: Flow<List<StallEntity>> = stallsCol
        .snapshots()
        .map { snapshot ->
            markSnapshotSyncState(snapshot.metadata.isFromCache, snapshot.metadata.hasPendingWrites())
            snapshot.documents
                .mapNotNull { it.toObject(StallDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity() }
                .sortedBy { it.name.lowercase() }
        }
        .onEach { list ->
            repoScope.launch {
                try {
                    appDao?.replaceStallsMirror(list)
                } catch (_: Exception) {}
            }
        }

    val activeStalls: Flow<List<StallEntity>> = allStalls.map { list ->
        list.filter { it.isActive }
    }

    suspend fun insertStall(stall: StallEntity): Result<Long> {
        val newId = if (stall.id > 0L) stall.id else nextLocalId()
        val docId = "stall_$newId"
        val path = "users/$userId/stalls/$docId"
        return try {
            requireOwnerUid()
            val localEntity = stall.copy(
                id = newId,
                name = stall.name.trim(),
                address = stall.address.trim(),
                phone = stall.phone.trim(),
                notes = stall.notes.trim(),
                commissionPerItem = stall.commissionPerItem.coerceAtLeast(0.0)
            )
            appDao?.insertStall(localEntity)
            val data = buildMap<String, Any> {
                put("localId", newId)
                put("name", localEntity.name)
                put("address", localEntity.address)
                if (localEntity.phone.isNotBlank()) put("phone", localEntity.phone)
                put("notes", localEntity.notes)
                localEntity.photoUri?.takeIf { it.isNotBlank() }?.let { put("photoUri", it) }
                put("commissionPerItem", localEntity.commissionPerItem)
                put("active", localEntity.isActive)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            awaitOfflineSafeWrite(stallsCol.document(docId).set(data))
            Result.success(newId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStall(stall: StallEntity): Result<Unit> {
        val docId = "stall_${stall.id}"
        val path = "users/$userId/stalls/$docId"
        return try {
            requireOwnerUid()
            val cleanStall = stall.copy(
                name = stall.name.trim(),
                address = stall.address.trim(),
                phone = stall.phone.trim(),
                notes = stall.notes.trim(),
                commissionPerItem = stall.commissionPerItem.coerceAtLeast(0.0)
            )
            appDao?.updateStall(cleanStall)
            val updates = mutableMapOf<String, Any>(
                "name" to cleanStall.name,
                "address" to cleanStall.address,
                "phone" to cleanStall.phone,
                "notes" to cleanStall.notes,
                "commissionPerItem" to cleanStall.commissionPerItem,
                "active" to cleanStall.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!cleanStall.photoUri.isNullOrBlank()) {
                updates["photoUri"] = cleanStall.photoUri
            } else {
                updates["photoUri"] = FieldValue.delete()
            }
            awaitOfflineSafeWrite(stallsCol.document(docId).update(updates))
            if (cleanStall.name.isNotBlank()) {
                appDao?.updateDepositsStallName(cleanStall.id, cleanStall.name)
                val relatedDeposits = getQueryDocsOfflineSafe(
                    depositsCol.whereEqualTo("stallId", cleanStall.id)
                ).filter { doc -> doc.getString("stallName") != cleanStall.name }
                if (relatedDeposits.isNotEmpty()) {
                    relatedDeposits.chunked(400).forEach { chunk ->
                        val depBatch = db.batch()
                        chunk.forEach { doc ->
                            depBatch.update(
                                doc.reference,
                                mapOf(
                                    "stallName" to cleanStall.name,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        awaitOfflineSafeWrite(depBatch.commit())
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStall(id: Long): Result<Unit> {
        val docId = "stall_$id"
        val path = "users/$userId/stalls/$docId"
        return try {
            requireOwnerUid()
            appDao?.deleteStallPricesByStallId(id)
            appDao?.deleteStallById(id)
            val relatedPrices = getQueryDocsOfflineSafe(pricesCol.whereEqualTo("stallId", id))
            val batch = db.batch()
            batch.delete(stallsCol.document(docId))
            relatedPrices.forEach { batch.delete(it.reference) }
            awaitOfflineSafeWrite(batch.commit())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Stall Prices ===
    val allStallPrices: Flow<List<StallMenuPriceEntity>> = pricesCol
        .snapshots()
        .map { snapshot ->
            markSnapshotSyncState(snapshot.metadata.isFromCache, snapshot.metadata.hasPendingWrites())
            snapshot.documents.mapNotNull {
                it.toObject(StallMenuPriceDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
        }
        .onEach { list ->
            repoScope.launch {
                try {
                    appDao?.replaceStallPricesMirror(list)
                } catch (_: Exception) {}
            }
        }

    suspend fun getPriceForStallAndMenu(stallId: Long, menuId: Long): Double? {
        val docId = "sp_${stallId}_$menuId"
        val path = "users/$userId/stall_prices/$docId"
        return try {
            val snap = withTimeoutOrNull(1200L) {
                pricesCol.document(docId).get().await()
            } ?: try {
                pricesCol.document(docId).get(Source.CACHE).await()
            } catch (_: Exception) {
                null
            }
            if (snap != null && snap.exists()) {
                (snap.get("price") as? Number)?.toDouble()
            } else {
                appDao?.getPriceForStallAndMenu(stallId, menuId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            appDao?.getPriceForStallAndMenu(stallId, menuId)
        }
    }

    suspend fun setStallPrice(
        stallId: Long,
        menuId: Long,
        price: Double,
        customCommission: Double? = null,
        updateCustomCommission: Boolean = false
    ): Result<Unit> {
        val docId = "sp_${stallId}_$menuId"
        val path = "users/$userId/stall_prices/$docId"
        return try {
            requireOwnerUid()
            val ref = pricesCol.document(docId)
            val localExisting = appDao?.getStallPriceEntity(stallId, menuId)
            val cachedSnap = try {
                ref.get(Source.CACHE).await()
            } catch (_: Exception) {
                null
            }
            val remoteSnap = if (cachedSnap != null && cachedSnap.exists()) {
                cachedSnap
            } else if (localExisting != null) {
                null
            } else {
                withTimeoutOrNull(1200L) { ref.get().await() }
            }
            val exists = (remoteSnap?.exists() == true) || (localExisting != null)

            if (exists) {
                val safePrice = price.coerceAtLeast(0.0)
                val resolvedComm = if (updateCustomCommission) customCommission?.coerceAtLeast(0.0) else localExisting?.customCommission
                appDao?.insertOrUpdateStallPrice(
                    StallMenuPriceEntity(
                        id = localExisting?.id ?: 0L,
                        stallId = stallId,
                        menuId = menuId,
                        price = safePrice,
                        customCommission = resolvedComm
                    )
                )
                val updates = mutableMapOf<String, Any>(
                    "price" to safePrice,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (updateCustomCommission) {
                    if (customCommission != null) {
                        updates["customCommission"] = customCommission.coerceAtLeast(0.0)
                    } else {
                        updates["customCommission"] = FieldValue.delete()
                    }
                }
                awaitOfflineSafeWrite(ref.update(updates))
            } else {
                val localId = nextLocalId()
                val safePrice = price.coerceAtLeast(0.0)
                appDao?.insertOrUpdateStallPrice(
                    StallMenuPriceEntity(
                        id = localId,
                        stallId = stallId,
                        menuId = menuId,
                        price = safePrice,
                        customCommission = customCommission?.coerceAtLeast(0.0)
                    )
                )
                val data = buildMap<String, Any> {
                    put("localId", localId)
                    put("stallId", stallId)
                    put("menuId", menuId)
                    put("price", safePrice)
                    if (customCommission != null) {
                        put("customCommission", customCommission.coerceAtLeast(0.0))
                    }
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                awaitOfflineSafeWrite(ref.set(data))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeStallPrice(stallId: Long, menuId: Long): Result<Unit> {
        val docId = "sp_${stallId}_$menuId"
        val path = "users/$userId/stall_prices/$docId"
        return try {
            requireOwnerUid()
            appDao?.deleteStallPrice(stallId, menuId)
            awaitOfflineSafeWrite(pricesCol.document(docId).delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Menu Items ===
    val allMenuItems: Flow<List<MenuItemEntity>> = menusCol
        .snapshots()
        .map { snapshot ->
            markSnapshotSyncState(snapshot.metadata.isFromCache, snapshot.metadata.hasPendingWrites())
            snapshot.documents
                .mapNotNull { it.toObject(MenuItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity() }
                .sortedBy { it.name.lowercase() }
        }
        .onEach { list ->
            repoScope.launch {
                try {
                    appDao?.replaceMenuItemsMirror(list)
                } catch (_: Exception) {}
            }
        }

    val activeMenuItems: Flow<List<MenuItemEntity>> = allMenuItems.map { list ->
        list.filter { it.isActive }
    }

    suspend fun insertMenuItem(item: MenuItemEntity): Result<Long> {
        val newId = if (item.id > 0L) item.id else nextLocalId()
        val docId = "menu_$newId"
        val path = "users/$userId/menus/$docId"
        return try {
            requireOwnerUid()
            val clean = item.copy(
                id = newId,
                name = item.name.trim(),
                hpp = item.hpp.coerceAtLeast(0.0),
                price = item.price.coerceAtLeast(0.0),
                unit = item.unit.trim().ifEmpty { "pcs" }
            )
            appDao?.insertMenuItem(clean)
            val data = buildMap<String, Any> {
                put("localId", newId)
                put("name", clean.name)
                put("hpp", clean.hpp)
                put("price", clean.price)
                put("unit", clean.unit)
                clean.photoUri?.takeIf { it.isNotBlank() }?.let { put("photoUri", it) }
                put("active", clean.isActive)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            awaitOfflineSafeWrite(menusCol.document(docId).set(data))
            Result.success(newId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMenuItem(item: MenuItemEntity): Result<Unit> {
        val docId = "menu_${item.id}"
        val path = "users/$userId/menus/$docId"
        return try {
            requireOwnerUid()
            val clean = item.copy(
                name = item.name.trim(),
                hpp = item.hpp.coerceAtLeast(0.0),
                price = item.price.coerceAtLeast(0.0),
                unit = item.unit.trim().ifEmpty { "pcs" }
            )
            appDao?.updateMenuItem(clean)
            val updates = mutableMapOf<String, Any>(
                "name" to clean.name,
                "hpp" to clean.hpp,
                "price" to clean.price,
                "unit" to clean.unit,
                "active" to clean.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!clean.photoUri.isNullOrBlank()) {
                updates["photoUri"] = clean.photoUri
            } else {
                updates["photoUri"] = FieldValue.delete()
            }
            awaitOfflineSafeWrite(menusCol.document(docId).update(updates))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMenuItem(id: Long): Result<Unit> {
        val docId = "menu_$id"
        val path = "users/$userId/menus/$docId"
        return try {
            requireOwnerUid()
            appDao?.deleteStallPricesByMenuId(id)
            appDao?.deleteMenuItemById(id)
            val relatedPrices = getQueryDocsOfflineSafe(pricesCol.whereEqualTo("menuId", id))
            val batch = db.batch()
            batch.delete(menusCol.document(docId))
            relatedPrices.forEach { batch.delete(it.reference) }
            awaitOfflineSafeWrite(batch.commit())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Deposits, Deposit Items, Payments ===
    private val rawDeposits: Flow<List<DepositEntity>> = depositsCol
        .snapshots()
        .map { snapshot ->
            markSnapshotSyncState(snapshot.metadata.isFromCache, snapshot.metadata.hasPendingWrites())
            snapshot.documents.mapNotNull {
                it.toObject(DepositDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
        }
        .onEach { list ->
            repoScope.launch {
                try {
                    appDao?.replaceDepositsMirror(list)
                } catch (_: Exception) {}
            }
        }

    private val rawDepositItems: Flow<List<DepositItemEntity>> = depositItemsCol
        .snapshots()
        .map { snapshot ->
            markSnapshotSyncState(snapshot.metadata.isFromCache, snapshot.metadata.hasPendingWrites())
            snapshot.documents.mapNotNull {
                it.toObject(DepositItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
        }
        .onEach { list ->
            repoScope.launch {
                try {
                    appDao?.replaceDepositItemsMirror(list)
                } catch (_: Exception) {}
            }
        }

    private val rawPayments: Flow<List<PaymentEntity>> = paymentsCol
        .snapshots()
        .map { snapshot ->
            markSnapshotSyncState(snapshot.metadata.isFromCache, snapshot.metadata.hasPendingWrites())
            snapshot.documents.mapNotNull {
                it.toObject(PaymentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
        }
        .onEach { list ->
            repoScope.launch {
                try {
                    appDao?.replacePaymentsMirror(list)
                } catch (_: Exception) {}
            }
        }

    val allDeposits: Flow<List<DepositWithDetails>> = combine(
        rawDeposits,
        rawDepositItems,
        rawPayments
    ) { deposits, items, payments ->
        val itemsByDeposit = items.groupBy { it.depositId }
        val paymentsByDeposit = payments.groupBy { it.depositId }
        deposits
            .sortedWith(compareByDescending<DepositEntity> { it.date }.thenByDescending { it.createdAt })
            .map { dep ->
                DepositWithDetails(
                    deposit = dep,
                    items = (itemsByDeposit[dep.id] ?: emptyList()).sortedBy { it.id },
                    payments = (paymentsByDeposit[dep.id] ?: emptyList()).sortedByDescending { it.createdAt }
                )
            }
    }

    suspend fun getDepositById(id: Long): DepositWithDetails? {
        val depPath = "users/$userId/deposits/dep_$id"
        return try {
            val depSnap = withTimeoutOrNull(1500L) {
                depositsCol.document("dep_$id").get().await()
            } ?: try {
                depositsCol.document("dep_$id").get(Source.CACHE).await()
            } catch (_: Exception) {
                null
            }
            val deposit = depSnap?.toObject(
                DepositDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toEntity()

            if (deposit != null) {
                val itemSnaps = getQueryDocsOfflineSafe(depositItemsCol.whereEqualTo("depositId", id))
                val items = itemSnaps.mapNotNull {
                    it.toObject(DepositItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
                }.sortedBy { it.id }

                val paySnaps = getQueryDocsOfflineSafe(paymentsCol.whereEqualTo("depositId", id))
                val payments = paySnaps.mapNotNull {
                    it.toObject(PaymentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
                }.sortedByDescending { it.createdAt }

                DepositWithDetails(deposit = deposit, items = items, payments = payments)
            } else {
                appDao?.getDepositAggregateById(id)?.let { agg ->
                    DepositWithDetails(
                        deposit = agg.deposit,
                        items = agg.items.sortedBy { it.id },
                        payments = agg.payments.sortedByDescending { it.createdAt }
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, depPath)
            appDao?.getDepositAggregateById(id)?.let { agg ->
                DepositWithDetails(
                    deposit = agg.deposit,
                    items = agg.items.sortedBy { it.id },
                    payments = agg.payments.sortedByDescending { it.createdAt }
                )
            }
        }
    }

    suspend fun createDeposit(
        deposit: DepositEntity,
        items: List<DepositItemEntity>
    ): Result<Long> {
        val depositId = if (deposit.id > 0L) deposit.id else nextLocalId()
        val depDocId = "dep_$depositId"
        val path = "users/$userId/deposits/$depDocId"
        return try {
            requireOwnerUid()
            val cleanDeposit = deposit.copy(
                id = depositId,
                stallName = deposit.stallName.trim(),
                date = deposit.date.trim(),
                notes = deposit.notes.trim(),
                createdAt = deposit.createdAt.coerceAtLeast(0L)
            )
            val materializedItems = items.map { item ->
                val itemId = if (item.id > 0L) item.id else nextLocalId()
                val safeSent = item.quantitySent.coerceAtLeast(0)
                val safeSold = item.quantitySold.coerceIn(0, safeSent)
                item.copy(
                    id = itemId,
                    depositId = depositId,
                    menuName = item.menuName.trim(),
                    unit = item.unit.trim().ifEmpty { "pcs" },
                    priceSnapshot = item.priceSnapshot.coerceAtLeast(0.0),
                    consumerPriceSnapshot = item.consumerPriceSnapshot.coerceAtLeast(0.0),
                    commissionSnapshot = item.commissionSnapshot.coerceAtLeast(0.0),
                    quantitySent = safeSent,
                    quantitySold = safeSold,
                    damagedQty = item.damagedQty.coerceAtLeast(0),
                    resaleableQty = item.resaleableQty.coerceAtLeast(0),
                    selfConsumedQty = item.selfConsumedQty.coerceAtLeast(0)
                )
            }

            appDao?.insertDeposit(cleanDeposit)
            if (materializedItems.isNotEmpty()) {
                appDao?.insertDepositItems(materializedItems)
            }

            val batch = db.batch()
            val depData = buildMap<String, Any> {
                put("localId", depositId)
                cleanDeposit.stallId?.takeIf { it > 0L }?.let { put("stallId", it) }
                put("stallName", cleanDeposit.stallName)
                put("date", cleanDeposit.date)
                put("notes", cleanDeposit.notes)
                put("holiday", cleanDeposit.isHoliday)
                put("createdAtMillis", cleanDeposit.createdAt)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(depositsCol.document(depDocId), depData)

            materializedItems.forEach { item ->
                val itemDocId = "item_${item.id}"
                val itemData = buildMap<String, Any> {
                    put("localId", item.id)
                    put("depositId", depositId)
                    item.menuId?.takeIf { it > 0L }?.let { put("menuId", it) }
                    put("menuName", item.menuName)
                    put("unit", item.unit)
                    put("priceSnapshot", item.priceSnapshot)
                    put("consumerPriceSnapshot", item.consumerPriceSnapshot)
                    put("commissionSnapshot", item.commissionSnapshot)
                    put("quantitySent", item.quantitySent)
                    put("quantitySold", item.quantitySold)
                    put("recordedSale", item.hasRecordedSale)
                    put("damagedQty", item.damagedQty)
                    put("resaleableQty", item.resaleableQty)
                    put("selfConsumedQty", item.selfConsumedQty)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(depositItemsCol.document(itemDocId), itemData)
            }
            awaitOfflineSafeWrite(batch.commit())
            Result.success(depositId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSalesResult(items: List<DepositItemEntity>): Result<Unit> {
        val path = "users/$userId/deposit_items"
        return try {
            requireOwnerUid()
            val safeItems = items.map { item ->
                val safeSent = item.quantitySent.coerceAtLeast(0)
                val safeSold = item.quantitySold.coerceIn(0, safeSent)
                item.copy(
                    quantitySent = safeSent,
                    quantitySold = safeSold,
                    damagedQty = item.damagedQty.coerceAtLeast(0),
                    resaleableQty = item.resaleableQty.coerceAtLeast(0),
                    selfConsumedQty = item.selfConsumedQty.coerceAtLeast(0)
                )
            }
            appDao?.updateDepositItems(safeItems)

            val batch = db.batch()
            safeItems.forEach { item ->
                batch.update(
                    depositItemsCol.document("item_${item.id}"),
                    mapOf(
                        "quantitySold" to item.quantitySold,
                        "recordedSale" to item.hasRecordedSale,
                        "damagedQty" to item.damagedQty,
                        "resaleableQty" to item.resaleableQty,
                        "selfConsumedQty" to item.selfConsumedQty,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            awaitOfflineSafeWrite(batch.commit())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addPayment(payment: PaymentEntity): Result<Long> {
        val payId = if (payment.id > 0L) payment.id else nextLocalId()
        val docId = "pay_$payId"
        val path = "users/$userId/payments/$docId"
        return try {
            requireOwnerUid()
            val cleanPayment = payment.copy(
                id = payId,
                amountPaid = payment.amountPaid.coerceAtLeast(0.0),
                paymentDate = payment.paymentDate.trim(),
                paymentMethod = payment.paymentMethod.trim().ifEmpty { "Tunai" },
                notes = payment.notes.trim(),
                createdAt = payment.createdAt.coerceAtLeast(0L)
            )
            appDao?.insertPayment(cleanPayment)
            val data = mapOf(
                "localId" to payId,
                "depositId" to cleanPayment.depositId,
                "amountPaid" to cleanPayment.amountPaid,
                "paymentDate" to cleanPayment.paymentDate,
                "paymentMethod" to cleanPayment.paymentMethod,
                "notes" to cleanPayment.notes,
                "createdAtMillis" to cleanPayment.createdAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            awaitOfflineSafeWrite(paymentsCol.document(docId).set(data))
            Result.success(payId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDeposit(depositId: Long): Result<Unit> {
        val path = "users/$userId/deposits/dep_$depositId"
        return try {
            requireOwnerUid()
            appDao?.deletePaymentsByDepositId(depositId)
            appDao?.deleteDepositItemsByDepositId(depositId)
            appDao?.deleteDepositById(depositId)

            val relatedItems = getQueryDocsOfflineSafe(depositItemsCol.whereEqualTo("depositId", depositId))
            val relatedPayments = getQueryDocsOfflineSafe(paymentsCol.whereEqualTo("depositId", depositId))
            val batch = db.batch()
            batch.delete(depositsCol.document("dep_$depositId"))
            relatedItems.forEach { batch.delete(it.reference) }
            relatedPayments.forEach { batch.delete(it.reference) }
            awaitOfflineSafeWrite(batch.commit())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(paymentId: Long): Result<Unit> {
        val path = "users/$userId/payments/pay_$paymentId"
        return try {
            requireOwnerUid()
            appDao?.deletePaymentById(paymentId)
            awaitOfflineSafeWrite(paymentsCol.document("pay_$paymentId").delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Operational & Capital Expenses ===
    val allExpenses: Flow<List<ExpenseEntity>> = expensesCol
        .snapshots()
        .map { snapshot ->
            markSnapshotSyncState(snapshot.metadata.isFromCache, snapshot.metadata.hasPendingWrites())
            snapshot.documents
                .mapNotNull { it.toObject(ExpenseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity() }
                .sortedWith(compareByDescending<ExpenseEntity> { it.date }.thenByDescending { it.createdAt })
        }
        .onEach { list ->
            repoScope.launch {
                try {
                    appDao?.replaceExpensesMirror(list)
                } catch (_: Exception) {}
            }
        }

    suspend fun insertExpense(expense: ExpenseEntity): Result<Long> {
        val expId = if (expense.id > 0L) expense.id else nextLocalId()
        val docId = "exp_$expId"
        val path = "users/$userId/expenses/$docId"
        return try {
            requireOwnerUid()
            val normalizedCategory = if (expense.category == ExpenseCategory.MODAL) {
                ExpenseCategory.MODAL
            } else {
                ExpenseCategory.OPERASIONAL
            }
            val clean = expense.copy(
                id = expId,
                title = expense.title.trim(),
                category = normalizedCategory,
                amount = expense.amount.coerceAtLeast(0.0),
                date = expense.date.trim(),
                notes = expense.notes.trim(),
                createdAt = expense.createdAt.coerceAtLeast(0L)
            )
            appDao?.insertExpense(clean)
            val data = mapOf(
                "localId" to expId,
                "title" to clean.title,
                "category" to normalizedCategory,
                "amount" to clean.amount,
                "date" to clean.date,
                "notes" to clean.notes,
                "createdAtMillis" to clean.createdAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            awaitOfflineSafeWrite(expensesCol.document(docId).set(data))
            Result.success(expId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateExpense(expense: ExpenseEntity): Result<Unit> {
        val docId = "exp_${expense.id}"
        val path = "users/$userId/expenses/$docId"
        return try {
            requireOwnerUid()
            val normalizedCategory = if (expense.category == ExpenseCategory.MODAL) {
                ExpenseCategory.MODAL
            } else {
                ExpenseCategory.OPERASIONAL
            }
            val clean = expense.copy(
                title = expense.title.trim(),
                category = normalizedCategory,
                amount = expense.amount.coerceAtLeast(0.0),
                date = expense.date.trim(),
                notes = expense.notes.trim()
            )
            appDao?.insertExpense(clean)
            val updates = mapOf(
                "title" to clean.title,
                "category" to normalizedCategory,
                "amount" to clean.amount,
                "date" to clean.date,
                "notes" to clean.notes,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            awaitOfflineSafeWrite(expensesCol.document(docId).update(updates))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: Long): Result<Unit> {
        val path = "users/$userId/expenses/exp_$expenseId"
        return try {
            requireOwnerUid()
            appDao?.deleteExpenseById(expenseId)
            awaitOfflineSafeWrite(expensesCol.document("exp_$expenseId").delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Auto-Restore from Cloud to Room (on Login / New Device) & Periodic Sync ===
    suspend fun restoreCloudToRoom(): Result<Boolean> = syncMutex.withLock {
        val path = "users/$userId"
        try {
            requireOwnerUid()
            val profileSnap = userDoc.get().await()
            profileSnap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toBusinessProfile()
                ?.let { preferences?.saveBusinessProfile(it) }

            val stalls = stallsCol.get().await().documents.mapNotNull {
                it.toObject(StallDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
            val menus = menusCol.get().await().documents.mapNotNull {
                it.toObject(MenuItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
            val prices = pricesCol.get().await().documents.mapNotNull {
                it.toObject(StallMenuPriceDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
            val deposits = depositsCol.get().await().documents.mapNotNull {
                it.toObject(DepositDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
            val items = depositItemsCol.get().await().documents.mapNotNull {
                it.toObject(DepositItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
            val payments = paymentsCol.get().await().documents.mapNotNull {
                it.toObject(PaymentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
            val expenses = expensesCol.get().await().documents.mapNotNull {
                it.toObject(ExpenseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }

            appDao?.replaceAllCloudData(
                stalls = stalls,
                menus = menus,
                prices = prices,
                deposits = deposits,
                depositItems = items,
                payments = payments,
                expenses = expenses
            )

            preferences?.setHasPendingSync(false)
            preferences?.setLastSyncTime(System.currentTimeMillis())
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Flushes any offline-queued Firestore mutations and refreshes the local Room mirror
     * from Firestore server so every 1-hour scheduled worker or manual sync guarantees parity.
     */
    suspend fun forceSyncNow(): Result<Boolean> {
        return try {
            requireOwnerUid()
            withTimeoutOrNull(8000L) {
                db.waitForPendingWrites().await()
            }
            restoreCloudToRoom()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // === Clean Account Start (No Dummy Sample Data Seeding) ===
    suspend fun ensureInitialSampleDataSeeded(
        shouldCheckLegacySampleUpgrade: Boolean = false,
        onTemplateChecked: () -> Unit = {}
    ): Result<Unit> = seedMutex.withLock {
        val path = "users/$userId"
        try {
            requireOwnerUid()
            val profileSnap = withTimeoutOrNull(1800L) { userDoc.get().await() }
            val alreadySeeded = profileSnap?.getBoolean("seededDefaults") == true
            if (profileSnap != null && !alreadySeeded) {
                awaitOfflineSafeWrite(
                    userDoc.update(
                        mapOf(
                            "seededDefaults" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }
            onTemplateChecked()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // === Backup & Restore (Per Account Cloud JSON) ===
    suspend fun createBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "CatatJualan")
        root.put("version", 3)
        root.put("timestamp", System.currentTimeMillis())

        val stalls = getQueryDocsOfflineSafe(stallsCol).mapNotNull {
            it.toObject(StallDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
        }.ifEmpty { appDao?.getAllStallsList().orEmpty() }

        val menus = getQueryDocsOfflineSafe(menusCol).mapNotNull {
            it.toObject(MenuItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
        }.ifEmpty { appDao?.getAllMenuItemsList().orEmpty() }

        val prices = getQueryDocsOfflineSafe(pricesCol).mapNotNull {
            it.toObject(StallMenuPriceDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
        }.ifEmpty { appDao?.getAllStallPricesList().orEmpty() }

        val deposits = getQueryDocsOfflineSafe(depositsCol).mapNotNull {
            it.toObject(DepositDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
        }.ifEmpty { appDao?.getAllDepositsList().orEmpty() }

        val items = getQueryDocsOfflineSafe(depositItemsCol).mapNotNull {
            it.toObject(DepositItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
        }.ifEmpty { appDao?.getAllDepositItemsList().orEmpty() }

        val payments = getQueryDocsOfflineSafe(paymentsCol).mapNotNull {
            it.toObject(PaymentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
        }.ifEmpty { appDao?.getAllPaymentsList().orEmpty() }

        val expenses = getQueryDocsOfflineSafe(expensesCol).mapNotNull {
            it.toObject(ExpenseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
        }.ifEmpty { appDao?.getAllExpensesList().orEmpty() }

        val stallsArray = JSONArray()
        stalls.forEach { s ->
            stallsArray.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("address", s.address)
                put("phone", s.phone)
                put("notes", s.notes)
                put("commissionPerItem", s.commissionPerItem)
                put("isActive", s.isActive)
                put("photoUri", s.photoUri ?: "")
            })
        }
        root.put("stalls", stallsArray)

        val menusArray = JSONArray()
        menus.forEach { m ->
            menusArray.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("hpp", m.hpp)
                put("price", m.price)
                put("unit", m.unit)
                put("isActive", m.isActive)
                put("photoUri", m.photoUri ?: "")
            })
        }
        root.put("menu_items", menusArray)

        val pricesArray = JSONArray()
        prices.forEach { p ->
            pricesArray.put(JSONObject().apply {
                put("id", p.id)
                put("stallId", p.stallId)
                put("menuId", p.menuId)
                put("price", p.price)
                if (p.customCommission != null) {
                    put("customCommission", p.customCommission)
                }
            })
        }
        root.put("stall_menu_prices", pricesArray)

        val depositsArray = JSONArray()
        deposits.forEach { d ->
            depositsArray.put(JSONObject().apply {
                put("id", d.id)
                put("stallId", d.stallId ?: -1L)
                put("stallName", d.stallName)
                put("date", d.date)
                put("notes", d.notes)
                put("isHoliday", d.isHoliday)
                put("createdAt", d.createdAt)
            })
        }
        root.put("deposits", depositsArray)

        val itemsArray = JSONArray()
        items.forEach { di ->
            itemsArray.put(JSONObject().apply {
                put("id", di.id)
                put("depositId", di.depositId)
                put("menuId", di.menuId ?: -1L)
                put("menuName", di.menuName)
                put("unit", di.unit)
                put("priceSnapshot", di.priceSnapshot)
                put("consumerPriceSnapshot", di.consumerPriceSnapshot)
                put("commissionSnapshot", di.commissionSnapshot)
                put("quantitySent", di.quantitySent)
                put("quantitySold", di.quantitySold)
                put("hasRecordedSale", di.hasRecordedSale)
                put("damagedQty", di.damagedQty)
                put("resaleableQty", di.resaleableQty)
                put("selfConsumedQty", di.selfConsumedQty)
            })
        }
        root.put("deposit_items", itemsArray)

        val paymentsArray = JSONArray()
        payments.forEach { py ->
            paymentsArray.put(JSONObject().apply {
                put("id", py.id)
                put("depositId", py.depositId)
                put("amountPaid", py.amountPaid)
                put("paymentDate", py.paymentDate)
                put("paymentMethod", py.paymentMethod)
                put("notes", py.notes)
                put("createdAt", py.createdAt)
            })
        }
        root.put("payments", paymentsArray)

        val expensesArray = JSONArray()
        expenses.forEach { ex ->
            expensesArray.put(JSONObject().apply {
                put("id", ex.id)
                put("title", ex.title)
                put("category", ex.category)
                put("amount", ex.amount)
                put("date", ex.date)
                put("notes", ex.notes)
                put("createdAt", ex.createdAt)
            })
        }
        root.put("expenses", expensesArray)

        root.toString(2)
    }

    suspend fun restoreFromBackupJson(jsonString: String): Boolean = withContext(Dispatchers.IO) {
        try {
            requireOwnerUid()
            val root = JSONObject(jsonString)
            if (!root.has("app") || root.getString("app") != "CatatJualan") {
                return@withContext false
            }

            clearCollection(expensesCol)
            clearCollection(paymentsCol)
            clearCollection(depositItemsCol)
            clearCollection(depositsCol)
            clearCollection(pricesCol)
            clearCollection(stallsCol)
            clearCollection(menusCol)
            appDao?.replaceAllCloudData(
                emptyList(), emptyList(), emptyList(),
                emptyList(), emptyList(), emptyList(), emptyList()
            )

            if (root.has("stalls")) {
                val arr = root.getJSONArray("stalls")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optLong("id", 0L).takeIf { it > 0L } ?: nextLocalId()
                    insertStall(
                        StallEntity(
                            id = id,
                            name = obj.getString("name"),
                            address = obj.optString("address", ""),
                            phone = obj.optString("phone", ""),
                            notes = obj.optString("notes", ""),
                            commissionPerItem = obj.optDouble("commissionPerItem", 0.0).coerceAtLeast(0.0),
                            isActive = obj.optBoolean("isActive", true),
                            photoUri = obj.optString("photoUri").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }

            if (root.has("menu_items")) {
                val arr = root.getJSONArray("menu_items")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optLong("id", 0L).takeIf { it > 0L } ?: nextLocalId()
                    insertMenuItem(
                        MenuItemEntity(
                            id = id,
                            name = obj.getString("name"),
                            hpp = obj.optDouble("hpp", 0.0),
                            price = obj.optDouble("price", 0.0),
                            unit = obj.optString("unit", "pcs"),
                            isActive = obj.optBoolean("isActive", true),
                            photoUri = obj.optString("photoUri").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }

            if (root.has("stall_menu_prices")) {
                val arr = root.getJSONArray("stall_menu_prices")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val hasCustomComm = obj.has("customCommission") && !obj.isNull("customCommission")
                    setStallPrice(
                        stallId = obj.getLong("stallId"),
                        menuId = obj.getLong("menuId"),
                        price = obj.getDouble("price"),
                        customCommission = if (hasCustomComm) obj.optDouble("customCommission", 0.0) else null,
                        updateCustomCommission = hasCustomComm
                    )
                }
            }

            val restoredItemsByDep = mutableMapOf<Long, MutableList<DepositItemEntity>>()
            if (root.has("deposit_items")) {
                val arr = root.getJSONArray("deposit_items")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val depId = obj.getLong("depositId")
                    val mId = obj.optLong("menuId", -1L)
                    val item = DepositItemEntity(
                        id = obj.optLong("id", 0L).takeIf { it > 0L } ?: nextLocalId(),
                        depositId = depId,
                        menuId = if (mId > 0L) mId else null,
                        menuName = obj.getString("menuName"),
                        unit = obj.optString("unit", "pcs"),
                        priceSnapshot = obj.optDouble("priceSnapshot", 0.0),
                        consumerPriceSnapshot = obj.optDouble("consumerPriceSnapshot", 0.0),
                        commissionSnapshot = obj.optDouble("commissionSnapshot", 0.0),
                        quantitySent = obj.optInt("quantitySent", 0),
                        quantitySold = obj.optInt("quantitySold", 0),
                        hasRecordedSale = obj.optBoolean("hasRecordedSale", obj.optInt("quantitySold", 0) > 0),
                        damagedQty = obj.optInt("damagedQty", 0),
                        resaleableQty = obj.optInt("resaleableQty", 0),
                        selfConsumedQty = obj.optInt("selfConsumedQty", 0)
                    )
                    restoredItemsByDep.getOrPut(depId) { mutableListOf() }.add(item)
                }
            }

            if (root.has("deposits")) {
                val arr = root.getJSONArray("deposits")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val depId = obj.optLong("id", 0L).takeIf { it > 0L } ?: nextLocalId()
                    val sId = obj.optLong("stallId", -1L)
                    val dep = DepositEntity(
                        id = depId,
                        stallId = if (sId > 0L) sId else null,
                        stallName = obj.getString("stallName"),
                        date = obj.getString("date"),
                        notes = obj.optString("notes", ""),
                        isHoliday = obj.optBoolean("isHoliday", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                    createDeposit(dep, restoredItemsByDep[depId] ?: emptyList())
                }
            }

            if (root.has("payments")) {
                val arr = root.getJSONArray("payments")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val payId = obj.optLong("id", 0L).takeIf { it > 0L } ?: nextLocalId()
                    addPayment(
                        PaymentEntity(
                            id = payId,
                            depositId = obj.getLong("depositId"),
                            amountPaid = if (obj.has("amountPaid")) obj.getDouble("amountPaid") else obj.optDouble("amount", 0.0),
                            paymentDate = obj.getString("paymentDate"),
                            paymentMethod = obj.optString("paymentMethod", obj.optString("method", "Tunai")),
                            notes = obj.optString("notes", ""),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            if (root.has("expenses")) {
                val arr = root.getJSONArray("expenses")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val expId = obj.optLong("id", 0L).takeIf { it > 0L } ?: nextLocalId()
                    insertExpense(
                        ExpenseEntity(
                            id = expId,
                            title = obj.getString("title"),
                            category = obj.optString("category", ExpenseCategory.OPERASIONAL),
                            amount = obj.optDouble("amount", 0.0),
                            date = obj.getString("date"),
                            notes = obj.optString("notes", ""),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            preferences?.setHasPendingSync(false)
            preferences?.setLastSyncTime(System.currentTimeMillis())
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId")
            false
        }
    }

    private suspend fun clearCollection(collectionRef: com.google.firebase.firestore.CollectionReference) {
        val docs = collectionRef.get().await().documents
        docs.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it.reference) }
            awaitOfflineSafeWrite(batch.commit())
        }
    }
}
