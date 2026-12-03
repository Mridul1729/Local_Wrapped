package com.localwrapped.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import com.localwrapped.app.share.ShareCard
import com.localwrapped.app.ui.PhasesApp
import com.localwrapped.app.ui.PhasesTheme

class MainActivity : ComponentActivity() {

    private var listenerEnabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PhasesTheme {
                PhasesApp(
                    listenerEnabled = listenerEnabled,
                    onGrant = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onShare = { stats -> ShareCard.share(this, stats) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        listenerEnabled = NotificationManagerCompat
            .getEnabledListenerPackages(this)
            .contains(packageName)
    }
}
