# Neujahrs-Fit v2.0 (Android App + Online-Trainingsdatenbank)

Native Android-App (Kotlin WebView + Text-to-Speech + AlarmManager + GitHub Online-DB) für gelenkschonendes Heimtraining auf Fliesenboden (193 cm / 134 kg).

## Online-Trainingsdatenbank (`workouts.json`)
Die Datei `workouts.json` im Hauptverzeichnis dieses Repositories dient gleichzeitig als Live-Datenbank für die App.
- Wenn du in `workouts.json` neue Workouts oder Übungen hinzufügst und pushst, lädt die App sie automatisch herunter (und speichert sie für Offline-Training im Cache).
- Falls dein Repository auf **Private** steht, kannst du in der App unter **Mehr -> Online-Datenbank (GitHub)** deinen GitHub Token eintragen (oder das Repo auf **Public** stellen).
