package com.stockflow.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {

    @Query("SELECT * FROM items ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<Item>>

    @Query(
        """
        SELECT * FROM items
        WHERE name LIKE '%' || :query || '%'
           OR sku LIKE '%' || :query || '%'
           OR location LIKE '%' || :query || '%'
           OR notes LIKE '%' || :query || '%'
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun search(query: String): Flow<List<Item>>

    @Query("SELECT * FROM items WHERE id = :id")
    fun observeById(id: Long): Flow<Item?>

    @Query("SELECT * FROM items WHERE sku = :sku LIMIT 1")
    suspend fun findBySku(sku: String): Item?

    @Query("SELECT * FROM items WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): Item?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: Item): Long

    @Update
    suspend fun update(item: Item)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE items SET quantity = MAX(0, quantity + :delta), updatedAt = :now WHERE id = :id")
    suspend fun adjustQuantity(id: Long, delta: Int, now: Long = System.currentTimeMillis())

    @Insert
    suspend fun insertMovement(movement: Movement)

    @Query("SELECT * FROM movements WHERE itemId = :itemId ORDER BY timestamp DESC LIMIT 50")
    fun observeMovements(itemId: Long): Flow<List<Movement>>

    @Transaction
    suspend fun adjustAndLog(id: Long, delta: Int, reason: String) {
        adjustQuantity(id, delta)
        insertMovement(Movement(itemId = id, delta = delta, reason = reason))
    }

    /**
     * Merges an entry into the catalogue: existing items (matched by SKU, else by name) get their
     * quantity increased, unknown ones are created. Returns the item id.
     */
    @Transaction
    suspend fun upsertByIdentity(item: Item): Long {
        val existing = item.sku.takeIf { it.isNotBlank() }?.let { findBySku(it) } ?: findByName(item.name)
        return if (existing == null) {
            val id = insert(item)
            if (item.quantity != 0) {
                insertMovement(Movement(itemId = id, delta = item.quantity, reason = "Created"))
            }
            id
        } else {
            update(
                existing.copy(
                    quantity = existing.quantity + item.quantity,
                    price = if (item.price > 0.0) item.price else existing.price,
                    location = item.location.ifBlank { existing.location },
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (item.quantity != 0) {
                insertMovement(Movement(itemId = existing.id, delta = item.quantity, reason = "Bulk add"))
            }
            existing.id
        }
    }
}
