package com.example.model

import androidx.annotation.Keep
import com.example.data.local.entity.DepositEntity
import com.example.data.local.entity.DepositItemEntity
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.MenuItemEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.StallEntity
import com.example.data.local.entity.StallMenuPriceEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val businessName: String = BusinessProfile.DEFAULT_NAME,
    val tagline: String = "",
    val iconKey: String = BusinessIconOption.UTENSILS.key,
    val colorKey: String = BusinessColorOption.EMERALD.key,
    val licenseCode: String = "",
    val registeredDeviceId: String = "",
    val active: Boolean = true,
    val seededDefaults: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toBusinessProfile(): BusinessProfile = BusinessProfile(
        name = businessName.trim().ifEmpty { BusinessProfile.DEFAULT_NAME },
        tagline = tagline.trim(),
        iconKey = iconKey.ifBlank { BusinessIconOption.UTENSILS.key },
        colorKey = colorKey.ifBlank { BusinessColorOption.EMERALD.key }
    )
}

@Keep
@IgnoreExtraProperties
data class MenuItemDoc(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val name: String = "",
    val hpp: Double = 0.0,
    val price: Double = 0.0,
    val unit: String = "pcs",
    val photoUri: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): MenuItemEntity = MenuItemEntity(
        id = localId,
        name = name,
        hpp = hpp,
        price = price,
        unit = unit,
        photoUri = photoUri?.takeIf { it.isNotBlank() },
        isActive = active,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class StallDoc(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val notes: String = "",
    val photoUri: String? = null,
    val commissionPerItem: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): StallEntity = StallEntity(
        id = localId,
        name = name,
        address = address,
        phone = phone,
        notes = notes,
        photoUri = photoUri?.takeIf { it.isNotBlank() },
        commissionPerItem = commissionPerItem.coerceAtLeast(0.0),
        isActive = active,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class StallMenuPriceDoc(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val stallId: Long = 0L,
    val menuId: Long = 0L,
    val price: Double = 0.0,
    val customCommission: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): StallMenuPriceEntity = StallMenuPriceEntity(
        id = localId,
        stallId = stallId,
        menuId = menuId,
        price = price,
        customCommission = customCommission?.coerceAtLeast(0.0)
    )
}

@Keep
@IgnoreExtraProperties
data class DepositDoc(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val stallId: Long? = null,
    val stallName: String = "",
    val date: String = "",
    val notes: String = "",
    val holiday: Boolean = false,
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): DepositEntity = DepositEntity(
        id = localId,
        date = date,
        stallId = stallId,
        stallName = stallName,
        notes = notes,
        isHoliday = holiday,
        createdAt = if (createdAtMillis > 0L) createdAtMillis else (createdAt?.toDate()?.time ?: System.currentTimeMillis())
    )
}

@Keep
@IgnoreExtraProperties
data class DepositItemDoc(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val depositId: Long = 0L,
    val menuId: Long? = null,
    val menuName: String = "",
    val unit: String = "pcs",
    val priceSnapshot: Double = 0.0,
    val consumerPriceSnapshot: Double = 0.0,
    val commissionSnapshot: Double = 0.0,
    val quantitySent: Int = 0,
    val quantitySold: Int = 0,
    val recordedSale: Boolean = false,
    val damagedQty: Int = 0,
    val resaleableQty: Int = 0,
    val selfConsumedQty: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): DepositItemEntity = DepositItemEntity(
        id = localId,
        depositId = depositId,
        menuId = menuId,
        menuName = menuName,
        priceSnapshot = priceSnapshot,
        consumerPriceSnapshot = consumerPriceSnapshot,
        commissionSnapshot = commissionSnapshot,
        unit = unit,
        quantitySent = quantitySent,
        quantitySold = quantitySold,
        hasRecordedSale = recordedSale,
        resaleableQty = resaleableQty,
        damagedQty = damagedQty,
        selfConsumedQty = selfConsumedQty
    )
}

@Keep
@IgnoreExtraProperties
data class PaymentDoc(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val depositId: Long = 0L,
    val amountPaid: Double = 0.0,
    val paymentDate: String = "",
    val paymentMethod: String = "Tunai",
    val notes: String = "",
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): PaymentEntity = PaymentEntity(
        id = localId,
        depositId = depositId,
        amountPaid = amountPaid,
        paymentDate = paymentDate,
        paymentMethod = paymentMethod,
        notes = notes,
        createdAt = if (createdAtMillis > 0L) createdAtMillis else (createdAt?.toDate()?.time ?: System.currentTimeMillis())
    )
}

@Keep
@IgnoreExtraProperties
data class ExpenseDoc(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val title: String = "",
    val category: String = ExpenseCategory.OPERASIONAL,
    val amount: Double = 0.0,
    val date: String = "",
    val notes: String = "",
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): ExpenseEntity = ExpenseEntity(
        id = localId,
        title = title,
        category = if (category == ExpenseCategory.MODAL) ExpenseCategory.MODAL else ExpenseCategory.OPERASIONAL,
        amount = amount,
        date = date,
        notes = notes,
        createdAt = if (createdAtMillis > 0L) createdAtMillis else (createdAt?.toDate()?.time ?: System.currentTimeMillis())
    )
}

