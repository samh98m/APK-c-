package com.saleserp.android.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PartyDao {
    @Query("SELECT * FROM parties ORDER BY localId DESC")
    fun observeAll(): Flow<List<LocalPartyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(party: LocalPartyEntity): Long
}

@Dao
interface ItemDao {
    @Query("SELECT * FROM items ORDER BY localId DESC")
    fun observeAll(): Flow<List<LocalItemEntity>>

    @Query("SELECT COUNT(*) FROM items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LocalItemEntity): Long

    @Query("UPDATE items SET stock = MAX(0, stock + :delta) WHERE localId = :itemId")
    suspend fun adjustStock(itemId: Long, delta: Double)
}

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices ORDER BY localId DESC")
    fun observeAll(): Flow<List<LocalInvoiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(invoice: LocalInvoiceEntity): Long

    @Query("UPDATE invoices SET paidAmount = :paidAmount, status = 'مدفوعة' WHERE localId = :invoiceId")
    suspend fun markPaid(invoiceId: Long, paidAmount: Double)
}

@Dao
interface TreasuryDao {
    @Query("SELECT * FROM treasury_entries ORDER BY id DESC")
    fun observeAll(): Flow<List<LocalTreasuryEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: LocalTreasuryEntryEntity): Long
}

@Dao
interface OperationTaskDao {
    @Query("SELECT * FROM operation_tasks ORDER BY id DESC")
    fun observeAll(): Flow<List<LocalOperationTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: LocalOperationTaskEntity): Long
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY id DESC LIMIT 100")
    fun observeAll(): Flow<List<LocalAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: LocalAuditLogEntity): Long
}

@Dao
interface SyncOutboxDao {
    @Query("SELECT * FROM sync_outbox ORDER BY queueId DESC")
    fun observeQueue(): Flow<List<PendingSyncEntity>>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE syncStatus != 'SYNCED'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM sync_outbox WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY queueId ASC")
    suspend fun getPendingBatch(): List<PendingSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: PendingSyncEntity): Long

    @Query("UPDATE sync_outbox SET syncStatus = 'SYNCED', syncedAtUtc = :syncedAt, errorMessage = NULL WHERE queueId IN (:ids)")
    suspend fun markBatchSynced(ids: List<Long>, syncedAt: String)

    @Query("UPDATE sync_outbox SET syncStatus = 'FAILED', attempts = attempts + 1, errorMessage = :error WHERE queueId IN (:ids)")
    suspend fun markBatchFailed(ids: List<Long>, error: String)
}