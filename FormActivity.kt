package com.example.callreminder

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.text.InputType
import android.view.View
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class FormActivity : Activity() {
    private var rid = 0
    private var recorder: MediaRecorder? = null
    private var preview: MediaPlayer? = null
    private val cal: Calendar = Calendar.getInstance()

    private lateinit var nameEt: EditText
    private lateinit var numberEt: EditText
    private lateinit var noteEt: EditText
    private lateinit var locEt: EditText
    private lateinit var dateBtn: Button
    private lateinit var timeBtn: Button
    private lateinit var recBtn: Button
    private lateinit var playBtn: Button
    private lateinit var spinner: Spinner

    private val labels = arrayOf(
        "ঠিক সময়ে", "৫ মিনিট আগে", "১০ মিনিট আগে", "১৫ মিনিট আগে",
        "৩০ মিনিট আগে", "১ ঘণ্টা আগে", "২ ঘণ্টা আগে"
    )
    private val mins = intArrayOf(0, 5, 10, 15, 30, 60, 120)

    private val voiceFile: File
        get() = File(filesDir, "voice_$rid.m4a")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        rid = Store.nextId(this)
        setFinishOnTouchOutside(false)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        cal.add(Calendar.HOUR_OF_DAY, 1)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        val extraName = intent.getStringExtra("name")
        val extraNumber = intent.getStringExtra("number")
        var number = ""
        var name = ""
        if (extraName != null) {
            name = extraName
            number = extraNumber ?: ""
        } else {
            val last = lastCall()
            number = last.first
            name = last.second
        }

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(40, 40, 40, 40)

        val title = TextView(this)
        title.text = "📞 কল শেষ, রিমাইন্ডার সেট করুন"
        title.textSize = 18f
        root.addView(title)

        nameEt = field("👤 নাম")
        nameEt.setText(name)
        numberEt = field("📱 নম্বর")
        numberEt.inputType = InputType.TYPE_CLASS_PHONE
        numberEt.setText(number)
        noteEt = field("📝 কী মনে রাখতে হবে?")
        noteEt.minLines = 2
        locEt = field("📍 লোকেশন (ঐচ্ছিক)")

        dateBtn = Button(this)
        dateBtn.setOnClickListener { pickDate() }
        timeBtn = Button(this)
        timeBtn.setOnClickListener { pickTime() }

        recBtn = Button(this)
        recBtn.text = "🎤 ভয়েস নোট রেকর্ড করুন"
        recBtn.setOnClickListener { toggleRecord() }

        playBtn = Button(this)
        playBtn.text = "▶️ রেকর্ড শুনুন"
        playBtn.visibility = View.GONE
        playBtn.setOnClickListener { playPreview() }

        spinner = Spinner(this)
        spinner.adapter = ArrayAdapter<String>(
            this, android.R.layout.simple_spinner_dropdown_item, labels
        )

        val saveBtn = Button(this)
        saveBtn.text = "✅ সেভ করুন"
        saveBtn.setOnClickListener { saveReminder() }

        val cancelBtn = Button(this)
        cancelBtn.text = "বাতিল"
        cancelBtn.setOnClickListener {
            voiceFile.delete()
            finish()
        }

        root.addView(nameEt)
        root.addView(numberEt)
        root.addView(noteEt)
        root.addView(locEt)
        root.addView(label("\n🗓 কখন?"))
        root.addView(dateBtn)
        root.addView(timeBtn)
        root.addView(label("\n⏳ কত আগে মনে করাবে?"))
        root.addView(spinner)
        root.addView(label("\n🎙 ভয়েস নোট (না দিলে রিংটোন বাজবে)"))
        root.addView(recBtn)
        root.addView(playBtn)
        root.addView(saveBtn)
        root.addView(cancelBtn)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
        updateButtons()
    }

    private fun field(hint: String): EditText {
        val e = EditText(this)
        e.hint = hint
        return e
    }

    private fun label(t: String): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = 15f
        return v
    }

    private fun toast(t: String) {
        Toast.makeText(this, t, Toast.LENGTH_LONG).show()
    }

    private fun lastCall(): Pair<String, String> {
        var number = ""
        var name = ""
        if (checkSelfPermission(Manifest.permission.READ_CALL_LOG)
            == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                val c = contentResolver.query(
                    CallLog.Calls.CONTENT_URI,
                    arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME),
                    null, null, CallLog.Calls.DATE + " DESC"
                )
                if (c != null) {
                    if (c.moveToFirst()) {
                        number = c.getString(0) ?: ""
                        name = c.getString(1) ?: ""
                    }
                    c.close()
                }
            } catch (e: Exception) {
            }
        }
        if (name.isEmpty() && number.isNotEmpty() &&
            checkSelfPermission(Manifest.permission.READ_CONTACTS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                val uri = Uri.withAppendedPath(
                    ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)
                )
                val c = contentResolver.query(
                    uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                    null, null, null
                )
                if (c != null) {
                    if (c.moveToFirst()) name = c.getString(0) ?: ""
                    c.close()
                }
            } catch (e: Exception) {
            }
        }
        return Pair(number, name)
    }

    private fun updateButtons() {
        dateBtn.text = "📅 " + SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(cal.time)
        timeBtn.text = "🕒 " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(cal.time)
    }

    private fun pickDate() {
        DatePickerDialog(this, { _, y, m, d ->
            cal.set(y, m, d)
            updateButtons()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun pickTime() {
        TimePickerDialog(this, { _, h, mi ->
            cal.set(Calendar.HOUR_OF_DAY, h)
            cal.set(Calendar.MINUTE, mi)
            updateButtons()
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
    }

    private fun toggleRecord() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            toast("মাইক্রোফোন পারমিশন দিন (অ্যাপ সেটিংসে গিয়ে)")
            return
        }
        if (recorder == null) {
            try {
                val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
                r.setAudioSource(MediaRecorder.AudioSource.MIC)
                r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                r.setOutputFile(voiceFile.absolutePath)
                r.prepare()
                r.start()
                recorder = r
                recBtn.text = "⏹ থামান"
                playBtn.visibility = View.GONE
            } catch (e: Exception) {
                toast("রেকর্ড শুরু হয়নি")
            }
        } else {
            try {
                recorder?.stop()
            } catch (e: Exception) {
                voiceFile.delete()
            }
            recorder?.release()
            recorder = null
            recBtn.text = "🎤 আবার রেকর্ড করুন"
            if (voiceFile.exists() && voiceFile.length() > 0) {
                playBtn.visibility = View.VISIBLE
            }
        }
    }

    private fun playPreview() {
        try {
            preview?.release()
            val p = MediaPlayer()
            p.setDataSource(voiceFile.absolutePath)
            p.prepare()
            p.start()
            preview = p
        } catch (e: Exception) {
            toast("প্লে হয়নি")
        }
    }

    private fun saveReminder() {
        if (recorder != null) toggleRecord()
        val before = mins[spinner.selectedItemPosition]
        val whenMs = cal.timeInMillis
        if (whenMs - before * 60000L <= System.currentTimeMillis()) {
            toast("সময় ভবিষ্যতের হতে হবে")
            return
        }
        val hasVoice = voiceFile.exists() && voiceFile.length() > 0
        val r = Reminder(
            rid,
            nameEt.text.toString().trim(),
            numberEt.text.toString().trim(),
            noteEt.text.toString().trim(),
            locEt.text.toString().trim(),
            whenMs, before, hasVoice
        )
        try {
            Store.add(this, r)
            Scheduler.set(this, r)
        } catch (e: Exception) {
            toast("ভুল: " + e.javaClass.simpleName + " " + e.message)
            return
        }
        toast("রিমাইন্ডার সেট হয়েছে ✅")
        finish()
    }

    override fun onDestroy() {
        try { recorder?.release() } catch (_: Exception) {}
        try { preview?.release() } catch (_: Exception) {}
        super.onDestroy()
    }
}