package com.xiuaelectronics.alwaysopen.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class LocalProduct(
    @PrimaryKey val id: String,
    val name: String,
    val price: Double,
    val stock: Int,
    val isAvailable: Boolean,
    val imageUrl: String?,
    val category: String = "Otros",
    val imageBlob: ByteArray? = null,
    val storeId: String? = null,
    val storeName: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

