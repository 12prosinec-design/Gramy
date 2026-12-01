package sk.gramy.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class PortionMode { GRAMS, PIECES }
enum class LimitKind { CARBS, SJ, SUGAR }

/** Vstupy kalkulačky (texty z polí), zdieľané medzi obrazovkami. */
class CalcInput {
    var productId by mutableStateOf<Long?>(null)
    var name by mutableStateOf("")
    var carbs100 by mutableStateOf("")
    var sugar100 by mutableStateOf("")
    var kcal100 by mutableStateOf("")
    var gi by mutableStateOf("")

    var mode by mutableStateOf(PortionMode.GRAMS)
    var grams by mutableStateOf("")
    var pkgWeight by mutableStateOf("")
    var piecesInPkg by mutableStateOf("")
    var pieceWeight by mutableStateOf("")
    var pieceCount by mutableStateOf("1")

    var limit by mutableStateOf("")
    var limitKind by mutableStateOf(LimitKind.CARBS)

    fun clear() {
        productId = null
        name = ""; carbs100 = ""; sugar100 = ""; kcal100 = ""; gi = ""
        grams = ""; pkgWeight = ""; piecesInPkg = ""; pieceWeight = ""; pieceCount = "1"
        limit = ""
        mode = PortionMode.GRAMS
    }

    fun load(p: Product) {
        productId = p.id
        name = p.name
        carbs100 = p.carbs100.toField()
        sugar100 = p.sugar100.toField()
        kcal100 = p.kcal100.toField()
        gi = p.gi.toField()
        pkgWeight = p.pkgWeight.toField()
        piecesInPkg = p.piecesInPkg.toField()
        pieceWeight = p.pieceWeight.toField()
        pieceCount = "1"
        grams = ""
        mode = if (p.pieceWeight != null || p.piecesInPkg != null) PortionMode.PIECES else PortionMode.GRAMS
    }

    fun toProduct(id: Long, favorite: Boolean = false) = Product(
        id = id,
        name = name.trim().ifEmpty { "Bez názvu" },
        carbs100 = carbs100.num(),
        sugar100 = sugar100.num(),
        kcal100 = kcal100.num(),
        gi = gi.num(),
        pkgWeight = pkgWeight.num(),
        piecesInPkg = piecesInPkg.num(),
        pieceWeight = pieceWeight.num(),
        favorite = favorite,
    )

    /** Hmotnosť 1 kusu – zadaná priamo, alebo balenie / počet kusov. */
    fun pieceWeightValue(): Double? {
        pieceWeight.num()?.takeIf { it > 0 }?.let { return it }
        val w = pkgWeight.num()
        val n = piecesInPkg.num()
        return if (w != null && n != null && n > 0 && w > 0) w / n else null
    }

    fun portionGrams(): Double? = when (mode) {
        PortionMode.GRAMS -> grams.num()?.takeIf { it >= 0 }
        PortionMode.PIECES -> pieceWeightValue()?.let { pw -> (pieceCount.num() ?: 1.0) * pw }
    }
}

data class Nutrition(
    val grams: Double,
    val carbs: Double?,
    val sugar: Double?,
    val kcal: Double?,
    val sj: Double?,
    val gl: Double?,
)

fun nutritionFor(
    grams: Double,
    carbs100: Double?,
    sugar100: Double?,
    kcal100: Double?,
    gi: Double?,
    sjGrams: Double,
): Nutrition {
    val k = grams / 100.0
    val carbs = carbs100?.times(k)
    return Nutrition(
        grams = grams,
        carbs = carbs,
        sugar = sugar100?.times(k),
        kcal = kcal100?.times(k),
        sj = carbs?.div(sjGrams),
        gl = if (gi != null && carbs != null) gi * carbs / 100.0 else null,
    )
}

/** Koľko gramov výrobku zodpovedá zadanému limitu. */
fun maxGrams(limit: Double, kind: LimitKind, carbs100: Double?, sugar100: Double?, sjGrams: Double): Double? {
    val limitG: Double
    val per100: Double?
    when (kind) {
        LimitKind.CARBS -> { limitG = limit; per100 = carbs100 }
        LimitKind.SJ -> { limitG = limit * sjGrams; per100 = carbs100 }
        LimitKind.SUGAR -> { limitG = limit; per100 = sugar100 }
    }
    if (per100 == null || per100 <= 0.0) return null
    return limitG / per100 * 100.0
}

/** Slovné hodnotenie glykemickej záťaže porcie. */
fun glLabel(gl: Double): String = when {
    gl < 10 -> "nízka"
    gl < 20 -> "stredná"
    else -> "vysoká"
}
