# Hinweise für die Arbeit an diesem Projekt (Menschen und KI-Assistenten)

Fork von **Hibiscus.Mashup** und **Finance.Websync** (Sebastian Richter) als ein gemeinsames
Jameica-Plugin. Projektsprache ist Deutsch (Commits, Kommentare, ChangeLog, README) – mit
korrekten Umlauten.

## 1. Der Originalquelltext kann noch kommen – alles muss übertragbar bleiben

Der Quelltext unter `src/main/java` ist **aus dem Bytecode rekonstruiert** (Vineflower 1.12.0,
siehe `docs/ENTWICKLUNG.md` „Herkunft des Quelltexts“). Es ist möglich, dass der Originalautor den echten
Quelltext später bereitstellt. Dann wird das Projekt auf diesen Quelltext umgestellt und **alle
Fork-Änderungen werden darauf neu angewendet**. Deshalb gilt:

- **Java-Änderungen klein halten.** Nur ändern, was für einen Fehler, ein Institut oder eine
  Bibliothek nötig ist. Kein Umformatieren, Umbenennen, Verschieben oder „Aufräumen nebenbei“.
- **Jede Änderung am übernommenen Code markieren:** `// Fork x.y.z: Grund` an der geänderten
  Zeile bzw. am Anfang des geänderten Blocks. Die Version ist die, in der die Änderung erscheint.
  Mit `grep -rn "// Fork" src/main/java` müssen sich alle Stellen finden lassen.
- **Neue Klassen** bekommen den „Neu im Fork“-Kopf (siehe Abschnitt 2) – sie lassen sich als
  Ganzes übernehmen.
- **Jede Änderung im `src/main/plugin/ChangeLog.txt` und, wenn sie für Nutzer sichtbar ist oder
  Bibliotheken betrifft, in `docs/ENTWICKLUNG.md`** („Änderungen gegenüber den Original-Plugins“) beschreiben –
  so, dass sie sich ohne den Fork-Code auf anderen Quelltext übertragen lässt (was, wo, warum).
- **Drei Dokumente:** Das `README.md` ist die knappe Startseite für Nutzer (Installation, Voraussetzungen,
  Umstieg, Fehler melden, Stand der Institute, Lizenz – nur das Nötigste, keine Versionsgeschichte).
  Einzelheiten für Nutzer (Sonderfälle beim Umstieg, alte Add-ons, Selenium Manager, Inhalt des
  Diagnose-Berichts) stehen in `docs/FAQ.md`. Alles für Entwickler – Bauen, Herkunft des Quelltexts,
  Plugin-Repository-Technik, Änderungsliste, Stand der Institute im Einzelnen, Testvermerke – steht in
  `docs/ENTWICKLUNG.md`. Ändert sich etwas, das Nutzer tun oder wissen müssen, auch README bzw. FAQ anpassen.
  Die Tabelle „welche Bank, welches Add-on“ steht im [Jameica-Wiki](https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting),
  nicht in der FAQ. Vorlage dafür ist `docs/Wiki-Banken-Tabelle.txt`; beim Release anpassen, ins Wiki überträgt sie der
  Maintainer (`docs/Release-Anleitung.md`, Schritt 9).
- Struktur, die es nur wegen des gemeinsamen Builds gibt (Maven, `pom.xml`, `plugin.xml`,
  Ressourcen-Ordner), bleibt bei einer Umstellung erhalten; übertragen werden die Java-Änderungen.
- Die Bereinigung mit OpenRewrite (`qualitaet/rewrite.yml`, `mvn rewrite:run`) ist verhaltensneutral und
  muss bei einer Umstellung **nicht** übertragen werden – mit Ausnahme von
  `StringLiteralEquality` (korrigiert echte `==`-Vergleiche von Strings).
- Nachträge aus den Nightlies (`// Fork 1.0.5`) stammen selbst vom Originalautor; liegt der
  Originalquelltext in der Nightly-Fassung vor, sind sie dort schon enthalten.

### Aufräumen nur bei Gelegenheit

Größere Umbauten (z. B. `Thread.sleep` durch explizite Waits ersetzen, doppelte Login-, TAN- oder
Export-Abläufe der Institute zusammenführen, `catch (Exception e)` verfeinern) **nur dann**, wenn
ein Institut **ohnehin** wegen eines Fehlers angefasst wird – und dann nur in diesem Institut:

- `Thread.sleep(...)` vor einem Klick oder einer Eingabe → `WebDriverWait` mit passender
  `ExpectedConditions` (z. B. `elementToBeClickable`); feste Pausen nur, wo die Bank sie wirklich
  braucht (Kommentar mit Grund).
- Login-/TAN-/Export-Code, der in mehreren Instituten gleich ist, erst zusammenführen, wenn das
  zweite betroffene Institut ebenfalls getestet werden kann.
- Keine Massenumbauten über alle Institute ohne Test mit echten Zugängen.

## 2. Lizenz und Kopfzeilen

- Weitergabe nur **unentgeltlich und nicht kommerziell**; Details in `docs/LICENSE-Sebastian-Richter-Projekt.md`, `docs/URHEBER-Sebastian-Richter-Projekt.md`
  und `docs/Freigabe-Sebastian-Richter-2026-12-04.md`.
- **Jede Quelldatei behält ihren Urhebervermerk** (Kommentarkopf mit Sebastian Richter). Er darf
  nicht entfernt oder gekürzt werden.
- Neue Dateien (auch Tests) bekommen diesen Kopf:

  ```java
  /*
   * Originalprojekt: The Hibiscus-Mashup Project
   * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
   * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
   * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
   * Projekt: https://github.com/ajoe/hibiscus.mashup/
   *
   * Neu im Fork: <was die Datei macht>. Nutzung, Veränderung und Weitergabe nur
   * unentgeltlich und nicht kommerziell (siehe docs/LICENSE-Sebastian-Richter-Projekt.md und docs/URHEBER-Sebastian-Richter-Projekt.md).
   */
  ```

## 3. Bauen und Testen

Voraussetzungen: JDK 17 oder neuer (für Error Prone JDK 21 oder neuer), Maven 3.10 oder neuer, eine
lokale Jameica-Installation mit Hibiscus (Jameica und Hibiscus gibt es nicht in Maven Central).

- **Maven Wrapper:** `./mvnw` (Linux/macOS, Git Bash mit `unzip`) bzw. `mvnw.cmd` (Windows) laden
  Maven 3.10.3 (mit SHA-256-Prüfung); ein installiertes Maven ab 3.10 geht ebenso. Die sieben Basis-Jars
  registriert die `pom.xml` selbst in der Phase `validate` (Executions `basis-*` des
  `maven-install-plugin`, Fork 1.0.28) – es gibt keine `build.sh`/`build.ps1` mehr.
  In Git Bash **ohne** `unzip` lädt `./mvnw` die `.tar.gz`-Fassung, deren Prüfsumme nicht passt –
  dort `mvnw.cmd` oder das installierte `mvn` nehmen. `.mvn/jvm.config` öffnet die Compiler-Pakete
  für Error Prone (unter JDK 17 wirkungslos, aber unschädlich).

- Pfade in `.mvn/maven.config` (nicht im Git; Vorlage `.mvn/maven.config.example`):
  `-Djameica.home=…` und `-Dhibiscus.home=…` (der Plugin-Ordner von Hibiscus, also
  `…/plugins/hibiscus`). Am besten die Version verwenden, mit der auch getestet wird. Liegt in `lib/swt` von Jameica
  kein Ordner `win64`, zusätzlich `-Dswt.platform=<Ordner>` (z. B. `linux64`, siehe `docs/ENTWICKLUNG.md` „Bauen“).
- `./mvnw -B verify` – kompiliert, führt die Unit-Tests aus, baut `target/hibiscus.mashup-<version>.zip`
  und prüft die Bibliotheken (siehe Abschnitt 4). Windows entsprechend mit `mvnw.cmd`.
- `./mvnw -B test` – nur die Unit-Tests. `-DskipTests` überspringt Tests **und** Bibliotheksprüfung
  (die Qualitätswerkzeuge laufen trotzdem; einzeln abschalten z. B. mit `-Dspotbugs.skip -Dpmd.skip
-Dcpd.skip -Djacoco.skip -P!errorprone`). In **PowerShell** solche Optionen einzeln **anführen**
  (`mvnw.cmd -B "-DskipTests" "-Dspotbugs.skip"`): sonst zerlegt PowerShell `-Dspotbugs.skip` in
  zwei Argumente und Maven meldet „Unknown lifecycle phase '.skip'“. In Git Bash und `cmd.exe`
  ist das nicht nötig.
- Der Selenium Manager wird im Build verkleinert (`maven-antrun-plugin`, Phase `prepare-package`):
  aus `target/lib/selenium-manager-<version>.jar` fliegen die vier Programmteile (`windows/`, `macos/`,
  `linux-x86_64/`, `linux-arm64/`, gepackt 10,9 MB) – sie bleiben unter `target/manager-programmteile/`
  liegen (jar: 10,98 MB → 87 kB; ZIP: 48,4 MB → 36,7 MB). Klassen und Lizenztexte bleiben im jar, deshalb
  braucht das **keine** Regel in `bibliotheken-pruefung.txt`. Davor sichert die Ausführung
  `selenium-manager-urspruenglich` des `maven-dependency-plugin` das unveränderte jar in `target/lib`
  (sonst läge dort nach einem Build ohne `clean` schon die verkleinerte Fassung). Beim ersten
  Browser-Abruf holt `SeleniumManagerResolver` das nötige
  Programm von Maven Central in `~/.cache/selenium/manager/<version>/`. Mit
  `-Dselenium.manager.binaries.mitliefern=true` (auch in `.mvn/maven.config`) bleibt das jar unverändert –
  z. B. zum Vergleichen oder für Bauweisen ohne Maven-Central-Zugang im Zielsystem. Beim Anheben von
  Selenium an einer neuen Version nichts weiter zu tun; `mvn -B verify` prüft das jar wie bisher.
- Der Compiler zeigt veraltete Aufrufe (`-Xlint:deprecation`). Neue Warnungen beim Anheben einer
  Bibliothek beheben (mit `// Fork x.y.z` markieren) statt sie zu unterdrücken.
- GitHub Actions (`.github/workflows/build.yml`) baut jeden Push und Pull Request gegen die
  offiziellen Pakete von willuhn.de (Jameica win64 und Hibiscus, mit SHA-256-Prüfung), und zwar in
  zwei Läufen: gegen die **aktuelle** Version und gegen die **Mindestversion** (Jameica 2.12.0,
  Hibiscus 2.12.1 – 2.12.0 gibt es nicht mehr). Bei neuer Mindestversion die Matrix in `build.yml` anpassen
  und hängt das ZIP als Artefakt an den Lauf. Der Lauf „aktuell“ nutzt Java 21 (damit Error Prone läuft),
  „mindestversion“ Java 17; beide bauen mit `./mvnw` und hängen die Berichte der Qualitätswerkzeuge an.
  So fallen neue Basisversionen früh auf (Beispiel: Hibiscus 2.14 ergänzte `getIdentifier()` in
  `Configuration`). Methoden, die erst eine neuere Basis verlangt, **ohne `@Override`** ergänzen,
  damit der Code auch gegen die Mindestversion kompiliert.
- Dependabot (`.github/dependabot.yml`) schlägt wöchentlich neue Versionen vor. Guava,
  commons-logging, PDFBox und die Jameica-/Hibiscus-Jars sind ausgenommen: Sie kommen aus der Basis.

### Qualitätswerkzeuge (Fork 1.0.10)

`mvn verify` prüft zusätzlich mit Maven Enforcer, Error Prone (ab JDK 21), SpotBugs + FindSecBugs,
PMD, CPD, ArchUnit, einer Prüfung der Urhebervermerke und JaCoCo (Mindestabdeckung). Übersicht,
Berichte und das Vorgehen bei Funden: [`qualitaet/README.md`](qualitaet/README.md). Kurz:

- Alles, was am 16.12.2026 schon im rekonstruierten Code war, steht in einer Baseline unter
  `qualitaet/` und bricht nicht ab. **Neue Funde brechen den Build ab** – beheben oder begründet
  ausnehmen; Baselines nie von Hand ergänzen, `jacoco.mindestabdeckung` nie senken.
- Echte Fehler, die ein Werkzeug im übernommenen Code findet, werden wie jede Änderung mit
  `// Fork x.y.z` markiert. Werden sie bewusst nicht behoben, kommen sie in die Tabelle in Abschnitt 6
  und die Meldung wird an der Stelle mit Begründung unterdrückt (`@SuppressWarnings` + `// Fork`).
- Bei einer Umstellung auf den Originalquelltext: Baselines mit `mvn verify -Pbaseline-neu` und
  `java qualitaet/BaselineErzeugen.java` neu erzeugen; die `@SuppressWarnings`-Stellen gehören zu den
  übertragenen Fork-Änderungen.
- Kein Stilwerkzeug (Checkstyle, Spotless) und kein Umformatieren: `.editorconfig` beschreibt nur den
  vorhandenen Stil (Java: 3 Leerzeichen, wie Vineflower).

### Unit-Tests (`src/test/java`)

- Getestet wird nur Logik ohne Bank und ohne Browser: Betrags- und Textfunktionen, Sortierung,
  Zip/Dateien, Übersetzungen der Buchungstypen und API-Meldungen. Testdaten sind **erfunden**
  (z. B. `src/test/resources/csv/n26-beispiel.csv`); niemals echte Umsätze, IBANs oder Namen
  einchecken.
- Tests laufen mit deutschem Locale und Zeitzone Europe/Berlin (siehe `argLine` im `pom.xml`).
- Bekannte Fehler des Originals werden **nicht** stillschweigend korrigiert, sondern mit einem
  Test dokumentiert (Abschnitt 6). Wer einen davon behebt, markiert die Stelle mit `// Fork`, stellt
  den Test um und trägt es im ChangeLog ein.

### Grenzen beim Testen

- Es gibt **keine Testzugänge** zu den Banken. Nur PayPal (NVP-API) kann der Maintainer selbst
  testen. Alle anderen Institute gelten nach einer Änderung als **ungetestet**, bis ein Nutzer
  den Abruf bestätigt (README „Stand der Institute“ und die Tabelle in `docs/ENTWICKLUNG.md` pflegen, Issue-Vorlage „Abruf funktioniert“).
- Das Plugin wird vom Maintainer in seiner Jameica-Installation getestet. Zugangsdaten,
  Master-Passwort und TANs gibt ausschließlich der Nutzer selbst ein.
- In Logs, Issues und Tests keine persönlichen Daten (Namen, IBAN, Kartennummern, Beträge,
  Zugangsdaten).
- Bei Fehlermeldungen nach dem **Diagnose-Bericht** fragen (Fenster „Problem melden…“ oder Menü Mashup → Diagnose-Bericht,
  README „Fehler melden“; Klassen in `hibiscus/mashup/diagnose/`). Kein Support-Paket anfordern: Es
  enthält Bildschirmfotos und Seiten der Bank mit Namen, IBAN und Umsätzen. Neue Arten persönlicher
  Daten, die im Bericht auffallen, in `DiagnoseMaskierung` ergänzen (mit Test). Den Aufbau von Seiten und Dateien beschreibt
  `finance/websync/utils/aufbau/`; lesbar bleiben nur Wörter aus `Wortschatz` – dort nie Namen oder Vornamen ergänzen.
  Bei ganz umgebauten Bankseiten um einen **Rundgang** bitten (Menü Mashup → Rundgang durch umgebaute Bankseiten…).

## 4. Bibliotheksprüfung (`BibliothekenPruefung`)

`src/test/java/de/derrichter/build/BibliothekenPruefung.java` läuft in `mvn verify` und liest
alle Klassen des Plugins (eigener Code und `target/lib`) sowie die Jars aus Jameica und Hibiscus.
Sie meldet einen Fehler, wenn

- eine Klasse, die das Plugin zur Laufzeit braucht, weder im Plugin noch in Jameica/Hibiscus
  noch im JDK steht (z. B. eine zu viel ausgeschlossene Bibliothek),
- eine Klasse aus einem „Basis“-Paket (Jameica, Hibiscus, SWT, Guava, commons-logging, PDFBox …)
  in der Basis fehlt oder zusätzlich im Plugin liegt (wegen des gemeinsamen Klassenladers gewinnt
  immer die Basis),
- eine Methode oder ein Feld, das das Plugin in der Basis aufruft, dort nicht (mehr) existiert.

Regeln stehen in `src/test/resources/bibliotheken-pruefung.txt`:

- `basis <paket>/` – Pakete, die Jameica oder Hibiscus mitliefern.
- `mitgeliefert <paket>/  <Begründung>` – Pakete, die das Plugin selbst mitliefert, bis Jameica/Hibiscus
  sie enthalten (derzeit iban-commons, Issue #14). Enthält die Basis sie, gibt es einen Hinweis
  (in GitHub Actions eine Warnung). Erst weglassen, wenn die Mindestversion sie mitbringt:
  dann `pom.xml` auf `provided`, Regel auf `basis`, Jar und Info-Datei aus `src/main/plugin/lib/` entfernen.
- `optional <paket>/  <Begründung>` – Teile von Bibliotheken, die zur Laufzeit fehlen dürfen,
  weil der betreffende Code nie aufgerufen wird. **Immer mit Begründung.** Gilt nie für den
  eigenen Plugin-Code. Nicht (mehr) benötigte Ausnahmen werden als Hinweis ausgegeben; entfernen,
  wenn sie mit allen unterstützten Jameica-/Hibiscus-Versionen erscheinen.

Beim Anheben oder Ausschließen einer Bibliothek: `mvn verify` laufen lassen, jede neue Meldung
prüfen und entweder die Bibliothek wieder aufnehmen oder eine begründete `optional`-Regel ergänzen.
Wird eine Basis-Mindestversion geändert, die Prüfung auch gegen diese Version laufen lassen.

## 5. Versionen, Releases, Veröffentlichung

- Version in `pom.xml`; Mindestversionen in `src/main/plugin-meta/plugin.xml`
  (derzeit Jameica 2.12.0+ wegen Java 17, Hibiscus 2.12.0+ als zu Jameica 2.12 passende Linie, die auch
  PDFBox und Guava mitliefert; Java 17 in `MashupSettings.getJavaMinVer`). Nicht einfach auf die neueste
  Version anheben: Jameica vergleicht nur die Zahlen, Nutzer von Nightlies und älteren stabilen Versionen
  würden sonst ausgesperrt.
- ChangeLog-Eintrag „x.y.z (… noch nicht veröffentlicht)“ bis zum Release.
- **Commit, Push, Release und Beiträge in Issues/Foren nur nach ausdrücklicher Zustimmung des
  Maintainers.** Ein Release besteht aus Tag, GitHub-Release mit ZIP und SHA-256 sowie der
  Aktualisierung des Plugin-Repositorys (`docs/ENTWICKLUNG.md` „Eigenes Plugin-Repository“). Schritt für Schritt:
  [`docs/Release-Anleitung.md`](docs/Release-Anleitung.md). Testversionen für einzelne Nutzer (Tag `vX.Y.Z-testN`)
  stehen dort ebenfalls; auch sie nur nach Zustimmung.

## 6. Bekannte Fehler aus dem Original (absichtlich nicht korrigiert)

Gefunden beim Lesen oder von Error Prone/SpotBugs (Fork 1.0.10). Nicht behoben, weil die Korrektur
ungetestet das Verhalten bei Bankabrufen ändern würde. Wer einen davon behebt: Stelle mit `// Fork`
markieren, Test bzw. `@SuppressWarnings` anpassen, ChangeLog-Eintrag, Zeile hier entfernen.

| Stelle                                              | Fehler                                                                                                                                | Warum nicht behoben                                | Test / Markierung                        |
| --------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------- | ---------------------------------------- |
| `passports/pintanweb/server/PassportImpl.getHandle` | Cast von `PassportHandleImpl` auf Hibiscus' `PassportHandle` ist unmöglich → `ClassCastException`, falls Hibiscus die Methode aufruft | richtige Umsetzung unklar; offenbar nie aufgerufen | SpotBugs-Baseline (`BC_IMPOSSIBLE_CAST`) |

Entfallen in 1.0.28: Endlosschleife am Weiter-Knopf in `postbanktask/WebPull` (Abruf ganz neu geschrieben).

Entfallen in 1.0.25: `SysUtils.getHour` und `.setDateTimeToZero` (12-Stunden-Uhr), beide ohne Aufrufer.

Behoben in 1.0.19: `hasAlreadySynced` in `Collector.run` von `dkbvisa` und `santanderconsumerbank` (jeder zweite Abruf übersprungen).

Behoben in 1.0.10 (früher hier aufgeführt): `paypal/ApiUtils.getErrorString` (ungültiger regulärer
Ausdruck), `SysUtils.parse` (28 statt 27 Zeichen), `FileSysUtils.getTheNewestFiles` (letzter Platz
`null`), `paypal/ApiPull.getTransData` (Rechnungsnummer wurde nicht bereinigt),
`DataWorker.syncDataAndAccount` (zwei `Double`-Salden als Objekte verglichen), Santander-BLZ-Erkennung
(`equals` einer Liste statt `contains`), Advanzia-Logzeile „CSV-Zeile …“ (Speicheradresse eines Arrays) –
siehe ChangeLog.
