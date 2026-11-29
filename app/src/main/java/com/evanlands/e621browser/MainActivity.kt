package com.evanlands.e621browser

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.evanlands.e621browser.background.E621MonitorWorker
import com.evanlands.e621browser.ui.screens.MainAdaptiveScaffold
import com.evanlands.e621browser.ui.theme.E621BrowserTheme

class MainActivity : ComponentActivity() {

    private var initialDestinationExtra by mutableStateOf<String?>(null)

    private val requestNotificationsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        initialDestinationExtra = intent?.getStringExtra(E621MonitorWorker.EXTRA_OPEN_DESTINATION)
        requestNotificationPermissionIfNeeded()

        setContent {
            E621BrowserTheme {
                MainAdaptiveScaffold(
                    activity = this,
                    initialDestinationExtra = initialDestinationExtra,
                    onClearInitialDestinationExtra = { initialDestinationExtra = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(E621MonitorWorker.EXTRA_OPEN_DESTINATION)?.let {
            initialDestinationExtra = it
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        val app = application as? E621Application ?: return
        if (!app.settingsRepository.current.showNotifications) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
