package com.example.callreminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val id = intent.getIntExtra("id", -1)
        val r = Store.find(app, id) ?: return
        if (r.done) return
        Popup.show(app, r)
        Player.start(app, r.id)
    }
}