# Neujahrs-Fit

> **Status: Vorabversion (`v0.9.0`)** – Die App ist aktiv in Entwicklung. Die Version **`1.0.0`** ist für das erste vollständig abgerundete Release reserviert.

Eine leichtgewichtige, werbefreie Android-App für gelenkschonendes Heimtraining und alltagstaugliches Kalorien- & Ernährungstracking. Entwickelt für den Alltag zu Hause (auch auf hartem Fliesenboden, komplett ohne Sprünge) und flexibel nutzbar – ganz ohne Geräte oder mit Widerstandsbändern, Kurzhanteln und Matte.

Die App läuft lokal und offline-first in einer nativen Kotlin-WebView mit Android Text-to-Speech, eigenen Benachrichtigungen und offenen JSON-Datenbanken (`workouts.json` und `foods.json`), die ohne Anmeldung und ohne Token geladen werden.

---

## Funktionen im Überblick

- **Persönliches Profil & automatische Anpassung:** Größe, Gewicht, Alter, Geschlecht, Ziel (*Abnehmen / Halten / Aufbauen*), Trainingsboden, Aktivitätslevel (*Niedrig / Mittel / Hoch*) und Geräte (*Ohne Geräte*, *Bänder*, *Hanteln*, *Matte*) steuern direkt die Übungsauswahl, Intervallzeiten, Technik-Hinweise und das berechnete Tages-Kalorienziel.
- **Kalorien- & Ernährungstagebuch (Tab *Essen*):**
  - Automatische Berechnung von Tageskalorien (Mifflin-St-Jeor-Formel), Makronährstoffen (*Eiweiß, Kohlenhydrate, Fett*) und Wasserziel – bei Bedarf jederzeit manuell anpassbar.
  - Mahlzeiten-Tagebuch (*Frühstück, Mittagessen, Abendessen, Snacks*) mit Datumswechsel und Wasser-Tracker (`+ 250 ml`).
  - **96 deutsche Basis-Lebensmittel offline** (`foods.json`) plus kostenlose **Online-Produktsuche über Open Food Facts** (ohne API-Key / Token) sowie eigene Lebensmittel & Schnell-Einträge.
- **84 Übungen & 16 Workouts (Tab *Training*):** Aufgeteilt in 27 dreistufige Steigerungs-Leitern. Jede Übung im Plan lässt sich mit einem Tippen leichter oder schwerer stellen; eigene Workouts können direkt im Baukasten erstellt werden.
- **Endlos-Wochenplan (Tab *Plan*):** Beginnt ab dem 1. Januar 2027 und läuft danach unbegrenzt wochenweise weiter – mit wechselnden Schwerpunkten statt festem Enddatum.
- **Intervall-Timer mit deutscher Sprachausgabe (Tab *Timer*):** Kreis-Timer mit automatischer Wahl der hochwertigsten installierten deutschen Google-Stimme, einstellbarem Tempo/Klangfarbe und dauerhaft aktiviertem Display während des Trainings.
- **Verlauf, Erinnerungen & Backup (Tab *Profil*):** Gewichtskurve, lokale Push-Erinnerungen (`AlarmManager`), Abzeichen sowie JSON-Export und -Import.
- **Interaktive Kurzeinführung:** Erklärt beim ersten Start (und jederzeit über `?` oben rechts) in fünf kurzen Schritten alle Tabs.

---

## Installation & APK bauen

### Weg 1: Automatisch über GitHub Actions (empfohlen)

Das Repository enthält den fertigen Workflow unter `.github/workflows/build-apk.yml`.

1. Repository forken oder klonen und bei Bedarf anpassen.
2. Änderungen auf den Branch `main` pushen (oder den Workflow unter **Actions -> Build Android APK -> Run workflow** manuell starten).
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

## Offene Datenbanken (ohne Token)

- **Trainings (`workouts.json`) & Basis-Lebensmittel (`foods.json`):** Liegen direkt in diesem öffentlichen Repository und werden von der App beim Start über `raw.githubusercontent.com` ohne Token oder Login synchronisiert und lokal zwischengespeichert.
- **Supermarkt-Produktsuche:** Nutzt die freie, offene API von [Open Food Facts](https://de.openfoodfacts.org/) (Open Database License, ODbL) ohne API-Schlüssel.
- **Eigene Forks:** Wer eine eigene Datenbank pflegen möchte, kann unter **Profil -> Offene Datenbanken & Backup** eigene Raw-URLs hinterlegen.

---

## Projektstruktur

```text
.
├── .github/workflows/build-apk.yml   # GitHub Actions CI für den APK-Build
├── workouts.json                     # Offene Trainingsdatenbank (84 Übungen, 16 Workouts)
├── foods.json                        # Offene Basis-Lebensmitteldatenbank (96 Einträge)
├── LICENSE                           # MIT-Lizenz
└── app/src/main/
    ├── AndroidManifest.xml           # Berechtigungen, Receiver & Hardware-Beschleunigung
    ├── assets/index.html             # Komplette App-Oberfläche (HTML/CSS/JS, offline-fähig)
    └── java/com/neujahrsfit/app/
        ├── MainActivity.kt           # WebView-Host, TTS-Stimmenwahl, Async-HTTP, Backup-Dialoge
        ├── ReminderScheduler.kt      # Planung der lokalen Trainings-Erinnerungen
        ├── ReminderReceiver.kt       # Auslösen der Push-Benachrichtigungen
        └── BootReceiver.kt           # Wiederherstellung der Erinnerungen nach Neustart
```

---

## Versionierung & Changelog

Dieses Projekt folgt [Semantic Versioning](https://semver.org/lang/de/):

- **`0.x.y`** – Vorabversionen während der aktiven Entwicklung (`x` = neue Funktionsblöcke/Meilensteine, `y` = Fehlerbehebungen und Feinschliff).
- **`1.0.0`** – Erstes stabiles, vollständiges Release.

### v0.9.0 (aktuell) – Material Design 3 (Material You) & spielerischer Feinschliff
- **Material Design 3 Oberfläche:** Authentic Android-Design mit tonalen Flächen, abgerundeter Pill-Navigation, M3-Segmented-Buttons, Filter-Chips, abgerundeten Dialogen und angepasster Status-/Navigationsleiste.
- **Material You Farbthemen:** Vier auswählbare Farbschemata (*Smaragd, Ozean, Bernstein, Lavendel*) direkt im Profil-Tab – inklusive automatischer Anpassung der Android-Systemleisten.
- **Dosierte Emojis & verspielte Akzente:** Übersichtlich eingesetzte Emojis für Mahlzeiten, Trainingstage, Workouts und Abzeichen sowie ausdrucksstärkere Coach-Figur – weiterhin ohne Blur-Effekte für flüssiges 60/120-Hz-Scrollen.

### v0.8.0 – Kalorienzähler, Ernährungstagebuch & offene Datenbank ohne Token
- **Neuer Tab *Essen*:** Tages-Kalorienziel (Mifflin-St-Jeor), Makronährstoff-Balken (Eiweiß, Kohlenhydrate, Fett), Wasser-Tracker und vier Mahlzeiten-Blöcke mit Datumswechsel.
- **Lebensmittel-Datenbank (`foods.json`) + Open Food Facts:** 96 deutsche Basis-Lebensmittel offline verfügbar, kostenlose Online-Suche nach Markenprodukten ohne API-Key sowie eigene Einträge und Portionsrechner.
- **Aufgeräumte 5-Tab-Navigation:** *Workouts* und *Übungskatalog* übersichtlich im Tab *Training* zusammengefasst.
- **Komplett tokenfrei:** Entfernung aller Token-Abfragen aus der App; `workouts.json` und `foods.json` laufen direkt über das öffentliche Repository.

### v0.7.0 – Performance, Übersichtlichkeit & Open-Source-Vorbereitung
- **Ruckelfreies Scrollen:** Entfernung kostspieliger CSS-`backdrop-filter`- und `background-attachment: fixed`-Ebenen, WebView-Hardware-Beschleunigung, nicht-blockierender Hintergrund-Sync, Lazy-Rendering für inaktive Tabs und verzögertes Speichern von Notizen.
- **Aufgeräumte Oberfläche & Kurzeinführung:** Ruhigeres Design mit eigenen SVG-Icons, einklappbaren Profil-Bereichen und 5-Schritte-Rundgang.
- **Dokumentation, Lizenz & SemVer:** Umstellung auf `0.x`-Vorabversionierung, vollständige `README.md`, `.gitignore` und MIT-Lizenz.

### v0.6.0 – Große Datenbank & Geräte-Auswahl
- Ausbau der Trainingsdatenbank auf **84 Übungen** und **16 Workouts** auf 27 Steigerungs-Leitern.
- Auswahl zwischen *Ohne Geräte* und *Mit Geräten* (jederzeit umschaltbar) mit automatischer Anpassung aller Pläne und Filter.

### v0.5.0 – Aktivitätslevel, dynamische Übungen, HD-Stimme & Endlos-Plan
- Abfrage des Alltags-Aktivitätslevels mit dynamischer Anpassung von Übungen, Sätzen und Pausen sowie *Leichter / Schwerer*-Tausch pro Übung.
- Automatische Auswahl der hochwertigsten installierten deutschen Google-Stimme inklusive Stimmen-, Tempo- und Tonhöhen-Auswahl.
- Endlos-Wochenplan ab dem 1. Januar 2027 und fortschrittsabhängige Empfehlungen.

### v0.4.0 – Kreis-Timer, Coach-Figur & Motivation
- Überarbeitete Oberfläche mit Kreis-Intervall-Timer, Coach-Figur, XP-/Level-Fortschritt, Abzeichen und eigenen In-App-Dialogen.

### v0.3.0 – Einrichtungsbildschirm & Personalisierung
- Persönlicher Startbildschirm (Geschlecht, Vorname, Größe, Gewicht, Trainingsboden) mit BMI-Berechnung und personalisierten Technik-Tipps.

### v0.2.0 – Online-Datenbank, Sprache, Builder & Erinnerungen
- Anbindung der Live-Datenbank über GitHub (`workouts.json`) mit Offline-Cache, Android TTS, Workout-Baukasten, Gewichtskurve, Backup-Export/-Import und Erinnerungen per `AlarmManager`.

### v0.1.0 – Erster Prototyp
- Offline-Android-App mit Neujahrs-Startplan, Baustein A & B, Basis-Intervall-Timer und lokalem Speicher.

---

## Lizenz

Dieses Projekt steht unter der **MIT-Lizenz** (siehe [LICENSE](LICENSE)). Der gesamte Quellcode, die selbst erstellten Icons und die Basis-Datenbanken (`workouts.json`, `foods.json`) dürfen frei verwendet, angepasst und geteilt werden. Externe Abhängigkeiten sind ausschließlich offizielle AndroidX-Bibliotheken (Apache-2.0-Lizenz); Online-Produktdaten stammen bei aktiver Suche von Open Food Facts (ODbL).
