@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package at.kanadst.garantie.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import at.kanadst.garantie.data.Geraet
import at.kanadst.garantie.data.KATEGORIEN
import at.kanadst.garantie.data.Speicher
import at.kanadst.garantie.logik.text
import coil.compose.AsyncImage
import java.time.Instant
import java.time.ZoneOffset

private val GARANTIE_OPTIONEN = listOf<Pair<String, Int?>>(
    "Unbekannt" to null,
    "Keine" to 0,
    "1 Jahr" to 12,
    "2 Jahre" to 24,
    "3 Jahre" to 36,
    "5 Jahre" to 60,
)

private val RUECKGABE_OPTIONEN = listOf(
    "Keine" to 0,
    "14 Tage" to 14,
    "30 Tage" to 30,
)

@Composable
fun BearbeitenScreen(
    start: Geraet,
    neu: Boolean,
    vorschlaege: List<String>,
    hinweis: String?,
    onFertig: (gespeichertId: String?) -> Unit,
) {
    val context = LocalContext.current
    var g by remember { mutableStateOf(start) }
    var datumDialog by remember { mutableStateOf(false) }
    val standardMonate = GARANTIE_OPTIONEN.mapNotNull { it.second }
    var eigeneMonate by remember {
        mutableStateOf(start.garantieMonate?.takeIf { it !in standardMonate }?.toString() ?: "")
    }
    val standardTage = RUECKGABE_OPTIONEN.map { it.second }
    var eigeneTage by remember {
        mutableStateOf(start.rueckgabeTage?.takeIf { it !in standardTage }?.toString() ?: "")
    }

    val rechnungKamera = rememberKamera { f -> g = g.copy(rechnungFotos = g.rechnungFotos + f.name) }
    val rechnungGalerie = rememberGalerie { f -> g = g.copy(rechnungFotos = g.rechnungFotos + f.name) }
    val garantieKamera = rememberKamera { f -> g = g.copy(garantieFotos = g.garantieFotos + f.name) }
    val garantieGalerie = rememberGalerie { f -> g = g.copy(garantieFotos = g.garantieFotos + f.name) }

    fun abbrechen() {
        // Fotos, die nur in dieser Bearbeitung neu dazugekommen sind, wieder löschen
        val vorher = if (neu) emptySet() else start.alleFotos().toSet()
        g.alleFotos().filter { it !in vorher }.forEach { Speicher.foto(it).delete() }
        onFertig(null)
    }

    fun speichern() {
        if (g.name.isBlank()) {
            Toast.makeText(context, "Bitte gib einen Produktnamen ein.", Toast.LENGTH_LONG).show()
            return
        }
        val entfernt = start.alleFotos().toSet() - g.alleFotos().toSet()
        val fertig = g.copy(
            name = g.name.trim(), marke = g.marke.trim(), modell = g.modell.trim(),
            seriennummer = g.seriennummer.trim(), haendler = g.haendler.trim(), preis = g.preis.trim(),
        )
        Speicher.speichere(fertig)
        if (!neu) entfernt.forEach { Speicher.foto(it).delete() }
        onFertig(fertig.id)
    }

    androidx.activity.compose.BackHandler { abbrechen() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (neu) "Neues Gerät" else "Bearbeiten") },
                navigationIcon = { IconButton(onClick = { abbrechen() }) { Icon(Icons.Filled.Close, "Abbrechen") } },
                actions = { TextButton(onClick = { speichern() }) { Text("Speichern") } },
            )
        },
    ) { innen ->
        Column(
            Modifier.fillMaxSize().padding(innen).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (hinweis != null) InfoKarte("Hinweis", hinweis)

            // --- Rechnung ---
            Abschnitt("Rechnung")
            FotoReihe(g.rechnungFotos) { name -> g = g.copy(rechnungFotos = g.rechnungFotos - name) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = rechnungKamera) { Text(if (g.rechnungFotos.isEmpty()) "Foto aufnehmen" else "Weitere Seite") }
                OutlinedButton(onClick = rechnungGalerie) { Text("Aus Galerie") }
            }

            // --- Produkt ---
            Abschnitt("Produkt")
            Feld("Produkt (z. B. Waschmaschine)", g.name) { g = g.copy(name = it) }
            if (vorschlaege.isNotEmpty()) {
                Text("Erkannt auf der Rechnung – tippe auf das Produkt:", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    vorschlaege.forEach { z ->
                        SuggestionChip(
                            onClick = { g = g.copy(name = z) },
                            label = { Text(z, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }
            Feld("Marke / Hersteller", g.marke) { g = g.copy(marke = it) }
            Feld("Modell", g.modell) { g = g.copy(modell = it) }
            Feld("Seriennummer", g.seriennummer, gross = true) { g = g.copy(seriennummer = it) }

            // --- Kauf ---
            Abschnitt("Kauf")
            Feld("Händler", g.haendler) { g = g.copy(haendler = it) }
            OutlinedButton(onClick = { datumDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Kaufdatum: ${g.kaufdatum.text()}")
            }
            Feld("Preis", g.preis, tastatur = KeyboardType.Decimal) { g = g.copy(preis = it) }
            Text("Gekauft als", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !g.betrieblich, onClick = { g = g.copy(betrieblich = false) }, label = { Text("Privat") })
                FilterChip(selected = g.betrieblich, onClick = { g = g.copy(betrieblich = true) }, label = { Text("Betrieb") })
            }
            Text("Kategorie", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KATEGORIEN.forEach { k ->
                    FilterChip(selected = g.kategorie == k, onClick = { g = g.copy(kategorie = k) }, label = { Text(k) })
                }
            }

            // --- Rückgabe ---
            Abschnitt("Rückgabe / Umtausch")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !g.online,
                    onClick = { g = g.copy(online = false) },
                    label = { Text("Im Geschäft") },
                )
                FilterChip(
                    selected = g.online,
                    onClick = {
                        // Online: gesetzlich 14 Tage Rücktrittsrecht – gleich vorschlagen
                        val tage = if ((g.rueckgabeTage ?: 0) == 0) 14 else g.rueckgabeTage
                        eigeneTage = ""
                        g = g.copy(online = true, rueckgabeTage = tage)
                    },
                    label = { Text("Online") },
                )
            }
            Text(
                if (g.online)
                    "Online-Kauf: gesetzlich 14 Tage Rücktrittsrecht ab Erhalt der Ware, ohne Angabe von Gründen. " +
                        "Manche Händler geben freiwillig mehr. Tipp: Als Kaufdatum am besten das Lieferdatum eintragen."
                else
                    "Im Geschäft ist ein Umtausch freiwillig – nur wenn der Händler es anbietet (steht oft auf dem Kassenbon).",
                style = MaterialTheme.typography.bodySmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RUECKGABE_OPTIONEN.forEach { (titel, tage) ->
                    FilterChip(
                        selected = (g.rueckgabeTage ?: 0) == tage && eigeneTage.isBlank(),
                        onClick = { eigeneTage = ""; g = g.copy(rueckgabeTage = tage) },
                        label = { Text(titel) },
                    )
                }
            }
            OutlinedTextField(
                value = eigeneTage,
                onValueChange = { neuerWert ->
                    val ziffern = neuerWert.filter { it.isDigit() }.take(3)
                    eigeneTage = ziffern
                    val t = ziffern.toIntOrNull()
                    if (t != null && t > 0) g = g.copy(rueckgabeTage = t)
                },
                label = { Text("Andere Dauer in Tagen") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            // --- Garantie ---
            Abschnitt("Herstellergarantie")
            Text(
                "Die gesetzliche Gewährleistung (2 Jahre) rechnet die App automatisch. Die Herstellergarantie steht meist nicht " +
                    "auf der Rechnung, sondern auf der Garantiekarte, in der Anleitung oder auf der Website des Herstellers. " +
                    "Weißt du es nicht, lass „Unbekannt“ – du kannst es später nachtragen.",
                style = MaterialTheme.typography.bodySmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GARANTIE_OPTIONEN.forEach { (titel, monate) ->
                    FilterChip(
                        selected = g.garantieMonate == monate && eigeneMonate.isBlank(),
                        onClick = { eigeneMonate = ""; g = g.copy(garantieMonate = monate) },
                        label = { Text(titel) },
                    )
                }
            }
            OutlinedTextField(
                value = eigeneMonate,
                onValueChange = { neuerWert ->
                    val ziffern = neuerWert.filter { it.isDigit() }.take(3)
                    eigeneMonate = ziffern
                    val m = ziffern.toIntOrNull()
                    if (m != null && m > 0) g = g.copy(garantieMonate = m)
                },
                label = { Text("Andere Dauer in Monaten") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Garantiekarte / Garantiebedingungen", style = MaterialTheme.typography.labelLarge)
            FotoReihe(g.garantieFotos) { name -> g = g.copy(garantieFotos = g.garantieFotos - name) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = garantieKamera) { Text("Garantiekarte fotografieren") }
                OutlinedButton(onClick = garantieGalerie) { Text("Aus Galerie") }
            }

            // --- Notizen ---
            Abschnitt("Notizen")
            OutlinedTextField(
                value = g.notizen,
                onValueChange = { g = g.copy(notizen = it) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                placeholder = { Text("z. B. Standort, Kundennummer, Zubehör …") },
            )

            Button(onClick = { speichern() }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Speichern") }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (datumDialog) {
        val zustand = rememberDatePickerState(
            initialSelectedDateMillis = g.kaufdatum.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { datumDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    zustand.selectedDateMillis?.let {
                        g = g.copy(kaufdatum = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    datumDialog = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { datumDialog = false }) { Text("Abbrechen") } },
        ) {
            DatePicker(state = zustand)
        }
    }
}

@Composable
private fun Abschnitt(titel: String) {
    Text(titel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun Feld(
    label: String,
    wert: String,
    tastatur: KeyboardType = KeyboardType.Text,
    gross: Boolean = false,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = wert,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = tastatur,
            capitalization = if (gross) KeyboardCapitalization.Characters else KeyboardCapitalization.Sentences,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun FotoReihe(fotos: List<String>, onEntfernen: (String) -> Unit) {
    if (fotos.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        fotos.forEach { name ->
            Box {
                AsyncImage(
                    model = Speicher.foto(name),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop,
                )
                FilledTonalIconButton(
                    onClick = { onEntfernen(name) },
                    modifier = Modifier.align(Alignment.TopEnd).size(28.dp),
                ) { Icon(Icons.Filled.Close, "Foto entfernen", Modifier.size(16.dp)) }
            }
        }
    }
}
