# Anleitung: ein neues Release veröffentlichen

So wurde 1.0.11 veröffentlicht (im Wesentlichen wie 1.0.9). Die Platzhalter `X.Y.Z` (neue Version) und `<sha>`
(Commit des Releases) jeweils ersetzen. Grundregeln stehen in [AGENTS.md](../AGENTS.md), Abschnitt 5:
**Commit, Push und Release nur mit ausdrücklicher Zustimmung des Maintainers.**

Ein Release besteht aus

1. dem Release-Commit auf `main` (ChangeLog-Datum, Versionsverweise im README, Testvermerk),
2. dem Plugin-ZIP, gebaut aus genau diesem Commit, und seiner SHA-256-Prüfsumme,
3. dem GitHub-Release `vX.Y.Z` mit ZIP, Release-Text und Prüfsumme (der Tag entsteht dabei),
4. der Aktualisierung des Plugin-Repositorys (ENTWICKLUNG.md „Eigenes Plugin-Repository“).

## 0. Voraussetzungen

* JDK 21 oder neuer (sonst läuft Error Prone nicht), Git und die GitHub-CLI `gh` (angemeldet, Schreibrecht
  auf `ajoe/hibiscus.mashup`).
* `.mvn/maven.config` mit `-Djameica.home=…` und `-Dhibiscus.home=…` (Vorlage `.mvn/maven.config.example`),
  am besten die Jameica-/Hibiscus-Version, mit der auch getestet wird.
* Ein sauberer Arbeitsstand auf dem neuesten `main`:

  ```powershell
  git fetch origin
  git switch main
  git pull --ff-only
  git status
  ```

## 1. Laufende Arbeit: Version und ChangeLog

Das passiert nicht erst beim Release, sondern **mit der ersten Änderung nach dem letzten Release**:

* `pom.xml`: `<version>X.Y.Z</version>`.
* `src/main/plugin/ChangeLog.txt`: neuer Abschnitt ganz oben
  `X.Y.Z (Fork hibiscus.mashup-finance.websync, noch nicht veröffentlicht)`.
* Jede Änderung am übernommenen Code mit `// Fork X.Y.Z: Grund` markieren und im ChangeLog beschreiben,
  für Nutzer Sichtbares und Bibliotheken auch in ENTWICKLUNG.md, was Nutzer tun oder wissen müssen im README
  (AGENTS.md, Abschnitt 1).
* Die Mindestversionen in `src/main/plugin-meta/plugin.xml` **nicht** nebenbei anheben (AGENTS.md, Abschnitt 5).

## 2. Vor dem Release prüfen

* **CI auf `main` grün** – beide Läufe („aktuell“ mit Java 21, „mindestversion“ mit Java 17):

  ```powershell
  gh run list --repo ajoe/hibiscus.mashup --branch main --limit 3
  ```

  Bricht ein Lauf beim Herunterladen von Maven Central ab (HTTP 429, „Failed to fetch“), ist das kein
  Fehler im Code: nur den Job neu starten (`gh run rerun <run-id> --failed --repo ajoe/hibiscus.mashup`).
* **ChangeLog vollständig**: jede Änderung seit dem letzten Release, verständlich ohne den Fork-Code
  (was, wo, warum); ungetestete Änderungen als „ungetestet“ gekennzeichnet.
* **Test in Jameica** (macht der Maintainer selbst, Zugangsdaten gibt nur er ein): ZIP aus dem aktuellen
  Stand bauen (Schritt 4) und über *Datei → Einstellungen → Plugins → Hibiscus Mashup →
  „Manuell aktualisieren…“* einspielen, Jameica neu starten, PayPal abrufen. Danach im `jameica.log`
  (im Jameica-Arbeitsordner) nachsehen:
  * Zeile „Installierte und aktive Plugin-Versionen“ nennt die neue Version,
  * „Kontoauszug erfolgreich. Importiere Daten …“ und „END synchronization“,
  * keine Zeilen mit `[ERROR]` oder `Exception` und keine „Info-Warnung“ von `de.derrichter…`.

  Aus dem Log **nichts** in Issues oder Release-Texte kopieren, was Namen, IBAN, Beträge oder Umsätze
  enthält (AGENTS.md, Abschnitt 3).

## 3. Release-Commit

1. `src/main/plugin/ChangeLog.txt`: „noch nicht veröffentlicht“ durch das Datum ersetzen, z. B.
   `X.Y.Z (Fork hibiscus.mashup-finance.websync, 16.12.2026)`. Wurde getestet, eine Zeile ergänzen, z. B.
   „Getestet mit Jameica 2.14.0 und Hibiscus 2.14.0 (Java 21): PayPal-Abruf ohne Fehler“.
2. `README.md` – zwei Versionsverweise auf die neue Version:
   * „(Version 1.0.x, aktuell X.Y.Z)“ in der Einleitung,
   * „**Ohne Repository:** `hibiscus.mashup-X.Y.Z.zip`“ im Abschnitt „Installation über das Plugin-Repository“.

   Nach einem Test außerdem „Stand der Institute“ im README und in `ENTWICKLUNG.md` (z. B. PayPal „zuletzt mit X.Y.Z“)
   und einen Vermerk „**Getestet (Datum, Jameica … / Hibiscus … / Java …):**“ in `ENTWICKLUNG.md` unter
   „Testvermerke“ (nach Version geordnet) – mit dem, was *nicht* geprüft wurde.
3. Committen und pushen:

   ```powershell
   git commit -am "X.Y.Z: ChangeLog-Datum gesetzt, Versionsverweise im README auf X.Y.Z"
   git push origin main
   ```

4. Warten, bis die CI für diesen Commit grün ist (siehe Schritt 2).

## 4. Plugin-ZIP bauen und prüfen

Aus genau dem Release-Commit, ohne lokale Änderungen:

```powershell
git status
git rev-parse HEAD
.\mvnw.cmd -B -ntp clean verify
```

`verify` baut das ZIP und lässt alle Prüfungen laufen (Unit-Tests, Bibliotheksprüfung, Error Prone,
SpotBugs, PMD, CPD, ArchUnit, JaCoCo). Am Ende muss `BUILD SUCCESS` stehen. Ergebnis:
`target/hibiscus.mashup-X.Y.Z.zip`.

Prüfen:

* `hibiscus.mashup/plugin.xml` im ZIP enthält `version="X.Y.Z"` und
  `<url>https://github.com/ajoe/hibiscus.mashup/releases/download/vX.Y.Z/hibiscus.mashup-X.Y.Z.zip</url>`
  (die URL setzt `plugin.url` im `pom.xml` automatisch aus der Version).
* Größe und Prüfsumme notieren:

  ```powershell
  Get-Item target\hibiscus.mashup-X.Y.Z.zip | Select-Object Name, Length
  Get-FileHash target\hibiscus.mashup-X.Y.Z.zip -Algorithm SHA256
  ```

## 5. Release-Text

Als Datei vorbereiten (z. B. außerhalb des Repositorys), Aufbau wie bei den bisherigen Releases:

```markdown
**Ein bis zwei Sätze, fett: das Wichtigste für Nutzer.**

## Was sich ändert
- … (aus dem ChangeLog, für Nutzer formuliert; ungetestete Institute nennen)

## Für Entwickler
- …

## Getestet
Build, **N Unit-Tests (0 Fehler, 0 übersprungen)**, Bibliotheksprüfung und Prüfwerkzeuge grün, auf GitHub
Actions gegen die aktuelle Basis (Java 21) und gegen die Mindestversion (Jameica 2.12.0, Hibiscus 2.12.1,
Java 17). Was in Jameica getestet wurde – und was **nicht** (Institute ohne Testzugang). Rückmeldungen
bitte als Issue.

## Installation
- **Von 1.0.x:** *Datei → Einstellungen → Plugins* → beim Eintrag **Hibiscus Mashup** auf
  **„Manuell aktualisieren…"** klicken → `hibiscus.mashup-X.Y.Z.zip` wählen → Jameica neu starten.
  (Nicht „Neues Plugin installieren…" – das lehnt Jameica für ein installiertes Plugin ab.)
- Vor dem Update ein Backup anlegen: *Datei → Backups verwalten*.
- Die Add-ons `hibiscus.scripting.selenium`, `.htmlunit` und `.poi` sollten weiterhin deinstalliert sein.

Das ZIP ist NN MB groß. Aus dem Plugin-Repository installiert, prüft Jameica seine Signatur; das ZIP hier im Release ist nicht signiert.

## Lizenz
Weitergabe und Veränderung nur unentgeltlich und nicht kommerziell, gemäß Freigabe des Originalautors vom
04.12.2026 ergänzend zu CC BY-NC-ND 4.0 – siehe
[LICENSE.md](https://github.com/ajoe/hibiscus.mashup/blob/main/LICENSE.md) und
[URHEBER.md](https://github.com/ajoe/hibiscus.mashup/blob/main/URHEBER.md).

SHA-256 `hibiscus.mashup-X.Y.Z.zip`: `<PRÜFSUMME IN GROSSBUCHSTABEN>`
```

Titel nach dem Muster „X.Y.Z – Stichworte zu den wichtigsten Änderungen“.

## 6. GitHub-Release anlegen

Am besten zuerst als **Entwurf** – dabei entsteht noch kein Tag, und Text und ZIP lassen sich in Ruhe prüfen:

```powershell
gh release create vX.Y.Z target\hibiscus.mashup-X.Y.Z.zip --repo ajoe/hibiscus.mashup --draft --target <sha> --title "X.Y.Z – …" --notes-file <pfad\zum\release-text.md>
```

`--target` ist der volle Hash des Release-Commits (`git rev-parse HEAD`), damit der Tag genau dort
entsteht, auch wenn `main` inzwischen weiter ist.

Veröffentlichen – auf GitHub unter *Releases → Entwurf → Publish release* oder:

```powershell
gh release edit vX.Y.Z --repo ajoe/hibiscus.mashup --draft=false --latest
```

Ohne Entwurf direkt veröffentlichen: denselben `gh release create`-Befehl ohne `--draft`, dafür mit `--latest`.

## 7. Nach dem Veröffentlichen prüfen

```powershell
gh release list --repo ajoe/hibiscus.mashup --limit 3
git ls-remote --tags origin vX.Y.Z
gh release download vX.Y.Z --repo ajoe/hibiscus.mashup --dir $env:TEMP\release-pruefung --clobber
Get-FileHash $env:TEMP\release-pruefung\hibiscus.mashup-X.Y.Z.zip -Algorithm SHA256
```

* Das neue Release ist „Latest“, der Tag zeigt auf `<sha>`.
* Die Prüfsumme des heruntergeladenen ZIPs ist dieselbe wie im Release-Text.

## 8. Plugin-Repository

Der Fork liefert sein Plugin-Repository über **GitHub Pages** aus (verwaister Branch
`repository`, Aufbau: ENTWICKLUNG.md „Eigenes Plugin-Repository“). Den Lauf
`.github/workflows/plugin-repository.yml` startet das Release selbst, sobald es
veröffentlicht wird (`release: published`); er nimmt die `plugin.xml` aus dem
Release-ZIP, legt das ZIP daneben, schreibt die `<url>` der `plugin.xml` auf dieses
ZIP auf Pages um und pusht alles mit `src/repository/repository.xml` als einzigen
Commit (`--force`) auf den Branch `repository`. Das ZIP muss auf Pages liegen, weil
Jameica keiner Weiterleitung auf einen anderen Host folgt – der Download aus einem
GitHub-Release wird immer auf `release-assets.githubusercontent.com` weitergeleitet.
Seit 1.0.16 signiert der Lauf das ZIP auf Pages (`hibiscus.mashup-X.Y.Z.zip.sha1`) mit dem Secret
`PLUGIN_SIGNATUR_KEY` und legt das Zertifikat `hibiscus.mashup.pem` dazu (ENTWICKLUNG.md „Signatur des
Plugin-Repositorys“). Fehlen Secret oder `src/repository/hibiscus.mashup.pem` auf `main`, bricht er ab.

Nach dem Veröffentlichen prüfen:

```powershell
gh run list --repo ajoe/hibiscus.mashup --workflow plugin-repository.yml --limit 1
gh api repos/ajoe/hibiscus.mashup/contents/repository.xml?ref=repository --jq .content
```

Die erste Zeile zeigt den zum Release gehängten Workflow-Lauf (er startet durch
`release: published` automatisch; zum Testen ohne neues Release: `gh workflow run
plugin-repository.yml --repo ajoe/hibiscus.mashup -f tag=vX.Y.Z` – der Workflow
liegt auf `main`). Die zweite Zeile liefert die `repository.xml` auf dem Branch
`repository` als Base64-Inhalt (nur als Sniff-Test). Die URLs unter
<https://ajoe.github.io/hibiscus.mashup/> sind erst nach dem ersten Pages-Build
(einmalige Quelle „Branch `repository`“ in den *Settings → Pages*) erreichbar.

Zusätzlich prüfen, dass das ZIP auf Pages **ohne Weiterleitung** kommt (Status 200, nicht 301/302) und
dieselbe Prüfsumme hat wie im Release-Text (Pages braucht nach dem Push etwa eine Minute):

```bash
curl -sI https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip | head -1
curl -s https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip | shasum -a 256
```

Und dass die Signatur zum Zertifikat passt (Ausgabe „Verified OK“):

```bash
curl -sO https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip
```

```bash
curl -sO https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip.sha1
```

```bash
openssl dgst -sha1 -verify <(curl -s https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup.pem | openssl x509 -noout -pubkey) -signature hibiscus.mashup-X.Y.Z.zip.sha1 hibiscus.mashup-X.Y.Z.zip
```

Die `<url>` in der `plugin.xml` **im ZIP** zeigt weiterhin auf das GitHub-Release (`plugin.url` im `pom.xml`);
für das Repository wird sie vom Workflow umgeschrieben.

## Sonderfälle

* **Eine vorbereitete Version wird nicht veröffentlicht** (so geschehen mit 1.0.10, deren Änderungen mit
  1.0.11 erschienen): Entwurf löschen (`gh release delete vX.Y.Z --repo ajoe/hibiscus.mashup --yes`;
  bei einem Entwurf gibt es noch keinen Tag). Im ChangeLog den alten Abschnitt stehen lassen, mit
  „nicht veröffentlicht – enthalten in X.Y.Z“ statt des Datums, und im neuen Abschnitt darauf verweisen.
  Die `// Fork`-Markierungen im Code bleiben unverändert.
* **Fehler nach dem Veröffentlichen**: das Release nicht nachträglich mit einem anderen ZIP überschreiben
  (die Prüfsumme wäre dann falsch, Nutzer haben es womöglich schon geladen), sondern eine neue Version
  machen.
* **Neue Mindestversion von Jameica/Hibiscus**: `plugin.xml`, die Matrix in `.github/workflows/build.yml`
  und die Angaben in AGENTS.md und README zusammen ändern und im Release-Text deutlich nennen.
