package com.example.callreminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.telephony.TelephonyManager

class CallReceiver : BroadcastReceiver() {
    companion object {
        private var wasInCall = false
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        if (state == TelephonyManager.EXTRA_STATE_RINGING ||
            state == TelephonyManager.EXTRA_STATE_OFFHOOK
        ) {
            wasInCall = true
        } else if (state == TelephonyManager.EXTRA_STATE_IDLE) {
            if (!wasInCall) return
            wasInCall = false

            val app = context.applicationContext
            val pending = goAsync()
            FormLauncher.open(app, null, null)
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    pending.finish()
                } catch (e: Exception) {
                }
            }, 2500)
        }
    }
}