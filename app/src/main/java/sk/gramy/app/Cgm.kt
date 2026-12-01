package sk.gramy.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Jedno meranie zo senzora (čas v ms, hodnota v mmol/l). */
data class CgmReading(val time: Long, val mmol: Double)

const val MGDL_PER_MMOL = 18.0182

/**
 * Glykémia zo senzora Dexcom – prijatá z notifikácie Dexcom aplikácie
 * alebo z lokálneho vysielania aplikácie xDrip+.
 */
object CgmStore {
    val readings = mutableStateListOf<CgmReading>()
    var lastSource by mutableStateOf("")
    var lastRawText by mutableStateOf("")
    private var loaded = false
    private const val KEEP_MS = 14L * 24 * 3600 * 1000
    private const val MIN_GAP_MS = 4L * 60 * 1000

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences("gramy", Context.MODE_PRIVATE)

    fun init(ctx: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(ctx)
        lastRawText = p.getString("cgmRaw", "") ?: ""
        lastSource = p.getString("cgmSource", "") ?: ""
        try {
            val a = JSONArray(p.getString("cgm", "[]"))
            for (i in 0 until a.length()) {
                val r = a.getJSONArray(i)
                readings.add(CgmReading(r.getLong(0), r.getDouble(1)))
            }
        } catch (_: Exception) {
        }
    }

    fun add(ctx: Context, time: Long, mmol: Double, source: String) {
        init(ctx)
        if (mmol < 1.0 || mmol > 35.0) return
        val last = readings.lastOrNull()
        if (last != null && time - last.time < MIN_GAP_MS) return
        readings.add(CgmReading(time, mmol))
        val cutoff = System.currentTimeMillis() - KEEP_MS
        readings.removeAll { it.time < cutoff }
        lastSource = source
        save(ctx)
    }

    fun saveRaw(ctx: Context, text: String) {
        lastRawText = text.take(300)
        prefs(ctx).edit().putString("cgmRaw", lastRawText).apply()
    }

    private fun save(ctx: Context) {
        val a = JSONArray()
        readings.forEach { a.put(JSONArray().put(it.time).put(it.mmol)) }
        prefs(ctx).edit().putString("cgm", a.toString()).putString("cgmSource", lastSource).apply()
    }

    fun latest(): CgmReading? = readings.lastOrNull()

    /** Najnovšia hodnota, ak nie je staršia ako [maxAgeMin] minút. */
    fun current(maxAgeMin: Int = 20): CgmReading? =
        latest()?.takeIf { System.currentTimeMillis() - it.time <= maxAgeMin * 60_000L }

    /** Šípka trendu podľa zmeny za posledných ~10–20 minút (prahy ako Dexcom). */
    fun trendArrow(): String {
        val last = latest() ?: return ""
        val prev = readings.lastOrNull { last.time - it.time in 9 * 60_000L..21 * 60_000L } ?: return ""
        val perMin = (last.mmol - prev.mmol) / ((last.time - prev.time) / 60_000.0)
        return when {
            perMin > 0.17 -> "⇈"
            perMin > 0.11 -> "↑"
            perMin > 0.06 -> "↗"
            perMin >= -0.06 -> "→"
            perMin >= -0.11 -> "↘"
            perMin >= -0.17 -> "↓"
            else -> "⇊"
        }
    }

    fun forDay(date: LocalDate): List<CgmReading> {
        val zone = ZoneId.systemDefault()
        val from = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val to = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return readings.filter { it.time in from until to }
    }

    /** Glykémia pred jedlom a najvyššia hodnota do 2 hodín po ňom. */
    fun mealEffect(date: String, time: String): Pair<Double, Double>? {
        val t = try {
            LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(time))
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        } catch (_: Exception) {
            return null
        }
        val before = readings.filter { it.time in (t - 20 * 60_000L)..(t + 5 * 60_000L) }
            .minByOrNull { kotlin.math.abs(it.time - t) } ?: return null
        val after = readings.filter { it.time > t && it.time <= t + 2 * 3600_000L }
        if (after.size < 3) return null
        return before.mmol to after.maxOf { it.mmol }
    }
}

/**
 * Nájde hodnotu glykémie v textoch notifikácie.
 * Podporuje mmol/l (napr. „7,8“) aj mg/dl (napr. „140 mg/dL“) a LOW/HIGH.
 */
fun parseGlucose(texts: List<String>): Double? {
    val mmolRe = Regex("""(?<![\d.,])(\d{1,2}[.,]\d)(?![\d])""")
    val mgRe = Regex("""(?<![\d.,])(\d{2,3})\s*mg""", RegexOption.IGNORE_CASE)
    val bareIntRe = Regex("""^\s*(\d{2,3})\s*$""")
    for (raw in texts) {
        val s = raw.trim()
        if (s.isEmpty()) continue
        mgRe.find(s)?.let { m ->
            val v = m.groupValues[1].toDouble()
            if (v in 39.0..401.0) return v / MGDL_PER_MMOL
        }
        mmolRe.find(s)?.let { m ->
            val v = m.groupValues[1].replace(',', '.').toDouble()
            if (v in 2.0..33.4) return v
        }
        bareIntRe.find(s)?.let { m ->
            val v = m.groupValues[1].toDouble()
            if (v in 39.0..401.0) return v / MGDL_PER_MMOL
        }
        val up = s.uppercase()
        if (up == "LOW" || up == "NÍZKA" || up == "NIZKA") return 2.2
        if (up == "HIGH" || up == "VYSOKÁ" || up == "VYSOKA") return 22.2
    }
    return null
}
