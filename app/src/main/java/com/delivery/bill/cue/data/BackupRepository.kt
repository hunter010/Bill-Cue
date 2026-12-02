package com.delivery.bill.cue.data

import android.content.Context
import android.util.Base64
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.room.withTransaction
import com.delivery.bill.cue.*
import com.delivery.bill.cue.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalTime
import java.util.Currency

class InvalidBackupException:IllegalArgumentException("Invalid backup")
class DataChangedException:IllegalStateException("Data changed")
data class BackupData(val bills:List<Bill>,val templates:List<ItemTemplate>,val expenses:List<ExpenseRecord>,val inbox:List<InboxNotification>,val preferences:Map<String,String>,val selection:SyncSelection=SyncSelection(true,true,true,true,true))
data class BackupSnapshot(val bytes:ByteArray,val hash:String,val data:BackupData)
class BackupRepository(private val app:BillApplication) {
    private val db get()=app.database
    private val prefs get()=app.getSharedPreferences("appearance",Context.MODE_PRIVATE)
    suspend fun snapshot():BackupSnapshot = withContext(Dispatchers.IO) {
        val selection=SyncSelection.read(app)
        val data=db.withTransaction { BackupData(if(selection.bills)db.bills().all().sortedBy{it.id}.map{if(selection.icons)it else it.copy(iconData=null,iconKey=null)} else emptyList(),if(selection.templates)db.templates().all().filter{!it.builtin}.sortedBy{it.id}.map{if(selection.icons)it else it.copy(iconData=null,iconKey=null)} else emptyList(),if(selection.bills)db.expenses().all().sortedBy{it.id} else emptyList(),if(selection.notifications)db.inbox().all().sortedBy{it.id} else emptyList(),
            if(selection.preferences)mapOf("language" to AppLanguage.preference(app),"display_mode" to AppAppearance.preference(app),"currency_country" to AppCurrency.country(app),"reminder_time" to ReminderPreferences.get(app)) else mapOf("language" to "system","display_mode" to "system","currency_country" to "US","reminder_time" to "09:00"),selection) }
        val encoded=encode(data);BackupSnapshot(encoded,sha256(encoded),data)
    }
    suspend fun restore(snapshot:BackupSnapshot,expectedHash:String) = withContext(Dispatchers.IO) {
        // Guard again inside the transaction: a network request must never silently overwrite newer local edits.
        val oldBills=db.bills().all().associateBy{it.id};val oldTemplates=db.templates().all().associateBy{it.id};val oldIds=oldBills.keys.toList()
        db.withTransaction {
            if(this@BackupRepository.snapshot().hash!=expectedHash)throw DataChangedException()
            if(snapshot.data.selection.bills){db.bills().deleteAll();db.expenses().clear()}
            if(snapshot.data.selection.templates)db.templates().clearCustom()
            if(snapshot.data.selection.notifications)db.inbox().clear()
            snapshot.data.bills.forEach{db.bills().upsert(if(snapshot.data.selection.icons)it else it.copy(iconData=oldBills[it.id]?.iconData,iconKey=oldBills[it.id]?.iconKey))}
            snapshot.data.templates.forEach{db.templates().save(if(snapshot.data.selection.icons)it else it.copy(iconData=oldTemplates[it.id]?.iconData,iconKey=oldTemplates[it.id]?.iconKey))}
            db.expenses().restore(snapshot.data.expenses)
            snapshot.data.inbox.forEach{db.inbox().insert(it)}
        }
        if(snapshot.data.selection.preferences)prefs.edit(commit=true) { snapshot.data.preferences.forEach { (k,v)->putString(k,v) } }
        if(snapshot.data.selection.preferences)withContext(Dispatchers.Main) { AppLanguage.set(app,snapshot.data.preferences.getValue("language")) }
        if(snapshot.data.selection.bills)oldIds.forEach(app.scheduler::cancel)
        if(snapshot.data.selection.bills || snapshot.data.selection.notifications)NotificationManagerCompat.from(app).cancelAll()
        if(snapshot.data.selection.bills)app.repository.reschedule()
    }
    companion object {
        fun sha256(bytes:ByteArray):String=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
        private fun obj(vararg pairs:Pair<String,Any?>)=JSONObject().apply{pairs.forEach{put(it.first,it.second?:JSONObject.NULL)}}
        private fun arr(items:List<JSONObject>)=JSONArray().apply{items.forEach(::put)}
        private fun JSONObject.nullString(key:String)=if(isNull(key))null else getString(key)
        private fun JSONObject.nullLong(key:String)=if(isNull(key))null else getLong(key)
        fun encode(data:BackupData):ByteArray=obj("format" to "bill-cue","version" to 2,"selection" to obj("bills" to data.selection.bills,"templates" to data.selection.templates,"icons" to data.selection.icons,"preferences" to data.selection.preferences,"notifications" to data.selection.notifications),
            "bills" to arr(data.bills.sortedBy{it.id}.map{b->obj("id" to b.id,"name" to b.name,"kind" to b.kind.name,"amount" to b.amountCents,"currency" to b.currency,"date" to b.dueDate,"cycle" to b.cycle.name,"remind" to b.remindDays,"active" to b.active,"enabled" to b.reminderEnabled,"anchorDay" to b.anchorDay,"anchorMonth" to b.anchorMonth,"handled" to b.handledDate,"notified" to b.notifiedDate,"time" to b.reminderTime,"iconKey" to b.iconKey,"iconData" to b.iconData,"templateId" to b.templateId)}),
            "templates" to arr(data.templates.filter{!it.builtin}.sortedBy{it.id}.map{t->obj("id" to t.id,"name" to t.name,"nameZh" to t.nameZh,"kind" to t.kind.name,"iconKey" to t.iconKey,"iconData" to t.iconData)}),
            "expenses" to arr(data.expenses.sortedBy{it.id}.map{r->obj("id" to r.id,"billId" to r.billId,"name" to r.name,"kind" to r.kind.name,"amount" to r.amountCents,"currency" to r.currency,"date" to r.periodDate,"recordedAt" to r.recordedAt)}),
            "inbox" to arr(data.inbox.sortedBy{it.id}.map{n->obj("id" to n.id,"billId" to n.billId,"name" to n.billName,"date" to n.dueDate,"amount" to n.amountCents,"currency" to n.currency,"createdAt" to n.createdAt,"read" to n.isRead)}),
            "preferences" to JSONObject().apply{data.preferences.toSortedMap().forEach{(k,v)->put(k,v)}}).toString().toByteArray(Charsets.UTF_8)
        fun decode(bytes:ByteArray):BackupSnapshot {
            try {
                require(bytes.size<=20*1024*1024)
                val root=JSONObject(bytes.toString(Charsets.UTF_8));require(root.getString("format")=="bill-cue"&&root.getInt("version") in 1..2)
                fun <T> read(key:String,parse:(JSONObject)->T):List<T>{val a=root.getJSONArray(key);require(a.length()<=10000);return (0 until a.length()).map{parse(a.getJSONObject(it))}}
                fun name(s:String):String{s.also{require(it.isNotBlank()&&it.length<=80)};return s}
                fun id(s:String):String{s.also{require(it.isNotBlank()&&it.length<=200)};return s}
                fun date(s:String)=LocalDate.parse(s).toString()
                fun currency(s:String)=Currency.getInstance(s).currencyCode.also{require(it!="XXX")}
                fun amount(n:Long?)=n.also{require(it==null||it in 0..99999999999L)}
                fun image(s:String?):String? { if(s!=null){require(s.length<=350000);val decoded=Base64.decode(s,Base64.NO_WRAP);require(decoded.size<=250000);val options=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true};android.graphics.BitmapFactory.decodeByteArray(decoded,0,decoded.size,options);require(options.outWidth in 1..1024&&options.outHeight in 1..1024)};return s }
                val bills=read("bills"){b->Bill(id(b.getString("id")),name(b.getString("name")),BillKind.valueOf(b.getString("kind")),amount(b.nullLong("amount")),currency(b.getString("currency")),date(b.getString("date")),Cycle.valueOf(b.getString("cycle")),b.getInt("remind").also{require(it in listOf(0,1,3,7))},b.getBoolean("active"),b.getBoolean("enabled"),b.getInt("anchorDay").also{require(it in 1..31)},b.getInt("anchorMonth").also{require(it in 1..12)},b.nullString("handled")?.let(::date),b.nullString("notified")?.let(::date),LocalTime.parse(b.getString("time")).toString(),b.nullString("iconKey"),image(b.nullString("iconData")),b.nullString("templateId"))}
                val templates=read("templates"){o->ItemTemplate(id(o.getString("id")).also{require(!it.startsWith("builtin-"))},name(o.getString("name")),name(o.getString("nameZh")),BillKind.valueOf(o.getString("kind")),o.nullString("iconKey"),image(o.nullString("iconData")),false)}
                val expenses=read("expenses"){o->ExpenseRecord(id(o.getString("id")),id(o.getString("billId")),name(o.getString("name")),BillKind.valueOf(o.getString("kind")),amount(o.nullLong("amount")),currency(o.getString("currency")),date(o.getString("date")),o.getLong("recordedAt").also{require(it>=0)})}
                val inbox=read("inbox"){o->InboxNotification(id(o.getString("id")),id(o.getString("billId")),name(o.getString("name")),date(o.getString("date")),amount(o.nullLong("amount")),currency(o.getString("currency")),o.getLong("createdAt").also{require(it>=0)},o.getBoolean("read"))}
                for(ids in listOf(bills.map{it.id},templates.map{it.id},expenses.map{it.id},inbox.map{it.id}))require(ids.distinct().size==ids.size)
                val p=root.getJSONObject("preferences");val prefs=mapOf("language" to p.getString("language").also{require(it in listOf("system","en","zh"))},"display_mode" to p.getString("display_mode").also{require(it in listOf("system","light","dark"))},"currency_country" to p.getString("currency_country").also{require(currencyCountries.any{c->c.country==it})},"reminder_time" to p.getString("reminder_time").also{require(it.matches(Regex("([01]\\d|2[0-3]):[0-5]\\d")))})
                val selection=if(root.getInt("version")==1)SyncSelection(true,true,true,true,true) else root.getJSONObject("selection").let{SyncSelection(it.getBoolean("bills"),it.getBoolean("templates"),it.getBoolean("icons"),it.getBoolean("preferences"),it.getBoolean("notifications"))}
                val data=BackupData(bills,templates,expenses,inbox,prefs,selection);val canonical=encode(data)
                return BackupSnapshot(canonical,sha256(canonical),data)
            } catch(_:Exception){throw InvalidBackupException()}
        }
    }
}
