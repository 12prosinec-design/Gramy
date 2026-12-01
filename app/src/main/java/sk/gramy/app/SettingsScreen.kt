@file:OptIn(ExperimentalMaterial3Api::class)

package sk.gramy.app

import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(state: AppState) {
    val ctx = LocalContext.current
    val s = state.settings
    var sj by remember { mutableStateOf(s.sjGrams.toField()) }
    var carbT by remember { mutableStateOf(s.dailyCarbTarget.toField()) }
    var sugarT by remember { mutableStateOf(s.dailySugarTarget.toField()) }
    var low by remember { mutableStateOf(s.glucoseLow.toField()) }
    var high by remember { mutableStateOf(s.glucoseHigh.toField()) }
    var ratio by remember { mutableStateOf(s.insulinPerSj.toField()) }

    fun upd(f: (Settings) -> Settings) = state.updateSettings(f(state.settings))

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionCard("Dexcom G6 – automatická glykémia") {
            // stav povolenia sa obnoví pri návrate do aplikácie
            var resumeTick by remember { mutableIntStateOf(0) }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) resumeTick++ }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }
            val enabled = remember(resumeTick) {
                NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
            }

            ResultRow(
                "Prístup k notifikáciám",
                if (enabled) "povolený" else "vypnutý",
                if (enabled) GoodGreen else MaterialTheme.colorScheme.error,
            )
            if (!enabled) {
                Text(
                    "Gramy si bude čítať glykémiu z notifikácie Dexcom aplikácie. Do senzora ani pumpy nič neposiela.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(
                onClick = { ctx.startActivity(Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (enabled) "Nastavenia prístupu" else "Povoliť prístup (zapnúť „Gramy“)") }

            val last = CgmStore.latest()
            if (last != null) {
                val ageMin = (System.currentTimeMillis() - last.time) / 60_000L
                ResultRow(
                    "Posledná hodnota",
                    "${last.mmol.f(1)} mmol/l (pred $ageMin min, ${CgmStore.lastSource})",
                )
            } else {
                Text("Zatiaľ neprišla žiadna hodnota zo senzora.", style = MaterialTheme.typography.bodySmall)
            }
            if (CgmStore.lastRawText.isNotBlank()) {
                Text(
                    "Posledný text z Dexcom notifikácie: ${CgmStore.lastRawText}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                "Ak hodnoty neprichádzajú: v telefóne otvor Nastavenia → Aplikácie → Dexcom G6 → Upozornenia " +
                    "a zapni všetky kategórie (aj tichú / trvalú notifikáciu). Glykémia musí byť vidieť v hornej lište.\n\n" +
                    "Druhá možnosť: aplikácia xDrip+ v režime Companion app → Inter-app settings → Broadcast locally " +
                    "ZAP. a Identify receiver: sk.gramy.app",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        SectionCard("Sacharidová jednotka") {
            Text("Koľko gramov sacharidov je 1 SJ (na Slovensku sa bežne používa 10 g, chlebová jednotka = 12 g).",
                style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10.0, 12.0, 15.0).forEach { v ->
                    FilterChip(
                        selected = state.settings.sjGrams == v,
                        onClick = { sj = v.toField(); upd { it.copy(sjGrams = v) } },
                        label = { Text("${v.toField()} g") },
                    )
                }
            }
            NumField("1 SJ =", sj, { t ->
                sj = t
                t.num()?.takeIf { it > 0 }?.let { v -> upd { it.copy(sjGrams = v) } }
            }, Modifier.fillMaxWidth(), "g")
        }

        SectionCard("Denné limity (nepovinné)") {
            NumField("Sacharidy za deň", carbT, { t ->
                carbT = t
                upd { it.copy(dailyCarbTarget = t.num()?.takeIf { v -> v > 0 }) }
            }, Modifier.fillMaxWidth(), "g")
            NumField("Cukry za deň", sugarT, { t ->
                sugarT = t
                upd { it.copy(dailySugarTarget = t.num()?.takeIf { v -> v > 0 }) }
            }, Modifier.fillMaxWidth(), "g")
            Text("Limity si dohodnite s diabetológom. V denníku uvidíte, koľko vám ešte zostáva.",
                style = MaterialTheme.typography.bodySmall)
        }

        SectionCard("Cieľový rozsah glykémie") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Od", low, { t ->
                    low = t
                    t.num()?.takeIf { it > 0 }?.let { v -> upd { it.copy(glucoseLow = v) } }
                }, Modifier.weight(1f), "mmol/l")
                NumField("Do", high, { t ->
                    high = t
                    t.num()?.takeIf { it > 0 }?.let { v -> upd { it.copy(glucoseHigh = v) } }
                }, Modifier.weight(1f), "mmol/l")
            }
        }

        SectionCard("Orientačný výpočet inzulínu") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Zobrazovať v kalkulačke", Modifier.weight(1f))
                Switch(
                    checked = state.settings.insulinEnabled,
                    onCheckedChange = { on -> upd { it.copy(insulinEnabled = on) } },
                )
            }
            if (state.settings.insulinEnabled) {
                NumField("Jednotiek inzulínu na 1 SJ", ratio, { t ->
                    ratio = t
                    upd { it.copy(insulinPerSj = t.num()?.takeIf { v -> v > 0 }) }
                }, Modifier.fillMaxWidth(), "j.")
            }
            Text(
                "Zadajte len pomer, ktorý vám určil lekár. Výpočet je iba orientačný – nezohľadňuje aktuálnu glykémiu, " +
                    "pohyb ani inzulín, ktorý ešte pôsobí.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        SectionCard("Export pre lekára") {
            Text("Odošle denník jedál a glykémií ako tabuľku (CSV) – e-mailom, cez WhatsApp a pod.",
                style = MaterialTheme.typography.bodySmall)
            Button(onClick = {
                val sb = StringBuilder()
                sb.append("JEDLÁ\n")
                sb.append("Dátum;Čas;Jedlo;Gramy;Sacharidy g;Cukry g;SJ;kcal\n")
                state.diary.sortedWith(compareBy({ it.date }, { it.time })).forEach { m ->
                    sb.append(
                        listOf(
                            m.date, m.time, m.name.replace(";", ","), m.grams.f(0), m.carbs.f(1),
                            m.sugar.f(1), (m.carbs / state.settings.sjGrams).f(1), m.kcal?.f(0) ?: "",
                        ).joinToString(";")
                    ).append('\n')
                }
                sb.append("\nGLYKÉMIA\n")
                sb.append("Dátum;Čas;mmol/l;Poznámka\n")
                state.glucose.sortedWith(compareBy({ it.date }, { it.time })).forEach { g ->
                    sb.append(listOf(g.date, g.time, g.value.f(1), g.note.replace(";", ",")).joinToString(";"))
                        .append('\n')
                }
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Gramy – denník")
                    putExtra(Intent.EXTRA_TEXT, sb.toString())
                }
                ctx.startActivity(Intent.createChooser(send, "Odoslať denník"))
            }, modifier = Modifier.fillMaxWidth()) { Text("Exportovať denník") }
        }

        Column(Modifier.padding(horizontal = 4.dp)) {
            Text("Gramy 1.1", style = MaterialTheme.typography.labelLarge)
            Text(
                "Údaje sa ukladajú len v tomto telefóne. Nutričné hodnoty zo skenera pochádzajú z otvorenej databázy " +
                    "Open Food Facts – vždy ich porovnajte s obalom. Aplikácia nenahrádza rady lekára.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
