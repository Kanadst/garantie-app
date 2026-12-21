package at.kanadst.garantie.logik

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import kotlin.math.abs
import kotlin.math.max

/** Texterkennung mit Google ML Kit – läuft komplett offline am Handy. */
object Texterkennung {

    /** Liefert die Zeilen des Fotos von oben nach unten; was auf gleicher Höhe steht, wird zu einer Zeile zusammengefasst. */
    suspend fun zeilen(context: Context, uri: Uri): List<String> {
        val bild = InputImage.fromFilePath(context, uri)
        val erkenner = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val ergebnis = erkenner.process(bild).await()
            val linien = ergebnis.textBlocks.flatMap { it.lines }
                .filter { it.boundingBox != null }
                .sortedBy { it.boundingBox!!.centerY() }

            val reihen = mutableListOf<MutableList<Text.Line>>()
            for (linie in linien) {
                val box = linie.boundingBox!!
                val reihe = reihen.lastOrNull()
                val ref = reihe?.first()?.boundingBox
                if (reihe != null && ref != null &&
                    abs(box.centerY() - ref.centerY()) < max(ref.height(), box.height()) / 2
                ) {
                    reihe.add(linie)
                } else {
                    reihen.add(mutableListOf(linie))
                }
            }
            return reihen.map { r ->
                r.sortedBy { it.boundingBox!!.left }.joinToString("  ") { it.text }
            }
        } finally {
            erkenner.close()
        }
    }
}
