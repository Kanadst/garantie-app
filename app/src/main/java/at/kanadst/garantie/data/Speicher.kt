package at.kanadst.garantie.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import java.io.File
import java.util.UUID

/**
 * Speichert alle Geräte als JSON-Datei und die Fotos als Dateien –
 * ausschließlich im privaten Speicher der App am Handy.
 */
object Speicher {
    private lateinit var ordner: File
    private val _geraete = MutableStateFlow<List<Geraet>>(emptyList())
    val geraete: StateFlow<List<Geraet>> = _geraete

    @Synchronized
    fun init(context: Context) {
        if (::ordner.isInitialized) return
        ordner = context.applicationContext.filesDir
        fotoOrdner().mkdirs()
        _geraete.value = lade()
        raeumeFotosAuf()
    }

    fun fotoOrdner(): File = File(ordner, "fotos")
    fun foto(name: String): File = File(fotoOrdner(), name)
    fun neueFotoDatei(): File = File(fotoOrdner(), "${UUID.randomUUID()}.jpg")
    private fun datei(): File = File(ordner, "geraete.json")

    fun get(id: String): Geraet? = _geraete.value.firstOrNull { it.id == id }

    fun alsJson(): String {
        val arr = JSONArray()
        _geraete.value.forEach { arr.put(it.toJson()) }
        return arr.toString(2)
    }

    private fun lade(): List<Geraet> {
        val f = datei()
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONArray(f.readText())
            List(arr.length()) { Geraet.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            // Kaputte Datei nicht überschreiben, sondern zur Sicherheit aufheben
            f.renameTo(File(ordner, "geraete-defekt-${System.currentTimeMillis()}.json"))
            emptyList()
        }
    }

    @Synchronized
    private fun schreibe(liste: List<Geraet>) {
        val arr = JSONArray()
        liste.forEach { arr.put(it.toJson()) }
        val tmp = File(ordner, "geraete.json.tmp")
        tmp.writeText(arr.toString(2))
        if (!tmp.renameTo(datei())) {
            datei().delete()
            tmp.renameTo(datei())
        }
        _geraete.value = liste
    }

    @Synchronized
    fun speichere(g: Geraet) {
        val liste = _geraete.value.toMutableList()
        val i = liste.indexOfFirst { it.id == g.id }
        if (i >= 0) liste[i] = g else liste.add(g)
        schreibe(liste)
    }

    @Synchronized
    fun loesche(g: Geraet) {
        schreibe(_geraete.value.filter { it.id != g.id })
        g.alleFotos().forEach { foto(it).delete() }
    }

    @Synchronized
    fun markiereErinnert(id: String, schluessel: String) {
        val g = get(id) ?: return
        speichere(g.copy(erinnert = g.erinnert + schluessel))
    }

    /** Fügt Geräte aus einer Sicherung hinzu (vorhandene bleiben unverändert). Gibt die Anzahl neuer Geräte zurück. */
    @Synchronized
    fun importiere(neu: List<Geraet>): Int {
        val vorhanden = _geraete.value.map { it.id }.toSet()
        val hinzu = neu.filter { it.id !in vorhanden }
        if (hinzu.isNotEmpty()) schreibe(_geraete.value + hinzu)
        return hinzu.size
    }

    /** Löscht Fotos von abgebrochenen Erfassungen (älter als 1 Tag und keinem Gerät zugeordnet). */
    private fun raeumeFotosAuf() {
        val benutzt = _geraete.value.flatMap { it.alleFotos() }.toSet()
        val grenze = System.currentTimeMillis() - 24L * 3600 * 1000
        fotoOrdner().listFiles()?.forEach { f ->
            if (f.name !in benutzt && f.lastModified() < grenze) f.delete()
        }
    }
}
