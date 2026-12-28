package at.kanadst.garantie.logik

import at.kanadst.garantie.data.Geraet
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/*
 * Fristen nach österreichischem Recht (Stand: Gewährleistungsrecht seit 1.1.2022):
 * - Gewährleistung: 2 Jahre ab Übergabe (gesetzlich, beim Händler)
 * - Vermutungsfrist: 1 Jahr – zeigt sich der Mangel in dieser Zeit, wird vermutet,
 *   dass er schon bei der Übergabe vorhanden war (gilt für Verbraucher)
 * - Nach Ablauf der 2 Jahre kann ein in dieser Zeit aufgetretener Mangel
 *   noch 3 Monate lang geltend gemacht werden
 * - Herstellergarantie: freiwillig, Dauer laut Garantieerklärung
 * Keine Rechtsberatung – nur eine Orientierungshilfe.
 */

private val FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

fun LocalDate.text(): String = format(FORMAT)

fun Geraet.gewaehrleistungEnde(): LocalDate = kaufdatum.plusYears(2)

fun Geraet.vermutungEnde(): LocalDate? = if (betrieblich) null else kaufdatum.plusYears(1)

fun Geraet.geltendmachenBis(): LocalDate = gewaehrleistungEnde().plusMonths(3)

fun Geraet.garantieEnde(): LocalDate? =
    garantieMonate?.takeIf { it > 0 }?.let { kaufdatum.plusMonths(it.toLong()) }

fun Geraet.geschuetztBis(): LocalDate {
    val gw = gewaehrleistungEnde()
    val ga = garantieEnde()
    return if (ga != null && ga.isAfter(gw)) ga else gw
}

enum class Status { GESCHUETZT, BALD_AB, ABGELAUFEN }

fun Geraet.status(heute: LocalDate = LocalDate.now()): Status {
    val ende = geschuetztBis()
    return when {
        ende.isBefore(heute) -> Status.ABGELAUFEN
        !ende.isAfter(heute.plusDays(30)) -> Status.BALD_AB
        else -> Status.GESCHUETZT
    }
}

fun Geraet.garantieText(): String = when (val m = garantieMonate) {
    null -> "unbekannt"
    0 -> "keine"
    else -> "bis ${garantieEnde()!!.text()} (${dauerText(m)})"
}

fun dauerText(monate: Int): String = when {
    monate % 12 == 0 && monate == 12 -> "1 Jahr"
    monate % 12 == 0 -> "${monate / 12} Jahre"
    monate == 1 -> "1 Monat"
    else -> "$monate Monate"
}

/** Rückgabe-/Umtauschfrist (beim Online-Kauf: Rücktrittsrecht ab Erhalt der Ware). */
fun Geraet.rueckgabeEnde(): LocalDate? =
    rueckgabeTage?.takeIf { it > 0 }?.let { kaufdatum.plusDays(it.toLong()) }

fun Geraet.rueckgabeLaeuft(heute: LocalDate = LocalDate.now()): Boolean =
    rueckgabeEnde()?.let { !heute.isAfter(it) } ?: false

/** vorlaufTage: so viele Tage vor Fristende kommt die Erinnerung. */
data class Frist(
    val schluessel: String,
    val titel: String,
    val ende: LocalDate,
    val hinweis: String,
    val vorlaufTage: Long = 30,
)

fun Geraet.fristen(): List<Frist> = buildList {
    rueckgabeEnde()?.let {
        add(
            Frist(
                "rueckgabe", if (online) "Rücktrittsrecht" else "Rückgabe / Umtausch", it,
                "Passt alles mit dem Gerät? Sonst jetzt noch zurückgeben.",
                vorlaufTage = 3,
            )
        )
    }
    vermutungEnde()?.let {
        add(
            Frist(
                "vermutung", "1-Jahres-Frist", it,
                "Bis dahin muss bei einem Mangel der Händler beweisen, dass er nicht schon beim Kauf da war. Jetzt das Gerät prüfen!",
            )
        )
    }
    add(
        Frist(
            "gewaehrleistung", "Gewährleistung", gewaehrleistungEnde(),
            if (betrieblich) "Betrieblicher Kauf: Fristen laut Kaufvertrag prüfen. Mängel jetzt melden."
            else "Gerät jetzt auf Mängel prüfen und diese beim Händler melden.",
        )
    )
    garantieEnde()?.let {
        add(Frist("garantie", "Herstellergarantie", it, "Gerät jetzt prüfen und Mängel beim Hersteller melden."))
    }
}
