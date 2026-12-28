@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package at.kanadst.garantie.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import at.kanadst.garantie.data.Geraet
import at.kanadst.garantie.data.Speicher
import at.kanadst.garantie.logik.Status
import at.kanadst.garantie.logik.fristen
import at.kanadst.garantie.logik.garantieText
import at.kanadst.garantie.logik.text
import coil.compose.AsyncImage
import java.time.LocalDate

@Composable
fun DetailScreen(
    id: String,
    onZurueck: () -> Unit,
    onBearbeiten: (Geraet) -> Unit,
    onDefekt: () -> Unit,
    onFoto: (String) -> Unit,
) {
    val geraete by Speicher.geraete.collectAsState()
    val g = geraete.firstOrNull { it.id == id }
    if (g == null) {
        LaunchedEffect(Unit) { onZurueck() }
        return
    }
    var loeschen by remember { mutableStateOf(false) }
    val heute = LocalDate.now()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(g.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onZurueck) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") } },
                actions = { IconButton(onClick = { onBearbeiten(g) }) { Icon(Icons.Filled.Edit, "Bearbeiten") } },
            )
        },
    ) { innen ->
        Column(
            Modifier.fillMaxSize().padding(innen).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onDefekt,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) { Text("Gerät ist defekt – was tun?") }

            // Fristen
            Text("Fristen", style = MaterialTheme.typography.titleMedium)
            g.fristen().forEach { f ->
                val st = when {
                    f.ende.isBefore(heute) -> Status.ABGELAUFEN
                    !f.ende.isAfter(heute.plusDays(maxOf(f.vorlaufTage, 30L))) -> Status.BALD_AB
                    else -> Status.GESCHUETZT
                }
                val text = when (f.schluessel) {
                    "rueckgabe" -> if (g.online)
                        "Gesetzliches Rücktrittsrecht beim Online-Kauf: 14 Tage ab Erhalt der Ware, ohne Angabe von Gründen (bzw. länger, wenn der Händler mehr anbietet)."
                    else "Freiwilliges Rückgabe- oder Umtauschrecht des Händlers. Bedingungen beim Händler prüfen (z. B. Originalverpackung, Gutschein statt Geld)."
                    "vermutung" -> "Bis zu diesem Tag muss bei einem Mangel der Händler beweisen, dass der Fehler nicht schon beim Kauf da war."
                    "gewaehrleistung" -> if (g.betrieblich)
                        "Gesetzliche Gewährleistung beim Händler. Bei betrieblichen Käufen kann sie im Vertrag eingeschränkt sein – Mängel rasch melden."
                    else "Gesetzliche Gewährleistung beim Händler – gilt immer, auch ohne Garantie."
                    else -> "Freiwillige Garantie des Herstellers – Bedingungen laut Garantiekarte."
                }
                InfoKarte(
                    "${f.titel}: ${if (st == Status.ABGELAUFEN) "abgelaufen am" else "bis"} ${f.ende.text()}",
                    text,
                    statusFarbe(st),
                )
            }
            when (g.garantieMonate) {
                null -> InfoKarte(
                    "Herstellergarantie: unbekannt",
                    "Schau auf der Garantiekarte, in der Anleitung oder auf der Website von ${g.marke.ifBlank { "dem Hersteller" }} nach und trage die Dauer unter „Bearbeiten“ ein.",
                )
                0 -> InfoKarte("Herstellergarantie: keine", "Es gilt nur die gesetzliche Gewährleistung.")
                else -> Unit
            }

            // Fotos
            if (g.rechnungFotos.isNotEmpty()) {
                Text("Rechnung", style = MaterialTheme.typography.titleMedium)
                FotoVorschau(g.rechnungFotos, onFoto)
            }
            if (g.garantieFotos.isNotEmpty()) {
                Text("Garantiekarte", style = MaterialTheme.typography.titleMedium)
                FotoVorschau(g.garantieFotos, onFoto)
            }

            // Angaben
            Text("Angaben", style = MaterialTheme.typography.titleMedium)
            Angabe("Marke", g.marke)
            Angabe("Modell", g.modell)
            Angabe("Seriennummer", g.seriennummer)
            Angabe("Händler", g.haendler)
            Angabe("Kaufdatum", g.kaufdatum.text())
            Angabe("Preis", g.preis)
            Angabe("Gekauft als", if (g.betrieblich) "Betrieb" else "Privat")
            Angabe("Gekauft", if (g.online) "Online" else "Im Geschäft")
            Angabe("Rückgabe", g.rueckgabeTage?.takeIf { it > 0 }?.let { "$it Tage" } ?: "keine")
            Angabe("Kategorie", g.kategorie)
            Angabe("Garantie", g.garantieText())
            Angabe("Notizen", g.notizen)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                OutlinedButton(onClick = { onBearbeiten(g) }) { Text("Bearbeiten") }
                OutlinedButton(onClick = { loeschen = true }) { Text("Löschen") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (loeschen) {
        AlertDialog(
            onDismissRequest = { loeschen = false },
            title = { Text("Gerät löschen?") },
            text = { Text("„${g.name}“ und alle Fotos dazu werden endgültig von diesem Handy gelöscht. Das lässt sich nicht rückgängig machen (außer aus einem Backup).") },
            confirmButton = {
                TextButton(onClick = {
                    loeschen = false
                    Speicher.loesche(g)
                    onZurueck()
                }) { Text("Endgültig löschen") }
            },
            dismissButton = { TextButton(onClick = { loeschen = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun FotoVorschau(fotos: List<String>, onFoto: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        fotos.forEach { name ->
            AsyncImage(
                model = Speicher.foto(name),
                contentDescription = "Foto vergrößern",
                modifier = Modifier.size(110.dp).clip(RoundedCornerShape(8.dp)).clickable { onFoto(name) },
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun Angabe(titel: String, wert: String) {
    if (wert.isBlank()) return
    Row(Modifier.fillMaxWidth()) {
        Text(titel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(120.dp))
        Text(wert, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
