package sk.gramy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.activity.compose.rememberLauncherForActivityResult
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.launch

/** Stav prežije otočenie obrazovky. */
object StateHolder {
    var state: AppState? = null
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CgmStore.init(applicationContext)
        val state = StateHolder.state ?: AppState(Storage(applicationContext)).also { StateHolder.state = it }
        setContent {
            GramyTheme { GramyApp(state) }
        }
    }
}

private data class Tab(val title: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("Kalkulačka", Icons.Filled.Calculate),
    Tab("Výrobky", Icons.Filled.Bookmarks),
    Tab("Denník", Icons.Filled.DateRange),
    Tab("Nastavenia", Icons.Filled.Settings),
)

@Composable
fun GramyApp(state: AppState) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(false) }

    fun message(text: String) {
        scope.launch { snackbar.showSnackbar(text) }
    }

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val code = result.contents ?: return@rememberLauncherForActivityResult
        scanning = true
        scope.launch {
            val res = OpenFoodFacts.fetch(code)
            scanning = false
            res.onSuccess { off ->
                if (off == null) {
                    message("Výrobok $code sa v databáze nenašiel – zadajte hodnoty ručne.")
                } else {
                    val c = state.calc
                    c.clear()
                    c.name = off.name
                    c.carbs100 = off.carbs100.toField()
                    c.sugar100 = off.sugar100.toField()
                    c.kcal100 = off.kcal100?.let { Math.round(it).toDouble() }.toField()
                    c.pkgWeight = off.quantityG.toField()
                    message(
                        if (off.carbs100 == null && off.sugar100 == null)
                            "Našiel sa „${off.name}“, ale bez nutričných hodnôt – doplňte ich z obalu."
                        else "Načítané: ${off.name}. Skontrolujte hodnoty s obalom."
                    )
                }
            }.onFailure {
                message("Nepodarilo sa pripojiť k databáze (skontrolujte internet).")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(t.icon, contentDescription = t.title) },
                        label = { Text(t.title) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                0 -> CalculatorScreen(
                    state = state,
                    scanning = scanning,
                    onScan = {
                        scanLauncher.launch(
                            ScanOptions()
                                .setDesiredBarcodeFormats(ScanOptions.PRODUCT_CODE_TYPES)
                                .setPrompt("Namierte na čiarový kód výrobku")
                                .setBeepEnabled(false)
                        )
                    },
                    onMessage = ::message,
                )
                1 -> ProductsScreen(state) { p ->
                    state.calc.load(p)
                    tab = 0
                }
                2 -> DiaryScreen(state, onMessage = ::message)
                3 -> SettingsScreen(state)
            }
        }
    }
}
