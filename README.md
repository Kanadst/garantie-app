# Garantien – meine Gerätegarantien im Griff

Private Android-App: Rechnung fotografieren, die App liest Händler, Datum und Betrag aus
und sagt dir jederzeit, ob ein Gerät noch Gewährleistung oder Garantie hat.

- **Rechnung fotografieren** – die Texterkennung läuft offline direkt am Handy
- **Gewährleistung und Garantie getrennt** – nach österreichischem Recht (2 Jahre Gewährleistung, 1-Jahres-Vermutungsfrist)
- **Privat oder Betrieb** – betriebliche Käufe werden extra gekennzeichnet
- **Rückgabefristen** – online gekauft (14 Tage Rücktrittsrecht) oder im Geschäft (freiwilliger Umtausch, z. B. 30 Tage)
- **Erinnerungen** 3 Tage vor Ende der Rückgabefrist, 1 Monat vor Ende von Gewährleistung und Garantie, dazu monatlich ans Backup
- **Defekt-Assistent** – sagt dir, an wen du dich wendest, und schreibt die Reklamation mit der Rechnung im Anhang
- **Backup** als ZIP-Datei zum Sichern und Wiederherstellen
- **Kein Konto, kein Server, keine Kosten** – alle Daten bleiben auf deinem Handy

## Installieren am Handy

1. Am Android-Handy diesen Link öffnen:
   **https://github.com/Kanadst/garantie-app/releases/latest/download/garantie-app.apk**
2. Die heruntergeladene Datei `garantie-app.apk` antippen.
3. Beim ersten Mal fragt Android, ob der Browser Apps installieren darf → **Einstellungen** → **Zulassen**, dann zurück und **Installieren**.
4. Falls Google Play Protect warnt („Unbekannte App“): **Weitere Details** → **Trotzdem installieren**.
   Die Warnung kommt nur, weil die App nicht aus dem Play Store stammt.

**Updates:** Einfach die neue Version über denselben Link herunterladen und installieren.
Die App wird aktualisiert, deine Daten bleiben erhalten.

**Wichtig:** Lade dir die APK-Datei zusätzlich auf den PC oder in Google Drive. Dann kannst du die App
jederzeit wieder installieren – auch auf einem neuen Handy.

## Backup

Einstellungen (Zahnrad) → **Backup speichern (ZIP)**. Die Datei am besten in Google Drive oder am PC ablegen.
Auf einem neuen Handy: App installieren → Einstellungen → **Backup wiederherstellen**.

## Wie die App gebaut wird

Bei jeder Änderung im Ordner `main` baut GitHub automatisch eine neue APK
(siehe Reiter **Actions**) und veröffentlicht sie unter **Releases**. Das ist für öffentliche
Repositories kostenlos. Du brauchst dafür kein Android Studio.

## Änderungen später machen

Der gesamte Code liegt hier offen. Jede KI (z. B. Claude, auch in der Gratis-Version) oder ein
Programmierer kann ihn ändern. Gib dazu die Datei [AGENTS.md](AGENTS.md) mit – dort steht, wie die App aufgebaut ist.

**Nicht löschen:** `app/garantie-app.jks` ist der Signaturschlüssel. Nur mit genau diesem Schlüssel
lassen sich Updates über die installierte App drüber installieren.

---
Keine Rechtsberatung. Die Fristen sind eine Orientierungshilfe nach österreichischem Recht.
Hilfe: Arbeiterkammer, VKI – bei betrieblichen Käufen Landwirtschaftskammer oder WKO.
