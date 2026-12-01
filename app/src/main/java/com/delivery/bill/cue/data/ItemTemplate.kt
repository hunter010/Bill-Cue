package com.delivery.bill.cue.data

import androidx.room.*
import com.delivery.bill.cue.domain.BillKind
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "item_templates")
data class ItemTemplate(@PrimaryKey val id: String, val name: String, val nameZh: String = name,
    val kind: BillKind, val iconKey: String? = null, val iconData: String? = null, val builtin: Boolean = false)

@Dao interface TemplateDao {
    @Query("SELECT * FROM item_templates ORDER BY builtin DESC, name COLLATE NOCASE") fun observe(): Flow<List<ItemTemplate>>
    @Query("SELECT * FROM item_templates ORDER BY id") suspend fun all(): List<ItemTemplate>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun seed(items: List<ItemTemplate>)
    @Upsert suspend fun save(item: ItemTemplate)
    @Query("DELETE FROM item_templates WHERE id = :id AND builtin = 0") suspend fun delete(id: String)
    @Query("DELETE FROM item_templates WHERE builtin = 0") suspend fun clearCustom()
}

fun builtInTemplates(): List<ItemTemplate> {
    val subscriptions = listOf("netflix" to "Netflix", "spotify" to "Spotify", "youtube" to "YouTube Premium", "music" to "Apple Music",
        "disney" to "Disney+", "prime" to "Prime Video", "cloud" to "iCloud+", "google" to "Google One", "adobe" to "Adobe Creative Cloud", "chat" to "ChatGPT")
    val common = listOf(Triple("home","Rent","房租"),Triple("bolt","Electricity","电费"),Triple("drop","Water","水费"),Triple("wifi","Internet","网络"),
        Triple("shield","Insurance","保险"),Triple("phone","Mobile phone","手机话费"),Triple("fitness","Gym membership","健身会员"),Triple("card","Loan payment","贷款"))
    return subscriptions.map { (key,name) -> ItemTemplate("builtin-$key",name,kind=BillKind.SUBSCRIPTION,iconKey=key,builtin=true) } +
        common.map { (key,name,zh) -> ItemTemplate("builtin-$key",name,zh,if(key=="fitness") BillKind.SUBSCRIPTION else BillKind.BILL,key,builtin=true) }
}
