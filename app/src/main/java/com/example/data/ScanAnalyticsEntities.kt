package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "scan_events",
    indices = [
        Index(value = ["dateStr"]),
        Index(value = ["itemId"]),
        Index(value = ["originDeviceId", "localSeq"], unique = true)
    ]
)
data class ScanEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originDeviceId: String,
    val localSeq: Long,
    val itemId: Long,
    val barcode: String,
    val itemName: String,
    val category: String,
    val hasBarcode: Boolean,
    val dateStr: String, // "YYYY-MM-DD"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "peer_sync_checkpoints")
data class PeerSyncCheckpointEntity(
    @PrimaryKey val peerId: String,
    val lastSyncedLocalSeq: Long = 0L,
    val lastReceivedRemoteSeq: Long = 0L,
    val lastSyncedAt: Long = System.currentTimeMillis()
)

data class DailyDateCount(
    val dateStr: String,
    val count: Int
)

data class ItemScanSummary(
    val itemId: Long,
    val barcode: String,
    val itemName: String,
    val category: String,
    val hasBarcode: Boolean,
    val scanCount: Int
)
