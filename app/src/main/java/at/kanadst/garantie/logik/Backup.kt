package at.kanadst.garantie.logik

import android.content.Context
import android.net.Uri
import at.kanadst.garantie.data.Geraet
import at.kanadst.garantie.data.Speicher
import org.json.JSONArray
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Sicherung aller Daten und Fotos in eine ZIP-Datei – und Wiederherstellung daraus. */
object Backup {

    fun exportiere(context: Context, ziel: Uri) {
        val ausgabe = context.contentResolver.openOutputStream(ziel)
            ?: error("Datei konnte nicht geöffnet werden")
        ausgabe.use { os ->
            ZipOutputStream(BufferedOutputStream(os)).use { zip ->
                zip.putNextEntry(ZipEntry("geraete.json"))
                zip.write(Speicher.alsJson().toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                val benutzt = Speicher.geraete.value.flatMap { it.alleFotos() }.toSet()
                for (name in benutzt) {
                    val f = Speicher.foto(name)
                    if (!f.exists()) continue
                    zip.putNextEntry(ZipEntry("fotos/$name"))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
        einstellungen(context).edit().putLong("letzterExport", System.currentTimeMillis()).apply()
    }

    /** Gibt die Anzahl der wiederhergestellten Geräte zurück. */
    fun importiere(context: Context, quelle: Uri): Int {
        var json: String? = null
        val eingabe = context.contentResolver.openInputStream(quelle)
            ?: error("Datei konnte nicht geöffnet werden")
        eingabe.use { ins ->
            ZipInputStream(BufferedInputStream(ins)).use { zip ->
                var eintrag = zip.nextEntry
                while (eintrag != null) {
                    val name = eintrag.name
                    if (name == "geraete.json") {
                        json = zip.readBytes().toString(Charsets.UTF_8)
                    } else if (name.startsWith("fotos/")) {
                        val datei = name.removePrefix("fotos/")
                        val sicher = datei.isNotEmpty() && !datei.contains('/') && !datei.contains('\\') && !datei.contains("..")
                        if (sicher) {
                            val ziel = Speicher.foto(datei)
                            if (!ziel.exists()) ziel.outputStream().use { zip.copyTo(it) }
                        }
                    }
                    zip.closeEntry()
                    eintrag = zip.nextEntry
                }
            }
        }
        val text = json ?: error("Das ist keine Sicherung dieser App")
        val arr = JSONArray(text)
        val liste = List(arr.length()) { Geraet.fromJson(arr.getJSONObject(it)) }
        return Speicher.importiere(liste)
    }
}
