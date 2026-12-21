package at.kanadst.garantie.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import at.kanadst.garantie.data.Speicher
import coil.compose.AsyncImage
import coil.request.ImageRequest

/** Foto im Vollbild – mit zwei Fingern zoomen und verschieben. */
@Composable
fun FotoScreen(datei: String, onZurueck: () -> Unit) {
    val context = LocalContext.current
    var zoom by remember { mutableFloatStateOf(1f) }
    var verschiebung by remember { mutableStateOf(Offset.Zero) }
    val zustand = rememberTransformableState { z, pan, _ ->
        zoom = (zoom * z).coerceIn(1f, 6f)
        verschiebung = if (zoom == 1f) Offset.Zero else verschiebung + pan
    }
    Box(Modifier.fillMaxSize().background(Color.Black).transformable(zustand)) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(Speicher.foto(datei)).size(3000).build(),
            contentDescription = "Rechnung",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer(
                scaleX = zoom, scaleY = zoom,
                translationX = verschiebung.x, translationY = verschiebung.y,
            ),
        )
        IconButton(onClick = onZurueck, modifier = Modifier.statusBarsPadding().padding(8.dp)) {
            Icon(Icons.Filled.Close, "Schließen", tint = Color.White)
        }
    }
}
