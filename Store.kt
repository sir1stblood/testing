package com.example.callreminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Reminder(
    val id: Int,
    val name: String,
    val number: String,
    val note: String,
    val location: String,
    val whenMillis: Long,
    val beforeMin: Int,
    val hasVoice: Boolean,
    val done: Boolean = false
)

object Store {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("reminders", 0)

    fun nextId(ctx: Context): Int {
        val n = sp(ctx).getInt("nextId", 1)
        sp(ctx).edit().putInt("nextId", n + 1).apply()
        return n
    }

    fun all(ctx: Context): List<Reminder> {
        val out = ArrayList<Reminder>()
        try {
            val arr = JSONArray(sp(ctx).getString("list", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Reminder(
                        o.getInt("id"),
                        o.getString("name"),
                        o.getString("number"),
                        o.getString("note"),
                        o.getString("location"),
                        o.getLong("time"),
                        o.getInt("before"),
                        o.getBoolean("voice"),
                        o.optBoolean("done", false)
                    )
                )
            }
        } catch (e: Exception) {
        }
        return out
    }

    private fun saveAll(ctx: Context, list: List<Reminder>) {
        val arr = JSONArray()
        for (r in list) {
            val o = JSONObject()
            o.put("id", r.id)
            o.put("name", r.name)
            o.put("number", r.number)
            o.put("note", r.note)
            o.put("location", r.location)
            o.put("time", r.whenMillis)
            o.put("before", r.beforeMin)
            o.put("voice", r.hasVoice)
            o.put("done", r.done)
            arr.put(o)
        }
        sp(ctx).edit().putString("list", arr.toString()).apply()
    }

    fun add(ctx: Context, r: Reminder) {
        saveAll(ctx, all(ctx) + r)
    }

    fun find(ctx: Context, id: Int): Reminder? {
        return all(ctx).firstOrNull { it.id == id }
    }

    fun remove(ctx: Context, id: Int) {
        saveAll(ctx, all(ctx).filter { it.id != id })
    }

    fun delete(ctx: Context, id: Int) {
        Scheduler.cancel(ctx, id)
        remove(ctx, id)
        File(ctx.filesDir, "voice_$id.m4a").delete()
    }

    fun setDone(ctx: Context, id: Int, done: Boolean) {
        val list = all(ctx).map {
            if (it.id == id) it.copy(done = done) else it
        }
        saveAll(ctx, list)
        if (done) {
            Scheduler.cancel(ctx, id)
        } else {
            val r = list.firstOrNull { it.id == id }
            if (r != null && r.whenMillis - r.beforeMin * 60000L > System.currentTimeMillis()) {
                try {
                    Scheduler.set(ctx, r)
                } catch (e: Exception) {
                }
            }
        }
    }

    fun rescheduleAll(ctx: Context) {
        val now = System.currentTimeMillis()
        for (r in all(ctx)) {
            if (r.done) continue
            if (r.whenMillis - r.beforeMin * 60000L > now) {
                try {
                    Scheduler.set(ctx, r)
                } catch (e: Exception) {
                }
            }
        }
    }
}

object Scheduler {
    fun set(ctx: Context, r: Reminder) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = r.whenMillis - r.beforeMin * 60000L
        val fireIntent = Intent(ctx, AlarmReceiver::class.java)
        fireIntent.putExtra("id", r.id)
        val fire = PendingIntent.getBroadcast(
            ctx, r.id, fireIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val show = PendingIntent.getActivity(
            ctx, r.id, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, show), fire)
    }

    fun cancel(ctx: Context, id: Int) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val p = PendingIntent.getBroadcast(
            ctx, id, Intent(ctx, AlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (p != null) {
            am.cancel(p)
            p.cancel()
        }
    }
}