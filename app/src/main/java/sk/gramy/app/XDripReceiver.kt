package sk.gramy.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Príjem glykémie z aplikácie xDrip+ (Nastavenia → Inter-app settings → Broadcast locally,
 * Identify receiver: sk.gramy.app). Hodnota prichádza v mg/dl.
 */
class XDripReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "com.eveningoutpost.dexdrip.BgEstimate") return
        val ex = intent.extras ?: return
        val mg = ex.getDouble("com.eveningoutpost.dexdrip.Extras.BgEstimate", 0.0)
        if (mg <= 0) return
        val time = ex.getLong("com.eveningoutpost.dexdrip.Extras.Time", System.currentTimeMillis())
        CgmStore.add(context, time, mg / MGDL_PER_MMOL, "xDrip+")
    }
}
