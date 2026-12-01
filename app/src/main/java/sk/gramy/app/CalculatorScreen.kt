@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package sk.gramy.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun CalculatorScreen(
    state: AppState,
    scanning: Boolean,
    onScan: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val c = state.calc
    val s = state.settings
    val carbs100 = c.carbs100.num()
    val sugar100 = c.sugar100.num()
    val kcal100 = c.kcal100.num()
    val gi = c.gi.num()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---------- Aktuálna glykémia zo senzora ----------
        CgmStore.current()?.let { r ->
            val ageMin = ((System.currentTimeMillis() - r.time) / 60_000L).toInt()
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Glykémia teraz", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${r.mmol.f(1)} ${CgmStore.trendArrow()}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = glucoseColor(r.mmol, s),
                    )
                    Text(
                        if (ageMin < 1) "práve teraz" else "pred $ageMin min",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // ---------- Výrobok ----------
        SectionCard("Výrobok") {
            OutlinedTextField(
                value = c.name,
                onValueChange = { c.name = it },
                label = { Text("Názov (nepovinné)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onScan, enabled = !scanning) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (scanning) "Hľadám…" else "Skenovať")
                }
                OutlinedButton(onClick = {
                    val existing = state.products.firstOrNull { it.id == c.productId }
                    val p = c.toProduct(existing?.id ?: System.currentTimeMillis(), existing?.favorite ?: false)
                    state.saveProduct(p)
                    c.productId = p.id
                    onMessage(if (existing != null) "Výrobok aktualizovaný" else "Výrobok uložený")
                }) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Uložiť")
                }
                TextButton(onClick = { c.clear() }) { Text("Vymazať") }
            }
        }

        // ---------- Hodnoty na 100 g ----------
        SectionCard("Hodnoty na 100 g (z obalu)") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Sacharidy", c.carbs100, { c.carbs100 = it }, Modifier.weight(1f), "g")
                NumField("z toho cukry", c.sugar100, { c.sugar100 = it }, Modifier.weight(1f), "g")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Energia", c.kcal100, { c.kcal100 = it }, Modifier.weight(1f), "kcal")
                NumField("Glyk. index", c.gi, { c.gi = it }, Modifier.weight(1f))
            }
            if (carbs100 != null && sugar100 != null && sugar100 > carbs100) {
                Text(
                    "Pozor: cukry nemôžu byť viac ako sacharidy – skontrolujte čísla.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if ((carbs100 ?: 0.0) > 100 || (sugar100 ?: 0.0) > 100) {
                Text(
                    "Hodnota na 100 g nemôže byť vyššia ako 100 g.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        // ---------- Porcia ----------
        SectionCard("Porcia") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = c.mode == PortionMode.GRAMS,
                    onClick = { c.mode = PortionMode.GRAMS },
                    label = { Text("Na gramy") },
                )
                FilterChip(
                    selected = c.mode == PortionMode.PIECES,
                    onClick = { c.mode = PortionMode.PIECES },
                    label = { Text("Na kusy") },
                )
            }
            if (c.mode == PortionMode.GRAMS) {
                NumField("Koľko zjem", c.grams, { c.grams = it }, Modifier.fillMaxWidth(), "g")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(20, 50, 80, 100, 150, 200).forEach { g ->
                        AssistChip(onClick = { c.grams = g.toString() }, label = { Text("$g g") })
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Hmotnosť balenia", c.pkgWeight, { c.pkgWeight = it }, Modifier.weight(1f), "g")
                    NumField("Kusov v balení", c.piecesInPkg, { c.piecesInPkg = it }, Modifier.weight(1f), "ks")
                }
                NumField(
                    "alebo hmotnosť 1 kusu",
                    c.pieceWeight,
                    { c.pieceWeight = it },
                    Modifier.fillMaxWidth(),
                    "g",
                )
                val pw = c.pieceWeightValue()
                Text(
                    if (pw != null) "1 kus = ${pw.f(1)} g" else "Zadajte balenie a počet kusov, alebo váhu 1 kusu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                NumField("Koľko kusov zjem", c.pieceCount, { c.pieceCount = it }, Modifier.fillMaxWidth(), "ks")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("0,5", "1", "2", "3", "4").forEach { k ->
                        AssistChip(onClick = { c.pieceCount = k }, label = { Text("$k ks") })
                    }
                }
            }
        }

        // ---------- Výsledok ----------
        val grams = c.portionGrams()
        SectionCard("Výsledok") {
            if (grams == null || (carbs100 == null && sugar100 == null)) {
                Text("Zadajte hodnoty na 100 g a veľkosť porcie.")
            } else {
                val n = nutritionFor(grams, carbs100, sugar100, kcal100, gi, s.sjGrams)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    BigValue("Cukry", n.sugar?.let { "${it.f(1)} g" } ?: "–", color = MaterialTheme.colorScheme.primary)
                    BigValue("Sacharidy", n.carbs?.let { "${it.f(1)} g" } ?: "–")
                    BigValue("SJ", n.sj?.f(1) ?: "–")
                }
                n.carbs?.let { carbs ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Do pumpy zadaj: ${Math.round(carbs)} g sacharidov",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                ResultRow("Porcia", "${grams.f(1)} g")
                n.kcal?.let { ResultRow("Energia", "${it.f(0)} kcal") }
                n.gl?.let {
                    ResultRow(
                        "Glykemická záťaž",
                        "${it.f(1)} (${glLabel(it)})",
                        when {
                            it < 10 -> GoodGreen
                            it < 20 -> WarnOrange
                            else -> MaterialTheme.colorScheme.error
                        },
                    )
                }

                if (c.mode == PortionMode.PIECES) {
                    val pw = c.pieceWeightValue()
                    if (pw != null) {
                        HorizontalDivider()
                        val one = nutritionFor(pw, carbs100, sugar100, kcal100, gi, s.sjGrams)
                        Text("Na 1 kus (${pw.f(1)} g)", style = MaterialTheme.typography.titleSmall)
                        one.sugar?.let { ResultRow("Cukry", "${it.f(1)} g") }
                        one.carbs?.let { ResultRow("Sacharidy", "${it.f(1)} g") }
                        one.sj?.let { ResultRow("Sacharidové jednotky", "${it.f(2)} SJ") }
                        one.kcal?.let { ResultRow("Energia", "${it.f(0)} kcal") }
                    }
                }

                if (s.insulinEnabled && s.insulinPerSj != null && n.sj != null) {
                    HorizontalDivider()
                    val dose = n.sj * s.insulinPerSj
                    ResultRow("Orientačne inzulín", "${dose.f(1)} j.")
                    Text(
                        "Podľa vášho pomeru ${s.insulinPerSj.f(1)} j./SJ. Nezohľadňuje glykémiu, pohyb ani aktívny inzulín – " +
                            "riaďte sa pokynmi lekára.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Text(
                    "1 SJ = ${s.sjGrams.f(0)} g sacharidov (zmena v Nastaveniach)",
                    style = MaterialTheme.typography.bodySmall,
                )

                Button(
                    onClick = {
                        state.addDiary(
                            DiaryEntry(
                                id = System.currentTimeMillis(),
                                date = AppState.today(),
                                time = AppState.now(),
                                name = c.name.trim().ifEmpty { "Jedlo" } +
                                    if (c.mode == PortionMode.PIECES) " (${c.pieceCount.ifBlank { "1" }} ks)" else "",
                                grams = grams,
                                carbs = n.carbs ?: 0.0,
                                sugar = n.sugar ?: 0.0,
                                kcal = n.kcal,
                            )
                        )
                        onMessage("Pridané do denníka")
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Pridať do denníka")
                }
            }
        }

        // ---------- Koľko môžem zjesť ----------
        SectionCard("Koľko môžem zjesť?") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = c.limitKind == LimitKind.CARBS,
                    onClick = { c.limitKind = LimitKind.CARBS },
                    label = { Text("Sacharidy g") },
                )
                FilterChip(
                    selected = c.limitKind == LimitKind.SJ,
                    onClick = { c.limitKind = LimitKind.SJ },
                    label = { Text("SJ") },
                )
                FilterChip(
                    selected = c.limitKind == LimitKind.SUGAR,
                    onClick = { c.limitKind = LimitKind.SUGAR },
                    label = { Text("Cukry g") },
                )
            }
            NumField(
                "Môj limit",
                c.limit,
                { c.limit = it },
                Modifier.fillMaxWidth(),
                if (c.limitKind == LimitKind.SJ) "SJ" else "g",
            )
            val target = s.dailyCarbTarget
            if (target != null) {
                val eaten = state.diary.filter { it.date == AppState.today() }.sumOf { it.carbs }
                val left = (target - eaten).coerceAtLeast(0.0)
                TextButton(onClick = {
                    c.limitKind = LimitKind.CARBS
                    c.limit = left.f(0)
                }) { Text("Dnes zostáva ${left.f(0)} g sacharidov – použiť") }
            }
            val lim = c.limit.num()
            if (lim != null && lim > 0) {
                val mg = maxGrams(lim, c.limitKind, carbs100, sugar100, s.sjGrams)
                if (mg == null) {
                    Text("Najprv zadajte hodnoty na 100 g.")
                } else {
                    ResultRow("Môžete zjesť max.", "${mg.f(0)} g", GoodGreen)
                    c.pieceWeightValue()?.let { pw ->
                        ResultRow("To je približne", "${(mg / pw).f(1)} ks")
                    }
                }
            }
        }
    }
}
