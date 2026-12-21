package com.example.callreminder

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Popup {
    private var current: View? = null

    fun show(ctx: Context, r: Reminder) {
        val app = ctx.applicationContext
        if (!Settings.canDrawOverlays(app)) return
        if (current != null) dismiss(app)

        val fmt = SimpleDateFormat("EEE, dd MMM yyyy  hh:mm a", Locale.getDefault())
        val sb = StringBuilder("⏰ রিমাইন্ডার\n")
        if (r.name.isNotEmpty()) sb.append("\n👤 ").append(r.name)
        if (r.number.isNotEmpty()) sb.append("\n📱 ").append(r.number)
        if (r.note.isNotEmpty()) sb.append("\n📝 ").append(r.note)
        if (r.location.isNotEmpty()) sb.append("\n📍 ").append(r.location)
        sb.append("\n🕒 ").append(fmt.format(Date(r.whenMillis)))

        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val box = LinearLayout(app)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(60, 60, 60, 60)
        box.setBackgroundColor(Color.WHITE)

        val tv = TextView(app)
        tv.text = sb.toString()
        tv.textSize = 18f
        tv.setTextColor(Color.BLACK)
        box.addView(tv)

        if (r.number.isNotEmpty()) {
            val callBtn = Button(app)
            callBtn.text = "📞 কল করুন"
            callBtn.setOnClickListener {
                try {
                    val i = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(r.number)))
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    app.startActivity(i)
                } catch (e: Exception) {
                }
                dismiss(app)
            }
            box.addView(callBtn)
        }

        if (r.location.isNotEmpty()) {
            val mapBtn = Button(app)
            mapBtn.text = "🗺 ম্যাপে দেখুন"
            mapBtn.setOnClickListener {
                try {
                    val i = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(r.location)))
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    app.startActivity(i)
                } catch (e: Exception) {
                }
                dismiss(app)
            }
            box.addView(mapBtn)
        }

        val doneBtn = Button(app)
        doneBtn.text = "✔ সম্পন্ন"
        doneBtn.setOnClickListener {
            Store.setDone(app, r.id, true)
            dismiss(app)
        }
        box.addView(doneBtn)

        val okBtn = Button(app)
        okBtn.text = "ঠিক আছে"
        okBtn.setOnClickListener { dismiss(app) }
        box.addView(okBtn)

        val params = WindowManager.LayoutParams(
            (app.resources.displayMetrics.widthPixels * 0.9).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.CENTER

        wm.addView(box, params)
        current = box
    }

    fun dismiss(ctx: Context) {
        val view = current
        if (view != null) {
            val wm = ctx.applicationContext
                .getSystemService(Context.WINDOW_SERVICE) as WindowManager
            try {
                wm.removeView(view)
            } catch (e: Exception) {
            }
        }
        current = null
        Player.stop()
    }
}