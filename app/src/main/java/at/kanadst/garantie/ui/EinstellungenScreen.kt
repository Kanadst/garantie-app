@file:OptIn(ExperimentalMaterial3Api::class)

package at.kanadst.garantie.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import at.kanadst.garantie.logik.Backup
import at.kanadst.garantie.logik.einstellungen
import at.kanadst.garantie.logik.text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun EinstellungenScreen(onZurueck: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { einstellungen(context) }
    var letzterExport by remember { mutableLongStateOf(prefs.getLong("letzterExport", 0L)) }
    var arbeitet by remember { mutableStateOf(false) }

    val exportieren = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            arbeitet = true
            scope.launch {
                val ergebnis = withContext(Dispatchers.IO) { runCatching { Backup.exportiere(context, uri) } }
                arbeitet = false
                if (ergebnis.isSuccess) {
                    letzterExport = prefs.getLong("letzterExport", 0L)
                    Toast.makeText(context, "Backup gespeichert", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "Backup fehlgeschlagen: ${ergebnis.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val importieren = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            arbeitet = true
            scope.launch {
                val ergebnis = withContext(Dispatchers.IO) { runCatching { Backup.importiere(context, uri) } }
                arbeitet = false
                val text = ergebnis.fold(
                    onSuccess = { n -> if (n == 0) "Keine neuen Geräte in der Sicherung" else "$n Geräte wiederhergestellt" },
                    onFailure = { "Wiederherstellen fehlgeschlagen: ${it.message}" },
                )
                Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            }
        }
    }

    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen & Backup") },
                navigationIcon = { IconButton(onClick = onZurueck) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") } },
            )
        },
    ) { innen ->
        Column(
            Modifier.fillMaxSize().padding(innen).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Backup", style = MaterialTheme.typography.titleMedium)
            InfoKarte(
                "Deine Daten liegen nur auf diesem Handy",
                "Geht das Handy verloren, sind sie weg. Speichere deshalb regelmäßig ein Backup als ZIP-Datei – " +
                    "am besten in Google Drive, auf dem PC oder einem USB-Stick. Die App erinnert dich monatlich daran.\n\n" +
                    "Letztes Backup: " + if (letzterExport == 0L) "noch nie" else
                    Instant.ofEpochMilli(letzterExport).atZone(ZoneId.systemDefault()).toLocalDate().text(),
            )
            Button(
                onClick = { exportieren.launch("Garantien-Backup-${LocalDate.now()}.zip") },
                enabled = !arbeitet,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Backup speichern (ZIP)") }
            OutlinedButton(
                onClick = { importieren.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
                enabled = !arbeitet,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Backup wiederherstellen") }
            Text(
                "Beim Wiederherstellen werden nur Geräte ergänzt, die noch nicht in der App sind – nichts wird überschrieben.",
                style = MaterialTheme.typography.bodySmall,
            )

            Text("Gut zu wissen", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            InfoKarte(
                "Gewährleistung",
                "Gesetzlich vorgeschrieben, gilt automatisch 2 Jahre ab Kauf, gegenüber dem Händler. Im ersten Jahr wird vermutet, " +
                    "dass ein Mangel schon beim Kauf da war. Bei betrieblichen Käufen kann sie vertraglich eingeschränkt sein.",
            )
            InfoKarte(
                "Garantie",
                "Freiwillige Zusage, meist vom Hersteller. Dauer und Bedingungen stehen in der Garantieerklärung. " +
                    "Sie gilt zusätzlich zur Gewährleistung und schränkt diese nicht ein.",
            )
            InfoKarte(
                "Erinnerungen",
                "Die App erinnert dich 3 Tage bevor eine Rückgabefrist endet und 1 Monat bevor die 1-Jahres-Frist, " +
                    "die Gewährleistung oder die Garantie endet. " +
                    "Dafür müssen Benachrichtigungen für die App erlaubt sein.",
            )
            Text(
                "Version $version · Keine Rechtsberatung · Alle Daten bleiben auf diesem Gerät.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
