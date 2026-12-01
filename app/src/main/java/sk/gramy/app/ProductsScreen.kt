@file:OptIn(ExperimentalMaterial3Api::class)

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private fun Product.pieceWeightValue(): Double? =
    pieceWeight?.takeIf { it > 0 }
        ?: if (pkgWeight != null && piecesInPkg != null && piecesInPkg > 0) pkgWeight / piecesInPkg else null

@Composable
fun ProductsScreen(state: AppState, onOpen: (Product) -> Unit) {
    var query by remember { mutableStateOf("") }
    var toDelete by remember { mutableStateOf<Product?>(null) }
    val sj = state.settings.sjGrams

    val list = state.products
        .filter { it.name.contains(query.trim(), ignoreCase = true) }
        .sortedWith(compareByDescending<Product> { it.favorite }.thenBy { it.name.lowercase() })

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Hľadať výrobok") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.products.isEmpty()) {
            Text(
                "Zatiaľ nemáte uložené výrobky. V kalkulačke zadajte hodnoty a stlačte „Uložiť“ – " +
                    "nabudúce ich len vyberiete zo zoznamu.",
                modifier = Modifier.padding(8.dp),
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.id }) { p ->
                Card(onClick = { onOpen(p) }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Na 100 g: cukry ${p.sugar100?.f(1) ?: "–"} g · sacharidy ${p.carbs100?.f(1) ?: "–"} g",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            p.pieceWeightValue()?.let { pw ->
                                val sugar = p.sugar100?.let { it * pw / 100 }
                                val carbs = p.carbs100?.let { it * pw / 100 }
                                Text(
                                    "1 ks (${pw.f(1)} g): cukry ${sugar?.f(1) ?: "–"} g · " +
                                        "${carbs?.let { (it / sj).f(2) } ?: "–"} SJ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        IconButton(onClick = { state.saveProduct(p.copy(favorite = !p.favorite)) }) {
                            Icon(
                                if (p.favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "Obľúbený",
                            )
                        }
                        IconButton(onClick = { toDelete = p }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Zmazať")
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Zmazať výrobok?") },
            text = { Text(p.name) },
            confirmButton = {
                TextButton(onClick = {
                    state.deleteProduct(p)
                    toDelete = null
                }) { Text("Zmazať") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Zrušiť") } },
        )
    }
}
