package at.kanadst.garantie.logik

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import at.kanadst.garantie.data.Geraet
import at.kanadst.garantie.data.Speicher

/** Erstellt eine fertige Reklamations-Nachricht mit angehängter Rechnung. */
object Reklamation {

    fun text(g: Geraet, anHersteller: Boolean, fehler: String): String = buildString {
        appendLine("Sehr geehrte Damen und Herren,")
        appendLine()
        val wo = if (anHersteller) (if (g.haendler.isNotBlank()) "bei ${g.haendler}" else "im Handel") else "bei Ihnen"
        appendLine("am ${g.kaufdatum.text()} habe ich $wo folgendes Gerät gekauft:")
        appendLine()
        appendLine(g.name)
        if (g.marke.isNotBlank()) appendLine("Marke: ${g.marke}")
        if (g.modell.isNotBlank()) appendLine("Modell: ${g.modell}")
        if (g.seriennummer.isNotBlank()) appendLine("Seriennummer: ${g.seriennummer}")
        if (g.preis.isNotBlank()) appendLine("Kaufpreis: ${g.preis}")
        appendLine()
        appendLine("Leider ist folgender Mangel aufgetreten:")
        appendLine(fehler.ifBlank { "[Bitte den Fehler beschreiben]" })
        appendLine()
        if (anHersteller) {
            appendLine("Ich mache hiermit Ansprüche aus Ihrer Herstellergarantie geltend und ersuche um Reparatur oder Austausch des Geräts.")
        } else {
            appendLine("Ich mache hiermit meine gesetzlichen Gewährleistungsansprüche geltend und ersuche Sie um Verbesserung (Reparatur) oder Austausch des Geräts.")
        }
        appendLine()
        appendLine("Eine Kopie der Rechnung liegt bei. Bitte teilen Sie mir mit, wie ich weiter vorgehen soll.")
        appendLine()
        appendLine("Mit freundlichen Grüßen")
    }

    fun senden(context: Context, g: Geraet, anHersteller: Boolean, fehler: String) {
        val betreff = (if (anHersteller) "Garantieanspruch" else "Reklamation (Gewährleistung)") + " – " + g.name
        val dateien = g.rechnungFotos + (if (anHersteller) g.garantieFotos else emptyList())
        val uris = ArrayList<Uri>(
            dateien.map { Speicher.foto(it) }.filter { it.exists() }.map {
                FileProvider.getUriForFile(context, context.packageName + ".fileprovider", it)
            }
        )
        val intent = Intent(if (uris.size > 1) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).apply {
            type = if (uris.isEmpty()) "text/plain" else "image/*"
            putExtra(Intent.EXTRA_SUBJECT, betreff)
            putExtra(Intent.EXTRA_TEXT, text(g, anHersteller, fehler))
            if (uris.size > 1) putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            else if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris[0])
            if (uris.isNotEmpty()) {
                val clip = ClipData.newRawUri("Rechnung", uris[0])
                uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                clipData = clip
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Reklamation senden mit …"))
    }
}
