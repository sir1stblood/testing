package com.example.callreminder

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper

object FormLauncher {
    private var last = 0L

    fun open(ctx: Context, name: String?, number: String?) {
        val app = ctx.applicationContext
        val on = app.getSharedPreferences("settings", 0).getBoolean("popup_on", true)
        if (!on) return

        val now = System.currentTimeMillis()
        if (now - last < 15000) return
        last = now

        Handler(Looper.getMainLooper()).postDelayed({
            try {
                val i = Intent(app, FormActivity::class.java)
                if (name != null) i.putExtra("name", name)
                if (number != null) i.putExtra("number", number)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                app.startActivity(i)
            } catch (e: Exception) {
            }
        }, 1500)
    }
}