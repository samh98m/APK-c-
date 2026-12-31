package com.saleserp.android.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object SyncState {
    const val PENDING = "PENDING"
    const val SYNCED = "SYNCED"
    const val FAILED = "FAILED"
}

@Entity(tableName = "parties")
data class LocalPartyEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val remoteCode: String = "",
    val partyType: String = "customer",
    val name: String,
    val phone: String = "",
    val city: String = "",
    val address: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val balance: Double = 0.0,
    val syncStatus: String = SyncState.PENDING,
    val updatedAtUtc: String
)

@Entity(tableName = "items")
data class LocalItemEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val sku: String,
    val itemName: String,
    val unit: String = "جردل",
    val salePrice: Double,
    val halfWholesalePrice: Double = 0.0,
    val wholesalePrice: Double = 0.0,
    val supplierPrice: Double = 0.0,
    val stock: Double = 0.0,
    val minStock: Double = 5.0,
    val cheeseColor: String = "بيضاء",
    val cheeseTexture: String = "ماسكة نفسها",
    val syncStatus: String = SyncState.PENDING,
    val updatedAtUtc: String
)

@Entity(tableName = "invoices")
data class LocalInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val invoiceNumber: String,
    val invoiceDate: String,
    val invoiceType: String = "sale",
    val customerName: String,
    val itemsJson: String,
    val discount: Double = 0.0,
    val totalAmount: Double,
    val paidAmount: Double,
    val paymentMethod: String = "نقدي",
    val cheeseColor: String = "بيضاء",
    val salesRepName: String = "مندوب الهاتف",
    val status: String = "مدفوعة",
    val deliveryAddress: String = "",
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val notes: String = "",
    val syncStatus: String = SyncState.PENDING,
    val createdAtUtc: String
)

@Entity(tableName = "treasury_entries")
data class LocalTreasuryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryType: String, // treasury_in | expense | owner_expense | check | collection | supplier_payment
    val title: String,
    val partyName: String = "",
    val amount: Double,
    val paymentMethod: String = "نقدي",
    val entryDate: String,
    val createdAtUtc: String
)

@Entity(tableName = "operation_tasks")
data class LocalOperationTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskKind: String, // pre_order | loading_sheet | cold_chain | crate_tracking | stocktaking | damaged_stock | unlisted_request
    val title: String,
    val details: String = "",
    val amountOrQty: Double = 0.0,
    val status: String = "مفتوح",
    val dueDate: String = "",
    val createdAtUtc: String
)

@Entity(tableName = "audit_logs")
data class LocalAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val details: String,
    val actorUsername: String = "android_user",
    val createdAtUtc: String
)

@Entity(tableName = "sync_outbox")
data class PendingSyncEntity(
    @PrimaryKey(autoGenerate = true) val queueId: Long = 0,
    val entityType: String, // "customer" | "product" | "invoice"
    val entityLocalId: Long,
    val label: String,
    val payloadJson: String,
    val syncStatus: String = SyncState.PENDING,
    val attempts: Int = 0,
    val errorMessage: String? = null,
    val createdAtUtc: String,
    val syncedAtUtc: String? = null
)