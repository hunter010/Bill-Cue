package com.delivery.bill.cue.data
import androidx.room.*
import com.delivery.bill.cue.domain.BillKind
import kotlinx.coroutines.flow.Flow
/** Immutable user-confirmed billing-period snapshot, not a verified bank transaction. */
@Entity(tableName="expense_records")
data class ExpenseRecord(@PrimaryKey val id:String,val billId:String,val name:String,val kind:BillKind,
    val amountCents:Long?,val currency:String,val periodDate:String,val recordedAt:Long)
@Dao interface ExpenseDao {
    @Query("SELECT * FROM expense_records ORDER BY periodDate DESC, id") fun observe():Flow<List<ExpenseRecord>>
    @Query("SELECT * FROM expense_records ORDER BY id") suspend fun all():List<ExpenseRecord>
    @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insert(record:ExpenseRecord):Long
    @Upsert suspend fun restore(records:List<ExpenseRecord>)
    @Query("DELETE FROM expense_records") suspend fun clear()
}
