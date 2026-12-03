package com.delivery.bill.cue

import com.delivery.bill.cue.R
import com.delivery.bill.cue.t
import com.delivery.bill.cue.q
import com.delivery.bill.cue.localizedMoney
import com.delivery.bill.cue.localizedLabel

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.delivery.bill.cue.ui.*

class MainActivity : FragmentActivity() {
    val model: BillViewModel by viewModels()
    val statisticsModel: StatisticsViewModel by viewModels()
    val inboxModel: InboxViewModel by viewModels()
    val driveModel: DriveViewModel by viewModels()
    val purchase get()=(application as BillApplication).purchase
    fun showUnlock(){if(PurchaseConfig.ENABLED)showPurchaseDialog.value=true}
    val showPurchaseDialog=androidx.compose.runtime.mutableStateOf(false)
    private val driveAuthorization = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if(result.resultCode != android.app.Activity.RESULT_OK){driveModel.authorizationFailed();return@registerForActivityResult}
        runCatching { com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(result.data) }
            .onSuccess { authorization -> authorization.accessToken?.let(driveModel::authorized) ?: driveModel.authorizationFailed() }
            .onFailure { driveModel.authorizationFailed() }
    }
    fun requestDrive(action: DriveAction) {
        if(!(application as BillApplication).canUseProFeatures){showUnlock();return}
        if(driveModel.state.value.busy)return
        driveModel.authorizationStarted(action)
        val request = com.google.android.gms.auth.api.identity.AuthorizationRequest.builder()
            .setRequestedScopes(listOf(com.google.android.gms.common.api.Scope(com.delivery.bill.cue.sync.DRIVE_SCOPE))).build()
        com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(this).authorize(request)
            .addOnSuccessListener { result ->
                if(result.hasResolution()) {
                    val pending=result.pendingIntent
                    if(pending==null)driveModel.authorizationFailed()
                    else driveAuthorization.launch(androidx.activity.result.IntentSenderRequest.Builder(pending.intentSender).build())
                } else result.accessToken?.let(driveModel::authorized) ?: driveModel.authorizationFailed()
            }.addOnFailureListener { driveModel.authorizationFailed() }
    }
    fun disconnectDrive() {
        val client=com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(this)
        val email=driveModel.state.value.email
        if(email!=null) client.revokeAccess(com.google.android.gms.auth.api.identity.RevokeAccessRequest.builder()
            .setAccount(android.accounts.Account(email,"com.google"))
            .setScopes(listOf(com.google.android.gms.common.api.Scope(com.delivery.bill.cue.sync.DRIVE_SCOPE))).build())
        else driveModel.tokenForRevocation()?.let { token -> client.clearToken(com.google.android.gms.auth.api.identity.ClearTokenRequest.builder().setToken(token).build()) }
        driveModel.disconnected()
    }

    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        model.refreshReminders()
        if (!granted) model.message.value = t(R.string.saved_no_permission)
    }
    override fun attachBaseContext(newBase: android.content.Context) { super.attachBaseContext(AppAppearance.wrap(AppLanguage.wrap(newBase))) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if(PurchaseConfig.ENABLED)purchase.connect()
        enableEdgeToEdge()
        setContentView(FrameLayout(this).apply { id = HOST_ID })
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction().replace(HOST_ID, OverviewFragment.newInstance("home")).commitNow()
            openNotification(intent)
        }
    }
    override fun onResume(){super.onResume();if(PurchaseConfig.ENABLED)purchase.refresh()}
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); openNotification(intent) }
    private fun openNotification(intent: Intent) {
        intent.getStringExtra("notificationId")?.let(inboxModel::read)
        intent.getStringExtra("billId")?.let { model.select(it); showDetail() }
    }
    fun primary(page: String) {
        if (supportFragmentManager.isStateSaved) return
        supportFragmentManager.popBackStackImmediate(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
        val fragment = when (page) {
            "settings" -> SettingsFragment()
            "statistics" -> StatisticsFragment()
            else -> OverviewFragment.newInstance(page)
        }
        supportFragmentManager.beginTransaction().replace(HOST_ID, fragment).commit()
    }
    fun showLibrary(pick: Boolean = false) {
        if (supportFragmentManager.isStateSaved) return
        supportFragmentManager.beginTransaction().replace(HOST_ID,LibraryFragment.newInstance(pick)).addToBackStack("library").commit()
    }
    fun useTemplate(item: com.delivery.bill.cue.data.ItemTemplate, pick: Boolean) {
        if(!item.builtin&&!(application as BillApplication).canUseProFeatures){showUnlock();return}
        if(pick){model.useTemplate(item);supportFragmentManager.popBackStackImmediate()}
        else{edit();model.useTemplate(item)}
    }
    fun showNotifications() {
        if (supportFragmentManager.isStateSaved || supportFragmentManager.findFragmentById(HOST_ID) is NotificationsFragment) return
        supportFragmentManager.beginTransaction().replace(HOST_ID, NotificationsFragment()).addToBackStack("notifications").commit()
    }
    fun edit(bill: com.delivery.bill.cue.data.Bill? = null) {
        model.beginEdit(bill)
        supportFragmentManager.beginTransaction().replace(HOST_ID, EditorFragment()).addToBackStack("editor").commit()
    }
    fun showDetail() {
        supportFragmentManager.beginTransaction().replace(HOST_ID, DetailFragment()).addToBackStack("detail").commit()
    }
    fun requestNotificationPermission() {
        if (androidx.core.app.NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName))
        }
    }
    fun saved(notify: Boolean) {
        supportFragmentManager.popBackStackImmediate()
        if (supportFragmentManager.findFragmentById(HOST_ID) !is DetailFragment) showDetail()
        if (notify && Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    companion object { private const val HOST_ID = 0x10000001 }
}
