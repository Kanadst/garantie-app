package at.kanadst.garantie.ui

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import at.kanadst.garantie.data.Speicher
import at.kanadst.garantie.logik.Status
import java.io.File

@Composable
fun GarantieTheme(content: @Composable () -> Unit) {
    val dunkel = isSystemInDarkTheme()
    val context = LocalContext.current
    val farben = when {
        Build.VERSION.SDK_INT >= 31 -> if (dunkel) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dunkel -> darkColorScheme(primary = Color(0xFF8FD19E))
        else -> lightColorScheme(primary = Color(0xFF2E6B3F))
    }
    MaterialTheme(colorScheme = farben, content = content)
}

@Composable
fun statusFarbe(status: Status): Color {
    val dunkel = isSystemInDarkTheme()
    return when (status) {
        Status.GESCHUETZT -> if (dunkel) Color(0xFF81C784) else Color(0xFF2E7D32)
        Status.BALD_AB -> if (dunkel) Color(0xFFFFB74D) else Color(0xFFE65100)
        Status.ABGELAUFEN -> MaterialTheme.colorScheme.outline
    }
}

@Composable
fun InfoKarte(titel: String, text: String, farbe: Color? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (farbe != null) CardDefaults.cardColors(containerColor = farbe.copy(alpha = 0.15f))
        else CardDefaults.cardColors(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(titel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = farbe ?: Color.Unspecified)
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** Öffnet die Kamera-App; das Foto landet direkt im privaten Fotoordner der App. */
@Composable
fun rememberKamera(onFoto: (File) -> Unit): () -> Unit {
    val context = LocalContext.current
    var ausstehend by rememberSaveable { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val name = ausstehend
        ausstehend = null
        if (name != null) {
            val f = Speicher.foto(name)
            if (ok && f.exists() && f.length() > 0) onFoto(f) else f.delete()
        }
    }
    return {
        val f = Speicher.neueFotoDatei()
        ausstehend = f.name
        try {
            launcher.launch(FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f))
        } catch (e: Exception) {
            ausstehend = null
            Toast.makeText(context, "Keine Kamera-App gefunden", Toast.LENGTH_LONG).show()
        }
    }
}

/** Wählt ein Bild aus der Galerie und kopiert es in den privaten Fotoordner der App. */
@Composable
fun rememberGalerie(onFoto: (File) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val f = Speicher.neueFotoDatei()
            try {
                context.contentResolver.openInputStream(uri)?.use { ein -> f.outputStream().use { aus -> ein.copyTo(aus) } }
                if (f.exists() && f.length() > 0) onFoto(f)
            } catch (e: Exception) {
                f.delete()
                Toast.makeText(context, "Bild konnte nicht geladen werden", Toast.LENGTH_LONG).show()
            }
        }
    }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}
