# Neujahrs-Fit Android App

Native Android-App (Kotlin WebView) fuer das gelenkschonende Heimtraining auf Fliesenboden (angepasst auf 193 cm / 134 kg, Start ab 1. Januar 2027).

## Weg 1: APK ueber GitHub Actions bauen (empfohlen, ohne lokale SDK-Installation)
1. Neues Repository auf GitHub erstellen (kann privat sein).
2. Alle Dateien aus diesem Ordner hochladen/pushen.
3. Im GitHub-Repo auf **Actions** -> **Build Android APK** klicken.
4. Nach ca. 1–2 Minuten unter **Artifacts** die Datei `NeujahrsFit-APK` herunterladen, entpacken und `app-debug.apk` auf dem Android-Handy installieren.

## Weg 2: Lokal bauen (Windows oder Linux)
Voraussetzung: Java 17, Android SDK (API 34) und Gradle 8.7 (oder Android Studio).
```bash
gradle assembleDebug
```
Die fertige APK liegt danach unter:
`app/build/outputs/apk/debug/app-debug.apk`
