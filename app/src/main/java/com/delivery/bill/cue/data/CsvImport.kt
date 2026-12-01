package com.delivery.bill.cue.data

import com.delivery.bill.cue.domain.*
import java.time.LocalDate
import java.util.Currency
import java.util.UUID

class CsvImportException(val row:Int = 0):IllegalArgumentException("Invalid CSV${if(row>0) " row $row" else ""}")
fun csvRecordKey(b:Bill):List<Any?> = listOf(b.name,b.kind,b.amountCents,b.currency,b.dueDate,b.cycle,b.remindDays,b.active)
fun parseBillCsv(text:String, reminderTime:String):List<Bill> {
    if(text.length>5*1024*1024) throw CsvImportException()
    val rows=mutableListOf<List<String>>();var row=mutableListOf<String>();val cell=StringBuilder();var quoted=false;var closed=false;var i=0
    val src=text.removePrefix("\uFEFF")
    fun finishCell() { row.add(cell.toString());cell.setLength(0);closed=false }
    fun finishRow() { finishCell();if(row.any { it.isNotBlank() }) rows.add(row);row=mutableListOf();if(rows.size>10001)throw CsvImportException() }
    while(i<src.length) {
        val c=src[i]
        if(quoted) { if(c=='"') { if(i+1<src.length&&src[i+1]=='"'){cell.append('"');i++}else {quoted=false;closed=true} }else cell.append(c) }
        else when(c) {
            ',' -> finishCell()
            '\r','\n' -> { if(c=='\r'&&i+1<src.length&&src[i+1]=='\n')i++;finishRow() }
            '"' -> { if(cell.isNotEmpty()||closed)throw CsvImportException(rows.size+1);quoted=true }
            else -> {if(closed&&!c.isWhitespace())throw CsvImportException(rows.size+1);if(!closed)cell.append(c)}
        };i++
    }
    if(quoted)throw CsvImportException(rows.size+1)
    if(cell.isNotEmpty()||row.isNotEmpty())finishRow()
    if(rows.size<2)throw CsvImportException()
    val headers=rows.first().map { it.trim().lowercase(java.util.Locale.ROOT) }
    val required=listOf("name","type","amount","currency","next date","cycle","reminder days","active")
    if(headers.distinct().size!=headers.size||!headers.containsAll(required))throw CsvImportException(1)
    return rows.drop(1).mapIndexed { index, cells ->
        try {
            require(cells.size==headers.size)
            fun value(key:String)=cells[headers.indexOf(key)].trim()
            val name=value("name").replace(Regex("^'(?=\\s*[=+@-])"),"");require(name.isNotBlank()&&name.length<=80)
            val kind=when(value("type").lowercase(java.util.Locale.ROOT)){"bill","账单"->BillKind.BILL;"subscription","订阅"->BillKind.SUBSCRIPTION;else->error("type")}
            val currency=value("currency").uppercase(java.util.Locale.ROOT);Currency.getInstance(currency);require(currency!="XXX")
            val date=LocalDate.parse(value("next date"))
            val cycle=when(value("cycle").lowercase(java.util.Locale.ROOT)){"monthly","每月"->Cycle.MONTHLY;"weekly","每周"->Cycle.WEEKLY;"yearly","每年"->Cycle.YEARLY;"once","does not repeat","不重复"->Cycle.ONCE;else->error("cycle")}
            val amount=value("amount").let { if(it.isEmpty())null else parseAmount(it) }
            val days=value("reminder days").toInt();require(days in listOf(0,1,3,7))
            val active=value("active").lowercase(java.util.Locale.ROOT);require(active in listOf("true","false"))
            Bill(UUID.randomUUID().toString(),name,kind,amount,currency,date.toString(),cycle,days,active=="true",false,date.dayOfMonth,date.monthValue,reminderTime=reminderTime)
        }catch(_:Exception){throw CsvImportException(index+2)}
    }
}
