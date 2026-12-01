package com.delivery.bill.cue.sync

import com.delivery.bill.cue.data.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

const val DRIVE_SCOPE="https://www.googleapis.com/auth/drive.appdata"
class DriveHttpException(val status:Int):java.io.IOException("Google Drive HTTP $status")
data class DriveCopy(val id:String,val modifiedAt:String)
class MultipleBackupsException(val copies:List<DriveCopy>):java.io.IOException("Multiple cloud copies")
data class RemoteBackup(val id:String,val etag:String?,val snapshot:BackupSnapshot)
private data class Response(val bytes:ByteArray,val etag:String?)
/** No third-party backend. Tokens are only sent to these fixed HTTPS Google endpoints. */
class DriveService {
    private fun request(token:String,url:String,method:String="GET",body:ByteArray?=null,type:String="application/json",etag:String?=null):Response {
        require(url.startsWith("https://www.googleapis.com/"))
        val c=URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod=method;c.connectTimeout=15000;c.readTimeout=30000;c.instanceFollowRedirects=false
            c.setRequestProperty("Authorization","Bearer $token");c.setRequestProperty("Accept","application/json")
            if(etag!=null)c.setRequestProperty("If-Match",etag)
            if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type",type);c.setFixedLengthStreamingMode(body.size);c.outputStream.use{it.write(body)}}
            val status=c.responseCode
            if(status !in 200..299)throw DriveHttpException(status)
            return Response(c.inputStream.use{readLimited(it,20*1024*1024)},c.getHeaderField("ETag"))
        } finally { c.disconnect() }
    }
    fun accountEmail(token:String):String?=runCatching { JSONObject(request(token,"https://www.googleapis.com/drive/v3/about?fields=user(emailAddress)").bytes.toString(Charsets.UTF_8)).getJSONObject("user").getString("emailAddress") }.getOrNull()
    private fun copies(token:String):List<DriveCopy> {
        val query=java.net.URLEncoder.encode("name = 'bill-cue-backup-v1.json' and trashed = false","UTF-8")
        val list=JSONObject(request(token,"https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$query&orderBy=modifiedTime%20desc&pageSize=100&fields=files(id,modifiedTime)").bytes.toString(Charsets.UTF_8)).getJSONArray("files")
        return (0 until list.length()).map{index->val file=list.getJSONObject(index);DriveCopy(file.getString("id"),file.optString("modifiedTime",""))}
    }
    fun read(token:String):RemoteBackup? {
        val files=copies(token)
        if(files.size>1)throw MultipleBackupsException(files)
        return files.firstOrNull()?.let{readFile(token,it.id)}
    }
    fun readFile(token:String,id:String):RemoteBackup {
        require(id.matches(Regex("[A-Za-z0-9_-]+")))
        val data=request(token,"https://www.googleapis.com/drive/v3/files/$id?alt=media")
        return RemoteBackup(id,data.etag,BackupRepository.decode(data.bytes))
    }
    fun upload(token:String,local:BackupSnapshot,remote:RemoteBackup?):String {
        BackupRepository.decode(local.bytes) // Never upload a backup that this app cannot read back.
        if(remote!=null) {
            // Re-read and compare the latest content before upload. Drive v3 media responses may omit ETag; use existence precondition in that case.
            val fresh=read(token)?:throw DataChangedException()
            if(fresh.id!=remote.id||fresh.snapshot.hash!=remote.snapshot.hash)throw DataChangedException()
            request(token,"https://www.googleapis.com/upload/drive/v3/files/${remote.id}?uploadType=media","PATCH",local.bytes,etag=fresh.etag ?: "*")
            return remote.id
        }
        if(copies(token).isNotEmpty())throw DataChangedException()
        val boundary="billcue-${UUID.randomUUID()}"
        val meta=JSONObject().put("name","bill-cue-backup-v1.json").put("parents",org.json.JSONArray().put("appDataFolder")).put("mimeType","application/json").toString()
        val body=("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n--$boundary\r\nContent-Type: application/json\r\n\r\n").toByteArray()+local.bytes+"\r\n--$boundary--\r\n".toByteArray()
        val response=request(token,"https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id","POST",body,"multipart/related; boundary=$boundary")
        return JSONObject(response.bytes.toString(Charsets.UTF_8)).getString("id")
    }
}
