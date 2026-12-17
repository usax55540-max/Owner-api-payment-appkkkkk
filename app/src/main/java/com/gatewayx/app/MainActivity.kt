package com.gatewayx.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        if (store.apiKey != null && hasSmsPerms(this)) HeartbeatService.start(this)
        setContent {
            GatewayXTheme { GatewayXApp(store) }
        }
    }
}
