#!/usr/bin/env python3
"""Schreibt wissen/STAND.md und wissen/auszuege/ neu aus dem aktuellen Code.

Läuft bei jedem Hochladen auf main (.github/workflows/wissen.yml), lässt sich auch von Hand starten:
    python3 wissen/auffrischen.py
Den Erklärtext in wissen/README.md ändert das Skript nie.
Fehlt eine gesuchte Stelle im Code, bleibt der bisherige Auszug liegen und STAND.md nennt ihn als veraltet.
"""
import json
import re
from pathlib import Path

ORDNER = Path(__file__).resolve().parent
REPO = ORDNER.parent
AUSZUEGE = ORDNER / "auszuege"
probleme = []


def lies(name):
    datei = REPO / name
    return datei.read_text(encoding="utf-8") if datei.is_file() else ""


def wert(muster, text, name):
    treffer = re.search(muster, text, re.M)
    if treffer:
        return treffer[1]
    probleme.append(f"{name} nicht gefunden")
    return "?"


def kennungen(html, name):
    return {
        "APPV": wert(r"const APPV=(\d+)", html, f"APPV in {name}"),
        "NATV": wert(r"NATV=(\d+)", html, f"NATV in {name}"),
        "VN": wert(r"const VN='([\d.]+)'", html, f"VN in {name}"),
        "BETA": wert(r"const BETA=(\d+)", html, f"BETA in {name}"),
    }


def ausschnitt(text, von, bis=None):
    """Text ab der Zeile mit `von` bis vor `bis`. ValueError, wenn eine der Stellen fehlt."""
    anfang = text.index(von)
    anfang = text.rfind("\n", 0, anfang) + 1
    return text[anfang:] if bis is None else text[anfang:text.index(bis, anfang)]


def auszug(datei, bauen):
    try:
        inhalt = bauen()
    except ValueError:
        probleme.append(f"Auszug {datei}: Stelle im Code nicht gefunden, die Datei ist womöglich veraltet")
        return
    (AUSZUEGE / datei).write_text(inhalt.rstrip("\n") + "\n", encoding="utf-8")


def java(bau, klasse):
    treffer = re.search(r"cat > \S*/" + klasse + r"\.java <<'JAVA'\n(.*?)\nJAVA\n", bau, re.S)
    if not treffer:
        raise ValueError(klasse)
    return treffer[1]


def update_logik(html):
    return "\n".join([
        "// AUSZUG aus index.html, automatisch erzeugt. Allein nicht lauffähig (nutzt toast, openSheet, plug, NP, BPA aus der App).",
        ausschnitt(html, "UPS=[", "function upPop()"),
        "// ---- APK laden und installieren ----",
        ausschnitt(html, "async function upApk()", "const upCard="),
        "// ---- wann gesucht und installiert wird ----",
        ausschnitt(html, "/* Automatisch: Wenn die App in den Hintergrund", "/* Zurück-Geste: Fenster schließen"),
    ])


def main():
    AUSZUEGE.mkdir(exist_ok=True)
    html, beta, bau, sw = lies("index.html"), lies("beta.html"), lies("build-android.sh"), lies("sw.js")

    for klasse in ("MainActivity", "LiveUpdatePlugin", "ApkProvider", "AppLockPlugin"):
        auszug(f"{klasse}.java", lambda k=klasse: java(bau, k))
    auszug("update-logik.js", lambda: update_logik(html))
    auszug("signieren-und-bauen.sh", lambda: (
        "# AUSZUG: das Ende von build-android.sh, automatisch erzeugt. Allein nicht lauffähig.\n"
        + ausschnitt(bau, "# Fester Signaturschlüssel")))

    voll = kennungen(html, "index.html")
    nat = wert(r"int NAT = (\d+)", bau, "NAT in build-android.sh")
    cache = wert(r"C='([^']+)'", sw, "Cache-Name in sw.js")
    kennung = json.loads(lies("capacitor.config.json"))["appId"]
    geprueft = wert(r"<!-- erklaertext-geprueft-fuer-appv: (\d+) -->", lies("wissen/README.md"), "Prüfvermerk in wissen/README.md")
    if voll["NATV"] != nat:
        probleme.append(f"NATV in index.html ({voll['NATV']}) und NAT in build-android.sh ({nat}) passen nicht zusammen")

    zahlen = [int(voll["APPV"])] if voll["APPV"].isdigit() else []
    if beta:
        b = kennungen(beta, "beta.html")
        if b["APPV"].isdigit():
            zahlen.append(int(b["APPV"]))
        aktiv = b["APPV"].isdigit() and voll["APPV"].isdigit() and int(b["APPV"]) > int(voll["APPV"])
        beta_text = f"{b['VN']} Beta {b['BETA']}, `APPV` {b['APPV']}, " + ("**aktiv**" if aktiv else "überholt, wird übergangen")
    else:
        beta_text = "keine"
    hoechste = max(zahlen, default=0)
    if geprueft.isdigit() and int(geprueft) < hoechste:
        probleme.append(f"Der Erklärtext in README.md wurde zuletzt für `APPV` {geprueft} geprüft, der Code ist bei {hoechste}")

    zeilen = [
        "# Aktueller Stand",
        "",
        "Automatisch aus dem Code erzeugt, bitte nicht von Hand ändern. Erklärungen: [README.md](README.md)",
        "",
        "| | |",
        "|---|---|",
        f"| Vollversion | {voll['VN']} |",
        f"| `APPV` | {voll['APPV']} |",
        f"| Nächste freie `APPV` | {hoechste + 1 if hoechste else '?'} |",
        f"| `NATV` / `NAT` | {voll['NATV']} / {nat} |",
        f"| Beta | {beta_text} |",
        f"| Cache in `sw.js` | `{cache}` + Ordnername |",
        f"| Paketkennung | `{kennung}` |",
        f"| Sprachpakete | {', '.join(sorted(p.stem for p in (REPO / 'sprachen').glob('*.txt'))) or 'keine'} |",
        f"| Erklärtext geprüft für `APPV` | {geprueft} |",
        "",
    ]
    zeilen += ["## Bitte prüfen", ""] + [f"- {p}" for p in probleme] if probleme else ["Keine Unstimmigkeiten gefunden."]
    (ORDNER / "STAND.md").write_text("\n".join(zeilen) + "\n", encoding="utf-8")
    for p in probleme:
        print(f"::warning::{p}")


if __name__ == "__main__":
    main()
