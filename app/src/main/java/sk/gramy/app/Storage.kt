package sk.gramy.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class Storage(context: Context) {
    private val prefs = context.getSharedPreferences("gramy", Context.MODE_PRIVATE)

    fun <T> readList(key: String, parse: (JSONObject) -> T): List<T> {
        val s = prefs.getString(key, null) ?: return emptyList()
        return try {
            val a = JSONArray(s)
            (0 until a.length()).map { parse(a.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun writeList(key: String, items: List<JSONObject>) {
        val a = JSONArray()
        items.forEach { a.put(it) }
        prefs.edit().putString(key, a.toString()).apply()
    }

    fun readSettings(): Settings = try {
        prefs.getString("settings", null)?.let { Settings.fromJson(JSONObject(it)) } ?: Settings()
    } catch (e: Exception) {
        Settings()
    }

    fun writeSettings(s: Settings) {
        prefs.edit().putString("settings", s.toJson().toString()).apply()
    }
}

/** Stav celej aplikácie + ukladanie. */
class AppState(private val storage: Storage) {
    val products = mutableStateListOf<Product>().apply { addAll(storage.readList("products", Product::fromJson)) }
    val diary = mutableStateListOf<DiaryEntry>().apply { addAll(storage.readList("diary", DiaryEntry::fromJson)) }
    val glucose = mutableStateListOf<GlucoseEntry>().apply { addAll(storage.readList("glucose", GlucoseEntry::fromJson)) }
    var settings by mutableStateOf(storage.readSettings())
        private set

    val calc = CalcInput()

    fun updateSettings(s: Settings) {
        settings = s
        storage.writeSettings(s)
    }

    fun saveProduct(p: Product) {
        val idx = products.indexOfFirst { it.id == p.id }
        if (idx >= 0) products[idx] = p else products.add(0, p)
        storage.writeList("products", products.map { it.toJson() })
    }

    fun deleteProduct(p: Product) {
        products.removeAll { it.id == p.id }
        storage.writeList("products", products.map { it.toJson() })
    }

    fun addDiary(e: DiaryEntry) {
        diary.add(e)
        storage.writeList("diary", diary.map { it.toJson() })
    }

    fun deleteDiary(e: DiaryEntry) {
        diary.removeAll { it.id == e.id }
        storage.writeList("diary", diary.map { it.toJson() })
    }

    fun addGlucose(e: GlucoseEntry) {
        glucose.add(e)
        storage.writeList("glucose", glucose.map { it.toJson() })
    }

    fun deleteGlucose(e: GlucoseEntry) {
        glucose.removeAll { it.id == e.id }
        storage.writeList("glucose", glucose.map { it.toJson() })
    }

    companion object {
        val DATE: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        fun today(): String = LocalDate.now().format(DATE)
        fun now(): String = LocalTime.now().format(TIME)
    }
}
