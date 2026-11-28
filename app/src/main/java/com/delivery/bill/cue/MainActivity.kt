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
    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        model.refreshReminders()
        if (!granted) model.message.value = t(R.string.saved_no_permission)
    }
    override fun attachBaseContext(newBase: android.content.Context) { super.attachBaseContext(AppAppearance.wrap(AppLanguage.wrap(newBase))) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(FrameLayout(this).apply { id = HOST_ID })
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction().replace(HOST_ID, OverviewFragment.newInstance("home")).commitNow()
            openNotification(intent)
        }
    }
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
    fun saved(notify: Boolean) {
        supportFragmentManager.popBackStackImmediate()
        if (supportFragmentManager.findFragmentById(HOST_ID) !is DetailFragment) showDetail()
        if (notify && Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    companion object { private const val HOST_ID = 0x10000001 }
}
