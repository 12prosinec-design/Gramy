package sk.gramy.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY_LABEL = DateTimeFormatter.ofPattern("EEEE d. M. yyyy", Locale("sk", "SK"))

@Composable
fun glucoseColor(v: Double, s: Settings): Color = when {
    v < s.glucoseLow -> MaterialTheme.colorScheme.error
    v > s.glucoseHigh -> WarnOrange
    else -> GoodGreen
}

@Composable
private fun TargetBar(label: String, value: Double, target: Double?) {
    if (target == null || target <= 0) {
        ResultRow(label, "${value.f(1)} g")
        return
    }
    val frac = (value / target).toFloat()
    val over = value > target
    ResultRow(
        label,
        "${value.f(0)} / ${target.f(0)} g",
        if (over) MaterialTheme.colorScheme.error else Color.Unspecified,
    )
    LinearProgressIndicator(
        progress = { frac.coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth(),
        color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun DiaryScreen(state: AppState, onMessage: (String) -> Unit) {
    var date by remember { mutableStateOf(LocalDate.now()) }
    val today = LocalDate.now()
    val ds = date.format(AppState.DATE)
    val s = state.settings

    val meals = state.diary.filter { it.date == ds }.sortedBy { it.time }
    val gluc = state.glucose.filter { it.date == ds }.sortedBy { it.time }

    var gValue by remember { mutableStateOf("") }
    var gNote by remember { mutableStateOf("") }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { date = date.minusDays(1) }) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Predchádzajúci deň")
                }
                Text(
                    if (date == today) "Dnes" else date.format(DAY_LABEL),
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = { date = date.plusDays(1) }, enabled = date < today) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Ďalší deň")
                }
            }
        }

        item {
            val carbs = meals.sumOf { it.carbs }
            val sugar = meals.sumOf { it.sugar }
            val kcal = meals.sumOf { it.kcal ?: 0.0 }
            SectionCard("Súhrn dňa") {
                TargetBar("Sacharidy", carbs, s.dailyCarbTarget)
                TargetBar("Cukry", sugar, s.dailySugarTarget)
                ResultRow("Sacharidové jednotky", "${(carbs / s.sjGrams).f(1)} SJ")
                if (kcal > 0) ResultRow("Energia", "${kcal.f(0)} kcal")

                // priemer za posledných 7 dní (vrátane zvoleného dňa)
                val days = (0L..6L).map { date.minusDays(it).format(AppState.DATE) }.toSet()
                val week = state.diary.filter { it.date in days }
                val activeDays = week.map { it.date }.distinct().size
                if (activeDays > 1) {
                    HorizontalDivider()
                    Text("Priemer za 7 dní ($activeDays dní so záznamom)", style = MaterialTheme.typography.titleSmall)
                    ResultRow("Sacharidy / deň", "${(week.sumOf { it.carbs } / activeDays).f(0)} g")
                    ResultRow("Cukry / deň", "${(week.sumOf { it.sugar } / activeDays).f(0)} g")
                }
            }
        }

        val cgm = CgmStore.forDay(date)
        if (cgm.isNotEmpty()) {
            item {
                SectionCard("Glykémia zo senzora") {
                    GlucoseChart(
                        date = date,
                        readings = cgm,
                        mealTimesMin = meals.mapNotNull { m ->
                            m.time.split(":").takeIf { it.size == 2 }?.let { p ->
                                val h = p[0].toIntOrNull()
                                val mi = p[1].toIntOrNull()
                                if (h != null && mi != null) h * 60 + mi else null
                            }
                        },
                        settings = s,
                    )
                    Text("Oranžové čiary = jedlá z denníka", style = MaterialTheme.typography.bodySmall)
                    val avg = cgm.map { it.mmol }.average()
                    ResultRow("Priemer", avg.f(1), glucoseColor(avg, s))
                    val tir = cgm.count { it.mmol >= s.glucoseLow && it.mmol <= s.glucoseHigh } * 100 / cgm.size
                    val below = cgm.count { it.mmol < s.glucoseLow } * 100 / cgm.size
                    val above = cgm.count { it.mmol > s.glucoseHigh } * 100 / cgm.size
                    ResultRow("V rozsahu", "$tir %", GoodGreen)
                    ResultRow("Pod / nad rozsahom", "$below % / $above %")
                    ResultRow("Min / max", "${cgm.minOf { it.mmol }.f(1)} / ${cgm.maxOf { it.mmol }.f(1)}")
                }
            }
        }

        item { Text("Jedlá", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (meals.isEmpty()) {
            item { Text("Žiadne jedlá. Pridáte ich v kalkulačke tlačidlom „Pridať do denníka“.") }
        }
        items(meals, key = { "m" + it.id }) { m ->
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${m.time}  ${m.name}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${m.grams.f(0)} g · cukry ${m.sugar.f(1)} g · sacharidy ${m.carbs.f(1)} g · " +
                                "${(m.carbs / s.sjGrams).f(1)} SJ",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        CgmStore.mealEffect(m.date, m.time)?.let { (before, peak) ->
                            val rise = peak - before
                            Text(
                                "Glykémia ${before.f(1)} → max ${peak.f(1)} do 2 h (+${rise.coerceAtLeast(0.0).f(1)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    rise < 3 -> GoodGreen
                                    rise < 5 -> WarnOrange
                                    else -> MaterialTheme.colorScheme.error
                                },
                            )
                        }
                    }
                    IconButton(onClick = { state.deleteDiary(m) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Zmazať")
                    }
                }
            }
        }

        item {
            SectionCard("Ručné merania glykémie (mmol/l)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    NumField("Hodnota", gValue, { gValue = it }, Modifier.weight(1f))
                    OutlinedTextField(
                        value = gNote,
                        onValueChange = { gNote = it },
                        label = { Text("Poznámka") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f),
                    )
                }
                Button(
                    onClick = {
                        val v = gValue.num()
                        if (v == null || v <= 0 || v > 40) {
                            onMessage("Zadajte platnú hodnotu glykémie")
                        } else {
                            state.addGlucose(
                                GlucoseEntry(
                                    id = System.currentTimeMillis(),
                                    date = ds,
                                    time = if (date == today) AppState.now() else "--:--",
                                    value = v,
                                    note = gNote.trim(),
                                )
                            )
                            gValue = ""
                            gNote = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Zapísať glykémiu") }

                if (gluc.isNotEmpty()) {
                    gluc.forEach { g ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(g.time, modifier = Modifier.weight(0.6f))
                            Text(
                                g.value.f(1),
                                color = glucoseColor(g.value, s),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(0.6f),
                            )
                            Text(g.note, modifier = Modifier.weight(1.6f), style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = { state.deleteGlucose(g) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Zmazať")
                            }
                        }
                    }
                    HorizontalDivider()
                    val avg = gluc.map { it.value }.average()
                    ResultRow("Priemer", avg.f(1), glucoseColor(avg, s))
                    ResultRow("Min / max", "${gluc.minOf { it.value }.f(1)} / ${gluc.maxOf { it.value }.f(1)}")
                    val inRange = gluc.count { it.value >= s.glucoseLow && it.value <= s.glucoseHigh }
                    ResultRow("V cieľovom rozsahu", "${inRange * 100 / gluc.size} %")
                }

                val last = gluc.lastOrNull()
                if (last != null && last.value < s.glucoseLow) {
                    Text(
                        "Nízka glykémia: pravidlo 15 – zjedzte 15 g rýchlych sacharidov (napr. hroznový cukor, džús), " +
                            "po 15 minútach zmerajte znova. Pri ťažkostiach volajte 112.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    "Cieľový rozsah: ${s.glucoseLow.f(1)} – ${s.glucoseHigh.f(1)} mmol/l (zmena v Nastaveniach)",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        item { /* medzera na konci */ Text("", Modifier.padding(4.dp)) }
    }
}
