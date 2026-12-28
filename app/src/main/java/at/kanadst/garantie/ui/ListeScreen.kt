@file:OptIn(ExperimentalMaterial3Api::class)

package at.kanadst.garantie.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import at.kanadst.garantie.data.Geraet
import at.kanadst.garantie.data.KATEGORIEN
import at.kanadst.garantie.data.Speicher
import at.kanadst.garantie.logik.Status
import at.kanadst.garantie.logik.geschuetztBis
import at.kanadst.garantie.logik.rueckgabeEnde
import at.kanadst.garantie.logik.rueckgabeLaeuft
import at.kanadst.garantie.logik.status
import at.kanadst.garantie.logik.text
import coil.compose.AsyncImage
import java.time.LocalDate

private val FILTER = listOf("Alle", "Geschützt", "Läuft bald ab", "Abgelaufen")

@Composable
fun ListeScreen(
    erkennt: Boolean,
    onOeffnen: (String) -> Unit,
    onFotografieren: () -> Unit,
    onGalerie: () -> Unit,
    onManuell: () -> Unit,
    onEinstellungen: () -> Unit,
) {
    val geraete by Speicher.geraete.collectAsState()
    var suche by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Alle") }
    var kategorie by rememberSaveable { mutableStateOf<String?>(null) }
    val heute = LocalDate.now()

    val gefiltert = geraete.filter { g ->
        val passtSuche = suche.isBlank() ||
            listOf(g.name, g.marke, g.modell, g.haendler, g.seriennummer, g.notizen).any { it.contains(suche.trim(), ignoreCase = true) }
        val passtKategorie = kategorie == null || g.kategorie == kategorie
        val passtFilter = when (filter) {
            "Geschützt" -> g.status(heute) != Status.ABGELAUFEN
            "Läuft bald ab" -> g.status(heute) == Status.BALD_AB
            "Abgelaufen" -> g.status(heute) == Status.ABGELAUFEN
            else -> true
        }
        passtSuche && passtKategorie && passtFilter
    }.sortedWith(
        // Laufende Rückgabefristen ganz oben (die kürzeste zuerst), danach die neuesten Käufe
        compareBy<Geraet>({ if (it.rueckgabeLaeuft(heute)) 0 else 1 }, { it.rueckgabeEnde()?.toEpochDay() ?: 0L })
            .thenByDescending { it.kaufdatum.toEpochDay() }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Meine Garantien") },
                actions = {
                    IconButton(onClick = onEinstellungen) { Icon(Icons.Filled.Settings, "Einstellungen und Backup") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onFotografieren,
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Rechnung fotografieren") },
            )
        },
    ) { innen ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innen),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = suche,
                    onValueChange = { suche = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Gerät, Marke, Händler suchen …") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                )
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FILTER.forEach { f -> FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) }) }
                }
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KATEGORIEN.forEach { k ->
                        FilterChip(
                            selected = kategorie == k,
                            onClick = { kategorie = if (kategorie == k) null else k },
                            label = { Text(k) },
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onGalerie) { Text("Bild aus Galerie") }
                    OutlinedButton(onClick = onManuell) { Text("Ohne Foto anlegen") }
                }
            }
            if (geraete.isEmpty()) {
                item {
                    InfoKarte(
                        "Noch keine Geräte",
                        "Fotografiere die Rechnung am besten gleich nach dem Kauf – Kassenbons aus Thermopapier verblassen mit der Zeit. " +
                            "Die App berechnet dann automatisch, wie lange Gewährleistung und Garantie laufen, und erinnert dich rechtzeitig.",
                    )
                }
            } else if (gefiltert.isEmpty()) {
                item { Text("Keine passenden Geräte gefunden.", modifier = Modifier.padding(8.dp)) }
            }
            items(gefiltert, key = { it.id }) { g -> GeraetKarte(g, heute) { onOeffnen(g.id) } }
        }
    }

    if (erkennt) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            title = { Text("Rechnung wird gelesen …") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(32.dp))
                    Spacer(Modifier.width(16.dp))
                    Text("Die Texterkennung läuft offline auf deinem Handy.")
                }
            },
        )
    }
}

@Composable
fun GeraetKarte(g: Geraet, heute: LocalDate, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val foto = g.rechnungFotos.firstOrNull()
            val bildModifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp))
            if (foto != null) {
                AsyncImage(model = Speicher.foto(foto), contentDescription = null, modifier = bildModifier, contentScale = ContentScale.Crop)
            } else {
                Box(bildModifier.background(MaterialTheme.colorScheme.surfaceVariant))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(g.name.ifBlank { "Ohne Namen" }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(g.haendler, "gekauft ${g.kaufdatum.text()}").filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                val st = g.status(heute)
                val text = when (st) {
                    Status.ABGELAUFEN -> "Abgelaufen seit ${g.geschuetztBis().text()}"
                    Status.BALD_AB -> "Läuft bald ab: ${g.geschuetztBis().text()}"
                    Status.GESCHUETZT -> "Geschützt bis ${g.geschuetztBis().text()}"
                }
                val rueckgabe = g.rueckgabeEnde()
                if (rueckgabe != null && g.rueckgabeLaeuft(heute)) {
                    Text(
                        "Rückgabe noch bis ${rueckgabe.text()}",
                        color = statusFarbe(Status.BALD_AB),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Text(text, color = statusFarbe(st), style = MaterialTheme.typography.labelLarge)
                val zusatz = listOfNotNull(
                    if (g.garantieMonate == null) "Garantie unbekannt" else null,
                    if (g.betrieblich) "Betrieb" else null,
                )
                if (zusatz.isNotEmpty()) {
                    Text(zusatz.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
