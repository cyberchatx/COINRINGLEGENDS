# CoinRing Legends – APK-Download-Seite (GitHub Pages)

Diese Seite wird automatisch über GitHub Actions (`.github/workflows/build-apk.yml`) bei jedem Push auf `main` oder `master` aktualisiert.

## Einrichtung auf GitHub (einmalig)

1. Push dieses Projekt in dein GitHub-Repository.
2. Öffne auf GitHub **Settings → Actions → General → Workflow permissions** und aktiviere **Read and write permissions**.
3. Öffne **Settings → Pages** und wähle bei **Build and deployment → Source** die Option **GitHub Actions**.
4. Öffne **Actions → Build & Publish CoinRing Legends APK → Run workflow** (oder pushe eine Änderung).
5. Danach findest du:
   - deine Download-Website unter `https://<DEIN-NAME>.github.io/<DEIN-REPO>/`
   - die immer aktuelle APK unter `https://github.com/<DEIN-NAME>/<DEIN-REPO>/releases/latest/download/coinring-legends.apk`
   - zusätzlich jedes APK direkt unter dem jeweiligen Workflow-Run als Artifact (`coinring-legends-apk`).

## Wichtig bei Fehlern

Falls der Build im Tab **Actions** fehlschlägt, öffne den roten Schritt und kopiere die genaue Fehlermeldung hierher – damit kann man ihn sofort zielgenau beheben.

Das Weihnachts-Logo (1.–25. Dezember) und das Standard-Logo (26. Dez.–30. Nov.) wechseln automatisch sowohl in der Android-App als auch auf dieser Download-Website.
