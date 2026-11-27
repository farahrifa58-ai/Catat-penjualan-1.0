package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.entity.DepositEntity
import com.example.data.local.entity.DepositItemEntity
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.MenuItemEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.StallEntity
import com.example.data.local.entity.StallMenuPriceEntity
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
import com.example.util.ImageStorageHelper
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

class FirestoreAppRepository(
    private val db: FirebaseFirestore,
    private val userId: String,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context, userId: String) : this(
        db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)),
        userId = userId,
        auth = Firebase.auth
    )

    private val idCounter = AtomicLong(System.currentTimeMillis() * 100L)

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
            userDoc.update(
                mapOf(
                    "businessName" to normalizedName,
                    "tagline" to profile.tagline.trim(),
                    "iconKey" to profile.iconKey,
                    "colorKey" to profile.colorKey,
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

    // === Stalls ===
    val allStalls: Flow<List<StallEntity>> = stallsCol
        .snapshots()
        .map { snapshot ->
            snapshot.documents
                .mapNotNull { it.toObject(StallDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity() }
                .sortedBy { it.name.lowercase() }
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
            val data = buildMap<String, Any> {
                put("localId", newId)
                put("name", stall.name.trim())
                put("address", stall.address.trim())
                put("notes", stall.notes.trim())
                stall.photoUri?.takeIf { it.isNotBlank() }?.let { put("photoUri", it) }
                put("active", stall.isActive)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            stallsCol.document(docId).set(data).await()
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
            val updates = mutableMapOf<String, Any>(
                "name" to stall.name.trim(),
                "address" to stall.address.trim(),
                "notes" to stall.notes.trim(),
                "active" to stall.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!stall.photoUri.isNullOrBlank()) {
                updates["photoUri"] = stall.photoUri
            } else {
                updates["photoUri"] = FieldValue.delete()
            }
            stallsCol.document(docId).update(updates).await()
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
            val relatedPrices = pricesCol.whereEqualTo("stallId", id).get().await()
            val batch = db.batch()
            batch.delete(stallsCol.document(docId))
            relatedPrices.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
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
            snapshot.documents.mapNotNull {
                it.toObject(StallMenuPriceDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
        }

    suspend fun getPriceForStallAndMenu(stallId: Long, menuId: Long): Double? {
        val docId = "sp_${stallId}_$menuId"
        val path = "users/$userId/stall_prices/$docId"
        return try {
            val snap = pricesCol.document(docId).get().await()
            if (snap.exists()) (snap.get("price") as? Number)?.toDouble() else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    suspend fun setStallPrice(stallId: Long, menuId: Long, price: Double): Result<Unit> {
        val docId = "sp_${stallId}_$menuId"
        val path = "users/$userId/stall_prices/$docId"
        return try {
            requireOwnerUid()
            val ref = pricesCol.document(docId)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "price" to price.coerceAtLeast(0.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val localId = nextLocalId()
                ref.set(
                    mapOf(
                        "localId" to localId,
                        "stallId" to stallId,
                        "menuId" to menuId,
                        "price" to price.coerceAtLeast(0.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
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
            pricesCol.document(docId).delete().await()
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
            snapshot.documents
                .mapNotNull { it.toObject(MenuItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity() }
                .sortedBy { it.name.lowercase() }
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
            val data = buildMap<String, Any> {
                put("localId", newId)
                put("name", item.name.trim())
                put("hpp", item.hpp.coerceAtLeast(0.0))
                put("price", item.price.coerceAtLeast(0.0))
                put("unit", item.unit.trim().ifEmpty { "pcs" })
                item.photoUri?.takeIf { it.isNotBlank() }?.let { put("photoUri", it) }
                put("active", item.isActive)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            menusCol.document(docId).set(data).await()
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
            val updates = mutableMapOf<String, Any>(
                "name" to item.name.trim(),
                "hpp" to item.hpp.coerceAtLeast(0.0),
                "price" to item.price.coerceAtLeast(0.0),
                "unit" to item.unit.trim().ifEmpty { "pcs" },
                "active" to item.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!item.photoUri.isNullOrBlank()) {
                updates["photoUri"] = item.photoUri
            } else {
                updates["photoUri"] = FieldValue.delete()
            }
            menusCol.document(docId).update(updates).await()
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
            val relatedPrices = pricesCol.whereEqualTo("menuId", id).get().await()
            val batch = db.batch()
            batch.delete(menusCol.document(docId))
            relatedPrices.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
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
            snapshot.documents.mapNotNull {
                it.toObject(DepositDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
        }

    private val rawDepositItems: Flow<List<DepositItemEntity>> = depositItemsCol
        .snapshots()
        .map { snapshot ->
            snapshot.documents.mapNotNull {
                it.toObject(DepositItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
        }

    private val rawPayments: Flow<List<PaymentEntity>> = paymentsCol
        .snapshots()
        .map { snapshot ->
            snapshot.documents.mapNotNull {
                it.toObject(PaymentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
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
            val depSnap = depositsCol.document("dep_$id").get().await()
            val deposit = depSnap.toObject(
                DepositDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toEntity() ?: return null

            val itemSnaps = depositItemsCol.whereEqualTo("depositId", id).get().await()
            val items = itemSnaps.documents.mapNotNull {
                it.toObject(DepositItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }.sortedBy { it.id }

            val paySnaps = paymentsCol.whereEqualTo("depositId", id).get().await()
            val payments = paySnaps.documents.mapNotNull {
                it.toObject(PaymentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }.sortedByDescending { it.createdAt }

            DepositWithDetails(deposit = deposit, items = items, payments = payments)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, depPath)
            null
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
            val batch = db.batch()
            val depData = buildMap<String, Any> {
                put("localId", depositId)
                deposit.stallId?.takeIf { it > 0L }?.let { put("stallId", it) }
                put("stallName", deposit.stallName.trim())
                put("date", deposit.date.trim())
                put("notes", deposit.notes.trim())
                put("holiday", deposit.isHoliday)
                put("createdAtMillis", deposit.createdAt.coerceAtLeast(0L))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(depositsCol.document(depDocId), depData)

            items.forEach { item ->
                val itemId = if (item.id > 0L) item.id else nextLocalId()
                val itemDocId = "item_$itemId"
                val safeSent = item.quantitySent.coerceAtLeast(0)
                val safeSold = item.quantitySold.coerceIn(0, safeSent)
                val itemData = buildMap<String, Any> {
                    put("localId", itemId)
                    put("depositId", depositId)
                    item.menuId?.takeIf { it > 0L }?.let { put("menuId", it) }
                    put("menuName", item.menuName.trim())
                    put("unit", item.unit.trim().ifEmpty { "pcs" })
                    put("priceSnapshot", item.priceSnapshot.coerceAtLeast(0.0))
                    put("quantitySent", safeSent)
                    put("quantitySold", safeSold)
                    put("recordedSale", item.hasRecordedSale)
                    put("damagedQty", item.damagedQty.coerceAtLeast(0))
                    put("resaleableQty", item.resaleableQty.coerceAtLeast(0))
                    put("selfConsumedQty", item.selfConsumedQty.coerceAtLeast(0))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(depositItemsCol.document(itemDocId), itemData)
            }
            batch.commit().await()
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
            val batch = db.batch()
            items.forEach { item ->
                val safeSent = item.quantitySent.coerceAtLeast(0)
                val safeSold = item.quantitySold.coerceIn(0, safeSent)
                batch.update(
                    depositItemsCol.document("item_${item.id}"),
                    mapOf(
                        "quantitySold" to safeSold,
                        "recordedSale" to item.hasRecordedSale,
                        "damagedQty" to item.damagedQty.coerceAtLeast(0),
                        "resaleableQty" to item.resaleableQty.coerceAtLeast(0),
                        "selfConsumedQty" to item.selfConsumedQty.coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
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
            val data = mapOf(
                "localId" to payId,
                "depositId" to payment.depositId,
                "amountPaid" to payment.amountPaid.coerceAtLeast(0.0),
                "paymentDate" to payment.paymentDate.trim(),
                "paymentMethod" to payment.paymentMethod.trim().ifEmpty { "Tunai" },
                "notes" to payment.notes.trim(),
                "createdAtMillis" to payment.createdAt.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            paymentsCol.document(docId).set(data).await()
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
            val relatedItems = depositItemsCol.whereEqualTo("depositId", depositId).get().await()
            val relatedPayments = paymentsCol.whereEqualTo("depositId", depositId).get().await()
            val batch = db.batch()
            batch.delete(depositsCol.document("dep_$depositId"))
            relatedItems.documents.forEach { batch.delete(it.reference) }
            relatedPayments.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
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
            paymentsCol.document("pay_$paymentId").delete().await()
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
            snapshot.documents
                .mapNotNull { it.toObject(ExpenseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity() }
                .sortedWith(compareByDescending<ExpenseEntity> { it.date }.thenByDescending { it.createdAt })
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
            val data = mapOf(
                "localId" to expId,
                "title" to expense.title.trim(),
                "category" to normalizedCategory,
                "amount" to expense.amount.coerceAtLeast(0.0),
                "date" to expense.date.trim(),
                "notes" to expense.notes.trim(),
                "createdAtMillis" to expense.createdAt.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            expensesCol.document(docId).set(data).await()
            Result.success(expId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: Long): Result<Unit> {
        val path = "users/$userId/expenses/exp_$expenseId"
        return try {
            requireOwnerUid()
            expensesCol.document("exp_$expenseId").delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Initial Sample Data Seeding (Once Per User Account) ===
    suspend fun ensureInitialSampleDataSeeded(
        shouldCheckLegacySampleUpgrade: Boolean = false,
        onTemplateChecked: () -> Unit = {}
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireOwnerUid()
            val profileSnap = userDoc.get().await()
            val alreadySeeded = profileSnap.getBoolean("seededDefaults") == true
            if (!alreadySeeded) {
                val existingMenus = menusCol.limit(1).get().await()
                val existingStalls = stallsCol.limit(1).get().await()
                if (existingMenus.isEmpty && existingStalls.isEmpty) {
                    seedSampleDataBatch()
                }

                userDoc.update(
                    mapOf(
                        "seededDefaults" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                onTemplateChecked()
                return Result.success(Unit)
            }

            if (shouldCheckLegacySampleUpgrade) {
                val existingDeposits = depositsCol.limit(1).get().await()
                if (existingDeposits.isEmpty) {
                    val stallDocs = stallsCol.get().await().documents
                    val menuDocs = menusCol.get().await().documents
                    val oldDefaultStallNames = setOf(
                        "Lapak Kantin Sekolah",
                        "Lapak Pasar Pagi",
                        "Lapak Warung Kopi Simpang"
                    )
                    val oldDefaultMenuNames = setOf(
                        "Risol Mayo",
                        "Burger Mini",
                        "Donat Cokelat",
                        "Pastel Ayam",
                        "Lemper Ayam"
                    )
                    val stallNames = stallDocs.mapNotNull { it.getString("name") }
                    val menuNames = menuDocs.mapNotNull { it.getString("name") }
                    val isOnlyOldSampleData =
                        (stallNames.isEmpty() || stallNames.all { it in oldDefaultStallNames }) &&
                            (menuNames.isEmpty() || menuNames.all { it in oldDefaultMenuNames })

                    if (isOnlyOldSampleData) {
                        clearCollection(pricesCol)
                        clearCollection(stallsCol)
                        clearCollection(menusCol)
                        seedSampleDataBatch()
                    }
                }
                onTemplateChecked()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedSampleDataBatch() {
        val batch = db.batch()
        // 3 produk dengan HPP dan harga jual kosong (0.0) agar diisi langsung oleh pengguna
        val sampleMenus = listOf(
            MenuItemEntity(
                id = 1L,
                name = "Burger",
                hpp = 0.0,
                price = 0.0,
                unit = "pcs",
                isActive = true,
                photoUri = ImageStorageHelper.SAMPLE_PHOTO_BURGER_MINI
            ),
            MenuItemEntity(
                id = 2L,
                name = "Nasi Oseng Bakso Telur Bawang",
                hpp = 0.0,
                price = 0.0,
                unit = "porsi",
                isActive = true,
                photoUri = null
            ),
            MenuItemEntity(
                id = 3L,
                name = "Sandwich",
                hpp = 0.0,
                price = 0.0,
                unit = "pcs",
                isActive = true,
                photoUri = null
            )
        )
        sampleMenus.forEach { m ->
            val data = buildMap<String, Any> {
                put("localId", m.id)
                put("name", m.name)
                put("hpp", m.hpp)
                put("price", m.price)
                put("unit", m.unit)
                m.photoUri?.let { put("photoUri", it) }
                put("active", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(menusCol.document("menu_${m.id}"), data)
        }

        // 6 lapak contoh (dapat diedit nama atau dihapus pengguna)
        val sampleStalls = listOf(
            StallEntity(id = 1L, name = "Tamba Rejo", address = "", notes = "", isActive = true),
            StallEntity(id = 2L, name = "Tugu Pemudah", address = "", notes = "", isActive = true),
            StallEntity(id = 3L, name = "SMANsa", address = "", notes = "", isActive = true),
            StallEntity(id = 4L, name = "Pendopo", address = "", notes = "", isActive = true),
            StallEntity(id = 5L, name = "Mamiliu", address = "", notes = "", isActive = true),
            StallEntity(id = 6L, name = "Ganjaran", address = "", notes = "", isActive = true)
        )
        sampleStalls.forEach { s ->
            batch.set(
                stallsCol.document("stall_${s.id}"),
                mapOf(
                    "localId" to s.id,
                    "name" to s.name,
                    "address" to s.address,
                    "notes" to s.notes,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        // Pemetaan produk yang disetor ke masing-masing lapak (harga jual masih kosong / 0.0)
        // menuId: 1L = Burger, 2L = Nasi Oseng Bakso Telur Bawang, 3L = Sandwich
        val samplePrices = listOf(
            // 1. Tamba Rejo: Burger, Nasi Oseng Bakso Telur Bawang
            Triple(1L, 1L, 0.0), Triple(1L, 2L, 0.0),
            // 2. Tugu Pemudah: Sandwich, Burger, Nasi Oseng Bakso Telur Bawang
            Triple(2L, 3L, 0.0), Triple(2L, 1L, 0.0), Triple(2L, 2L, 0.0),
            // 3. SMANsa: Sandwich, Burger, Nasi Oseng Bakso Telur Bawang
            Triple(3L, 3L, 0.0), Triple(3L, 1L, 0.0), Triple(3L, 2L, 0.0),
            // 4. Pendopo: Burger
            Triple(4L, 1L, 0.0),
            // 5. Mamiliu: Sandwich, Burger, Nasi Oseng Bakso Telur Bawang
            Triple(5L, 3L, 0.0), Triple(5L, 1L, 0.0), Triple(5L, 2L, 0.0),
            // 6. Ganjaran: Sandwich, Burger, Nasi Oseng Bakso Telur Bawang
            Triple(6L, 3L, 0.0), Triple(6L, 1L, 0.0), Triple(6L, 2L, 0.0)
        )
        samplePrices.forEachIndexed { idx, (stallId, menuId, price) ->
            batch.set(
                pricesCol.document("sp_${stallId}_$menuId"),
                mapOf(
                    "localId" to (idx + 1L),
                    "stallId" to stallId,
                    "menuId" to menuId,
                    "price" to price,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    // === Backup & Restore (Per Account Cloud JSON) ===
    suspend fun createBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "CatatJualan")
        root.put("version", 2)
        root.put("timestamp", System.currentTimeMillis())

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

        val stallsArray = JSONArray()
        stalls.forEach { s ->
            stallsArray.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("address", s.address)
                put("notes", s.notes)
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

            // Clear current user subcollections in safe chunks
            clearCollection(expensesCol)
            clearCollection(paymentsCol)
            clearCollection(depositItemsCol)
            clearCollection(depositsCol)
            clearCollection(pricesCol)
            clearCollection(stallsCol)
            clearCollection(menusCol)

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
                            notes = obj.optString("notes", ""),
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
                    setStallPrice(
                        stallId = obj.getLong("stallId"),
                        menuId = obj.getLong("menuId"),
                        price = obj.getDouble("price")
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
            batch.commit().await()
        }
    }
}
