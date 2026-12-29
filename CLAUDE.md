# Hinweise für Claude

- **Vor der Arbeit lesen:** [wissen/README.md](wissen/README.md) (Aufbau, Auslieferung, Updates, Geräte) und [wissen/STAND.md](wissen/STAND.md) (aktuelle Nummern).
- **`main` ist live:** Website und installierte Apps holen sich jede neue `index.html` von selbst. Neue Versionen nur auf Auftrag des Besitzers.
- **Bei jeder Änderung an App, Bau oder Auslieferung** im selben Commit `wissen/README.md` durchsehen, anpassen und in der ersten Zeile `erklaertext-geprueft-fuer-appv` auf die neue `APPV` setzen. `wissen/STAND.md` und `wissen/auszuege/` entstehen automatisch, nicht von Hand ändern.
- Nach dem Hochladen speichert ein Workflow diese Dateien als eigenen Commit. Vor dem nächsten Push deshalb `git pull --rebase`.
- Das Repository ist öffentlich: keine Schlüssel, Passwörter oder persönlichen Angaben.
