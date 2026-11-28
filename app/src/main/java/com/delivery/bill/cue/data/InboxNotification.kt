package com.delivery.bill.cue.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/** Snapshot retained even if a project is edited or deleted later. */
@Entity(tableName = "inbox_notifications")
data class InboxNotification(
    @PrimaryKey val id: String,
    val billId: String,
    val billName: String,
    val dueDate: String,
    val amountCents: Long?,
    val currency: String,
    val createdAt: Long,
    val isRead: Boolean = false
)

@Dao
interface InboxDao {
    @Query("SELECT * FROM inbox_notifications ORDER BY createdAt DESC, id DESC")
    fun observe(): Flow<List<InboxNotification>>
    @Query("SELECT * FROM inbox_notifications ORDER BY createdAt DESC, id DESC")
    suspend fun all(): List<InboxNotification>
    @Query("SELECT * FROM inbox_notifications WHERE id = :id") suspend fun get(id: String): InboxNotification?
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(notification: InboxNotification): Long
    @Query("UPDATE inbox_notifications SET isRead = 1 WHERE id = :id") suspend fun markRead(id: String)
    @Query("DELETE FROM inbox_notifications WHERE id = :id") suspend fun delete(id: String)
    @Query("DELETE FROM inbox_notifications") suspend fun clear()
}
