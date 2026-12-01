package sk.gramy.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView

/**
 * Číta glykémiu z notifikácie Dexcom aplikácie (rovnaký princíp ako „Companion app“ v xDrip+).
 * Nič neposiela do senzora ani do pumpy – len číta, čo Dexcom aplikácia zobrazí v lište.
 */
class GlucoseListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        CgmStore.init(this)
        try {
            activeNotifications?.forEach { handle(it) }
        } catch (_: Exception) {
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn != null) handle(sbn)
    }

    private fun handle(sbn: StatusBarNotification) {
        if (!sbn.packageName.startsWith("com.dexcom")) return
        val n = sbn.notification ?: return
        val texts = mutableListOf<String>()
        val ex = n.extras
        listOf(
            Notification.EXTRA_TITLE,
            Notification.EXTRA_TITLE_BIG,
            Notification.EXTRA_TEXT,
            Notification.EXTRA_BIG_TEXT,
            Notification.EXTRA_SUB_TEXT,
            Notification.EXTRA_INFO_TEXT,
        ).forEach { key -> ex?.getCharSequence(key)?.toString()?.let { texts.add(it) } }
        n.tickerText?.toString()?.let { texts.add(it) }

        @Suppress("DEPRECATION")
        val views = listOfNotNull(n.contentView, n.bigContentView, n.headsUpContentView)
        views.forEach { rv -> texts.addAll(textsFromRemoteViews(rv)) }

        val nonEmpty = texts.map { it.trim() }.filter { it.isNotEmpty() }
        if (nonEmpty.isEmpty()) return
        CgmStore.saveRaw(this, nonEmpty.distinct().joinToString(" | "))
        val mmol = parseGlucose(nonEmpty) ?: return
        CgmStore.add(this, System.currentTimeMillis(), mmol, "Dexcom")
    }

    private fun textsFromRemoteViews(rv: RemoteViews): List<String> = try {
        val v = rv.apply(applicationContext, FrameLayout(applicationContext))
        val out = mutableListOf<String>()
        collect(v, out)
        out
    } catch (_: Exception) {
        emptyList()
    }

    private fun collect(v: View, out: MutableList<String>) {
        when (v) {
            is TextView -> v.text?.toString()?.let { out.add(it) }
            is ViewGroup -> for (i in 0 until v.childCount) collect(v.getChildAt(i), out)
        }
    }
}
