@file:OptIn(ExperimentalMaterial3Api::class)

package at.kanadst.garantie.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import at.kanadst.garantie.data.Speicher
import at.kanadst.garantie.logik.Reklamation
import at.kanadst.garantie.logik.Status
import at.kanadst.garantie.logik.garantieEnde
import at.kanadst.garantie.logik.geltendmachenBis
import at.kanadst.garantie.logik.gewaehrleistungEnde
import at.kanadst.garantie.logik.rueckgabeEnde
import at.kanadst.garantie.logik.rueckgabeLaeuft
import at.kanadst.garantie.logik.text
import at.kanadst.garantie.logik.vermutungEnde
import java.time.LocalDate

/** Defekt-Assistent: sagt, an wen man sich wendet, und erstellt die Reklamation. */
@Composable
fun DefektScreen(id: String, onZurueck: () -> Unit) {
    val context = LocalContext.current
    val geraete by Speicher.geraete.collectAsState()
    val g = geraete.firstOrNull { it.id == id }
    if (g == null) {
        LaunchedEffect(Unit) { onZurueck() }
        return
    }
    var fehler by rememberSaveable { mutableStateOf("") }
    val heute = LocalDate.now()
    val gwEnde = g.gewaehrleistungEnde()
    val vermutung = g.vermutungEnde()
    val garantieEnde = g.garantieEnde()
    val haendler = g.haendler.ifBlank { "dem Händler" }
    val hersteller = g.marke.ifBlank { "dem Hersteller" }

    val gewaehrleistungMoeglich = !heute.isAfter(g.geltendmachenBis())
    val garantieMoeglich = garantieEnde != null && !heute.isAfter(garantieEnde)

    fun senden(anHersteller: Boolean) {
        try {
            Reklamation.senden(context, g, anHersteller, fehler)
        } catch (e: Exception) {
            Toast.makeText(context, "Keine App zum Senden gefunden", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gerät defekt") },
                navigationIcon = { IconButton(onClick = onZurueck) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") } },
            )
        },
    ) { innen ->
        Column(
            Modifier.fillMaxSize().padding(innen).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(g.name, style = MaterialTheme.typography.headlineSmall)
            Text("Gekauft am ${g.kaufdatum.text()}${if (g.haendler.isNotBlank()) " bei ${g.haendler}" else ""}")

            val rueckgabe = g.rueckgabeEnde()
            if (rueckgabe != null && g.rueckgabeLaeuft(heute)) {
                InfoKarte(
                    "Zuerst: Rückgabe noch bis ${rueckgabe.text()} möglich",
                    if (g.online) "Du kannst ohne Angabe von Gründen vom Kauf zurücktreten und bekommst dein Geld zurück – oft der einfachste Weg. " +
                        "Den Rücktritt rechtzeitig (vor Fristende) beim Händler erklären."
                    else "Frag bei $haendler nach Rückgabe oder Umtausch – oft der schnellste Weg. Die Bedingungen legt der Händler fest.",
                    statusFarbe(Status.GESCHUETZT),
                )
            }

            // 1. Gewährleistung
            Text("1. Gewährleistung beim Händler", style = MaterialTheme.typography.titleMedium)
            when {
                g.betrieblich -> InfoKarte(
                    if (heute.isAfter(gwEnde)) "Wahrscheinlich abgelaufen" else "Betrieblicher Kauf – rasch handeln",
                    "Bei Käufen für den Betrieb kann die Gewährleistung im Kaufvertrag eingeschränkt oder verkürzt sein, " +
                        "und Mängel müssen oft sofort gemeldet werden. Melde den Mangel umgehend schriftlich bei $haendler " +
                        "und prüfe Kaufvertrag bzw. AGB. Rechnerisch 2 Jahre ab Kauf: bis ${gwEnde.text()}.",
                    statusFarbe(if (heute.isAfter(gwEnde)) Status.ABGELAUFEN else Status.BALD_AB),
                )
                vermutung != null && !heute.isAfter(vermutung) -> InfoKarte(
                    "Starke Position – wende dich an $haendler",
                    "Der Kauf ist weniger als ein Jahr her (bis ${vermutung.text()}). Es wird vermutet, dass der Mangel schon beim Kauf " +
                        "vorhanden war – der Händler müsste das Gegenteil beweisen. Du kannst Reparatur oder Austausch verlangen.",
                    statusFarbe(Status.GESCHUETZT),
                )
                !heute.isAfter(gwEnde) -> InfoKarte(
                    "Gewährleistung läuft noch bis ${gwEnde.text()}",
                    "Wende dich an $haendler und verlange Reparatur oder Austausch. Achtung: Seit ${vermutung?.text() ?: "Ablauf des ersten Jahres"} " +
                        "musst im Streitfall du beweisen, dass der Mangel schon beim Kauf angelegt war (z. B. kein Bedienfehler).",
                    statusFarbe(Status.BALD_AB),
                )
                gewaehrleistungMoeglich -> InfoKarte(
                    "Frist am ${gwEnde.text()} abgelaufen – evtl. noch möglich",
                    "Ist der Mangel noch vor dem ${gwEnde.text()} aufgetreten, kannst du ihn bis ${g.geltendmachenBis().text()} " +
                        "noch beim Händler geltend machen. Rasch handeln!",
                    statusFarbe(Status.BALD_AB),
                )
                else -> InfoKarte(
                    "Gewährleistung abgelaufen",
                    "Die gesetzliche Gewährleistung endete am ${gwEnde.text()}.",
                    statusFarbe(Status.ABGELAUFEN),
                )
            }

            // 2. Garantie
            Text("2. Herstellergarantie", style = MaterialTheme.typography.titleMedium)
            when {
                g.garantieMonate == null -> InfoKarte(
                    "Garantie unbekannt – bitte prüfen",
                    "Schau auf der Garantiekarte, in der Bedienungsanleitung oder auf der Website von $hersteller nach, ob es eine Garantie gibt. " +
                        (if (g.seriennummer.isNotBlank()) "Seriennummer: ${g.seriennummer}. " else "") +
                        "Viele Hersteller verlangen eine Registrierung – die Bedingungen stehen in der Garantieerklärung.",
                )
                g.garantieMonate == 0 -> InfoKarte("Keine Herstellergarantie", "Für dieses Gerät ist keine Garantie eingetragen.")
                garantieMoeglich -> InfoKarte(
                    "Garantie läuft bis ${garantieEnde!!.text()}",
                    "Du kannst dich auch direkt an $hersteller wenden. Gewährleistung und Garantie bestehen nebeneinander – " +
                        "du darfst wählen. Garantiebedingungen beachten.",
                    statusFarbe(Status.GESCHUETZT),
                )
                else -> InfoKarte(
                    "Garantie abgelaufen am ${garantieEnde!!.text()}",
                    "Frag trotzdem beim Hersteller nach – manche zeigen sich kulant.",
                    statusFarbe(Status.ABGELAUFEN),
                )
            }

            // 3. Tipps
            Text("3. Wichtig", style = MaterialTheme.typography.titleMedium)
            InfoKarte(
                "Bevor du etwas unternimmst",
                "• Gerät nicht selbst öffnen oder fremd reparieren lassen – das kann Ansprüche gefährden.\n" +
                    "• Fehler mit Fotos oder Video festhalten.\n" +
                    "• Den Mangel schriftlich melden (z. B. per Mail) und Antworten aufheben.\n" +
                    "• Die Originalrechnung bzw. das Foto davon gut aufbewahren.",
            )

            // 4. Reklamation
            Text("4. Reklamation schreiben", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = fehler,
                onValueChange = { fehler = it },
                label = { Text("Was ist kaputt?") },
                placeholder = { Text("z. B. Seit 3. März schaltet das Gerät nicht mehr ein") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Es öffnet sich deine Mail-App (oder eine andere App) mit fertigem Text und der Rechnung im Anhang. " +
                    "Du musst nur noch die Adresse eintragen und senden.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (gewaehrleistungMoeglich || g.betrieblich) {
                Button(onClick = { senden(false) }, modifier = Modifier.fillMaxWidth()) { Text("Reklamation an $haendler") }
            }
            if (garantieMoeglich || g.garantieMonate == null) {
                OutlinedButton(onClick = { senden(true) }, modifier = Modifier.fillMaxWidth()) { Text("Garantieanfrage an $hersteller") }
            }
            if (!gewaehrleistungMoeglich && !g.betrieblich && !garantieMoeglich && g.garantieMonate != null) {
                OutlinedButton(onClick = { senden(false) }, modifier = Modifier.fillMaxWidth()) { Text("Trotzdem beim Händler anfragen") }
            }

            Text(
                "Keine Rechtsberatung – nur eine Orientierungshilfe nach österreichischem Recht. " +
                    "Hilfe bekommst du bei der Arbeiterkammer (AK) oder beim VKI, bei betrieblichen Käufen bei der Landwirtschaftskammer oder WKO.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
