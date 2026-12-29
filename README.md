# Neujahrs-Fit

> **Status: Vorabversion (`v0.7.0`)** – Die App ist aktiv in Entwicklung. Die Version **`1.0.0`** ist für das erste vollständig abgerundete Release reserviert.

Eine leichtgewichtige, werbefreie Android-App für gelenkschonendes Heimtraining. Entwickelt für den Alltag zu Hause (auch auf hartem Fliesenboden, komplett ohne Sprünge) und flexibel nutzbar – wahlweise ganz ohne Zubehör oder mit Widerstandsbändern, Kurzhanteln und Fitnessmatte.

Die App läuft lokal und offline-first in einer nativen Kotlin-WebView mit Android Text-to-Speech, eigenen Benachrichtigungen und einer erweiterbaren JSON-Datenbank (`workouts.json`), die direkt über dieses Repository aktualisiert werden kann.

---

## Funktionen im Überblick

- **Persönliches Profil & automatische Anpassung:** Größe, Gewicht, Geschlecht, Trainingsboden, Aktivitätslevel (*Niedrig / Mittel / Hoch*) und vorhandene Geräte (*Ohne Geräte*, *Bänder*, *Hanteln*, *Matte*) steuern direkt die Übungsauswahl, Intervallzeiten und Technik-Hinweise. Alle Angaben lassen sich jederzeit ändern.
- **84 Übungen & 16 Workouts:** Aufgeteilt in 27 dreistufige Steigerungs-Leitern. Jede Übung im Plan kann bei Bedarf mit einem Tippen gegen eine leichtere oder schwerere Variante getauscht werden.
- **Endlos-Wochenplan:** Beginnt ab dem 1. Januar 2027 und läuft danach unbegrenzt wochenweise weiter – mit wechselnden Schwerpunkten statt festem Enddatum.
- **Intervall-Timer mit deutscher Sprachausgabe:** Kreis-Timer mit automatischer Wahl der hochwertigsten installierten deutschen Google-Stimme, einstellbarem Tempo/Klangfarbe und dauerhaft aktiviertem Display während der Einheit.
- **Eigene Workouts & Online-Datenbank:** Eigene Einheiten lassen sich direkt in der App zusammenstellen oder über `workouts.json` pflegen. Nach einem `git push` zieht die App neue Inhalte ohne erneute APK-Installation.
- **Fortschritt, Gewicht & Backup:** Verlaufskurve für das Gewicht, einfache Rückmeldung pro Trainingstag (*Locker / Passend / Hart*) für sinnvolle Steigerungsvorschläge, lokale Push-Erinnerungen (`AlarmManager`) sowie JSON-Export und -Import.
- **Interaktive Kurzeinführung:** Erklärt beim ersten Start (und jederzeit über das `?`-Symbol oben rechts) in fünf kurzen Schritten alle Bereiche der App.

---

## Installation & APK bauen

### Weg 1: Automatisch über GitHub Actions (empfohlen)

Das Repository enthält bereits den fertigen Workflow unter `.github/workflows/build-apk.yml`.

1. Repository forken oder klonen und bei Bedarf anpassen.
2. Änderungen auf den Branch `main` pushen (oder den Workflow unter **Actions -> Build Android APK -> Run workflow** manuell anstoßen).
3. Nach dem erfolgreichen Durchlauf unten im Run das Artifact **`NeujahrsFit-APK`** herunterladen und entpacken.
4. Die enthaltene **`app-debug.apk`** auf das Android-Smartphone übertragen (oder per `adb install -r app-debug.apk` installieren).

### Weg 2: Lokal bauen (Linux / Windows / macOS)

Voraussetzungen: **JDK 17**, **Android SDK (API 34)** und **Gradle 8.7** (oder Android Studio).

```bash
git clone https://github.com/Vndkbopp77/neujahrs-fit.git
cd neujahrs-fit
gradle assembleDebug
```

Die fertige APK liegt anschließend unter `app/build/outputs/apk/debug/app-debug.apk`.

---

## Online-Trainingsdatenbank (`workouts.json`) anpassen

Beim Öffnen (oder über **Synchronisieren** im Tab *Workouts*) lädt die App standardmäßig die Datei `workouts.json` aus diesem Repository über `raw.githubusercontent.com` und speichert sie im lokalen Cache.

- **Öffentliches Repository:** Funktioniert direkt ohne Token.
- **Privates Repository:** Unter **Profil -> Online-Datenbank & Backup** kann ein GitHub Personal Access Token (mit `repo`-Recht) hinterlegt werden. Der Token bleibt ausschließlich lokal im Gerätespeicher und wird niemals ins Repository geschrieben.
- **Eigene URL:** Falls du einen Fork nutzt, trage unter **Profil -> Online-Datenbank & Backup** einfach die Raw-URL deiner eigenen `workouts.json` ein.

---

## Projektstruktur

```text
.
├── .github/workflows/build-apk.yml   # GitHub Actions CI für den APK-Build
├── workouts.json                     # Live-Trainingsdatenbank (84 Übungen, 16 Workouts)
├── LICENSE                           # MIT-Lizenz
└── app/src/main/
    ├── AndroidManifest.xml           # Berechtigungen, Receiver & Hardware-Beschleunigung
    ├── assets/index.html             # Komplette App-Oberfläche (HTML/CSS/JS, offline-fähig)
    └── java/com/neujahrsfit/app/
        ├── MainActivity.kt           # WebView-Host, TTS-Stimmenwahl, Async-Sync, Backup-Dialoge
        ├── ReminderScheduler.kt      # Planung der lokalen Trainings-Erinnerungen
        ├── ReminderReceiver.kt       # Auslösen der Push-Benachrichtigungen
        └── BootReceiver.kt           # Wiederherstellung der Erinnerungen nach Neustart
```

---

## Versionierung & Changelog

Dieses Projekt folgt [Semantic Versioning](https://semver.org/lang/de/):

- **`0.x.y`** – Vorabversionen während der aktiven Entwicklung (`x` = neue Funktionsblöcke/Meilensteine, `y` = Fehlerbehebungen und Feinschliff).
- **`1.0.0`** – Erstes stabiles, vollständiges Release.

### v0.7.0 (aktuell) – Performance, Übersichtlichkeit & Open-Source-Vorbereitung
- **Ruckelfreies Scrollen:** Entfernung kostspieliger CSS-`backdrop-filter`- und `background-attachment: fixed`-Ebenen, Aktivierung der WebView-Hardware-Beschleunigung, nicht-blockierender Hintergrund-Sync in Kotlin, Lazy-Rendering für inaktive Tabs und verzögertes Speichern von Notizen.
- **Aufgeräumte Oberfläche:** Ruhigeres Design mit eigenen SVG-Icons, klarem Fokus auf die nächste Einheit und einklappbaren Einstellungsbereichen im Profil-Tab.
- **Interaktive Kurzeinführung:** 5-Schritte-Rundgang durch alle Bereiche der App (jederzeit über `?` wiederholbar).
- **Dokumentation, Lizenz & SemVer:** Umstellung auf `0.x`-Vorabversionierung, vollständige `README.md`, `.gitignore` und MIT-Lizenz.

### v0.6.0 – Große Datenbank & Geräte-Auswahl
- Ausbau der Trainingsdatenbank auf **84 Übungen** (42 ohne Geräte, 15 Widerstandsbänder, 15 Kurzhanteln, 12 Fitnessmatte) und **16 Workouts** auf 27 Steigerungs-Leitern.
- Auswahl im Einrichtungsbildschirm zwischen *Ohne Geräte* und *Mit Geräten* (jederzeit nachträglich umschaltbar) mit automatischer Anpassung aller Pläne und Filter.

### v0.5.0 – Aktivitätslevel, dynamische Übungen, HD-Stimme & Endlos-Plan
- Abfrage des Alltags-Aktivitätslevels (*Niedrig / Mittel / Hoch*) mit dynamischer Anpassung von Übungen, Sätzen und Pausenzeiten sowie *Leichter / Schwerer*-Tausch pro Übung.
- Automatische Auswahl der hochwertigsten installierten deutschen Google-Stimme inklusive Stimmen-, Tempo- und Tonhöhen-Auswahl.
- Endlos-Wochenplan ab dem 1. Januar 2027 statt festem Ende nach Woche 2.
- Fortschrittsabhängige Empfehlungen anhand von erledigten Einheiten und Trainings-Feedback.

### v0.4.0 – Kreis-Timer, Coach-Figur & Motivation
- Überarbeitete Oberfläche mit Kreis-Intervall-Timer, Coach-Figur, XP-/Level-Fortschritt, Abzeichen und eigenen In-App-Dialogen statt Browser-Popups.

### v0.3.0 – Einrichtungsbildschirm & Personalisierung
- Persönlicher Startbildschirm (Geschlecht, Vorname, Größe, Gewicht, Trainingsboden) mit BMI-Berechnung, personalisierten Technik-Tipps und namentlicher Sprachansage.

### v0.2.0 – Online-Datenbank, Sprache, Builder & Erinnerungen
- Anbindung der Live-Datenbank über GitHub (`workouts.json`) mit Offline-Cache.
- Native Android Text-to-Speech-Brücke, eigener Workout-Baukasten, Gewichtsverlauf als SVG-Diagramm, JSON-Backup-Export/-Import und Trainings-Erinnerungen per `AlarmManager`.

### v0.1.0 – Erster Prototyp
- Offline-Android-App mit festem Neujahrs-Startplan (1. bis 17. Januar 2027), Baustein A (Rücken & Kraft), Baustein B (Fliesen-Ausdauer), einfachem Intervall-Timer und lokalem Speicher.

---

## Lizenz

Dieses Projekt steht unter der **MIT-Lizenz** (siehe [LICENSE](LICENSE)). Der gesamte Quellcode, die selbst erstellten Icons und die Trainingsdatenbank stammen aus diesem Projekt und dürfen frei verwendet, angepasst und geteilt werden. Als externe Abhängigkeiten werden ausschließlich offizielle AndroidX-Bibliotheken (Apache-2.0-Lizenz) genutzt.
