package com.delivery.bill.cue.data

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.delivery.bill.cue.domain.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey val id: String,
    val name: String,
    val kind: BillKind,
    val amountCents: Long?,
    val currency: String = "USD",
    val dueDate: String,
    val cycle: Cycle,
    val remindDays: Int = 3,
    val active: Boolean = true,
    val reminderEnabled: Boolean = true,
    val anchorDay: Int,
    val anchorMonth: Int,
    val handledDate: String? = null,
    val notifiedDate: String? = null
)
class BillConverters {
    @TypeConverter fun kind(value: String): BillKind = BillKind.valueOf(value)
    @TypeConverter fun kind(value: BillKind): String = value.name
    @TypeConverter fun cycle(value: String): Cycle = Cycle.valueOf(value)
    @TypeConverter fun cycle(value: Cycle): String = value.name
}
@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY dueDate, name") fun observe(): Flow<List<Bill>>
    @Query("SELECT * FROM bills ORDER BY dueDate, name") suspend fun all(): List<Bill>
    @Query("SELECT * FROM bills WHERE id = :id") suspend fun get(id: String): Bill?
    @Upsert suspend fun upsert(bill: Bill)
    @Query("DELETE FROM bills WHERE id = :id") suspend fun delete(id: String)
    @Query("DELETE FROM bills") suspend fun deleteAll()
    @Query("UPDATE bills SET notifiedDate = :date WHERE id = :id AND dueDate = :date")
    suspend fun markNotified(id: String, date: String)
}
@Database(entities = [Bill::class, InboxNotification::class], version = 2, exportSchema = true)
@TypeConverters(BillConverters::class)
abstract class BillDatabase : RoomDatabase() {
    abstract fun bills(): BillDao
    abstract fun inbox(): InboxDao
    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `inbox_notifications` (`id` TEXT NOT NULL, `billId` TEXT NOT NULL, `billName` TEXT NOT NULL, `dueDate` TEXT NOT NULL, `amountCents` INTEGER, `currency` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `isRead` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            }
        }
    }
}
