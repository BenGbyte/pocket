<!-- erklaertext-geprueft-fuer-appv: 67 -->
# Wissenspaket: Apps bauen und über GitHub ausliefern

Für jeden Claude, der hier oder an einer ähnlichen App arbeitet. Vorbild für alles ist **Pocket**, die App in diesem Repository. „Der Besitzer“ ist der Auftraggeber, dem das Repository gehört.

- **Aktuelle Nummern:** [STAND.md](STAND.md), entsteht automatisch aus dem Code und gilt im Zweifel vor diesem Text.
- **Neue App:** Abschnitte 1 bis 6, dann die Startliste in 8.
- **Änderung an Pocket:** zusätzlich Abschnitt 7. Für Einzelheiten zu den Funktionen gibt es eine ausführlichere Übergabe, die nicht öffentlich ist. Frag den Besitzer danach.
- **Nach jeder Änderung** dieses Paket mitpflegen, siehe Abschnitt 10.

## 1. Arbeitsweise

- Deutsch, du, kurz, handytauglich, ohne Fachsprache. Ergebnis zuerst, dann was der Besitzer tun muss, dann was ungetestet ist.
- Bei Sammelnachrichten **jeden Punkt** abarbeiten und am Ende gegen die Nachricht abhaken.
- Bei freier Hand selbst entscheiden, nicht nachfragen. Auf rein theoretische Fragen nur antworten und nichts ändern.
- Der Besitzer sagt, ob es eine **Beta** oder eine **Vollversion** wird und wie sie heißt. Ohne Auftrag nichts veröffentlichen.
- Claude lädt selbst auf GitHub hoch, wenn es Zugriff hat. Sonst fertige Dateien liefern und genau sagen, wohin sie gehören.
- Gestaltung: schlicht, einheitlich, mittig, „Liquid Glass“, flüssige Animationen ohne harte Schnitte. Nichts darf abgeschnitten sein. Wenige Meldungen, Erklärungen hinter einen „i“-Knopf. Eigene Kalender und Auswahlräder statt Systemdialogen.
- Es gibt Nutzer mit älteren Versionen. Jedes Update muss mit deren Daten klarkommen.
- Häufigster Fehler: Querformat, Dunkelmodus oder Glas bei neuen Funktionen vergessen.

## 2. Bauprinzip: eine Datei, drei Wege aufs Gerät

Die ganze App steckt in **einer `index.html`** (HTML, CSS und JS, ohne Framework und ohne Server). Daten bleiben nur auf dem Gerät.

| Weg | Wie | Updates |
|---|---|---|
| Browser | GitHub Pages | beim Neuladen |
| Web-App (iPhone, Android) | „Zum Home-Bildschirm“, mit Manifest und Service Worker | wie Browser, läuft auch offline |
| Android-APK | Capacitor 7 verpackt dieselbe `index.html`, gebaut von GitHub Actions | App holt neue `index.html` selbst; neue APK nur bei Änderungen am Android-Teil |

- **Für das iPhone nur die Web-App.** Eine eigene iPhone-App (IPA) ist nicht gewünscht.
- **Alles Nötige muss in der `index.html` stecken**, auch Bilder und Schriften. In die APK und in das Selbst-Update kommt nur diese eine Datei. Nachladbares (bei Pocket die Sprachpakete) holt die APK über die volle Internetadresse.
- Browser, Web-App und APK haben **getrennte Speicher**. Deshalb gehören Export und Import von Anfang an dazu.

## 3. GitHub einrichten

**Dateien im Repository**

| Datei | Zweck |
|---|---|
| `index.html` | die App (Vollversion) |
| `beta.html`, `beta.webmanifest` | nur für Betas |
| `sw.js`, `manifest.webmanifest`, `icon-*.png`, `apple-touch-icon.png` | Web-App |
| `package.json`, `capacitor.config.json`, `build-android.sh` | Android-Bau |
| `.github/workflows/build.yml` | baut bei jedem Push auf `main` |
| `.nojekyll` | Pages liefert die Dateien unverändert aus |

**Einmalig, macht der Besitzer**
1. Öffentliches Repository anlegen. Bei kostenlosen GitHub-Konten braucht Pages ein öffentliches. Der Name wird Teil der Adresse, also gleich den endgültigen nehmen.
2. Settings → Pages → Branch `main` → Save. Adresse: `https://bengbyte.github.io/<repo>/`
3. Settings → Secrets and variables → Actions → Signaturschlüssel als Base64-Text ablegen.
4. Claude Zugriff geben (Claude GitHub App für dieses Repository). Ein normaler Chat ohne GitHub-Zugriff kann nicht selbst hochladen.

**Hochladen ohne Claude-Zugriff, am Handy:** `github.com/BenGbyte/<repo>/upload/main` ersetzt gleichnamige Dateien. Den Workflow besser über `github.com/BenGbyte/<repo>/new/main?filename=.github/workflows/build.yml` anlegen. Liegt er im falschen Ordner, entsteht keine APK (ist schon passiert).

**Push auf `main` = sofort live.** Pages aktualisiert sich, und installierte Apps holen es sich von selbst. Also vorher prüfen.

**Ablauf des Workflows** ([`build.yml`](../.github/workflows/build.yml), letzter Lauf rund 80 Sekunden): Node 22 und Java 21 → `build-android.sh` → Signatur gegen den hinterlegten Fingerabdruck prüfen → APK in das Release `latest` legen. Der Download-Link bleibt immer gleich: `https://github.com/BenGbyte/<repo>/releases/download/latest/<App>.apk`. Die alte APK bleibt, bis die neue fertig ist. Bei „429“ vom Paketserver versucht er es bis zu dreimal.

## 4. Android-APK

`build-android.sh` erzeugt das Android-Projekt **bei jedem Lauf neu** (`npx cap add android`) und schreibt eigenen Java- und XML-Code hinein. Im Repository liegt kein `android/`-Ordner. Capacitor 7 bringt Android 6 als Minimum (minSdk 23) und targetSdk 35 mit.

**Was nie geändert werden darf, sobald jemand die App installiert hat**
- **Paketkennung** (`appId`). Sonst ist es für Android eine andere App, und die Daten sind nicht mehr da.
- **Signaturschlüssel.** Ohne denselben Schlüssel verweigert Android jedes Update. Der Besitzer braucht eine Sicherungskopie außerhalb von GitHub, weil sich ein Secret nicht wieder auslesen lässt.
- **`versionCode` steigt immer.** Pocket nimmt Laufnummer × 10, Beta + 5. In einem neuen Repository beginnt die Laufnummer bei 1, beim Umzug also einen Aufschlag einrechnen (Pocket: + 200).
- **Speicherschlüssel** (`localStorage`) und Bedeutung vorhandener Felder. Neue Felder nur ergänzen und beim Laden absichern.
- **Klassen- und Alias-Namen** von Widgets und App-Symbolen. Sonst verschwinden sie vom Startbildschirm.

**Neuer Schlüssel für eine neue App:** mit `keytool -genkeypair -keystore app.keystore -alias app -keyalg RSA -keysize 2048 -validity 10000` erzeugen, `base64 -w0 app.keystore` als Secret eintragen. Nie ins Repository, nie in Logs. Pockets Schlüssel nicht mitbenutzen. Auch das Schlüssel-Passwort als eigenes Secret ablegen. Den SHA-256-Fingerabdruck des Zertifikats im Workflow bei `ZERT` eintragen; er darf öffentlich sein.

**Selbst installierbare APK-Updates brauchen:** Berechtigung `REQUEST_INSTALL_PACKAGES`, einen eigenen FileProvider (`ApkProvider.java`, im Manifest als `${applicationId}.geldapk` angemeldet, mit `<cache-path name="upd" path="upd/"/>`) und einmal die Erlaubnis „Apps installieren“.

**Widgets:** nur FrameLayout, LinearLayout, TextView und ImageView verwenden, sonst „kann nicht hinzugefügt werden“. Animationen gehen dort nicht. Raster und Maße unterscheiden sich je Hersteller, manche Raster sind in die Länge gezogen (z. B. Fairphone).

## 5. Update-Funktion

**Kennungen**

| Wo | Bedeutung | Erhöhen |
|---|---|---|
| `APPV` in `index.html` | interne Nummer, entscheidet über „neuer“ | bei **jeder** Auslieferung + 1, Beta und Vollversion zählen gemeinsam |
| `VN` | sichtbare Version | wenn der Besitzer es sagt |
| `BETA` | 0 = Vollversion, 1, 2 … = Beta | je Beta |
| `NATV` in `index.html` = `NAT` in `LiveUpdatePlugin` | Stand des Android-Teils | **nur** bei Änderungen an Java, Manifest oder Plugins |
| `C` in `sw.js` | Name des Offline-Speichers | bei jeder Auslieferung |

Schreibweise genau beibehalten (`const APPV=…,NATV=…,`). App und Workflow lesen die Zahl per Textsuche aus der Datei.

**Ablauf in der App** ([`update-logik.js`](auszuege/update-logik.js))
1. Gesucht wird 2,5 s nach dem Start, beim Zurückkehren nach mehr als 30 Minuten und über den Knopf „Suchen“.
2. Die APK fragt Pages und `raw.githubusercontent.com` gleichzeitig und nimmt die höhere `APPV`. So bremst eine langsame Quelle nicht.
3. **Nur die Seite ist neu:** Das Plugin `LiveUpdate` speichert die neue `index.html` und startet sie, ohne neue APK. Mit „Auto-Update“ passiert das beim Verlassen der App, im Web beim Zurückkommen, aber nie bei offenem Fenster oder angefangener Eingabe.
4. **`NATV` ist höher als der installierte Android-Teil:** Die App lädt die APK, prüft Paketname und `versionCode` und öffnet den Installationsdialog. Ist die APK noch nicht fertig gebaut, sagt sie das.
5. **Sicherheitsnetz:** Meldet sich die neue Seite nach dem Start nicht mit `ok()`, nimmt die App beim nächsten Start wieder die eingebaute Fassung. `ok()` erst aufrufen, wenn das Skript wirklich durchgelaufen ist.

**Service Worker** ([`sw.js`](../sw.js)): zuerst Netz, nach 3 Sekunden ohne Antwort der Speicher. `clean()` nicht entfernen, sonst zeigt Safari offline eine weiße Seite. In der APK wird er nicht registriert. Liegen mehrere Apps unter `bengbyte.github.io`, teilen sie sich den Speicher: Cache-Namen und `localStorage`-Schlüssel brauchen je App einen eigenen Vorsatz.

**Beta:** dieselbe App als `beta.html` mit `BETA=1` und höherer `APPV`. **`index.html` bleibt dabei unverändert.** Normale Nutzer bekommen sie nicht angeboten. Der Workflow baut dann zusätzlich das Release `beta`. Die nächste Vollversion bekommt wieder eine höhere `APPV` und löst die Beta ab.

## 6. Anpassung an Geräte

**Grundgerüst**
- Viewport mit `viewport-fit=cover`. Sichere Ränder als Variablen: `--sat: max(env(safe-area-inset-top,0px), var(--safe-area-inset-top,0px))`, ebenso unten, links und rechts. Alle festen Leisten rechnen damit.
- `html, body` fest auf 100 %, nur ein innerer Bereich scrollt (`overscroll-behavior: contain`). Das verhindert Gummiband und springende Leisten.
- Größen mit `clamp()`, Raster mit `minmax(0,1fr)`, damit lange Beträge und Wörter nichts sprengen.
- Hell und dunkel über CSS-Variablen und `prefers-color-scheme`, dazu `prefers-reduced-motion`.
- **Querformat** ist eine eigene Anordnung ab `(orientation:landscape) and (min-width:560px)`: Leiste links, zwei Spalten.

**Prüfgrößen:** 359×802, 390×844, 320×568, 802×359, 844×390, jeweils hell, dunkel und mit Glas.

**Android**
- Vollbild bis in die Aussparung, Systemleisten ausgeblendet ([`MainActivity.java`](auszuege/MainActivity.java)).
- Im Vollbild verkleinert Android die Seite bei offener Tastatur nicht immer. Deshalb meldet `MainActivity` die Tastaturhöhe an `window.__kb(px)`; im Web dient `visualViewport` dazu.
- Zurück-Geste über das App-Plugin (`backButton`): Fenster zu → Startseite → App minimieren.
- Bei 3-Tasten-Leiste braucht die untere Leiste mehr Abstand. Pocket hat dafür eine einstellbare Höhe.

**iPhone**
- Safari hat kein Installationsfenster, also eine Anleitung zeigen: Teilen → Zum Home-Bildschirm. Unter Android liefert `beforeinstallprompt` ein echtes.
- Name und Symbol werden beim Hinzufügen festgehalten. `apple-touch-icon` muss vorher im `<head>` stehen, spätere Änderungen verlangen eine Neuinstallation.
- Manche iOS-Versionen zählen den unteren Rand doppelt oder geben der Web-App weniger Höhe. Pocket misst nach und gleicht aus, statt `100vh` zu vertrauen.
- Pocket hat dort weder Widget noch geplante Mitteilungen. Fehlendes ausblenden, nicht ausgrauen.

**Testen:** Playwright mit Chromium prüft Größen, Dunkelmodus und Update-Wege. Safari und echte Geräte ersetzt das nicht. Immer ehrlich sagen, was nur im Browser geprüft ist.

## 7. So läuft Pocket gerade

| | |
|---|---|
| Hauptrepository | `github.com/BenGbyte/pocket`, öffentlich, Branch `main` |
| Web-App | https://bengbyte.github.io/pocket/ |
| APK | https://github.com/BenGbyte/pocket/releases/download/latest/Pocket.apk |
| Stand und nächste Nummer | siehe [STAND.md](STAND.md), neue Versionen erst auf Auftrag |
| Paketkennung | `de.geld.app` (bleibt trotz des neuen Namens) |
| Speicherschlüssel | `geldapp1` |
| Schlüssel | Secret `POCKET_KEYSTORE` |
| `beta.html` | wird übergangen, solange ihre `APPV` nicht höher ist als die der Vollversion |

**Zweites Repository `geld-app`:** die alte Adresse. Version 1.1 und älter suchen Updates nur dort. Solange es besteht, bekommt es **jede Auslieferung ebenfalls**; `index.html`, `beta.html` und `sw.js` sind in beiden gleich. Das Wissenspaket liegt nur hier. `build.yml` und `build-android.sh` unterscheiden sich, also nicht blind kopieren. Löschen darf es nur der Besitzer, und erst wenn alle Geräte mindestens 1.2 haben und Web-Apps von der alten Adresse neu installiert sind (vorher exportieren, danach importieren). Nie zu APKs aus `geld-app` zurückkehren, ihre Nummern sind niedriger.

**Neue Version ausliefern**
1. Beide Repositorys frisch holen und den Stand lesen.
2. Ändern, `APPV` + 1, bei Bedarf `VN`, Neuigkeiten und Übersetzungen ergänzen, Cache in `sw.js` + 1. `NATV` und `NAT` nur bei Android-Änderungen.
3. Prüfen: JavaScript-Syntax, alle Prüfgrößen, Update von der vorigen Version **mit vorhandenen Daten**.
4. Vollversion als `index.html`, Beta als `beta.html`. In beide Repositorys auf `main` hochladen.
5. Unter „Actions“ nachsehen, ob „App bauen“ und Pages grün sind.
6. Wissenspaket mitpflegen (Abschnitt 10).
7. Dem Besitzer sagen: was neu ist, ob eine neue APK nötig ist, was am Handy zu testen ist.

**Weitere Regeln:** Version 2.0 nur auf Ansage. Erreichtes und Daten dürfen durch Updates nie verloren gehen. Keine Passwörter oder Schlüssel in Dateien, Antworten oder Logs. Nicht gewünscht sind Bankanbindung, iPhone-Widget, IPA und Sparziele.

## 8. Neue App starten

1. Mit dem Besitzer festlegen: Name, Repository-Name, Paketkennung (z. B. `de.<name>.<app>`). Die Kennung bleibt für immer.
2. `index.html` mit dem Gerüst aus Abschnitt 6, Export und Import sowie den Kennungen aus Abschnitt 5 anlegen.
3. Vorlagen übernehmen und **alles Pocket-Eigene ersetzen**: `de.geld.app`, `geld…`, `Pocket`, `BenGbyte/pocket`, `ZERT`, Secret-Namen, Aufschlag `+ 200`. Im Workflow den Teil „aus geld-app übernehmen“ streichen und ohne Schlüssel abbrechen.
4. Aus Pockets `build-android.sh` nur das Nötige nehmen: Vollbild, `LiveUpdate`, `ApkProvider`, Signatur, Versionsnummer. Widgets, Sicherung und Symbolwechsel weglassen, bis sie gewünscht sind. In `MainActivity` nur Plugins anmelden, die es gibt.
5. Repository, Pages und Secret einrichten (Abschnitt 3), hochladen, erste APK installieren.
6. **Update einmal echt durchspielen**, bevor andere die App bekommen: eine Seitenänderung und eine neue APK, beide Male mit vorhandenen Daten.

## 9. Vorlagen

**Originale in diesem Repository:** [`build.yml`](../.github/workflows/build.yml), [`sw.js`](../sw.js), [`manifest.webmanifest`](../manifest.webmanifest), [`beta.webmanifest`](../beta.webmanifest), [`package.json`](../package.json), [`capacitor.config.json`](../capacitor.config.json), [`build-android.sh`](../build-android.sh) (sehr lange Zeilen, mit `cut -c1-200` ansehen).

**Automatische Auszüge** in [`auszuege/`](auszuege), allein nicht lauffähig:
- aus `build-android.sh`: `MainActivity.java`, `LiveUpdatePlugin.java`, `ApkProvider.java`, `AppLockPlugin.java` (App-Sperre), `signieren-und-bauen.sh`
- aus `index.html`: `update-logik.js`

## 10. Dieses Paket aktuell halten

**Von selbst:** Nach jedem Hochladen auf `main` schreibt [`wissen.yml`](../.github/workflows/wissen.yml) `STAND.md` und `auszuege/` neu und speichert sie als eigenen Commit. Deshalb vor dem nächsten Push `git pull --rebase`.

**Von Hand, bei jeder Änderung an App, Bau oder Auslieferung:**
1. Diesen Text durchsehen und anpassen, was nicht mehr stimmt.
2. In der ersten Zeile dieser Datei die Zahl bei `erklaertext-geprueft-fuer-appv` auf die neue `APPV` setzen, auch wenn nichts zu ändern war. Bis dahin meldet `STAND.md`, dass der Text ungeprüft ist.

**Das Repository ist öffentlich.** Keine Schlüssel, Passwörter oder persönlichen Angaben hineinschreiben. Änderungen nur an Texten oder in `wissen/` lösen keinen App-Bau aus.
