package sk.gramy.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class OffResult(
    val name: String,
    val carbs100: Double?,
    val sugar100: Double?,
    val kcal100: Double?,
    val quantityG: Double?,
)

/** Vyhľadanie výrobku podľa čiarového kódu v otvorenej databáze Open Food Facts. */
object OpenFoodFacts {
    suspend fun fetch(ean: String): Result<OffResult?> = withContext(Dispatchers.IO) {
        runCatching {
            val code = ean.filter { it.isDigit() }
            val url = URL(
                "https://world.openfoodfacts.org/api/v2/product/$code.json" +
                    "?fields=product_name,product_name_sk,product_name_cs,brands,nutriments,product_quantity"
            )
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.setRequestProperty("User-Agent", "Gramy/1.0 (Android; diabetic sugar calculator)")
            try {
                if (conn.responseCode == 404) return@runCatching null
                if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                if (root.optInt("status", 0) != 1) return@runCatching null
                val p = root.getJSONObject("product")
                val n = p.optJSONObject("nutriments") ?: JSONObject()
                fun d(o: JSONObject, k: String): Double? =
                    if (o.has(k) && !o.isNull(k)) o.optDouble(k).takeIf { !it.isNaN() } else null

                val name = listOf("product_name_sk", "product_name_cs", "product_name")
                    .map { p.optString(it) }
                    .firstOrNull { it.isNotBlank() } ?: ""
                val brand = p.optString("brands").split(",").firstOrNull()?.trim().orEmpty()
                val kcal = d(n, "energy-kcal_100g") ?: d(n, "energy_100g")?.let { it / 4.184 }
                OffResult(
                    name = listOf(brand, name).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "EAN $code" },
                    carbs100 = d(n, "carbohydrates_100g"),
                    sugar100 = d(n, "sugars_100g"),
                    kcal100 = kcal,
                    quantityG = d(p, "product_quantity"),
                )
            } finally {
                conn.disconnect()
            }
        }
    }
}
