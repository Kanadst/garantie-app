# Hinweise für alle, die diese App ändern (Menschen und KI)

## Wichtigste Regeln

- Der Besitzer programmiert nicht selbst. Änderungen werden auf `main` gepusht, GitHub Actions
  (`.github/workflows/apk-bauen.yml`) baut die APK und veröffentlicht sie als Release.
  Nach jedem Push prüfen, dass der Build grün ist.
- **Signaturschlüssel `app/garantie-app.jks` niemals ändern oder löschen**, sonst lassen sich Updates
  nicht mehr installieren (Passwort steht in `app/build.gradle.kts`).
- Die App muss **dauerhaft kostenlos und offline** funktionieren: keine Server, keine Konten,
  keine kostenpflichtigen APIs, keine Cloud-KI. Daten bleiben nur am Handy.
- Datenformat (`geraete.json`) nur abwärtskompatibel erweitern (neue Felder mit Standardwert),
  sonst gehen bestehende Daten und Backups kaputt.
- Sprache der Oberfläche: Deutsch (Österreich).

## Aufbau

- Kotlin, Jetpack Compose (Material 3), minSdk 26, ohne Gradle-Wrapper (Gradle 8.11.1 im Workflow)
- `data/Geraet.kt` – Datenmodell + JSON
- `data/Speicher.kt` – speichert Liste als `filesDir/geraete.json`, Fotos in `filesDir/fotos/`
- `logik/Fristen.kt` – Gewährleistung (2 J.), Vermutungsfrist (1 J., nur privat), 3 Monate Nachfrist, Garantie, Rückgabefrist (`rueckgabeTage`, online = 14 Tage Rücktrittsrecht)
- `logik/Texterkennung.kt` – Google ML Kit Text Recognition (gebündeltes Modell, offline)
- `logik/BelegParser.kt` – liest Datum, Summe, Händler, Garantiedauer und Produktvorschläge aus dem Text
- `logik/Erinnerungen.kt` – täglicher WorkManager-Job, Benachrichtigung vor Fristende (`Frist.vorlaufTage`: 30, bei Rückgabe 3), Backup-Erinnerung
- `logik/Backup.kt` – ZIP-Export/-Import (`geraete.json` + `fotos/`)
- `logik/Reklamation.kt` – Reklamationstext + Teilen mit Rechnungsfotos
- `ui/` – Bildschirme; Navigation ist ein einfacher Stapel in `MainActivity.kt`
