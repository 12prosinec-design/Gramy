package sk.gramy.app

import org.json.JSONObject
import java.util.Locale

private val SK = Locale("sk", "SK")

/** Parsuje číslo – akceptuje desatinnú čiarku aj bodku. */
fun String.num(): Double? = trim().replace(',', '.').replace(" ", "").toDoubleOrNull()

fun Double.f(decimals: Int = 1): String = String.format(SK, "%.${decimals}f", this)

/** Na predvyplnenie textových polí – celé čísla bez desatinnej časti. */
fun Double?.toField(): String = when {
    this == null -> ""
    this == Math.floor(this) && !this.isInfinite() -> this.toLong().toString()
    else -> this.toString().replace('.', ',')
}

private fun JSONObject.optD(key: String): Double? =
    if (has(key) && !isNull(key)) optDouble(key).takeIf { !it.isNaN() } else null

private fun JSONObject.putN(key: String, v: Any?): JSONObject = put(key, v ?: JSONObject.NULL)

data class Product(
    val id: Long,
    val name: String,
    val carbs100: Double?,
    val sugar100: Double?,
    val kcal100: Double?,
    val gi: Double?,
    val pkgWeight: Double?,
    val piecesInPkg: Double?,
    val pieceWeight: Double?,
    val favorite: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name)
        .putN("carbs100", carbs100).putN("sugar100", sugar100).putN("kcal100", kcal100)
        .putN("gi", gi).putN("pkgWeight", pkgWeight).putN("piecesInPkg", piecesInPkg)
        .putN("pieceWeight", pieceWeight).put("favorite", favorite)

    companion object {
        fun fromJson(o: JSONObject) = Product(
            id = o.optLong("id"),
            name = o.optString("name"),
            carbs100 = o.optD("carbs100"),
            sugar100 = o.optD("sugar100"),
            kcal100 = o.optD("kcal100"),
            gi = o.optD("gi"),
            pkgWeight = o.optD("pkgWeight"),
            piecesInPkg = o.optD("piecesInPkg"),
            pieceWeight = o.optD("pieceWeight"),
            favorite = o.optBoolean("favorite", false),
        )
    }
}

data class DiaryEntry(
    val id: Long,
    val date: String, // yyyy-MM-dd
    val time: String, // HH:mm
    val name: String,
    val grams: Double,
    val carbs: Double,
    val sugar: Double,
    val kcal: Double?,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("date", date).put("time", time).put("name", name)
        .put("grams", grams).put("carbs", carbs).put("sugar", sugar).putN("kcal", kcal)

    companion object {
        fun fromJson(o: JSONObject) = DiaryEntry(
            id = o.optLong("id"),
            date = o.optString("date"),
            time = o.optString("time"),
            name = o.optString("name"),
            grams = o.optD("grams") ?: 0.0,
            carbs = o.optD("carbs") ?: 0.0,
            sugar = o.optD("sugar") ?: 0.0,
            kcal = o.optD("kcal"),
        )
    }
}

data class GlucoseEntry(
    val id: Long,
    val date: String,
    val time: String,
    val value: Double, // mmol/l
    val note: String,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("date", date).put("time", time).put("value", value).put("note", note)

    companion object {
        fun fromJson(o: JSONObject) = GlucoseEntry(
            id = o.optLong("id"),
            date = o.optString("date"),
            time = o.optString("time"),
            value = o.optD("value") ?: 0.0,
            note = o.optString("note"),
        )
    }
}

data class Settings(
    val sjGrams: Double = 10.0,          // 1 sacharidová jednotka = 10 g (SK/CZ); 12 g = chlebová jednotka
    val dailyCarbTarget: Double? = null, // denný limit sacharidov v g
    val dailySugarTarget: Double? = null,
    val insulinEnabled: Boolean = false,
    val insulinPerSj: Double? = null,    // jednotky inzulínu na 1 SJ (podľa lekára)
    val glucoseLow: Double = 3.9,
    val glucoseHigh: Double = 10.0,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("sjGrams", sjGrams).putN("dailyCarbTarget", dailyCarbTarget)
        .putN("dailySugarTarget", dailySugarTarget)
        .put("insulinEnabled", insulinEnabled).putN("insulinPerSj", insulinPerSj)
        .put("glucoseLow", glucoseLow).put("glucoseHigh", glucoseHigh)

    companion object {
        fun fromJson(o: JSONObject) = Settings(
            sjGrams = o.optD("sjGrams")?.takeIf { it > 0 } ?: 10.0,
            dailyCarbTarget = o.optD("dailyCarbTarget"),
            dailySugarTarget = o.optD("dailySugarTarget"),
            insulinEnabled = o.optBoolean("insulinEnabled", false),
            insulinPerSj = o.optD("insulinPerSj"),
            glucoseLow = o.optD("glucoseLow") ?: 3.9,
            glucoseHigh = o.optD("glucoseHigh") ?: 10.0,
        )
    }
}
