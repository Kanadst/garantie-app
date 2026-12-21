package at.kanadst.garantie

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import at.kanadst.garantie.data.Geraet
import at.kanadst.garantie.data.Speicher
import at.kanadst.garantie.logik.BelegParser
import at.kanadst.garantie.logik.ErinnerungsWorker
import at.kanadst.garantie.logik.Texterkennung
import at.kanadst.garantie.ui.BearbeitenScreen
import at.kanadst.garantie.ui.DefektScreen
import at.kanadst.garantie.ui.DetailScreen
import at.kanadst.garantie.ui.EinstellungenScreen
import at.kanadst.garantie.ui.FotoScreen
import at.kanadst.garantie.ui.GarantieTheme
import at.kanadst.garantie.ui.ListeScreen
import at.kanadst.garantie.ui.rememberGalerie
import at.kanadst.garantie.ui.rememberKamera
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

/** Die Bildschirme der App. */
sealed interface Ziel {
    data object Liste : Ziel
    data class Detail(val id: String) : Ziel
    data class Bearbeiten(
        val geraet: Geraet,
        val neu: Boolean,
        val vorschlaege: List<String> = emptyList(),
        val hinweis: String? = null,
    ) : Ziel
    data class Defekt(val id: String) : Ziel
    data object Einstellungen : Ziel
    data class Foto(val datei: String) : Ziel
}

class MainActivity : ComponentActivity() {
    private val geoeffnetesGeraet = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Speicher.init(this)
        ErinnerungsWorker.planen(this)
        geoeffnetesGeraet.value = intent?.getStringExtra("geraetId")
        enableEdgeToEdge()
        setContent { GarantieTheme { App(geoeffnetesGeraet) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra("geraetId")?.let { geoeffnetesGeraet.value = it }
    }
}

@Composable
fun App(geoeffnetesGeraet: MutableState<String?>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stapel = remember { mutableStateListOf<Ziel>(Ziel.Liste) }
    var erkennt by remember { mutableStateOf(false) }

    fun geh(z: Ziel) { stapel.add(z) }
    fun zurueck() { if (stapel.size > 1) stapel.removeAt(stapel.lastIndex) }

    // Aus einer Benachrichtigung heraus direkt das Gerät öffnen
    LaunchedEffect(geoeffnetesGeraet.value) {
        val id = geoeffnetesGeraet.value
        if (id != null && Speicher.get(id) != null) {
            stapel.clear()
            stapel.add(Ziel.Liste)
            stapel.add(Ziel.Detail(id))
        }
        geoeffnetesGeraet.value = null
    }

    // Erlaubnis für Benachrichtigungen (ab Android 13) und Fristen prüfen
    val erlaubnis = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        ErinnerungsWorker.pruefe(context.applicationContext)
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            erlaubnis.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ErinnerungsWorker.pruefe(context.applicationContext)
        }
    }

    // Neue Rechnung: Foto -> Texterkennung -> Formular
    fun verarbeite(foto: File) {
        erkennt = true
        scope.launch {
            val zeilen = try {
                Texterkennung.zeilen(context, Uri.fromFile(foto))
            } catch (e: Exception) {
                emptyList()
            }
            val daten = BelegParser.parse(zeilen)
            erkennt = false
            geh(
                Ziel.Bearbeiten(
                    geraet = Geraet(
                        haendler = daten.haendler ?: "",
                        kaufdatum = daten.datum ?: LocalDate.now(),
                        preis = daten.betrag ?: "",
                        garantieMonate = daten.garantieMonate,
                        rechnungFotos = listOf(foto.name),
                    ),
                    neu = true,
                    vorschlaege = daten.vorschlaege,
                    hinweis = when {
                        zeilen.isEmpty() -> "Auf dem Foto wurde kein Text erkannt. Bitte trage die Angaben selbst ein."
                        daten.datum == null -> "Bitte prüfe die erkannten Angaben – das Kaufdatum wurde nicht gefunden und auf heute gesetzt."
                        else -> "Bitte prüfe die erkannten Angaben, vor allem Kaufdatum und Händler."
                    },
                )
            )
        }
    }
    val kamera = rememberKamera { verarbeite(it) }
    val galerie = rememberGalerie { verarbeite(it) }

    BackHandler(enabled = stapel.size > 1) { zurueck() }

    val ziel = stapel.last()
    key(stapel.size, ziel) {
        when (ziel) {
            Ziel.Liste -> ListeScreen(
                erkennt = erkennt,
                onOeffnen = { geh(Ziel.Detail(it)) },
                onFotografieren = kamera,
                onGalerie = galerie,
                onManuell = { geh(Ziel.Bearbeiten(Geraet(), neu = true)) },
                onEinstellungen = { geh(Ziel.Einstellungen) },
            )
            is Ziel.Detail -> DetailScreen(
                id = ziel.id,
                onZurueck = { zurueck() },
                onBearbeiten = { geh(Ziel.Bearbeiten(it, neu = false)) },
                onDefekt = { geh(Ziel.Defekt(ziel.id)) },
                onFoto = { geh(Ziel.Foto(it)) },
            )
            is Ziel.Bearbeiten -> BearbeitenScreen(
                start = ziel.geraet,
                neu = ziel.neu,
                vorschlaege = ziel.vorschlaege,
                hinweis = ziel.hinweis,
                onFertig = { id ->
                    zurueck()
                    if (ziel.neu && id != null) geh(Ziel.Detail(id))
                },
            )
            is Ziel.Defekt -> DefektScreen(id = ziel.id, onZurueck = { zurueck() })
            Ziel.Einstellungen -> EinstellungenScreen(onZurueck = { zurueck() })
            is Ziel.Foto -> FotoScreen(datei = ziel.datei, onZurueck = { zurueck() })
        }
    }
}
