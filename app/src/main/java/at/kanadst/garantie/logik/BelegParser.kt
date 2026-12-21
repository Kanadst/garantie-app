package at.kanadst.garantie.logik

import java.time.LocalDate
import java.util.Locale

data class BelegDaten(
    val haendler: String?,
    val datum: LocalDate?,
    val betrag: String?,
    val garantieMonate: Int?,
    /** Zeilen, die ein Produktname sein könnten – der Nutzer tippt die richtige an. */
    val vorschlaege: List<String>,
)

/** Liest aus dem erkannten Text einer Rechnung Händler, Datum, Betrag und evtl. Garantiedauer. */
object BelegParser {
    private val datumRegex = Regex("""(?<!\d)(\d{1,2})[./-](\d{1,2})[./-](\d{4}|\d{2})(?!\d)""")
    private val isoRegex = Regex("""(?<!\d)(\d{4})-(\d{2})-(\d{2})(?!\d)""")
    private val betragRegex = Regex("""(?<![\d.,])(\d{1,3}(?:\.\d{3})+|\d+)[,.](\d{2})(?!\d)""")
    private val garantieRegex = Regex(
        """(\d{1,2})\s*(JAHRE?|J\.|MONATE?)\s*(?:HERSTELLER)?-?GARANTIE|GARANTIE\s*[:\-]?\s*(\d{1,2})\s*(JAHRE?|J\.|MONATE?)""",
        RegexOption.IGNORE_CASE,
    )
    private val summenWorte = listOf(
        "SUMME", "GESAMT", "TOTAL", "ZU ZAHLEN", "ZAHLBETRAG", "RECHNUNGSBETRAG", "ENDBETRAG",
    )
    private val rauschRegex = Regex(
        "\\b(" + listOf(
            "SUMME", "GESAMT", "TOTAL", "ZWISCHENSUMME", "MWST", "UST", "UMSATZSTEUER", "NETTO", "BRUTTO",
            "BAR", "BARZAHLUNG", "KARTE", "KARTENZAHLUNG", "BANKOMAT", "EC", "VISA", "MASTERCARD", "MAESTRO",
            "RÜCKGELD", "RUECKGELD", "GEGEBEN", "DANKE", "UID", "ATU", "TEL", "TELEFON", "FAX", "KASSE",
            "KASSIER", "BON", "BELEG", "DATUM", "UHRZEIT", "STEUER", "FILIALE", "IBAN", "BIC", "RECHNUNG",
            "RECHNUNGSNUMMER", "KUNDENNUMMER", "ZAHLUNG", "BETRAG", "EUR", "WIEDERSEHEN", "ÖFFNUNGSZEITEN",
        ).joinToString("|") + ")\\b",
        RegexOption.IGNORE_CASE,
    )

    fun parse(zeilen: List<String>, heute: LocalDate = LocalDate.now()): BelegDaten {
        val sauber = zeilen.map { it.trim() }.filter { it.isNotEmpty() }

        val datum = sauber.asSequence()
            .flatMap { findeDaten(it) }
            .firstOrNull { !it.isAfter(heute) && it.year >= 2000 }

        val haendler = sauber.firstOrNull { z ->
            z.count { it.isLetter() } >= 3 && datumRegex.find(z) == null && betragRegex.find(z) == null
        }

        val vorschlaege = sauber
            .filter { z ->
                z.count { it.isLetter() } >= 4 &&
                    !rauschRegex.containsMatchIn(z) &&
                    !z.contains("www", true) && !z.contains("http", true) && !z.contains('@') &&
                    datumRegex.find(z) == null
            }
            .map { z ->
                betragRegex.replace(z, "")
                    .replace(Regex("""\s+[A-D]\s*$"""), "") // Steuerklasse am Zeilenende (z. B. "A")
                    .trim().trim('€', '*', ' ').trim()
            }
            .filter { it.count { c -> c.isLetter() } >= 4 && it != haendler }
            .distinct()
            .take(15)

        return BelegDaten(
            haendler = haendler,
            datum = datum,
            betrag = findeBetrag(sauber),
            garantieMonate = sauber.firstNotNullOfOrNull { findeGarantie(it) },
            vorschlaege = vorschlaege,
        )
    }

    private fun findeDaten(z: String): Sequence<LocalDate> = sequence {
        for (m in datumRegex.findAll(z)) {
            val (tag, monat, jahrText) = m.destructured
            val jahr = if (jahrText.length == 2) 2000 + jahrText.toInt() else jahrText.toInt()
            val d = runCatching { LocalDate.of(jahr, monat.toInt(), tag.toInt()) }.getOrNull()
            if (d != null) yield(d)
        }
        for (m in isoRegex.findAll(z)) {
            val (jahr, monat, tag) = m.destructured
            val d = runCatching { LocalDate.of(jahr.toInt(), monat.toInt(), tag.toInt()) }.getOrNull()
            if (d != null) yield(d)
        }
    }

    private fun betraege(z: String): List<Double> =
        betragRegex.findAll(z).mapNotNull { m ->
            (m.groupValues[1].replace(".", "") + "." + m.groupValues[2]).toDoubleOrNull()
        }.toList()

    private fun findeBetrag(zeilen: List<String>): String? {
        for (i in zeilen.indices) {
            if (summenWorte.none { zeilen[i].contains(it, ignoreCase = true) }) continue
            if (zeilen[i].contains("ZWISCHENSUMME", ignoreCase = true)) continue
            val werte = betraege(zeilen[i]) + (zeilen.getOrNull(i + 1)?.let { betraege(it) } ?: emptyList())
            val max = werte.maxOrNull()
            if (max != null) return formatiere(max)
        }
        val ohneRauschen = zeilen.filterNot {
            it.contains("GEGEBEN", true) || it.contains("RÜCKGELD", true) || it.contains("MWST", true) || it.contains("UST", true)
        }
        return ohneRauschen.flatMap { betraege(it) }.maxOrNull()?.let { formatiere(it) }
    }

    private fun findeGarantie(z: String): Int? {
        val m = garantieRegex.find(z) ?: return null
        val zahl = m.groupValues[1].ifEmpty { m.groupValues[3] }.toIntOrNull() ?: return null
        val einheit = m.groupValues[2].ifEmpty { m.groupValues[4] }.uppercase()
        if (zahl <= 0) return null
        return if (einheit.startsWith("M")) zahl else zahl * 12
    }

    private fun formatiere(d: Double): String = String.format(Locale.GERMANY, "%.2f €", d)
}
