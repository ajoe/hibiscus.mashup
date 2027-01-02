# Anleitung: ein neues Release veröffentlichen

So wurde zuletzt 1.0.15 veröffentlicht; seit 1.0.16 kommt die Signatur im Plugin-Repository dazu. Die Platzhalter
`X.Y.Z` (neue Version) und `<sha>` (voller Hash des Release-Commits) jeweils ersetzen. Grundregeln stehen in
[AGENTS.md](../AGENTS.md), Abschnitt 5: **Commit, Push, Release und Beiträge in Issues nur mit ausdrücklicher
Zustimmung des Maintainers.**

Ein Release besteht aus

1. dem Release-Commit auf `main` (ChangeLog-Datum, Versionsverweise im README, Testvermerk),
2. dem Plugin-ZIP, gebaut aus genau diesem Commit, und seiner SHA-256-Prüfsumme,
3. dem GitHub-Release `vX.Y.Z` mit ZIP, Release-Text und Prüfsumme (der Tag entsteht dabei),
4. dem Plugin-Repository auf GitHub Pages, das der Workflow `plugin-repository.yml` beim Veröffentlichen
   selbst aktualisiert und signiert ([docs/ENTWICKLUNG.md → Eigenes Plugin-Repository](ENTWICKLUNG.md#eigenes-plugin-repository)).

**Befehle:** Die Blöcke sind für bash (macOS, Linux, Git Bash). In PowerShell gelten diese Entsprechungen:

| bash                                                   | PowerShell                                                                                                        |
| ------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------- |
| `./mvnw …`                                             | `mvnw.cmd …` (Optionen mit `-D` in Anführungszeichen, siehe AGENTS.md Abschnitt 3) |
| `shasum -a 256 <datei> \| cut -d' ' -f1 \| tr a-f A-F` | `Get-FileHash <datei> -Algorithm SHA256`                                                                          |
| `wc -c < <datei>`                                      | `(Get-Item <datei>).Length`                                                                                       |
| `mktemp -d`                                            | `$env:TEMP\release-pruefung`                                                                                      |

## 0. Voraussetzungen

- JDK 21 oder neuer (sonst läuft Error Prone nicht), Git und die GitHub-CLI `gh` (angemeldet, Schreibrecht
  auf `ajoe/hibiscus.mashup`).
- `.mvn/maven.config` mit `-Djameica.home=…` und `-Dhibiscus.home=…` (Vorlage `.mvn/maven.config.example`),
  am besten die Jameica-/Hibiscus-Version, mit der auch getestet wird.
- Ein sauberer Arbeitsstand auf dem neuesten `main`:

  ```bash
  git fetch origin && git switch main && git pull --ff-only && git status
  ```

## 1. Laufende Arbeit: Version und ChangeLog

Das passiert nicht erst beim Release, sondern **mit der ersten Änderung nach dem letzten Release**:

- `pom.xml`: `<version>X.Y.Z</version>`.
- `src/main/plugin/ChangeLog.txt`: neuer Abschnitt ganz oben
  `X.Y.Z (Fork hibiscus.mashup-finance.websync, … noch nicht veröffentlicht)`.
- Jede Änderung am übernommenen Code mit `// Fork X.Y.Z: Grund` markieren und im ChangeLog beschreiben,
  für Nutzer Sichtbares und Bibliotheken auch in docs/ENTWICKLUNG.md, was Nutzer tun oder wissen müssen im README
  bzw. in der FAQ (AGENTS.md, Abschnitt 1). Wird ein Institut geändert: im README den Stand (🔧 ungetestet) und
  die Hinweise / FAQ aktualisieren, in docs/ENTWICKLUNG.md die Tabelle „Stand der Institute im Einzelnen“ und in der FAQ
  die bankbezogenen Hinweise. Bezeichnungen und Reihenfolge richten sich nach der FAQ; alte FAQ-Anker bleiben als
  Aliase erhalten.
- Die Mindestversionen in `src/main/plugin-meta/plugin.xml` **nicht** nebenbei anheben (AGENTS.md, Abschnitt 5).

## 2. Vor dem Release prüfen

- **CI auf `main` grün** – beide Läufe („aktuell“ mit Java 21, „mindestversion“ mit Java 17):

  ```bash
  gh run list --repo ajoe/hibiscus.mashup --branch main --workflow build.yml --limit 3
  ```

  Bricht ein Lauf beim Herunterladen von Maven Central ab (HTTP 429, „Failed to fetch“), ist das kein
  Fehler im Code: nur den Job neu starten (`gh run rerun <run-id> --failed --repo ajoe/hibiscus.mashup`).

- **ChangeLog vollständig**: jede Änderung seit dem letzten Release, verständlich ohne den Fork-Code
  (was, wo, warum); ungetestete Änderungen als „ungetestet“ gekennzeichnet.

## 3. Release-Commit

1. `src/main/plugin/ChangeLog.txt`: „… noch nicht veröffentlicht“ durch das Datum ersetzen, z. B.
   `X.Y.Z (Fork hibiscus.mashup-finance.websync, 16.12.2026)`. Wurde getestet, eine Zeile ergänzen, z. B.
   „Getestet mit Jameica 2.14.0 und Hibiscus 2.14.0 (Java 21): PayPal-Abruf ohne Fehler“.
2. `README.md` – zwei Versionsverweise auf die neue Version:
   - „(Version 1.0.x, aktuell X.Y.Z)“ in der Einleitung,
   - „**Ohne Repository:** `hibiscus.mashup-X.Y.Z.zip`“ im Abschnitt „Installation über das Plugin-Repository“.

   Nach einem Test außerdem „Stand der Institute“ im README aktualisieren und die Versions- und Testgeschichte in
   `docs/ENTWICKLUNG.md` ergänzen (z. B. PayPal „zuletzt mit X.Y.Z“)
   und einen Vermerk „**Getestet (Datum, Jameica … / Hibiscus … / Java …):**“ in `docs/ENTWICKLUNG.md` unter
   „Testvermerke“ (nach Version geordnet) – mit dem, was _nicht_ geprüft wurde.

3. Committen und pushen:

   ```bash
   git commit -am "X.Y.Z: ChangeLog-Datum gesetzt, Versionsverweise im README auf X.Y.Z"
   git push origin main
   ```

4. Warten, bis die CI für diesen Commit grün ist (siehe Schritt 2).

## 4. Plugin-ZIP bauen und prüfen

Aus genau dem Release-Commit, ohne lokale Änderungen:

```bash
git status --short && git rev-parse HEAD
./mvnw -B -ntp clean verify
```

`verify` baut das ZIP und lässt alle Prüfungen laufen (Unit-Tests, Bibliotheksprüfung, Error Prone,
SpotBugs, PMD, CPD, ArchUnit, JaCoCo). Am Ende muss `BUILD SUCCESS` stehen; die Zahl der Unit-Tests steht in
der Zeile `Tests run: N, Failures: 0, Errors: 0, Skipped: 0`. Ergebnis: `target/hibiscus.mashup-X.Y.Z.zip`.

Prüfen:

- `hibiscus.mashup/plugin.xml` im ZIP enthält `version="X.Y.Z"` und
  `<url>https://github.com/ajoe/hibiscus.mashup/releases/download/vX.Y.Z/hibiscus.mashup-X.Y.Z.zip</url>`
  (die URL setzt `plugin.url` im `pom.xml` automatisch aus der Version; für das Repository schreibt der
  Workflow sie später auf Pages um):

  ```bash
  unzip -p target/hibiscus.mashup-X.Y.Z.zip hibiscus.mashup/plugin.xml | grep -oE 'name="hibiscus.mashup" version="[^"]*"|<url>[^<]*</url>'
  ```

- Größe und Prüfsumme (in Großbuchstaben, wie im Release-Text) notieren:

  ```bash
  wc -c < target/hibiscus.mashup-X.Y.Z.zip
  shasum -a 256 target/hibiscus.mashup-X.Y.Z.zip | cut -d' ' -f1 | tr a-f A-F
  ```

## 5. Release-Text

Als Datei vorbereiten (außerhalb des Repositorys), Aufbau wie bei den bisherigen Releases:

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

- **Empfohlen – aus dem Plugin-Repository:** _Datei → Einstellungen → Plugins_ → Reiter
  **„Verfügbare Plugins“** → Repository „Hibiscus.Mashup“ (`https://ajoe.github.io/hibiscus.mashup/`) → **Hibiscus.Mashup**
  aktualisieren → Jameica neu starten. Beim ersten Mal zeigt Jameica das Zertifikat des Repositorys; den
  Fingerabdruck mit der [FAQ](https://github.com/ajoe/hibiscus.mashup/blob/main/docs/FAQ.md#zertifikat-des-plugin-repositorys)
  vergleichen.
- **Ohne Repository:** beim Eintrag **Hibiscus.Mashup** auf **„Manuell aktualisieren…"** klicken →
  `hibiscus.mashup-X.Y.Z.zip` von hier wählen → Jameica neu starten. (Nicht „Plugin manuell installieren…" –
  das lehnt Jameica für ein installiertes Plugin ab.)
- Vor dem Update ein Backup anlegen: _Datei → Backups verwalten_.
- Die Add-ons `hibiscus.scripting.selenium`, `.htmlunit` und `.poi` sollten weiterhin deinstalliert sein – außer ein
  anderes Plugin verlangt sie ([FAQ](https://github.com/ajoe/hibiscus.mashup/blob/main/docs/FAQ.md#alte-add-ons-hibiscusscripting)).

Das ZIP ist NN MB groß. Aus dem Plugin-Repository installiert, prüft Jameica seine Signatur; das ZIP hier im
Release ist nicht signiert.

## Lizenz

Weitergabe und Veränderung nur unentgeltlich und nicht kommerziell, gemäß Freigabe des Originalautors vom
04.12.2026 ergänzend zu CC BY-NC-ND 4.0 – siehe
[LICENSE-Sebastian-Richter-Projekt.md](https://github.com/ajoe/hibiscus.mashup/blob/main/docs/LICENSE-Sebastian-Richter-Projekt.md) und
[URHEBER-Sebastian-Richter-Projekt.md](https://github.com/ajoe/hibiscus.mashup/blob/main/docs/URHEBER-Sebastian-Richter-Projekt.md).

SHA-256 `hibiscus.mashup-X.Y.Z.zip`: `<PRÜFSUMME IN GROSSBUCHSTABEN>`
```

Titel nach dem Muster „X.Y.Z – Stichworte zu den wichtigsten Änderungen“.

## 6. GitHub-Release anlegen

Am besten zuerst als **Entwurf** – dabei entsteht noch kein Tag, und Text und ZIP lassen sich in Ruhe prüfen:

```bash
gh release create vX.Y.Z target/hibiscus.mashup-X.Y.Z.zip --repo ajoe/hibiscus.mashup --draft --target <sha> --title "X.Y.Z – …" --notes-file <pfad/zum/release-text.md>
```

`--target` ist der volle Hash des Release-Commits (`git rev-parse HEAD`), damit der Tag genau dort
entsteht, auch wenn `main` inzwischen weiter ist.

Veröffentlichen – auf GitHub unter _Releases → Entwurf → Publish release_ oder:

```bash
gh release edit vX.Y.Z --repo ajoe/hibiscus.mashup --draft=false --latest
```

Ohne Entwurf direkt veröffentlichen: denselben `gh release create`-Befehl ohne `--draft`, dafür mit `--latest`.
Mit dem Veröffentlichen startet der Workflow für das Plugin-Repository (Schritt 8).

## 7. Release prüfen

```bash
gh release list --repo ajoe/hibiscus.mashup --limit 3
git ls-remote --tags origin vX.Y.Z
D=$(mktemp -d) && gh release download vX.Y.Z --repo ajoe/hibiscus.mashup --dir "$D" && shasum -a 256 "$D"/hibiscus.mashup-X.Y.Z.zip | cut -d' ' -f1 | tr a-f A-F
```

- Das neue Release ist „Latest“, der Tag zeigt auf `<sha>`.
- Die Prüfsumme des heruntergeladenen ZIPs ist dieselbe wie im Release-Text.

## 8. Plugin-Repository prüfen

Der Workflow `.github/workflows/plugin-repository.yml` startet beim Veröffentlichen von selbst
(`release: published`). Er nimmt `src/repository/repository.xml` und das Zertifikat `hibiscus.mashup.pem` von
`main`, die `plugin.xml` aus dem Release-ZIP, legt das ZIP daneben, schreibt die `<url>` auf das ZIP auf Pages
um, signiert das ZIP (`hibiscus.mashup-X.Y.Z.zip.sha1`, Secret `PLUGIN_SIGNATUR_KEY`) und ersetzt den Branch
`repository` durch einen einzigen neuen Commit. Fehlen Secret oder Zertifikat, bricht er ab. Einzelheiten:
[docs/ENTWICKLUNG.md → Eigenes Plugin-Repository](ENTWICKLUNG.md#eigenes-plugin-repository).

1. **Lauf erfolgreich:**

   ```bash
   gh run list --repo ajoe/hibiscus.mashup --workflow plugin-repository.yml --limit 1
   ```

   Lief er nicht oder schlug er fehl: Ursache beheben und für das vorhandene Release nachholen –
   `gh workflow run plugin-repository.yml --repo ajoe/hibiscus.mashup -f tag=vX.Y.Z`.

2. **`plugin.xml` auf Pages nennt die neue Version und zeigt auf das ZIP auf Pages** (Pages braucht nach dem
   Push etwa eine Minute):

   ```bash
   curl -s https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/plugin.xml | grep -oE 'name="hibiscus.mashup" version="[^"]*"|<url>[^<]*</url>'
   ```

   Erwartet: `version="X.Y.Z"` und `<url>https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip</url>`.

3. **ZIP kommt ohne Weiterleitung** (Status 200, nicht 301/302) **und mit derselben Prüfsumme** wie im Release-Text:

   ```bash
   curl -sI https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip | head -1
   curl -s https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip | shasum -a 256 | cut -d' ' -f1 | tr a-f A-F
   ```

4. **Signatur passt zum Zertifikat** (Ausgabe „Verified OK“):

   ```bash
   cd "$(mktemp -d)"
   curl -sO https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip
   curl -sO https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip.sha1
   openssl dgst -sha1 -verify <(curl -s https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup.pem | openssl x509 -noout -pubkey) -signature hibiscus.mashup-X.Y.Z.zip.sha1 hibiscus.mashup-X.Y.Z.zip
   ```

## 9. In Jameica prüfen und abschließen

1. **Installation aus dem Repository** (Maintainer): In Jameica _Datei → Einstellungen → Plugins_ im
   Reiter „Verfügbare Plugins“ das Repository „Hibiscus.Mashup“ öffnen. Die neue Version muss angeboten werden; die
   Installation meldet „Digitale Signatur des Plugins … korrekt“ und fragt nicht nach einer fehlenden Signatur.
   Jameica neu starten. Das Ergebnis als Satz im ChangeLog des nächsten Abschnitts bzw. unter „Testvermerke“
   festhalten.
2. **Issues** (nur mit Zustimmung des Maintainers): in den Issues, die das Release betrifft, kurz schreiben, was
   geändert ist, und um eine Rückmeldung bitten (Vorlage „Abruf funktioniert“ bzw. „Fehler beim Abruf“ mit
   Diagnose-Bericht). Keine persönlichen Daten zitieren.
3. **Tabelle im Jameica-Wiki** (Speichern im Wiki: Maintainer, mit eigenem Zugang): Der Text der Seite
   [Unterstützte Banken via Scripting](https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting)
   liegt als Vorlage in [`Wiki-Banken-Tabelle.txt`](Wiki-Banken-Tabelle.txt).
   - Zuerst nachsehen, ob jemand die Seite im Wiki geändert hat, und solche Änderungen in die Vorlage übernehmen:

     ```bash
     curl -sL 'https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting&do=export_raw' | diff docs/Wiki-Banken-Tabelle.txt -
     ```

   - In der Vorlage die Zeilen der Institute anpassen, die sich mit dem Release geändert haben (Add-on, Stand,
     „ab X.Y.Z“), mit den Angaben aus „Stand der Institute“ im README und der Versions- und Testgeschichte in
     `docs/ENTWICKLUNG.md`. Bezeichnungen und Reihenfolge richten sich nach der FAQ; neue Institute ergänzen, nicht mehr
     wählbare separat als „Nicht mehr unterstützt“ mit ❌ kennzeichnen. Links in die FAQ brauchen die volle GitHub-Adresse.
   - Den ganzen Seiteninhalt im Wiki durch die Vorlage ersetzen, Vorschau prüfen, speichern. Der Vergleich oben zeigt
     danach keinen Unterschied mehr. Die Vorlage committen.

   Die FAQ verweist nur noch auf diese Tabelle. Bestätigt ein Nutzer später ein Institut, auch dort nachtragen.

4. **Nächste Version:** mit der ersten Änderung danach Schritt 1 (Version im `pom.xml`, neuer ChangeLog-Abschnitt).

## Testversion für einzelne Nutzer

Damit jemand eine Korrektur vor dem Release ausprobieren kann, z. B. mit einem Bankzugang, den der Maintainer nicht
hat. Ein Tag `vX.Y.Z-testN` genügt; `X.Y.Z` ist die kommende Version aus dem `pom.xml`, `N` zählt ab 1. Der
getaggte Commit muss nicht auf `main` liegen, aber `.github/workflows/testversion.yml` enthalten (ab 1.0.17).

```bash
git push origin HEAD
git tag -a vX.Y.Z-test1 -m "Was sich ändert und was geprüft werden soll (#NN)."
git push origin vX.Y.Z-test1
```

Der Text des Tags steht oben im Release-Text (Markdown möglich). Der Workflow „Testversion“ prüft den Tag gegen
das `pom.xml`, baut gegen die aktuelle Basis und die Mindestversion mit allen Prüfungen und legt nur bei grünem Build
eine Vorabversion (Pre-release) mit ZIP, Anleitung und SHA-256 an. Das `pom.xml` bleibt unverändert; nur im Build
heißt die Version `X.Y.Z-testN`, damit Protokoll und Diagnose-Bericht des Testers sie nennen.

Danach im Issue (nur mit Zustimmung des Maintainers) auf
`https://github.com/ajoe/hibiscus.mashup/releases/tag/vX.Y.Z-testN` verweisen. Für Tester steht das Vorgehen auch in
der [FAQ](FAQ.md#testversion-ausprobieren).

- **Andere Nutzer bekommen sie nicht:** `plugin-repository.yml` überspringt Vorabversionen, und „Latest“ bleibt das
  letzte Release. Eine Testversion deshalb nie von Hand als normales Release veröffentlichen.
- **Nächster Versuch:** neuer Tag mit `test2`; einen vorhandenen Tag nicht verschieben. Jameica vergleicht nur die
  Zahlen und erlaubt deshalb `test2` über `test1` und das fertige Release über jede Testversion. Zurück auf eine
  ältere Version geht es mit „Manuell aktualisieren…“ nicht.
- **Aufräumen** nach dem Release X.Y.Z: `gh release delete vX.Y.Z-testN --repo ajoe/hibiscus.mashup --cleanup-tag`.

## Sonderfälle

- **Eine vorbereitete Version wird nicht veröffentlicht** (so geschehen mit 1.0.10, deren Änderungen mit
  1.0.11 erschienen, und mit 1.0.20, das nur als Testversion erschien und in 1.0.21 enthalten ist): Entwurf löschen (`gh release delete vX.Y.Z --repo ajoe/hibiscus.mashup --yes`;
  bei einem Entwurf gibt es noch keinen Tag). Im ChangeLog den alten Abschnitt stehen lassen, mit
  „nicht veröffentlicht – enthalten in X.Y.Z“ statt des Datums, und im neuen Abschnitt darauf verweisen.
  Die `// Fork`-Markierungen im Code bleiben unverändert.
- **Fehler nach dem Veröffentlichen**: das Release nicht nachträglich mit einem anderen ZIP überschreiben
  (die Prüfsumme wäre dann falsch, Nutzer haben es womöglich schon geladen), sondern eine neue Version
  machen.
- **Neues Zertifikat** (Schlüssel verloren, Zertifikat läuft ab – der Workflow warnt ein Jahr vorher):
  neues Paar nach docs/ENTWICKLUNG.md „Signatur des Plugin-Repositorys“ erzeugen, Secret ersetzen, PEM-Datei auf
  `main` committen, Fingerabdruck und Gültigkeit in der FAQ („Zertifikat des Plugin-Repositorys“) ändern und im
  Release-Text deutlich ankündigen: Alle Nutzer müssen dem neuen Zertifikat einmal vertrauen.
- **Neue Mindestversion von Jameica/Hibiscus**: `plugin.xml`, die Matrix in `.github/workflows/build.yml`
  und die Angaben in AGENTS.md, README und FAQ zusammen ändern und im Release-Text deutlich nennen.
