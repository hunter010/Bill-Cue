package com.delivery.bill.cue.ui

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.*
import com.delivery.bill.cue.*
import com.delivery.bill.cue.R
import com.delivery.bill.cue.data.*
import com.delivery.bill.cue.sync.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

enum class DriveAction { CONNECT, SYNC, RESTORE }
data class DriveState(val connected:Boolean=false,val busy:Boolean=false,val lastSync:Long=0,val email:String?=null,val dirty:Boolean=false,val error:String?=null,
    val conflict:RemoteBackup?=null,val restore:RemoteBackup?=null,val copies:List<DriveCopy> = emptyList())
class DriveViewModel(application:Application,private val saved:SavedStateHandle):AndroidViewModel(application){
    private val app=application as BillApplication
    private val prefs=app.getSharedPreferences("drive_sync",Context.MODE_PRIVATE)
    private val service=DriveService()
    private var accessToken:String?=null
    private var pendingLocal:BackupSnapshot?=null
    private val mutable=MutableStateFlow(DriveState(prefs.getBoolean("connected",false),lastSync=prefs.getLong("last_sync",0),email=prefs.getString("email",null)))
    val state=mutable.asStateFlow()
    val restored=MutableSharedFlow<Unit>(extraBufferCapacity=1)
    var requestedAction:DriveAction
        get()=DriveAction.valueOf(saved["drive_action"]?:DriveAction.CONNECT.name)
        set(value){saved["drive_action"]=value.name}
    private val appearancePrefs=app.getSharedPreferences("appearance",Context.MODE_PRIVATE)
    private val preferenceListener=android.content.SharedPreferences.OnSharedPreferenceChangeListener { _,_->refreshLocalStatus() }
    init{appearancePrefs.registerOnSharedPreferenceChangeListener(preferenceListener);viewModelScope.launch {
        combine(app.database.bills().observe(),app.database.templates().observe(),app.database.expenses().observe(),app.database.inbox().observe()){_,_,_,_->Unit}.collectLatest{refreshLocalStatus()}
    }}
    fun refreshLocalStatus(){viewModelScope.launch {runCatching{app.backups.snapshot()}.onSuccess{snapshot->mutable.update{it.copy(dirty=prefs.getString("last_hash",null)!=snapshot.hash)}}}}
    fun authorizationStarted(action:DriveAction){requestedAction=action;mutable.update{it.copy(busy=true,error=null)}}
    fun authorizationFailed(){mutable.update{it.copy(busy=false,error=t(R.string.drive_connect_failed))}}
    fun authorized(token:String){accessToken=token;val action=requestedAction
        viewModelScope.launch {
            try {
                val email=withContext(Dispatchers.IO){service.accountEmail(token)}
                fun rememberAccount() {
                    val changed = email != prefs.getString("email",null)
                    prefs.edit {
                        if(changed){remove("last_hash");remove("file_id");remove("last_sync")}
                        putBoolean("connected",true)
                        if(email!=null)putString("email",email)else remove("email")
                    }
                    mutable.update{it.copy(connected=true,email=email,lastSync=if(changed)0 else it.lastSync,error=null,conflict=null,restore=null,copies=emptyList())}
                }
                // A successful listing, including multiple copies, verifies app-data access.
                val remote=try { withContext(Dispatchers.IO){service.read(token)} }
                    catch(e:MultipleBackupsException){rememberAccount();throw e}
                rememberAccount()
                when(action){DriveAction.CONNECT->{mutable.update{it.copy(busy=false)};refreshLocalStatus()};DriveAction.RESTORE->{if(remote==null){mutable.update{it.copy(busy=false,error=t(R.string.drive_no_backup))}}else{pendingLocal=app.backups.snapshot();mutable.update{it.copy(busy=false,restore=remote)}}};DriveAction.SYNC->synchronize(token,remote)}
            }catch(e:Exception){if(e is CancellationException)throw e;failed(e)}
        }
    }
    private suspend fun synchronize(token:String,remote:RemoteBackup?){
        val local=app.backups.snapshot();val base=if(remote?.id==prefs.getString("file_id",null))prefs.getString("last_hash",null)else null
        when(syncDecision(local.hash,remote?.snapshot?.hash,base)){
            SyncDecision.CONFLICT->{pendingLocal=local;mutable.update{it.copy(busy=false,conflict=remote)}}
            SyncDecision.DOWNLOAD->{app.backups.restore(remote!!.snapshot,local.hash);complete(remote.snapshot.hash,remote.id);restored.emit(Unit)}
            SyncDecision.UPLOAD->{if(app.backups.snapshot().hash!=local.hash)throw DataChangedException();val id=withContext(Dispatchers.IO){service.upload(token,local,remote)};complete(local.hash,id)}
            SyncDecision.UNCHANGED->complete(local.hash,remote!!.id)
        }
    }
    fun keepDevice(){val remote=state.value.conflict?:return;val local=pendingLocal?:return;val token=accessToken?:return
        mutable.update{it.copy(busy=true,conflict=null,error=null)}
        viewModelScope.launch{try{if(app.backups.snapshot().hash!=local.hash)throw DataChangedException();val id=withContext(Dispatchers.IO){service.upload(token,local,remote)};complete(local.hash,id)}catch(e:Exception){if(e is CancellationException)throw e;failed(e)}}
    }
    fun reviewCloud(){val remote=state.value.conflict?:return;mutable.update{it.copy(conflict=null,restore=remote)}}
    fun chooseCloudCopy(id:String) {
        if(state.value.copies.none{it.id==id})return
        val token=accessToken?:return
        mutable.update{it.copy(busy=true,copies=emptyList(),error=null)}
        viewModelScope.launch{try{val remote=withContext(Dispatchers.IO){service.readFile(token,id)};pendingLocal=app.backups.snapshot();mutable.update{it.copy(busy=false,restore=remote)}}catch(e:Exception){if(e is CancellationException)throw e;failed(e)}}
    }
    fun dismissPending(){pendingLocal=null;mutable.update{it.copy(conflict=null,restore=null,copies=emptyList())}}
    fun confirmRestore(){val remote=state.value.restore?:return;val expected=pendingLocal?.hash?:return
        mutable.update{it.copy(busy=true,restore=null,error=null)}
        viewModelScope.launch{try{val token=accessToken?:error("auth");val fresh=withContext(Dispatchers.IO){service.readFile(token,remote.id)};if(fresh.id!=remote.id||fresh.snapshot.hash!=remote.snapshot.hash)throw DataChangedException();app.backups.restore(remote.snapshot,expected);complete(remote.snapshot.hash,remote.id);restored.emit(Unit)}catch(e:Exception){if(e is CancellationException)throw e;failed(e)}}
    }
    private fun complete(hash:String,id:String){val now=System.currentTimeMillis();prefs.edit{putString("last_hash",hash);putString("file_id",id);putLong("last_sync",now)};pendingLocal=null;mutable.update{it.copy(busy=false,lastSync=now,conflict=null,restore=null,error=null)};refreshLocalStatus()}
    private fun failed(error:Exception){if(error is MultipleBackupsException){prefs.edit{putBoolean("connected",true)};mutable.update{it.copy(connected=true,busy=false,copies=error.copies,error=t(R.string.drive_multiple_backups),conflict=null,restore=null)};return};val message=when(error){is DataChangedException->t(R.string.drive_remote_changed_error);is InvalidBackupException->t(R.string.drive_backup_invalid);is DriveHttpException->if(error.status==401||error.status==403)t(R.string.drive_connect_failed)else if(error.status==412)t(R.string.drive_remote_changed_error)else t(R.string.drive_error);else->t(R.string.drive_error)};mutable.update{it.copy(busy=false,error=message,conflict=null,restore=null)}}
    fun disconnected(){accessToken=null;pendingLocal=null;prefs.edit{clear()};mutable.value=DriveState()}
    fun tokenForRevocation()=accessToken
    override fun onCleared(){appearancePrefs.unregisterOnSharedPreferenceChangeListener(preferenceListener);accessToken=null;super.onCleared()}
}
