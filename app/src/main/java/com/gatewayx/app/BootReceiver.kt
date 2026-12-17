package com.gatewayx.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// Phone restart ke baad service khud start ho jaye
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Store(context).apiKey != null) HeartbeatService.start(context)
    }
}
