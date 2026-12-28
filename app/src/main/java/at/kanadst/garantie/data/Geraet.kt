package at.kanadst.garantie.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

val KATEGORIEN = listOf(
    "Haushalt & Küche",
    "Elektronik & Handy",
    "Werkzeug & Garten",
    "Landwirtschaft & Stall",
    "Sonstiges",
)

/**
 * Ein gekauftes Gerät mit Rechnung.
 *
 * garantieMonate: null = unbekannt, 0 = keine Herstellergarantie, >0 = Dauer in Monaten.
 * Fotos werden nur als Dateiname gespeichert (liegen im Ordner "fotos" der App).
 */
data class Geraet(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val marke: String = "",
    val modell: String = "",
    val seriennummer: String = "",
    val haendler: String = "",
    val kaufdatum: LocalDate = LocalDate.now(),
    val preis: String = "",
    val kategorie: String = KATEGORIEN.last(),
    val betrieblich: Boolean = false,
    val garantieMonate: Int? = null,
    /** Online gekauft (gesetzliches Rücktrittsrecht 14 Tage) oder im Geschäft. */
    val online: Boolean = false,
    /** Rückgabe-/Umtauschfrist in Tagen; null oder 0 = keine. */
    val rueckgabeTage: Int? = null,
    val rechnungFotos: List<String> = emptyList(),
    val garantieFotos: List<String> = emptyList(),
    val notizen: String = "",
    val erinnert: Set<String> = emptySet(),
) {
    fun alleFotos(): List<String> = rechnungFotos + garantieFotos

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("marke", marke)
        put("modell", modell)
        put("seriennummer", seriennummer)
        put("haendler", haendler)
        put("kaufdatum", kaufdatum.toString())
        put("preis", preis)
        put("kategorie", kategorie)
        put("betrieblich", betrieblich)
        if (garantieMonate != null) put("garantieMonate", garantieMonate)
        put("online", online)
        if (rueckgabeTage != null) put("rueckgabeTage", rueckgabeTage)
        put("rechnungFotos", JSONArray(rechnungFotos))
        put("garantieFotos", JSONArray(garantieFotos))
        put("notizen", notizen)
        put("erinnert", JSONArray(erinnert.toList()))
    }

    companion object {
        fun fromJson(o: JSONObject): Geraet = Geraet(
            id = o.getString("id"),
            name = o.optString("name"),
            marke = o.optString("marke"),
            modell = o.optString("modell"),
            seriennummer = o.optString("seriennummer"),
            haendler = o.optString("haendler"),
            kaufdatum = LocalDate.parse(o.getString("kaufdatum")),
            preis = o.optString("preis"),
            kategorie = o.optString("kategorie", KATEGORIEN.last()),
            betrieblich = o.optBoolean("betrieblich", false),
            garantieMonate = if (o.has("garantieMonate")) o.getInt("garantieMonate") else null,
            online = o.optBoolean("online", false),
            rueckgabeTage = if (o.has("rueckgabeTage")) o.getInt("rueckgabeTage") else null,
            rechnungFotos = o.optJSONArray("rechnungFotos").texte(),
            garantieFotos = o.optJSONArray("garantieFotos").texte(),
            notizen = o.optString("notizen"),
            erinnert = o.optJSONArray("erinnert").texte().toSet(),
        )
    }
}

private fun JSONArray?.texte(): List<String> =
    if (this == null) emptyList() else List(length()) { getString(it) }
