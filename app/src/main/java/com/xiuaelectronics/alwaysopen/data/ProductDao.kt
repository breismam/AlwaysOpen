package com.xiuaelectronics.alwaysopen.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products")
    fun getAllProducts(): Flow<List<LocalProduct>>

    @Query("SELECT * FROM products")
    suspend fun getAllProductsSync(): List<LocalProduct>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<LocalProduct>)

    @Query("DELETE FROM products")
    suspend fun clearAll()
}

