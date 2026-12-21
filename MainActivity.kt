package com.example.callreminder

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Paint
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var list: LinearLayout
    private lateinit var tabToday: Button
    private lateinit var tabUpcoming: Button
    private lateinit var tabDone: Button
    private lateinit var accessBtn: Button
    private var tab = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showLastCrash()
        askPermissions()

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(40, 96, 40, 48)

        val title = TextView(this)
        title.text = "📞 কল রিমাইন্ডার"
        title.textSize = 22f
        root.addView(title)

        val sw = Switch(this)
        sw.text = "📞 কল শেষে ফর্ম পপআপ দেখাও"
        sw.isChecked = getSharedPreferences("settings", 0).getBoolean("popup_on", true)
        sw.setOnCheckedChangeListener { _, on ->
            getSharedPreferences("settings", 0).edit().putBoolean("popup_on", on).apply()
        }
        sw.setPadding(0, 24, 0, 24)
        root.addView(sw)

        accessBtn = Button(this)
        accessBtn.setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } catch (e: Exception) {
            }
        }
        root.addView(accessBtn)

        val newBtn = Button(this)
        newBtn.text = "➕ নতুন রিমাইন্ডার"
        newBtn.setOnClickListener {
            startActivity(Intent(this, FormActivity::class.java))
        }
        root.addView(newBtn)

        val tabs = LinearLayout(this)
        tabs.orientation = LinearLayout.HORIZONTAL
        tabs.setPadding(0, 24, 0, 0)

        tabToday = Button(this)
        tabToday.setOnClickListener {
            tab = 0
            refresh()
        }
        tabUpcoming = Button(this)
        tabUpcoming.setOnClickListener {
            tab = 1
            refresh()
        }
        tabDone = Button(this)
        tabDone.setOnClickListener {
            tab = 2
            refresh()
        }
        tabs.addView(tabToday, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tabs.addView(tabUpcoming, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tabs.addView(tabDone, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(tabs)

        list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        root.addView(list)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        updateAccessButton()
        refresh()
    }

    private fun accessEnabled(): Boolean {
        return try {
            val s = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            s != null && s.contains(packageName)
        } catch (e: Exception) {
            false
        }
    }

    private fun updateAccessButton() {
        if (accessEnabled()) {
            accessBtn.text = "✅ WhatsApp/imo/Messenger কল ধরা চালু আছে"
        } else {
            accessBtn.text = "🔔 WhatsApp/imo/Messenger কল ধরতে চালু করুন"
        }
    }

    private fun showLastCrash() {
        val sp = getSharedPreferences("crash", 0)
        val crash = sp.getString("last", null)
        if (crash != null) {
            sp.edit().clear().apply()
            AlertDialog.Builder(this)
                .setTitle("⚠️ গতবার ক্র্যাশ হয়েছিল")
                .setMessage(crash.take(1500))
                .setPositiveButton("ঠিক আছে", null)
                .show()
        }
    }

    private fun askPermissions() {
        val need = arrayOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.RECORD_AUDIO
        ).filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (need.isNotEmpty()) requestPermissions(need.toTypedArray(), 1)

        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }
    }

    private fun endOfToday(): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 23)
        c.set(Calendar.MINUTE, 59)
        c.set(Calendar.SECOND, 59)
        c.set(Calendar.MILLISECOND, 999)
        return c.timeInMillis
    }

    private fun refresh() {
        list.removeAllViews()
        val all = Store.all(this)
        val endToday = endOfToday()
        val now = System.currentTimeMillis()

        val todayList = all.filter { !it.done && it.whenMillis <= endToday }.sortedBy { it.whenMillis }
        val upList = all.filter { !it.done && it.whenMillis > endToday }.sortedBy { it.whenMillis }
        val doneList = all.filter { it.done }.sortedByDescending { it.whenMillis }

        tabToday.text = "আজ (" + todayList.size + ")"
        tabUpcoming.text = "আসন্ন (" + upList.size + ")"
        tabDone.text = "সম্পন্ন (" + doneList.size + ")"
        tabToday.alpha = if (tab == 0) 1f else 0.5f
        tabUpcoming.alpha = if (tab == 1) 1f else 0.5f
        tabDone.alpha = if (tab == 2) 1f else 0.5f

        val items = if (tab == 0) todayList else if (tab == 1) upList else doneList

        if (items.isEmpty()) {
            val tv = TextView(this)
            tv.text = "\nকিছু নেই"
            tv.textSize = 16f
            list.addView(tv)
            return
        }

        val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        for (r in items) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, 24, 0, 24)

            val cb = CheckBox(this)
            cb.isChecked = r.done
            cb.setOnCheckedChangeListener { _, checked ->
                Store.setDone(this, r.id, checked)
                list.post { refresh() }
            }
            row.addView(cb)

            val nm = if (r.name.isEmpty()) "অজানা" else r.name
            val sb = StringBuilder()
            sb.append("👤 ").append(nm)
            if (r.number.isNotEmpty()) sb.append("  ").append(r.number)
            sb.append("\n🕒 ").append(fmt.format(Date(r.whenMillis)))
            if (r.beforeMin > 0) sb.append(" (").append(r.beforeMin).append(" মিনিট আগে)")
            if (r.note.isNotEmpty()) sb.append("\n📝 ").append(r.note)
            if (!r.done && r.whenMillis < now) sb.append("\n⚠️ সময় পেরিয়ে গেছে")

            val tv = TextView(this)
            tv.text = sb.toString()
            tv.textSize = 15f
            if (r.done) {
                tv.paintFlags = tv.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                tv.alpha = 0.5f
            }
            row.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            val del = Button(this)
            del.text = "🗑"
            del.setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("মুছে ফেলবেন?")
                    .setPositiveButton("হ্যাঁ") { _, _ ->
                        Store.delete(this, r.id)
                        refresh()
                    }
                    .setNegativeButton("না", null)
                    .show()
            }
            row.addView(del)

            list.addView(row)
        }
    }
}