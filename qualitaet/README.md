# Qualitätswerkzeuge (neu im Fork 1.0.10)

Alle Werkzeuge laufen in `mvn verify` (lokal und in GitHub Actions). Der Quelltext ist aus dem
Bytecode rekonstruiert und hat entsprechend viele Altlasten. Deshalb gilt überall dasselbe Prinzip:
**Was am 16.12.2026 schon da war, steht in einer Ausgangsliste (Baseline) und bricht den Build nicht
ab. Jeder neue Fund bricht ab.** Behobene Funde verschwinden aus der Liste.

| Werkzeug               | Was es findet                                                                                                                            | Wann                     | Konfiguration / Baseline                                                                           | Bericht                                                  |
| ---------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- | ------------------------ | -------------------------------------------------------------------------------------------------- | -------------------------------------------------------- |
| Maven Enforcer         | Maven < 3.10, Java < 17, Plugins ohne feste Version, SNAPSHOT-/Bereichsversionen, doppelte Abhängigkeiten, ältere Bibliothek als verlangt | `validate`               | `pom.xml`                                                                                          | Konsole                                                  |
| Error Prone            | typische Programmierfehler beim Kompilieren (ungültige reguläre Ausdrücke, verworfene Rückgabewerte, Endlosrekursion …)                  | `compile`, nur ab JDK 21 | `pom.xml` (Profil `errorprone`); Ausnahmen als `@SuppressWarnings` mit `// Fork`-Kommentar am Code | Konsole                                                  |
| SpotBugs + FindSecBugs | Fehler und Sicherheitsprobleme im Bytecode                                                                                               | `verify`                 | `spotbugs-ausschluss.xml` (passt grundsätzlich nicht), `spotbugs-baseline.xml`                     | `target/reports/spotbugs.html`, `target/spotbugsXml.xml` |
| PMD                    | Fehlerquellen im Quelltext (keine Stilregeln)                                                                                            | `verify`                 | `pmd-regeln.xml`, `pmd-baseline.properties`                                                        | `target/reports/pmd.html`, `target/pmd.xml`              |
| CPD                    | kopierter Code (ab 100 Tokens)                                                                                                           | `verify`                 | `cpd-baseline.txt`                                                                                 | `target/reports/cpd.html`, `target/cpd.xml`              |
| ArchUnit               | Architekturregeln (Finance.Websync ↔ Mashup, Institute unabhängig, kein `System.exit`, keine neuen `Thread.sleep`/Konsolenausgaben)      | `test`                   | `src/test/java/de/derrichter/build/ArchitekturTest.java`, eingefroren in `archunit/`               | Konsole                                                  |
| Urhebervermerk         | Java-Datei ohne Kopf mit Sebastian Richter (bzw. „Fremdbestandteil“)                                                                     | `test`                   | `src/test/java/de/derrichter/build/UrhebervermerkTest.java`                                        | Konsole                                                  |
| JaCoCo                 | Zeilenabdeckung der Unit-Tests                                                                                                           | `verify`                 | `jacoco.mindestabdeckung` im `pom.xml` (2,4 %)                                                     | `target/site/jacoco/index.html`                          |

Alle Berichte verlinkt die Übersichtsseite **`target/berichte.html`** (Vorlage `berichte.html` in diesem
Ordner, kopiert in `prepare-package`). In GitHub Actions liegt sie mit den Berichten im Artefakt
`qualitaet-aktuell` bzw. `qualitaet-mindestversion` des Laufs.

**Nullen in `target/spotbugsXml.xml`:** In `<FindBugsSummary>` stehen `total_classes`, `total_size` und
`referenced_classes` immer auf 0, obwohl alle Klassen geprüft werden. Das ist ein Fehler in SpotBugs
(gesehen mit 4.10.5): Entstehen HTML und XML im selben Lauf (`htmlOutput` im `pom.xml`), bekommt nur der
HTML-Bericht diese Zahlen. Die Funde stimmen, Baseline und Build nutzen die Zahlen nicht; die richtigen
Werte stehen in `target/reports/spotbugs.html`. Gemeldet als
[spotbugs#4529](https://github.com/spotbugs/spotbugs/issues/4529), Korrektur in
[spotbugs#4530](https://github.com/spotbugs/spotbugs/pull/4530) (am 31.12.2026 noch offen). Den Absatz
entfernen, sobald eine SpotBugs-Version mit der Korrektur im `pom.xml` steht.

## Was tun, wenn der Build wegen eines neuen Fundes abbricht?

1. **Beheben**, wenn es ein echter Fehler ist (im übernommenen Code mit `// Fork x.y.z: Grund`,
   siehe `AGENTS.md`, Abschnitt 1).
2. **Begründet ausnehmen**, wenn der Fund nicht zutrifft:
   - Error Prone: `@SuppressWarnings("NameDerPrüfung")` an der Methode, darüber `// Fork x.y.z: Grund`.
   - SpotBugs: Eintrag in `spotbugs-ausschluss.xml` nur für Prüfungen, die _grundsätzlich_ nicht passen;
     einzelne Stellen mit `@SuppressFBWarnings` gibt es hier nicht (keine zusätzliche Bibliothek) –
     stattdessen die Baseline neu erzeugen (unten) und im Commit begründen.
   - PMD: `// NOPMD - Grund` am Ende der Zeile.
   - ArchUnit (`Thread.sleep`, wo die Bank die Pause wirklich braucht): einmal mit
     `mvn test -Dtest=ArchitekturTest -Darchunit.freeze.refreeze=true` neu einfrieren und begründen.
3. **Nie** die Baselines von Hand ergänzen und nie `jacoco.mindestabdeckung` senken.

## Baselines neu erzeugen

Nötig, wenn ein Fund absichtlich bleibt oder sich viel Code geändert hat (z. B. Umstellung auf den
Originalquelltext). Im Projektordner:

```powershell
mvn -B verify -Pbaseline-neu
java qualitaet/BaselineErzeugen.java
```

Das Profil `baseline-neu` lässt SpotBugs ohne Baseline laufen und bricht bei keinem Fund ab;
`BaselineErzeugen.java` (läuft ohne Kompilieren, nur JDK) schreibt aus `target/spotbugsXml.xml`,
`target/pmd.xml` und `target/cpd.xml` die drei Baselines neu. Danach mit `git diff qualitaet/`
prüfen, was dazugekommen ist.

Die Liste der eingefrorenen ArchUnit-Verstöße (`archunit/`) pflegt ArchUnit selbst: Behobene Stellen
fallen beim nächsten Testlauf heraus (die Dateien ändern sich dann – mit einchecken).

## Abdeckung anheben

Nach neuen Tests den Wert aus `target/site/jacoco/index.html` (Spalte „Lines“, Gesamt) abgerundet als
`jacoco.mindestabdeckung` im `pom.xml` eintragen (z. B. 3,17 % → `0.031`).

## Vorgemerkt für später

Noch nicht eingerichtet, aber gewünscht (Stand 16.12.2026):

- **Mutationstests (PIT, `pitest-maven`)** für die getesteten Hilfsfunktionen (`finance.websync.utils`):
  zeigt, ob die Tests Fehler wirklich erkennen. Nicht im normalen Build, sondern
  auf Aufruf (`mvn org.pitest:pitest-maven:mutationCoverage`), weil es langsam ist.
- **Sicherheitslücken in Bibliotheken:** OWASP Dependency-Check (braucht einen NVD-API-Schlüssel für
  schnelle Abrufe) oder eine CycloneDX-SBOM (`cyclonedx-maven-plugin`) für die rund 42 mitgelieferten Jars,
  ausgewertet z. B. mit GitHubs Dependency-Graph.
- **Reproduzierbarer Build:** `project.build.outputTimestamp` im `pom.xml` (und im Assembly-Schritt), damit
  ZIP und SHA-256 bei gleichem Quelltext gleich bleiben; der Zeitstempel `Built-Date` im Manifest müsste
  dafür aus demselben Wert kommen.
- **CodeQL in GitHub Actions** (`github/codeql-action`, Sprache `java`, Build mit `./mvnw -DskipTests
package`): Ergebnisse im Reiter „Security“; braucht dieselben Jameica-/Hibiscus-Downloads wie `build.yml`.

## Was bewusst nicht geprüft wird

- **Stil und Formatierung** (Checkstyle, Spotless): Der rekonstruierte Code soll nicht umformatiert
  werden, damit sich die Fork-Änderungen auf den Originalquelltext übertragen lassen. `.editorconfig`
  beschreibt nur den vorhandenen Stil für neue Zeilen.
- **Warnungen von Error Prone** (mehrere Hundert, z. B. leere `catch`-Blöcke, `java.util.Date`):
  abgeschaltet; ansehen mit `mvn compile -Derrorprone.warnungen`.
- **Tests** werden von SpotBugs/PMD/CPD nicht geprüft.
