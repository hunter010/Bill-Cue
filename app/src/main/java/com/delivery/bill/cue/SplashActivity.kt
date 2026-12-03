package com.delivery.bill.cue

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.delivery.bill.cue.ui.BillTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : FragmentActivity() {
    private var startedAt = 0L

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppAppearance.wrap(AppLanguage.wrap(newBase)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startedAt = savedInstanceState?.getLong(STARTED_AT) ?: SystemClock.elapsedRealtime()
        enableEdgeToEdge()
        setContentView(ComposeView(this).apply {
            setContent { BillTheme { SplashContent() } }
        })
        lifecycleScope.launch {
            delay((MAX_DURATION_MS - (SystemClock.elapsedRealtime() - startedAt)).coerceAtLeast(0L))
            startActivity(Intent(this@SplashActivity, MainActivity::class.java).apply {
                intent.extras?.let(::putExtras)
            })
            finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong(STARTED_AT, startedAt)
        super.onSaveInstanceState(outState)
    }

    @androidx.compose.runtime.Composable private fun SplashContent() {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    AndroidView(factory = { context -> ImageView(context).apply {
                        setImageResource(R.mipmap.ic_launcher)
                        contentDescription = context.getString(R.string.app_name)
                    } }, modifier = Modifier.size(128.dp))
                    Text(t(R.string.app_name), style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(Modifier.align(Alignment.BottomCenter).padding(bottom = 128.dp).width(180.dp))
            }
        }
    }

    private companion object {
        const val STARTED_AT = "started_at"
        const val MAX_DURATION_MS = 3_000L
    }
}
