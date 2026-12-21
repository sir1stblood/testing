package com.example.callreminder

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class CallNotificationService : NotificationListenerService() {

    companion object {
        private val active = HashMap<String, Pair<Long, String>>()
    }

    private fun isDialer(pkg: String): Boolean {
        val p = pkg.lowercase()
        return p.contains("dialer") || p.contains("incallui") ||
            p.contains("telecom") || p == "com.android.phone"
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName
        if (pkg == packageName) return
        if (isDialer(pkg)) return
        val n = sbn.notification ?: return
        if (n.category != Notification.CATEGORY_CALL) return

        var title = ""
        try {
            val t = n.extras.getCharSequence(Notification.EXTRA_TITLE)
            if (t != null) title = t.toString()
        } catch (e: Exception) {
        }

        val old = active[sbn.key]
        val start = if (old != null) old.first else System.currentTimeMillis()
        val keepTitle = if (title.isEmpty() && old != null) old.second else title
        active[sbn.key] = Pair(start, keepTitle)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val e = active.remove(sbn.key) ?: return
        val lasted = System.currentTimeMillis() - e.first
        if (lasted < 5000) return
        FormLauncher.open(this, e.second, "")
    }
}