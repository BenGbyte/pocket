# Pocket

Haushaltsbuch mit Tierchen, für Android und den Browser. Alle Daten bleiben auf dem Gerät.

- **Browser und iPhone:** https://bengbyte.github.io/pocket/
- **Android:** `Pocket.apk` unter [Releases](../../releases/latest) herunterladen und installieren

## Entwicklung

`index.html` ist die ganze App, `beta.html` die aktuelle Beta. In `sprachen/` liegen die Sprachpakete, die man in den Einstellungen herunterladen kann. Bei jedem Hochladen auf `main` stellt [App bauen](.github/workflows/build.yml) die passende APK unter Releases bereit. Dafür braucht das Repository das Secret `POCKET_KEYSTORE` (den App-Schlüssel).

Wie die App gebaut, ausgeliefert und aktualisiert wird, steht im [Wissenspaket](wissen/README.md), die aktuellen Nummern in [STAND.md](wissen/STAND.md).
