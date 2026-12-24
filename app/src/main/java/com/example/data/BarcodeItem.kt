package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "barcode_items",
    indices = [Index(value = ["barcode"])]
)
data class BarcodeItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val barcode: String,
    val name: String,
    val category: String = "",
    val price: String = "",
    val notes: String = "",
    val imagePath: String = "",
    val featureVectorCsv: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val usageCount: Int = 0,
    val lastUsedAt: Long = 0L,
    val restrictSavingAndScreenshots: Boolean = false
)
