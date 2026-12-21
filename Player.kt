package com.example.callreminder

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.io.File

object Player {
    private var mp: MediaPlayer? = null
    private var ringtone: Ringtone? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoStop = Runnable { stop() }

    fun start(ctx: Context, id: Int) {
        stop()
        val file = File(ctx.filesDir, "voice_$id.m4a")
        if (file.exists() && file.length() > 0) {
            try {
                val p = MediaPlayer()
                p.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                p.setDataSource(file.absolutePath)
                p.isLooping = true
                p.prepare()
                p.start()
                mp = p
                handler.postDelayed(autoStop, 60000)
                return
            } catch (e: Exception) {
                stop()
            }
        }
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val r = RingtoneManager.getRingtone(ctx, uri)
            if (Build.VERSION.SDK_INT >= 28) r.isLooping = true
            r.play()
            ringtone = r
            handler.postDelayed(autoStop, 60000)
        } catch (e: Exception) {
        }
    }

    fun stop() {
        handler.removeCallbacks(autoStop)
        try {
            mp?.stop()
        } catch (e: Exception) {
        }
        try {
            mp?.release()
        } catch (e: Exception) {
        }
        mp = null
        try {
            ringtone?.stop()
        } catch (e: Exception) {
        }
        ringtone = null
    }
}