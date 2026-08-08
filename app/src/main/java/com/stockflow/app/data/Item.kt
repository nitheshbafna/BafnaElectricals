package com.stockflow.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "items",
    indices = [Index(value = ["sku"], unique = true), Index(value = ["name"])]
)
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sku: String = "",
    val quantity: Int = 0,
    val unit: String = "pcs",
    val price: Double = 0.0,
    val location: String = "",
    val notes: String = "",
    val lowStockThreshold: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isLowStock: Boolean get() = lowStockThreshold > 0 && quantity <= lowStockThreshold
}

@Entity(
    tableName = "movements",
    foreignKeys = [
        ForeignKey(
            entity = Item::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["itemId"])]
)
data class Movement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val delta: Int,
    val reason: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
