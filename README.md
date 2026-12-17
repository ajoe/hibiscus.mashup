# Hibiscus Mashup (inkl. Finance.Websync) – ein Jameica-Plugin

> **Originalprojekt:** The Hibiscus-Mashup Project
> **Gründer und ursprünglicher Hauptentwickler:** Sebastian Richter
> **Ursprüngliche Projektseite:** https://hibiscus-mashup.derrichter.de/
> **Weiterentwicklung/Fork:** hibiscus.mashup-finance.websync
>
> Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.

## Installation über das Plugin-Repository (empfohlen)

Am einfachsten wird das Plugin direkt in Jameica aus dem Plugin-Repository dieses Projekts installiert.
Neue Versionen bietet Jameica dann ebenfalls dort an.

1. *Empfohlen:* vorher ein Backup anlegen (*Datei → Backups verwalten*).
2. In Jameica *Datei → Einstellungen → Plugins* öffnen, auf **„Repositories bearbeiten…“** klicken und diese
   Adresse hinzufügen:

   ```
   https://ajoe.github.io/hibiscus.mashup/
   ```

3. Über **„Plugins online suchen…“** das Repository „Hibiscus Mashup“ wählen und **Hibiscus Mashup**
   installieren bzw. aktualisieren.
4. Jameica fragt, ob das Plugin trotz fehlender Signatur installiert werden soll. Das ist so beabsichtigt
   (das ZIP ist nicht signiert, die Prüfsumme steht bei jedem [Release](https://github.com/ajoe/hibiscus.mashup/releases)) –
   mit „Ja“ bestätigen.
5. Jameica neu starten.

Wer vom alten Hibiscus Mashup 0.9.48 kommt, beachtet bitte auch
[Umstieg für bestehende Nutzer](#umstieg-für-bestehende-nutzer-migration): Nach dem ersten Start wird das
alte Plugin `finance.websync` entfernt, dafür ist ein zweiter Neustart nötig. Die früheren Add-ons
`hibiscus.scripting.selenium`, `.htmlunit` und `.poi` sollten deinstalliert werden. Technische Details zum
Repository stehen unter [Eigenes Plugin-Repository](#eigenes-plugin-repository).

**Ohne Repository:** `hibiscus.mashup-1.0.15.zip` unter
[Releases](https://github.com/ajoe/hibiscus.mashup/releases) herunterladen und unter *Datei → Einstellungen →
Plugins* beim Eintrag **Hibiscus Mashup** über **„Manuell aktualisieren…“** einspielen (bei einer
Erstinstallation „Neues Plugin installieren…“).

## Über dieses Projekt

Dieses Projekt führt die beiden bisher getrennt installierten Plugins

| bisher | Version | Inhalt |
|---|---|---|
| `hibiscus.mashup` | 0.9.48 (Build 625) | Oberfläche, Konten-Assistent, Sync-Backend für Hibiscus |
| `finance.websync` | 0.9.83 (Build 1177) | Web-Scraping-Bibliothek der einzelnen Institute |

zu **einem** Jameica-Plugin `hibiscus.mashup` (Version 1.0.x, aktuell 1.0.15) zusammen. Es wird mit Maven gebaut
und als normales Plugin-ZIP ausgeliefert.

**Häufige Fragen:** Eine aktualisierte, gekürzte Übernahme der Website-FAQ des Originals – was für den
Fork noch gilt, was entfällt oder ersetzt ist, Hinweise zu PayPal und zum Support über GitHub-Issues –
steht in [`docs/FAQ.md`](docs/FAQ.md) und liegt dem Plugin-ZIP bei.

## Lizenz und Bedingungen

Ursprünglich CC BY-NC-ND 4.0. Am 04.12.2026 hat Sebastian Richter das Projekt eingestellt und
ergänzend freigegeben
([Forenbeitrag](https://scripting-forum.derrichter.de/viewtopic.php?f=34&t=1680&start=20#p11729)):

* Nutzen, Untersuchen, **Verändern** und Weiterentwickeln ist erlaubt.
* Weitergabe und Veröffentlichung (auch auf GitHub/GitLab) **nur unentgeltlich und nicht kommerziell**.
* Der Urhebervermerk muss in **jeder** Quelldatei erhalten bleiben (ist in allen Dateien unter
  `src/` eingetragen) und darf in Forks nicht entfernt werden.
* Für mitgelieferte Bibliotheken gelten deren eigene Lizenzen (`src/main/plugin/lib/`).

Details:
* [`LICENSE.md`](LICENSE.md) – aus Original-Lizenz und Freigabe abgeleitete Lizenz dieses Projekts
* [`URHEBER.md`](URHEBER.md) – Urheber, Fremdbestandteile, Marken/Logos
* [`docs/Freigabe-Sebastian-Richter-2026-12-04.md`](docs/Freigabe-Sebastian-Richter-2026-12-04.md) – Inhalt des Forenbeitrags
* [`src/main/plugin/LICENSE.txt`](src/main/plugin/LICENSE.txt) – Original-Lizenzhinweis CC BY-NC-ND 4.0

Alle vier Dateien liegen auch im Plugin-ZIP.

## Herkunft des Quelltexts

Der Quelltext ist **aus dem Bytecode rekonstruiert** (Vineflower 1.12.0) – Kommentare und lokale
Variablennamen des Originals fehlen. Die Original-Metadaten (beide `plugin.xml`, ChangeLogs,
Lizenztexte) liegen unverändert in [`original/`](original/).

Änderungen gegenüber dem Dekompilat sind im Code mit `// Fork:` markiert bzw. unten aufgeführt.

Grundlage sind die **Stable-Versionen** (Mashup 0.9.48, Websync 0.9.83). Die danach nur als Nightly
veröffentlichten Änderungen (Mashup 0.9.48-nightly, Websync 0.9.83-nigthly) sind seit **1.0.5**
übernommen. Ermittelt wurden sie so: Klassen beider Stände byteweise vergleichen (3 bzw. 16 geänderte
Klassen), beide Stände mit Vineflower dekompilieren und die Quelltexte vergleichen, dann die
Unterschiede von Hand in den umgebauten Fork-Code übertragen (Markierung `// Fork 1.0.5`).

## Bauen

Voraussetzungen: JDK 17 oder neuer (JDK 21 oder neuer, damit auch Error Prone prüft), Maven 3.9 oder
neuer – oder der mitgelieferte Maven Wrapper (`mvnw.cmd` bzw. `./mvnw`, lädt Maven 3.10.3) –, eine lokale
Jameica-Installation mit Hibiscus.

Jameica und Hibiscus liegen nicht in Maven Central und werden zum Kompilieren aus der
lokalen Installation gelesen. Die Pfade stehen in `.mvn/maven.config` (Vorlage:
`.mvn/maven.config.example`) oder werden per `-D` übergeben:

```powershell
mvn package "-Djameica.home=C:/Program Files/jameica" "-Dhibiscus.home=C:/Users/<name>/.jameica/plugins/hibiscus"
```

`mvn verify` baut zusätzlich die Unit-Tests und prüft die Bibliotheken gegen die angegebene
Jameica-/Hibiscus-Installation (siehe [AGENTS.md](AGENTS.md), Abschnitt 3 und 4). Seit 1.0.10 laufen
dabei auch die Qualitätswerkzeuge (Maven Enforcer, Error Prone, SpotBugs mit FindSecBugs, PMD, CPD,
ArchUnit, JaCoCo); vorhandene Funde stehen in Ausgangslisten, nur neue brechen ab – siehe
[qualitaet/README.md](qualitaet/README.md).

Ergebnis: `target/hibiscus.mashup-<version>.zip`

```
hibiscus.mashup/
├── plugin.xml
├── hibiscus.mashup.jar        ← Klassen aus beiden Plugins
├── lib/                       ← alle Bibliotheken: Selenium 4.55 (Selenium Manager ohne die
│                                 Programmteile für vier Betriebssysteme – siehe „Browser und
│                                 Treiber“), HtmlUnit 5.9, Apache POI 6.0, commons-lang3/-text/-io/
│                                 -compress, json, opencsv u. a. (37 JARs)
├── updates/update0002.class   ← Datenbank-Update der Mashup-DB
├── sql/                       ← h2-create.sql, mysql-create.sql
├── img/                       ← Icons und Institutslogos beider Plugins
├── resources/                 ← Schriften, Chrome-Erweiterungen
├── LICENSE.txt
└── ChangeLog.txt
```

Weitere Maven-Properties: `plugin.url` (Download-URL des ZIPs für das Repository),
`plugin.homepage`, `plugin.buildnumber` und `selenium.manager.binaries.mitliefern`
(`true` = Selenium Manager mitsamt den Programmteilen aller vier Betriebssysteme mitliefern).

## Umstieg für bestehende Nutzer (Migration)

### Was muss migriert werden? – Nichts.

| Daten | Ort | Beim Umstieg |
|---|---|---|
| Non-HBCI-Konten, Umsätze, Salden | Hibiscus-Datenbank (`<Benutzerordner>/hibiscus/h2db`) | bleiben; die Konten verweisen per Klassenname auf `de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeBackend` – der Name ist unverändert |
| Kontooptionen (Benutzername, Kreditkarten-Nr., Camouflage-Modus …) | Meta-Werte am Konto in der Hibiscus-Datenbank | bleiben |
| Mashup-Einstellungen | `<Benutzerordner>/cfg/de.derrichter.hibiscus.mashup.*.properties` | bleiben (Dateiname = Klassenname, unverändert) |
| Mashup-Datenbank | `<Benutzerordner>/hibiscus.mashup/h2db/mashup` | bleibt; enthält ohnehin nur die Versionstabelle |
| Mashup-Arbeitsordner (`passports/`) | `<Benutzerordner>/hibiscus.mashup/` | bleibt (Arbeitsordner = Plugin-Name, unverändert) |
| Plugin-Ordner `plugins/hibiscus.mashup`, `plugins/finance.websync` | nur Programmdateien | werden ersetzt bzw. entfernt |

Deshalb heißt das neue Plugin weiterhin **`hibiscus.mashup`** und behält alle Paket- und Klassennamen.
Jameica behandelt es wie ein Update von 0.9.48 auf 1.0.x. **Ein Umbenennen von Plugin oder Paketen
würde diese Verknüpfungen brechen** und eine echte Datenmigration erfordern.

### Ablauf für den Anwender

1. *Empfohlen:* unter *Datei → Backups verwalten* ein Backup anlegen.
2. Neue Version einspielen – **nicht** über *Neues Plugin installieren…*: Das lehnt Jameica für
   ein schon installiertes Plugin immer ab („Das Plugin ist bereits installiert.“). Stattdessen:
   * *Datei → Einstellungen → Plugins*, das installierte **Hibiscus Mashup** auswählen und
     **„Manuell aktualisieren…“** klicken, dann `hibiscus.mashup-1.0.15.zip` (bzw. die aktuelle Version) wählen, **oder**
   * bei geschlossenem Jameica die ZIP-Datei in den Ordner `<Benutzerordner>/updates/` kopieren,
     **oder**
   * das Update aus dem [Plugin-Repository](#installation-über-das-plugin-repository-empfohlen) beziehen
     (*Plugins online suchen*).

   Jameica spielt das ZIP beim nächsten Start ein und ersetzt dabei den alten Plugin-Ordner.
3. **Jameica neu starten.** Jameica ersetzt `hibiscus.mashup`. Mashup findet das alte Plugin
   `finance.websync`, setzt in dessen Ordner den Jameica-Löschmarker `.deletemarker` und meldet:
   *„… wurde automatisch zum Entfernen vorgemerkt … Bitte starten Sie Jameica neu.“* In dieser Sitzung bleibt Mashup absichtlich
   inaktiv, damit nicht zwei Klassenstände gleichzeitig laufen.
4. **Jameica ein zweites Mal neu starten.** Jameica löscht den Ordner `plugins/finance.websync`
   beim Start, danach läuft Mashup normal mit allen bisherigen Konten.

Die bisherigen Versionen stehen im Jameica-Log (`tools/UpdateNotice`): die von `finance.websync`
beim Start, an dem das alte Plugin gefunden wird, die von `hibiscus.mashup` beim ersten
erfolgreichen Start nach dem Update. Ist es jeweils die letzte Original-Version
(`hibiscus.mashup` 0.9.48, `finance.websync` 0.9.83), erscheint sie nur als DEBUG; jede andere
Version erscheint als WARN mit dem Hinweis, dass dieser Umstieg nicht getestet ist.

Das alte Plugin muss also **nicht von Hand gelöscht werden**. Ausnahme: Liegt `finance.websync` im
schreibgeschützten Programmordner von Jameica (System-Plugin-Ordner), kann der Marker nicht gesetzt
werden; dann nennt die Meldung den Ordner, und er muss mit Administrator-Rechten gelöscht werden.
Ein „Deaktivieren“ ohne Löschen kennt Jameica nicht – nur Deinstallieren bzw. den Löschmarker.

Wer `finance.websync` vorher selbst deinstalliert (*Datei → Einstellungen → Plugins*), spart den
zweiten Neustart. Das geht erst **nach** dem Installieren des neuen Mashup, weil die alte Version
0.9.48 `finance.websync` zwingend voraussetzt.

## Voraussetzungen für den Bank-Abruf

Alle Java-Bibliotheken sind im Plugin enthalten oder kommen aus Jameica bzw. Hibiscus.
Zusätzliche Plugins sind **nicht** mehr nötig.

| Komponente | nötig? | wofür |
|---|---|---|
| Jameica ≥ 2.12.0 mit Java ≥ 17 | **ja** | Plattform (ab 1.0.7; HtmlUnit 5 und POI 6 brauchen Java 17, Jameica selbst seit 2.12) |
| Hibiscus ≥ 2.12.0 | **ja** | Konten, Umsätze; liefert auch Guava 31.1 und PDFBox 3.0 mit. Getestet mit 2.12.4 und 2.14.0 (Nutzer) sowie 2.14.0 (CI) |
| Google Chrome **oder** Microsoft Edge | **ja** bei Browser-Instituten | der eigentliche Browser; fehlt beides, lädt Selenium Manager „Chrome for Testing“ von Google |
| `hibiscus.scripting.selenium`, `.htmlunit`, `.poi`, `.chromedriver` | **nein** | stecken jetzt im Plugin bzw. werden durch Selenium Manager ersetzt |
| `hibiscus.scripting.browserupproxy`, `.geckodriver`, `.phantomjsdriver`, `.pdfbox` | **nein** | nicht mehr verwendet |
| Suresse Direkt Bank | – | braucht keinen Browser (JSON-API) |

Die alten Add-ons `hibiscus.scripting.selenium`, `.htmlunit` und `.poi` sollten ab 1.0.7
deinstalliert werden (*Datei → Einstellungen → Plugins*): Sie enthalten ältere Versionen derselben
Bibliotheken, die im gemeinsamen Jameica-Classloader sonst vor denen dieses Plugins gefunden werden
können. Bis 1.0.6 waren die Versionen identisch. **Seit 1.0.13** meldet das Plugin beim Start im
Protokoll (`~/.jameica/jameica.log`), welche dieser Add-ons noch gefunden wurden – mit `WARN`, wenn
`hibiscus.scripting.selenium`, `.htmlunit` oder `.poi` dabei sind. Der Diagnose-Bericht (ab 1.0.12) zeigt
sie seit 1.0.13 in der Zeile „Frühere Add-ons“ und sagt bei Selenium, aus welcher Datei die Klassen
tatsächlich kommen.

Für eine Fehlermeldung genügt ein Blick in die Plugin-Ordner (`~/.jameica/plugins`, bei Windows
`C:\Users\<Name>\.jameica\plugins`):

```bash
ls ~/.jameica/plugins/                                        # was ist überhaupt installiert?
grep -o 'version="[^"]*"' ~/.jameica/plugins/*/plugin.xml      # Versionen aller Plugins und Add-ons
ls ~/.jameica/plugins/hibiscus.mashup/lib | grep -i selenium   # 4.55.0 → Fork 1.0.7 oder neuer
```

Fehlt in der letzten Zeile ein Selenium-Jar, wird das Plugin aus dem Original (0.9.x) stammen. Steht dort
ein Add-on-Ordner mit älterer Version, sollte er deinstalliert und Jameica neu gestartet werden.

### Browser und Treiber

* Der Treiber (`chromedriver` bzw. `msedgedriver`) wird von **Selenium Manager** passend zur
  installierten Browserversion ermittelt und bei Bedarf in `~/.cache/selenium` geladen. Eine eigene
  Download- und Prüfsummenlogik (früher über `scripting-updates.derrichter.de`) gibt es nicht mehr.
* **Windows 7 und älter wird nicht unterstützt:** Der Selenium Manager startet dort nicht
  (Programmabbruch mit Exit-Code -1073741819), und Google Chrome (seit Version 110) bzw. Microsoft Edge
  gibt es für Windows 7 ebenfalls nicht mehr in aktuellen Versionen. Das Plugin erkennt Windows 7, lädt
  den Selenium Manager dann nicht herunter und erklärt die Lage in Protokoll, Fortschrittsanzeige und
  Fehlermeldung (seit 1.0.13, Issue #20). Browser-Abrufe (z. B. N26) setzen ein neueres Windows voraus.
* **Seit 1.0.9** ist das *Programm* des Selenium Managers nicht mehr im Plugin-ZIP enthalten – es
  kommt beim ersten Browser-Abruf. Grund: das jar `selenium-manager-<Version>.jar` liefert das
  Programm viermal aus – für Windows, macOS, Linux x86_64 und Linux arm64 – gepackt 10,9 MB, also rund
  ein Viertel des Plugin-ZIPs (48,4 MB). Im Build werden diese vier Ordner aus dem jar entfernt
  (Klassen und Lizenztexte bleiben enthalten, das jar wiegt dann nur noch 87 kB), und
  `SeleniumManagerResolver` holt die für das eigene Betriebssystem nötige Datei von Maven Central nach
  `~/.cache/selenium/manager/<Selenium-Version>/` – genau dorthin, wo Selenium sie selbst sucht. Geladen
  wird dafür das unveränderte jar (11,0 MB); behalten wird nur das eigene Programm (3,8 MB unter
  Windows). Das geschieht einmal je Selenium-Version – danach bleibt es wie bisher. Das Plugin-ZIP ist
  damit 36,7 MB groß; die weiteren in 1.0.9 entfallenen Bibliotheken (siehe „Kleinere Bibliotheken“)
  bringen es auf 32,2 MB. `mvn -B package -Dselenium.manager.binaries.mitliefern=true` lässt das jar
  unverändert; die vier Programmteile liegen bei jedem Build unter `target/manager-programmteile/`.
* Voraussetzungen dafür sind nur ein Zugang zu `repo1.maven.org` und der dortigen Datei
  `selenium-manager/<Version>/selenium-manager-<Version>.jar` nebst `.sha256` (die Prüfsumme wird
  kontrolliert). Der in den Jameica-Einstellungen hinterlegte Proxy wird benutzt.
* Klappt das Nachladen nicht (kein Zugang zu Maven Central, Spiegel, eigene Vorgaben), hilft eines von drei Dingen:
  * `selenium.manager.url=https://<spiegel>/` in
    `<Benutzerordner>/cfg/de.derrichter.finance.websync.connector.BrowserFactory.properties` – der
    Spiegel muss die Dateien wie Maven Central enthalten (`<Version>/selenium-manager-<Version>.jar`
    und dieselbe Datei mit Endung `.sha256`);
  * `SE_MANAGER_PATH=<pfad>` als Umgebungsvariable: Selenium benutzt das dort angegebene Programm
    direkt, das Plugin lädt dann nichts herunter;
  * die Datei von Hand in `~/.cache/selenium/manager/<Selenium-Version>/` ablegen (Windows:
    `selenium-manager.exe`, sonst `selenium-manager`) – z. B. aus `target/manager-programmteile/`
    eines eigenen Builds.
* Ein Fehlversuch behindert den Abruf nicht: Das Plugin schreibt nur einen Hinweis ins Protokoll
  (`[WebSync:SeleniumManager]`) und überlässt Selenium das Suchen – wie vor 1.0.9.
* Reihenfolge: zuerst Chrome, bei Fehlschlag Edge. Festlegen lässt sich das in
  `<Benutzerordner>/cfg/de.derrichter.finance.websync.connector.BrowserFactory.properties`
  mit `browser=auto` (Standard), `browser=chrome` oder `browser=edge`.
* Standardmäßig läuft der Browser unsichtbar (`--headless=new`). Zur Fehlersuche lässt er sich unter
  *Datei → Einstellungen → Mashup* mit „Browser sichtbar starten (zur Fehlersuche)“ für alle Konten
  sichtbar starten (ab 1.0.8, gespeichert als `visible=true` in derselben `.properties`-Datei).
* Der Netzwerk-Mitschnitt (früher BrowserUp-Proxy, nur Santander) läuft jetzt über das
  Chrome-DevTools-Protokoll des Browsers selbst.
* Downloads der Banken landen in `<temp>/chromedriver-downloads`, das Treiber-Log in
  `<Benutzerordner>/chromedriver.log` (Jameica-Arbeitsordner).

## Eigenes Plugin-Repository

Der Fork liefert sein Plugin-Repository über **GitHub Pages** aus – gehostet im
verwaisten Branch `repository` (ohne gemeinsame Historie mit `main`). Die
Workflow `.github/workflows/plugin-repository.yml` hält ihn aktuell: beim
Veröffentlichen eines Releases (und manuell über *Actions → Plugin-Repository →
Run workflow*) nimmt sie `src/repository/repository.xml` aus dem Standard-Branch
(`main` – der Release-TAG kann älter sein als die Vorlage), entnimmt die
`plugin.xml` aus dem Release-ZIP und pusht beides zusammen mit dem ZIP auf den
Branch `repository`:

```
https://ajoe.github.io/hibiscus.mashup/repository.xml
https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/plugin.xml
https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip
```

Die `<url>` der `plugin.xml` auf Pages schreibt der Workflow auf das ZIP daneben um; von dort lädt es
Jameica. Das ZIP muss auf Pages liegen: Jameica folgt beim Herunterladen keiner Weiterleitung auf einen
anderen Host, und der Download aus einem GitHub-Release wird immer auf `release-assets.githubusercontent.com`
weitergeleitet (Fehler „got cross-origin HTTP redirect, not permitted for security reasons“, so bei 1.0.15
geschehen; behoben mit dem Workflow aus 1.0.16). Der Branch besteht immer aus genau einem verwaisten Commit
mit dem aktuellen ZIP und wird bei jedem Lauf ersetzt (`push --force`), damit seine Historie nicht mit jedem
Release um ein ZIP wächst; ältere Fassungen gibt es in den GitHub-Releases. **Keine** `.sha1`-Dateien und **kein**
Zertifikat: sonst verlangt Jameica eine verifizierte Repository-Signatur und
die Installation schlägt fehl. Ohne `.sha1` fragt Jameica beim interactiven
Installieren „… wurde vom Herausgeber nicht signiert. Möchten Sie es dennoch
installieren?“ – so ist es beabsichtigt.

**Einmalige Einrichtung:** Der Branch `repository` muss zuerst durch einen Lauf
des Workflows entstehen (zum Testen *Actions → Plugin-Repository → Run
workflow*, oder ein Release veröffentlichen). Danach die Quelle in den
Repository-Einstellungen (*Settings → Pages*) auf Branch `repository` stellen.

Für dieses Repository ist beides erledigt (seit 17.12.2026): Quelle ist Branch `repository`, der Index liefert 1.0.15. Beachte beim nächsten Release: `release: published` startet den Workflow nur, wenn die Datei zu diesem Zeitpunkt schon auf `main` liegt – war sie erst nach dem Veröffentlichen da, den Lauf manuell anstoßen (`gh workflow run plugin-repository.yml --repo ajoe/hibiscus.mashup -f tag=vX.Y.Z`).

**In Jameica einbinden:** *Datei → Einstellungen → Plugins* → „Repositories
bearbeiten…“ → die URL `https://ajoe.github.io/hibiscus.mashup/` eintragen.
Jameica findet das Plugin dann beim Suchen nach Updates und bietet es an.

Der allgemeine Aufbau – wie `repository.xml`, `plugin.xml` und das ZIP
zusammenwirken und wie Jameica sie ausliest – steht im
[Jameica-Wiki](https://www.willuhn.de/wiki/doku.php?id=develop:repository); die
Vorlage liegt unter `src/repository/repository.xml`. Wer das ZIP selbst
ausliefert statt über GitHub-Releases, setzt beim Build `-Dplugin.url=…`.

## Änderungen gegenüber den Original-Plugins

**Zusammenführung**
* `plugin.xml`: nur noch `<import plugin="hibiscus">`; Version 1.0.0; Lizenzzeile ergänzt.
* `HibiscusMashup` (Konstruktor): statt „finance.websync muss installiert sein" jetzt
  `LegacyWebsyncRemover` (neu): merkt ein noch vorhandenes `finance.websync` per `.deletemarker`
  zum Löschen beim nächsten Start vor.
* `WebSynchronizeBackend`, `InfoDialog`: Versionsinfo von Finance.Websync aus `hibiscus.mashup.jar`.

**Stufe 1 – entfernt**
* Archiv-Code (`_archiv`), Firefox/GeckoDriver, PhantomJS, BrowserUp-Proxy.
* Eigener Chromium-/ChromeDriver-Download samt Prüfsumme von derrichter.de, Entpacker für
  dmg/tar/tar.gz/tar.bz2, alle Versionsprüfungen der Add-ons (`utils/check/*` außer Java).
* Selbst-Installer, eigene Update-Suche, Repository-Browser und Forums-Links im Menü.
* Datei-Migration aus Hibiscus-Scripting-Zeiten, die fremde Skripte löschte und Jameica-
  Konfigurationsdateien umschrieb. Die Normalisierung der Kontodaten (`Migration.runOnDBobjects`)
  bleibt.
* Ungenutzte Klassen (`OnlineUtils`, `SecurityUtils`, `ObjectFactory`, `RequestMethod`,
  `ImageUtils`, alte Postbank-Seite `*_oldSite`, ungenutzte `InstitutOptions_*`).

**Stufe 2 – Bibliotheken und Browser**
* Selenium, HtmlUnit, POI und alle kleinen Bibliotheken liegen in `lib/` des Plugins (bis 1.0.6
  gleiche Versionen wie in den bisherigen Add-ons; ab 1.0.7 neuere, siehe unten).
* Ab 1.0.7 auf aktuelle Versionen angehoben (Stand 15.12.2026): Selenium 4.31 → 4.55,
  HtmlUnit 4.4 → 5.9, POI 5.3 → 6.0.1, dazu commons-lang3/-text/-codec/-io/-compress/-validator,
  json, jsoup, opencsv, word-wrap, guava-mini. Dafür ist jetzt Java 17 nötig (HtmlUnit 5, POI 6).
  (`commons-validator`, `jsoup`, `word-wrap` und `guava-mini` entfallen ab 1.0.9 wieder – siehe
  „Kleinere Bibliotheken“.)
  Einzige Codeänderung: In `ZipFileUtils` ist `ArchiveException` ab commons-compress 1.28 eine
  `IOException`. `commons-exec`, `commons-net` und Brotli werden nicht mehr gebraucht; neu sind
  JetBrains-`annotations` (von Selenium).
* Ab 1.0.3 nicht mehr enthalten, weil nicht benötigt: Byte Buddy (nur für Seleniums `Augmenter`
  und `WebDriverDecorator`; der Netzwerk-Mitschnitt nutzt `HasCdp` direkt) und `commons-math3`
  (nur für die Formelberechnung in POI; das Plugin liest nur Zellwerte). Ausschlüsse in `pom.xml`.
* Ab 1.0.8 nicht mehr enthalten, weil nicht benötigt: die 11 OpenTelemetry-Artefakte von
  `selenium-remote-driver` (rund 1 MB). Die einzigen OpenTelemetry-Aufrufe von Selenium sitzen im
  `enableTracing`-Zweig der `RemoteWebDriver(URL,…)`-Konstruktoren (Property
  `webdriver.remote.enableTracing`); das Plugin baut nur lokale `ChromeDriver`/`EdgeDriver` mit
  fertigem `CommandExecutor` und erreicht diesen Zweig nie. Die 8 Tracing-Klassen von Selenium
  bleiben im Jar; `io/opentelemetry/` ist in der Bibliotheksprüfung als entbehrlich dokumentiert.
* Ab 1.0.6 aus der Basis genommen statt mitgeliefert: Guava (Hibiscus, `guava-31.1-jre`, samt
  `failureaccess`) und `commons-logging` (Jameica, 1.2). Alle Jars landen in **einem** gemeinsamen
  Classloader in der Reihenfolge Jameica → Hibiscus → Plugin, die erste gefundene Klasse gewinnt.
  Die eigenen Kopien wurden deshalb schon vorher größtenteils verdeckt. Selenium 4.31 brauchte aus
  Guava nur `Function` und `Joiner`, Selenium 4.55 (ab 1.0.7) nur noch `MediaType.OCTET_STREAM`;
  alles gibt es in 31.1. Entfallen sind auch Guavas Begleit-Jars. In `pom.xml` als `provided`.
  `jspecify` war in 1.0.6 ebenfalls ausgeschlossen, ist ab 1.0.7 aber wieder enthalten, weil
  `selenium-json` 4.55 die Annotation `@Nullable` zur Laufzeit abfragt.
* Nicht aus der Basis nutzbar: Hibiscus' `httpclient5` (HtmlUnit braucht – auch in der neuesten
  Version 5.9 – `httpclient` 4.5 im Paket `org.apache.http`, fest verbaut in `WebClient`, `Cookie`,
  `XMLHttpRequest`), Jameicas Rhino (HtmlUnit nutzt den eigenen Fork `htmlunit-core-js`),
  `commons-lang` 2 und `commons-collections` 3 (andere Pakete als lang3/collections4).
* Neu: `connector/BrowserFactory` + `BrowserOptions` – ein einziger Startpunkt für alle
  26 Sammler/Überweisungen (vorher je ein eigener Block mit Gecko-/Chrome-/Proxy-Varianten).
  Chrome oder Edge, Treiber über Selenium Manager, Proxy aus den Jameica-Einstellungen,
  Camouflage-Modus (gepatchter Treiber, Buster-Erweiterung) unverändert.
* Neu: `connector/NetworkCapture` – liest Netzwerk-Antworten über das DevTools-Protokoll
  (ersetzt den HAR-Mitschnitt von BrowserUp).
* commons-lang 2 → commons-lang3.

**Stufe 3 – Logger und Dialoge**
* Rund 1 400 Aufrufe der Form `Method LogInfo = externalLogger.getMethod("info", …);
  LogInfo.invoke(LogInfo, …)` sind jetzt direkte Aufrufe von `Logger`, `WebProgressMonitor` und
  `WebDialogs`. Die Parameter `Class<?> externalLogger/-ProgressMonitor/-DialogInterface` sind aus
  allen Methoden entfernt, `WebLogger` ist entfallen.
* Die Fehlerbehandlung der Dialoge fängt jetzt die eigentliche Ausnahme statt
  `InvocationTargetException` (sonst wäre ein Abbruch durch den Benutzer nicht mehr erkannt worden).
* Nur der Login-Aufruf in `crossover/interact/Auth` bleibt reflektiv (wählt die Institutsklasse
  zur Laufzeit) – mit angepassten Parameterlisten.

**Code-Qualität**
* OpenRewrite-Rezept `rewrite.yml` (ausführen mit `mvn rewrite:run`): u. a. String-Vergleiche
  mit `==` korrigiert (z. B. Proxy-Erkennung `sysProxyInfoHTTP == "DIRECT"`), unnötige Casts,
  Klammern und Variablen, ungenutzte Importe, Diamond-Operator, `@Override`.
* Decompiler-Namen (`var123`, `catch (Exception var45)`) durch sprechende Namen ersetzt.
* `int varNNN = false;` → `boolean`, fehlende Generics-Casts, Unboxing in `DataWorker`,
  Superkonstruktor in `WebSyncJobGroup`.

**Fehlerbehebung PayPal** (`institute/paypal/ApiPull`, `ApiUtils`)
* Absturz `StringIndexOutOfBoundsException` beim letzten Feld der NVP-Antwort behoben.
* `STARTDATE`/`ENDDATE` als echtes UTC im ISO-8601-Format (vorher Lokalzeit, 12-h-Uhr, ohne Füllnullen).
* `L_SEVERITYCODE0` wird korrekt abgeschnitten.

**Qualitätssicherung (1.0.8)**
* Unit-Tests in `src/test/java` (JUnit 6) für Logik ohne Bank und Browser: Betrags- und
  Textfunktionen, Sortierung der Umsätze, Zip/Dateien, N26-Buchungstypen (mit erfundener
  Beispiel-CSV), Übersetzung der PayPal-Meldungen. Bekannte Fehler des Originals sind dort
  dokumentiert, aber nicht korrigiert (Liste in [AGENTS.md](AGENTS.md)).
* Bibliotheksprüfung in `mvn verify` (`de.derrichter.build.BibliothekenPruefung`): meldet Klassen,
  die zur Laufzeit fehlen würden, Klassen, die doppelt in Plugin und Basis liegen, sowie Methoden
  und Felder, die das Plugin in Jameica/Hibiscus aufruft, die es dort nicht gibt. Dabei fiel auf,
  dass PDFBox erst ab Hibiscus 2.10.21 mitgeliefert wird. Die Mindestversion ist jetzt Hibiscus 2.12.0:
  Das ist die zu Jameica 2.12 gehörende Hibiscus-Linie; ältere 2.10.x auf Jameica 2.12 sind ungetestet.
* GitHub Actions baut jeden Push gegen die aktuellen offiziellen Jameica-/Hibiscus-Pakete und gegen
  die Mindestversion (Jameica 2.12.0, Hibiscus 2.12.1);
  Dependabot meldet neue Bibliotheksversionen; Issue-Vorlagen für Fehler und Erfolgsmeldungen.
* GitHub Actions übermittelt den Abhängigkeitsgraphen seit 1.0.14 selbst (Schritt im Lauf „aktuell“, damit
  Dependabot die Bibliotheken aus Maven Central inklusive ihrer Übergangsabhängigkeiten sieht). Grund: Githubs
  eigene Funktion „Automatic dependency submission“ führte bei jedem Push ein nacktes `mvn validate` aus, das
  die Jameica-/Hibiscus-Jars nicht findet (nicht in Maven Central, Pfade aus `.mvn/maven.config` nicht in Git)
  und deshalb fehlschlug; sie ist in den Repository-Einstellungen ausgeschaltet.
* Sechs veraltete Bibliotheksaufrufe ersetzt (`FileSysUtils`, `ZipFileUtils`, `// Fork 1.0.8`).
* Hibiscus 2.14: `Configuration` hat dort die neue Methode `getIdentifier()`; `PinTanWebConfigImpl`
  implementiert sie jetzt (Pfad der Konfigurationsdatei, wie Hibiscus' eigener PIN/TAN-Zugang).
  Aufgefallen beim ersten Build gegen die aktuellen Pakete von willuhn.de.
* Jameica 2.14: `Application.getBuildnumber()` ist veraltet und liefert immer 1, die Build-Nummer
  von Hibiscus ist dort `null`. Die Zeile „System-Info“ im Synchronisierungsprotokoll
  (`WebSynchronizeBackend`) nennt bei Jameica und Hibiscus deshalb nur noch Version und Build-Datum.
* IBAN-Zerlegung mit **iban-commons** statt OBanToo (Issue #14): Hibiscus hat OBanToo ab 2.14.0
  durch iban-commons ersetzt und liefert das OBanToo-Jar nur noch übergangsweise mit. Betroffen waren
  Konto-Assistent und Kontoanlage (BLZ und Kontonummer aus der eingegebenen IBAN) sowie der Umsatzabruf
  von DAB BNP Paribas und Santander (Gegenkonto). Die Hilfsklasse `utils/IbanTeile` liefert die Teile
  wie bisher (Kontonummer ohne führende Nullen); ein Vergleich über alle 126 Länder zeigte für
  Deutschland, Österreich, die Schweiz u. a. gleiche Ergebnisse, für Länder mit Filialnummer (z. B.
  FR, IT, ES, GB) trennt iban-commons Bank, Filiale und Konto richtig, wo OBanToo sich verzählte.
  Das Plugin liefert iban-commons (Apache 2.0, ca. 0,2 MB) selbst mit, Regel `mitgeliefert` in
  `bibliotheken-pruefung.txt`. Hibiscus 2.14.0 enthält iban-commons 1.8.14 (dieselbe Version) selbst;
  die Prüfung meldet das als Hinweis (in GitHub Actions als Warnung), mit Hibiscus 2.14 wird die Kopie aus
  Hibiscus verwendet. Weil Hibiscus 2.12.x es noch nicht mitbringt, bleibt es im Plugin, bis die
  Mindestversion Hibiscus 2.14 ist (dann `pom.xml` auf `provided`, Regel auf `basis`).

**Browser sichtbar starten (1.0.8)**, [#6](https://github.com/ajoe/hibiscus.mashup/issues/6):
* Die Original-Plugins starteten den Browser immer unsichtbar. Neu ist ein Reiter „Mashup“ in Jameicas
  Einstellungen (`gui/ext/EinstellungenExtension`, in `plugin.xml` als Erweiterung von
  `de.willuhn.jameica.gui.internal.views.Settings`, gespeichert über `SettingsChangedMessage`) mit dem
  Schalter „Browser sichtbar starten (zur Fehlersuche)“. Ist er gesetzt, lässt `BrowserFactory.start` bei
  allen Instituten `--headless` weg und meldet das im Fortschrittsfenster und im Log. Übertragbar auf
  anderen Quelltext: an der Stelle, an der der Browser seine Startargumente bekommt, `--headless`
  abhängig von einer globalen Einstellung weglassen.

**Eigener .xlsx-Leser als Vorschau (1.0.9)**:
* Die Institute brauchen Excel-Auszüge nur als Text für ihre Buchungserkennung. `utils/XlsxTextLeser` liest
  das erste Blatt einer `.xlsx` deshalb mit Mitteln des JDK (`java.util.zip` und StAX) – ohne poi-ooxml. Der
  Text jeder Zelle entspricht `Cell.toString()` von Apache POI: Formeltext statt Ergebnis, `TRUE`/`FALSE`,
  Fehlertext wie `#DIV/0!`, leere Zelle leer, ein Datum nur bei Datumsformat *und* gültigem Excel-Datum,
  sonst der reine Zahlenwert. Für die Datums- und Zahlenformate benutzt die Klasse den poi-Kern
  (`DateUtil`, `DataFormatter`, `HSSFDataFormat`, `ErrorEval`), der wegen `.xls` (Bank of Scotland) ohnehin
  mitgeliefert wird. Entbehrlich wären poi-ooxml, poi-ooxml-lite, xmlbeans und curvesapi – zusammen 10,1 MB
  roh, 8,8 MB im gepackten ZIP.
* Einschaltbar unter *Datei → Einstellungen → Mashup* mit „Auswertung ohne die großen Excel-Bibliotheken
  lesen (experimentell)“, gespeichert als `xlsx.eigener.leser=true` in
  `<Benutzerordner>/cfg/de.derrichter.finance.websync.utils.ExcelTextUtils.properties`; alternativ beim Start
  von Jameica mit `-Dxlsx.eigener.leser=true` (eine gespeicherte Einstellung überwiegt). Standard ist aus,
  bis Nutzer den Abruf mit echten Auswertungen bestätigt haben (Barclays-Kreditkarte, Akbank; der Text im
  Einstellungs-Verweis bittet um das Ergebnis in Issue [#22](https://github.com/ajoe/hibiscus.mashup/issues/22)).
  Die `.xls`-Auswertung der Bank of Scotland liest weiterhin POI.
* Abgesichert durch `XlsxTextLeserTest` (Zelle für Zelle gegen POI: alle Zellarten, alle eingebauten und rund
  25 eigene Zellformate mit je sieben Werten, dazu von Hand geschriebene `.xlsx`-Dateien mit ungewöhnlicher
  Blattwahl und Zeilenreihenfolge) und den goldenen Test `ExcelTextAusgabeTest` (die festgehaltene
  Instituts-Ausgabe, jetzt auch mit eingeschaltetem eigenem Leser).
* Bewusste, im Code kommentierte Abweichungen von POI: eine Formel ohne eigenen Formeltext liefert den in der
  Datei gespeicherten Wert (POI würde sie umrechnen) und meldet das im Log, und ein Datum nach ISO 8601
  (`t="d"`) liefert dessen Text statt der Ausnahme, die POI an dieser Stelle wirft.
* Übertragbar auf anderen Quelltext: Wo ein Institut ein Arbeitsblatt in Text umwandelt, den zentralen
  Helfer `ExcelTextUtils.getSheetAsText(File, Format, boolean)` aufrufen (Stufe 0) und dort `.xlsx`
  wahlweise von `XlsxTextLeser` lesen lassen.

**Kleinere Bibliotheken (1.0.9)** – Plugin-ZIP von 36,7 auf 32,2 MB (−2,9 MB), alle Änderungen mit
`// Fork 1.0.9` markiert:
* **`htmlunit-websocket-client` (2,3 MB) im Build ausgeschlossen** (`pom.xml`, `<exclusions>` des
  HtmlUnit-Artefakts). Das jar enthält ausschließlich `org/htmlunit/jetty/**` (1 281 Klassen) – die
  Jetty-Programmteile, mit denen ein *Seitenskript* in HtmlUnit eine WebSocket-Verbindung aufbaut.
  HtmlUnit selbst bleibt unverändert. Eingeschaltetes JavaScript gibt es nur an vier Stellen:
  `dabbnpparibas/WebPull` (zwei), `consorsfinanzbnpparibas/WebPull` (eine) und
  `utils/webdrivertools/HTMLUnitUtils` (zwei); die eigentlichen Umsatzabrufe laufen über Formulare, HTTP
  und CSV-/HTML-Dateien, und beim Selenium-Abruf verbindet sich der echte Browser selbst.
  **Restrisiko:** Benutzt eine dieser Bankseiten aus ihrem Skript trotzdem eine WebSocket-Verbindung,
  bricht genau dieses Skript ab. An einer erfundenen Testseite gemessen: ohne das jar meldet HtmlUnit
  einen Skriptfehler (`NoClassDefFoundError: org/htmlunit/jetty/http/HttpCookieStore`), das Dokument wird
  danach unverändert gelesen (Titel, DOM, XPath-Auswahl identisch) – nur die Änderung, die das Skript
  nach `new WebSocket(…)` am Dokument vornehmen wollte, bleibt aus. Mit dem jar läuft das Skript an dieser
  Stelle durch. Die Bankseiten sind ohne Kontozugang nicht prüfbar; meldet DAB BNP Paribas oder Consors
  Finanz einen Fehler, die `exclusions` in `pom.xml` wieder entfernen.
* **jsoup (581 kB) ersetzt durch `utils/HtmlTabellenLeser`** (neue Klasse, als Ganzes übernehmbar).
  Benutzt wurde jsoup nur von `openbank/WebPull`, und dort nur für den Download der Bank mit der Endung
  „.xls“, der eine HTML-Tabelle enthält. Der Text einer Zelle entspricht jsoups `Element.text()`:
  HtmlUnits `asNormalizedText()`, wobei Tabstopp und Zeilenvorschub (auch von `<br>` und verschachtelten
  Tabellen) zu Leerzeichen und mehrere Leerschritte zu einem werden – Zelle für Zelle verglichen und in
  `HtmlTabellenLeserTest` festgehalten. Wie vorher werden nur `<td>` gelesen (`<th>`-Zeilen ergeben also
  leere Zeilen), jede Tabellenzeile in einer eigenen Zeile, die Zellen mit `;` getrennt (auch nach der
  letzten), und ein im Dokument deklarierter Zeichensatz wird ignoriert – aufgerufen wird wie bisher mit
  `ISO-8859-15`. Enthält die Datei keine Tabelle, kommt eine `IOException` statt einer
  `NullPointerException`; der Aufrufer wirft an der Stelle ohnehin seine eigene Meldung. Fällt weg, dass
  der Ausgangstext `null` mit der ersten Zelle verkettet wurde: Die erste Zeile begann vorher mit dem
  Wort „null“. **Ungetestet mangels Openbank-Zugang.** Übertragbar: wo dort `Jsoup.parse(…)` und die
  `select("tr")`/`select("td")`-Schleife stehen, `HtmlTabellenLeser.ersteTabelleAlsText(Datei,
  "ISO-8859-15")` aufrufen.
* **commons-validator (203 kB) ersetzt durch `utils/NummernPruefung`** (neue Klasse, als Ganzes
  übernehmbar). In `gui/wizards/AccountCreator` wurden nur drei Routinen gebraucht: `IBANCheckDigit`
  (IBAN-Eingabe), `LongValidator` (Kontonummer, Teile der Kartennummer) und `CreditCardValidator(7L)`
  (Kartennummer). Beide Prüfverfahren sind nach dem Vorbild nachgebaut (IBAN: Modulo 97 über die
  umgestellten Zeichen, Buchstaben als 10…35; Karte: Bereiche und Luhn-Prüfziffer wie bei Visa,
  Mastercard und American Express) und gegen commons-validator 1.11 verglichen: 104 445 IBAN-Texte
  (gültige IBANen aller 127 Länder des IBAN-Registers, verfälschte Formen, 100 000 Zufallstexte) und
  320 000 systematisch erzeugte Kartennummern ohne abweichendes Ergebnis. Zwei Randfälle sind bewusst
  anders, weil die alte Prüfung dort nur scheinbar durchließ: Dezimaltexte wie „1.234“ oder „12.0“ gelten
  bei der Kontonummer nicht mehr als gültig (der unmittelbar folgende Aufruf von `Long.parseLong` hätte
  sie abgelehnt), und eine Luhn-Quersumme von 0 („0“, „00“, „0000000000000000“) gilt wie beim Vorbild als
  ungültig – dort wirft commons-validator eine `CheckDigitException`; Kartennummernbereiche lassen so eine
  Nummer ohnehin nicht zu. Wie vorher werden der länderspezifische Aufbau einer IBAN und Trennzeichen in
  Kartennummern *nicht* geprüft. Abgedeckt durch `NummernPruefungTest`.
* **word-wrap und guava-mini (zusammen 34 kB) ersetzt durch `WordUtils.wrap`** aus dem bereits
  mitgelieferten commons-text (`gui/dialogs/security/PasswordDialog`). Der umgebrochene Text wird dort nur
  gezählt, um die Höhe des Dialogs zu bemessen; gemessen an 64 erfundenen Texten waren 14 Umbrüche
  unterschiedlich (commons-text zerteilt Worte mit Bindestrich nicht, sondern nur zu lange Worte), Inhalt
  und Reihenfolge bleiben gleich.
* Passend dazu die Regeln in `src/test/resources/bibliotheken-pruefung.txt`: eine Regel
  `optional org/htmlunit/jetty/` statt zwei (`jmx`, `xml`) und ohne `com/google/re2j/` und
  `org/apache/commons/digester/`, weil diese jars nicht mehr im Plugin liegen.

**Bereinigung des Repositorys (1.0.9)** – keine Änderung am Plugin-ZIP, nur Ordnerstruktur und
Build-Konfiguration:
* **22 ungenutzte Bilder** nach `original/nicht-genutzt/` verschoben (nicht gelöscht). Der Build
  kopiert `src/main/plugin` vollständig, `original/` ist nicht im Build. Die 22 sind: 11
  Institut-Logos als echte Alt-Varianten der genutzten Logos (`dkb` gegenüber `dkbvisa`,
  `mercedesbenzbank` gegenüber `mercedescard`, `payback` gegenüber `paybackvisa` und weitere),
  5 Finance.Websync-Symbole und 6 Mashup-/Test-Reste. Die beiden Ausnahmen
  (`financewebsync-icon-64x64.png` und `program-test.png`) werden nur im Referenzmaterial unter
  `original/` genannt und sind im Live-Build nicht referenziert.
* **Die drei verwaisten Checksum-Dateien** in `src/main/plugin/lib/json-java/`
  (`json-20190722.jar.{md5,sha1,asc}.txt`) wurden entfernt (der Nutzer braucht sie nicht mehr;
  sie gehören zum alten Vor-Maven-Stand, das jar war nie im Repo – `org.json` kommt über Maven
  `org.json:json:20261213`; die `.asc.txt` ist ohne den Schlüssel des Originalautors nicht neu
  erzeugbar). `LICENSE.txt` und `README.md` (Quelltext der Originalbibliothek) bleiben erhalten.
* **Die sieben ungenutzten Klassen** (`server/AbstractUpdate`, `PassportRegistry`,
  `WebPassportList`, `TANDialog`, `DialogFactory`, `GenericObjectHashMap`, `GenericObjectSQL`)
  sind mit `// Fork 1.0.9` als vermutlich überflüssig und entfernbar markiert (nicht gelöscht;
  jede hat den Standard-Urheberkopf und wird im Fork nirgends aufgerufen).
* **pom.xml:** der feste `httpclient`-4.5.14-Pin wurde entfernt (der Code importiert
  `org.apache.http` nicht direkt – nur ein Logger-Name in `HtmlUnitWebClientInit` –, die Version
  kommt aus der HtmlUnit-Auflösung) und `commons-codec` 1.23.0 mit einem Erklärkommentar
  versehen (kommt nur transitiv über HtmlUnit, die mitgelieferte Kopie bleibt). Die
  httpclient-Änderung ist ohne lokalen Build nicht verifizierbar und vor dem nächsten Build mit
  dem Maven-Wrapper zu prüfen.

**Diagnose-Bericht (1.0.12)** – neue Klassen in `hibiscus/mashup/diagnose/` und
`gui/action/DiagnoseKopieren`, Menüpunkt in `plugin.xml`; der übernommene Code ist unverändert. Erzeugt
einen anonymisierten Text für Fehlermeldungen (Inhalt siehe „Fehler melden“) und legt ihn in die
Zwischenablage. Maskierung und Log-Auszug sind mit erfundenen Daten getestet (`DiagnoseMaskierungTest`,
`DiagnoseLogAuszugTest`).
Dazu zwei kleine Änderungen am übernommenen Code (`// Fork 1.0.12`): Der Tipp, den
`WebSynchronizeJobKontoauszug` und `WebSynchronizeJobSepaUeberweisung` an jede Fehlermeldung hängen,
verwies auf das „Rundum-Sorglos-Paket“ von derrichter.de, auf einen nicht mehr vorhandenen Menüpunkt
„Online-Supportforum“ und darauf, Status-Log und Fehler-Screenshot im Forum zu posten. Er nennt jetzt die
Releases und Issues auf GitHub und den Diagnose-Bericht (Text in `DiagnoseBericht.HINWEIS_BEI_FEHLER`) und
warnt davor, Bildschirmfotos oder Protokolle mit persönlichen Daten zu veröffentlichen. Der Info-Dialog
(`InfoDialog`, Menü „Über“) hat einen Absatz „Weiterentwicklung (Fork)“ mit dem Link auf GitHub; der
Urhebervermerk mit Adresse und Projektseite des Originals bleibt unverändert.

**Meldung überflüssiger Add-ons (1.0.13)** – neue Klasse `hibiscus/mashup/tools/LegacyAddonsMelder`,
aufgerufen im Konstruktor von `HibiscusMashup` direkt nach `LegacyWebsyncRemover.removeIfInstalled()`
(`// Fork 1.0.13`). Die früheren Add-ons `hibiscus.scripting.*` bringen eigene, ältere Fassungen von
Selenium, HtmlUnit und POI mit, die im gemeinsamen Jameica-Classloader vor denen dieses Plugins
gefunden werden können (Issue #19). Die Klasse listet die Add-ons samt Version aus den Plugin-Ordnern
(`getUserPluginDir()` und `getSystemPluginDir()` der Jameica-Konfiguration, `plugin.xml` muss vorhanden
sein), schreibt sie ins Protokoll – `Logger.warn` bei `…selenium`/`…htmlunit`/`…poi`, sonst
`Logger.info` – und stellt den Text für die Diagnose-Zeile „Frühere Add-ons“ bereit. Anders als beim
früheren Plugin `finance.websync` wird **nichts** gelöscht oder vorgemerkt: Die Add-ons gehören einem
anderen Anbieter, enthalten keine Duplikate der Plugin-Klassen, und ihr Entfernen ist Sache des Nutzers
(`LegacyAddonsMelderTest`). Ergänzend gibt `DiagnoseSammler.seleniumQuelle()` an, aus welcher Datei die
Selenium-Klassen geladen werden (`CodeSource` von `org.openqa.selenium.BuildInfo`), mit dem
Benutzerordner als `~` (`DiagnoseSammlerPfadTest`).

**Anpassungen an geänderte Bank-Webseiten (1.0.8)**, ungetestet mangels Konto, mit `// Fork 1.0.8` markiert:
* **Advanzia** (auch gebührenfrei, free, Advanzia-Tagesgeld), [#2](https://github.com/ajoe/hibiscus.mashup/issues/2):
  Die Anmeldung liegt jetzt auf `id.advanzia.com` und hat keinen Usercentrics-Cookie-Banner mehr, auf den das
  Plugin 60 Sekunden gewartet hat. Neu werden Anmeldeformular, Knopf `data-testid="loginButton"`, Auswahl
  „SMS-Versand“ bzw. Warten auf App-Freigabe und das Code-Feld `otp-1` (sendet nach 6 Ziffern selbst ab)
  erkannt (`advanziabank/WebAuth`, `WebUtils`). Das von der neuen Seite zusätzlich eingeblendete
  Einwilligungs-Overlay des Piwik PRO Consent Managers fehlte damals noch; behandelt wird es in 1.0.15
  (Abschnitt „Einwilligungs-Overlay auf der Advanzia-Anmeldeseite (1.0.15)“).
* **DKB-VISA**, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1): Die Anmeldeseite prüft per Friendly
  Captcha (automatische Rechenaufgabe im Browser). Das Plugin wartet jetzt bis zu 90 Sekunden, bis das Feld
  `frc-captcha-response` eine Lösung enthält, bevor es „Anmelden“ klickt (neue Klasse
  `utils/webdrivertools/FriendlyCaptcha`, Aufruf in `dkbvisa/WebAuth`).
* **Volkswagen Bank**, [#5](https://github.com/ajoe/hibiscus.mashup/issues/5): Die Zwischenseite
  „Kreditkarte aktivieren“ nach dem Login wird mit „Später“ übersprungen (nie „Aktivieren“), danach wird die
  Kontoübersicht erneut aufgerufen (`volkswagenfinancialservices/WebUtils`, `WebPull`).

**Fehler aus der statischen Analyse (1.0.10)**, gefunden mit Error Prone und SpotBugs, mit `// Fork 1.0.10` markiert.
Übertragbar auf anderen Quelltext jeweils an der genannten Methode:
* `paypal/ApiUtils.getErrorString` und `suresse/JsonUtils.getErrorString`: `replaceAll("\\", "")` → `replace("\\", "")`.
  Der reguläre Ausdruck war ungültig; statt der Fehlermeldung der Bankseite kam eine `PatternSyntaxException`.
* `connector/HtmlUnitWebClientInit.connConfig`: `ProxyConfig proxyConfigSet` wird mit `new ProxyConfig()` statt
  `null` angelegt. Sobald ein Proxy (System oder Jameica) eingestellt war, brach jeder HtmlUnit-Abruf mit einer
  `NullPointerException` ab (ungetestet mangels Proxy).
* `utils/FileSysUtils.getTheNewestFiles`: Ergebnis so groß wie die Zahl der gefundenen Dateien, Schleife bis
  `files.length` statt `files.length - 1`. Vorher blieb ein Platz `null` (Log-Archive für die Support-Datei).
* `utils/SysUtils.parse`: Zeilenumbruch ab Position 27 statt 28 (`pos > 27`); ungenutzt.
* `sql/GenericObjectHashMap.getAttributeNames`: `keySet().toArray(new String[0])` statt `(String[])keySet().toArray()`
  (immer `ClassCastException`).
* `passport/AbstractWebPassport.close`: rief sich selbst auf (`StackOverflowError` über
  `WebPassportPinTanWeb.close` → `super.close`); jetzt leer.
* `manager/WebPassportUtils.string2BigDecimal`: Ergebnis von `setScale(2, HALF_EVEN)` wird übernommen; ungenutzt.
* Log-Zeilen in `HtmlUnitWebClientInit` (Proxy), `SeleniumUtils` (Shadow-DOM-Pfad) und `StringCharUtils.createMD5Hash`
  geben Arrays mit `Arrays.toString` aus statt ihrer Speicheradresse. In `advanziabank/WebPull.getTransData`
  („CSV-Zeile … ist in PDF-Rechnung enthalten“, INFO) steht stattdessen die Zeilennummer, weil der Inhalt
  Umsatzdaten sind.
* `paypal/ApiPull.getTransData` (`&INVNUM=`): `rechnungsnummer = shrinkString(…).replace(…)` – das Ergebnis der
  Bereinigung wurde verworfen. Ein `;` in der Rechnungsnummer verschob die Spalten der internen CSV (im Kommentar
  stand dann ein anderes Feld statt der PayPal-Notiz). Die Rechnungsnummer selbst wird nicht übernommen;
  Verwendungszweck und Hibiscus-Prüfsumme bleiben gleich.
* `crossover/interact/DataWorker.syncDataAndAccount` (gilt für alle Institute): zwei Vergleiche von `Double`-Salden
  mit `==`/`!=` prüften auf dasselbe Objekt statt auf denselben Wert; jetzt über `doubleValue()`:
  `checkSaldo_KS_SS != givenSaldo` (Prüfung „Auszugssaldo nicht aktuell“, war immer wahr) und
  `givenSaldo == storedTransSaldo` (Zurücksetzen von „Buchungen erwartet“, war immer falsch). Vergleiche zwischen
  `double` und `Double` waren schon richtig. Außerdem ein Hinweis-Kommentar: `givenSaldoGet` ist immer `true`, alle
  Zweige mit `!givenSaldoGet` laufen nie (Code unverändert).
* Santander Consumer Bank (`santanderconsumerbank/Collector.isSupported` und `.run`, `Transfer.isSupported`,
  `HibiscusMashup.shutDown`): `konto.getBLZ().equals(InstitutOptions.BLZ)` verglich einen String mit einer Liste
  und war immer falsch; jetzt `InstitutOptions.BLZ.contains(konto.getBLZ())` wie bei der Postbank. Konten wurden
  bisher nur über die BIC `SCFBDE33XXX` erkannt (die beide BLZ haben); neu erkannt werden Konten ohne oder mit
  abweichender BIC.
* Gefundene, aber bewusst **nicht** behobene Fehler (z. B. Endlosschleife beim Postbank-Weiter-Knopf, unmöglicher
  Cast in `PassportImpl.getHandle`): Tabelle in [AGENTS.md](AGENTS.md), Abschnitt 6; an den Stellen
  mit `@SuppressWarnings` und `// Fork 1.0.10` begründet.

**Anpassung an die neue easybank-Seite (1.0.12)**, mit `// Fork 1.0.12` markiert. Ein eigener easybank-Zugang
fehlt weiterhin; **am 16.12.2026 von einem Nutzer mit 1.0.13 bestätigt**: der Abruf der Kreditkarte läuft wieder
problemlos durch ([#19](https://github.com/ajoe/hibiscus.mashup/issues/19)):
* **easybank (Kreditkarte, ehemals Barclays)**, [#19](https://github.com/ajoe/hibiscus.mashup/issues/19):
  Die Bank hat die Seiten nach dem Rebranding zu easybank neu gestaltet; Anmelden und TAN-Eingabe waren nicht
  mehr möglich. Zwei Stellen in `institute/barclays/`:
  * *Anmeldung* (`WebAuth_Kk.loginWithSelenium`): Nach `location.reload(true)` zeichnet die Seite das Formular
    neu, das Benutzername-Feld ist zu diesem Zeitpunkt nicht bedienbar – das vorherige Warten auf bloßes
    Vorhandensein (`presenceOfElementLocated`) führte beim Ausfüllen zu einer
    `ElementNotInteractableException`. Jetzt wird zuerst auf `elementToBeClickable` (Bedienbarkeit) gewartet
    und die Feld-Referenz festgehalten; nach dem Neuladen wird gewartet, bis das alte Feld veraltet ist
    (`stalenessOf` – die Seite hat inzwischen ein neues Feld), und dann erst auf `elementToBeClickable`,
    bevor das Formular ausgefüllt wird.
  * *TAN-Eingabe* (`WebAuth_Kk`, `WebPull_Kk.getTransData`): Die Bank erzeugt die ID des TAN-Eingabefelds zur
    Laufzeit; die alte feste ID `OTPPassword-Full-field` gibt es nicht mehr (`NoSuchElementException`). Das
    Plugin sucht das Feld jetzt zur Laufzeit: das erste Texteingabefeld der TAN-Maske, bevorzugt mit
    `autocomplete="one-time-code"` (Anmeldung innerhalb `OTPContentContainer`, Abruf innerhalb
    `TransactionViewOTP`). Der Absende-Knopf (`submitTanPath`) bleibt wie vorher.
  Übertragbar auf anderen Quelltext: an der Anmelde-Stelle `presenceOfElementLocated` durch
  `elementToBeClickable` plus Referenz und `stalenessOf` nach dem Neuladen ersetzen, an der TAN-Stelle den
  festen Feld-Selektor durch den oben beschriebenen dynamischen XPath ersetzen.

**Einheitlicher Hinweis in den Institute-Meldungen (1.0.14)** – neue Klasse `finance/websync/utils/EntwicklerHinweis`,
sonst nur Textstellen im übernommenen Code (kein Verhalten geändert):
* Die Meldungen der Institute baten in fünf Wortvarianten darum, „den Entwickler im Forum zu informieren“ –
  214 Stellen in 82 Dateien, verteilt über `finance/websync/institute/` und
  `hibiscus/mashup/crossover/websync/`. Das Support-Forum des Originals ist eingestellt, gemeldet wird in den
  Issues dieses Projekts. Alle diese Stellen nennen jetzt einheitlich den Text der neuen Konstanten
  `EntwicklerHinweis.TEXT`: „Bitte informieren Sie die Entwickler im Github-Projekt 'hibiscus.mashup'. Danke für
  Ihre Mithilfe.“ – der Satz steht damit genau einmal im Projekt.
* Übertragbar auf anderen Quelltext: am schnellsten finden sich die Stellen über die früheren Formulierungen
  („den Entwickler im Forum“, „dem Entwickler im Forum melden“, „informieren Sie im Forum den Entwickler“); dort
  den Satz durch `EntwicklerHinweis.TEXT` ersetzen (Import `de.derrichter.finance.websync.utils.EntwicklerHinweis`)
  und die neue Klasse mit übernehmen. Der bisherige Nachsatz „Danke für Ihre Mithilfe.“ entfällt, weil er jetzt
  im neuen Satz steckt.
* Zusammengehörige Stellen, die bei einer Übertragung **gleichlautend** bleiben müssen: In
  `hibiscus/mashup/crossover/websync/institute/americanexpress/Collector` wird eine Anmelde-Meldung mit
  `error.getMessage().replace(…)` umgeschrieben – Suchtext und Ersatztext enthalten beide
  `EntwicklerHinweis.TEXT`. Nur eine der beiden Seiten zu ändern, lässt den `replace` ins Leere laufen.
* Bewusst **nicht** geändert: Hinweise, die nur allgemein „ansonsten im Forum melden“ sagen (neun Stellen, u. a.
  `americanexpress/WebPull`, `dkbvisa/WebPull`), der Hinweis zum Support-Paket in `hibiscus/mashup/utils/SysUtils`
  („niemals öffentlich im Forum, sondern immer nur persönlich an den Entwickler“) und die internen Log-Zeilen
  („Entwickler-Info: …“). Der Tipp des Diagnose-Berichts (1.0.12) braucht seinen Satz zu „das Forum“ nicht mehr,
  weil die Institute-Meldungen jetzt selbst nach GitHub verweisen.

**Anti-Roboter-Prüfung bei DKB-VISA robuster gemacht (1.0.14)**, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1),
mit `// Fork 1.0.14` markiert, ungetestet mangels Konto:
* **Länger und mit Status warten** (`utils/webdrivertools/FriendlyCaptcha`): Die automatische Prüfung (Friendly
  Captcha) braucht auf manchen Rechnern deutlich länger als die bisher maximal 90 Sekunden. Die neue Konstante
  `FriendlyCaptcha.STANDARD_WARTEZEIT` (180 Sekunden) ist jetzt der gemeinsame Standard für alle Aufrufer.
  Neu liest das Plugin zusätzlich den Zustand des Widgets aus dem Friendly-Captcha-SDK (`getState()` über das
  Elternelement von `iframe.frc-i-widget`) und schreibt ihn ins Protokoll: wartend, laufend, Antwort wird geprüft,
  gelöst, übersprungen oder Fehler. Meldet das Widget einen Fehler, bricht der Abruf nicht mehr erst nach dem
  Timeout ab, sondern sofort und mit dem Grund der Bank. Bei einem Fehler helfen die Protokollzeilen
  „Zustand des Widgets: …“ und „noch keine Antwort nach …s, …“ weiter.
* **Prüfung nachholen, falls die Seite sie nicht startet**: Bleibt das Widget länger als 10 Sekunden im Zustand
  „unactivated“, ruft das Plugin `start()` des SDK-Objekts auf. Normalerweise startet die Bank die Prüfung selbst,
  sobald in ihr Formular getippt wird.
* **Knopf „Anmelden“ finden** (`dkbvisa/WebAuth`): Die Anmeldeseite nutzt inzwischen die Knöpfe ihres
  Designsystems (`class="_sui-button … _sui-button--large …"`); der bisherige Selektor
  `//button[contains(@class,'button--primary') and contains(@class,'large')]` trifft dort kein Element mehr.
  Der Selektor ist jetzt eine UNION beider Varianten und erkennt zusätzlich den Knopf über seinen Text („Anmelden“).
* **Cookie-Overlay ablehnen** (`dkbvisa/WebAuth`): Die Seite blendet ihre Usercentrics-Auswahl erst nach einigen
  Sekunden ein, dann im Shadow-DOM, und liegt über dem Login-Formular – sie fängt sonst den Klick auf „Anmelden“
  ab. Das Plugin lehnt Cookies jetzt vorsorglich ab (`SeleniumUtils.closeCookieLaw` mit `#usercentrics-cmp-ui,#deny`).
  Ein fehlendes Overlay ist kein Fehler, und schlägt das Schließen fehl, steht nur eine Protokollzeile da und es
  geht weiter. Im Headless-Betrieb (Standard) erschien das Overlay in keinem unserer Versuche, im sichtbaren Fenster
  nach rund 13 Sekunden – dieser Teil ist ohne echten Login nicht nachprüfbar.
* **Meldungen der Seite im Protokoll**: Wenn die Bank trotz bekannter Abläufe auf der Anmeldeseite bleibt, stehen
  jetzt die Adresse (`getCurrentUrl()`) und die sichtbaren Meldungen der Seite im Protokoll, bevor die Meldung
  „Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt.“ kommt. Getippte Zugangsdaten werden
  vorher ersetzt (neue private Methode `meldeHinweiseDerSeite` in `dkbvisa/WebAuth`). Steht die Bank dagegen in
  der Warteschleife für die Freigabe per Banking-App und die Anzeige dazu verschwindet schon nach drei
  Sekunden, kommt jetzt die Protokollzeile „Anzeige der Banking-App-Freigabe schon nach drei Sekunden nicht
  mehr gefunden. Aktuelle Seite: …“ – niemand konnte in der Zeit bestätigen, das Verfahren war also ein
  anderes; bisher war dazu nur die Meldung über die angeblich noch angezeigte Loginseite zu lesen.

**Einwilligungs-Overlay auf der Advanzia-Anmeldeseite (1.0.15)**, ungetestet mangels Advanzia-Konto, mit
`// Fork 1.0.15` markiert:
* **Advanzia** (auch gebührenfrei, free, Tagesgeld), [#2](https://github.com/ajoe/hibiscus.mashup/issues/2):
  Die 1.0.8-Anpassung an die neue Anmeldeseite `id.advanzia.com` schloss nur das alte Usercentrics-Cookie-
  Banner und verlängerte nur die Wartezeit. Die neue Seite blendet zur Laufzeit zusätzlich ein
  Einwilligungs-Overlay des Piwik PRO Consent Managers ein (`ppms_cm_popup_overlay` und
  `ppms_cm_consents_list`, je nach Fassung als ID oder als Klasse) und blockiert damit Klicks auf die Felder
  für Benutzername und Passwort (`ElementClickInterceptedException`). Der neue Helfer
  `schliesseEinwilligungsOverlay` (`advanziabank/WebUtils`) wartet vor dem ersten Klick bis zu 5 Sekunden auf
  ein sichtbares Overlay – der Consent Manager wird per JavaScript nachgeladen. Dann klickt er bis zu
  3 Sekunden lang auf „Alle zustimmen“ (`#ppms_cm_agree-to-all`) und wartet erneut bis zu 5 Sekunden, bis das
  Overlay verschwunden ist; sonst blendet er alle Overlay-Elemente per JavaScript aus (`display:none`), auch
  den mandantenspezifischen Popup-Container `ppms_cm_consent_popup_<Site-ID>`. Ist nach dem Warten kein
  sichtbares Overlay da, passiert nichts. Aufruf in `advanziabank/WebAuth` vor
  `inputUser.click()`. Mit dem Klick auf „Alle zustimmen“ erteilt das Plugin die Einwilligung in die
  Analyse-Nutzung im Namen des Nutzers – wie bei den anderen Banken, die den Cookie-Hinweis ebenfalls
  wegklicken (`utils/webdrivertools/SeleniumUtils.closeCookieLaw`); `#ppms_cm_reject-all` wäre die
  datensparende Alternative. Übertragbar auf anderen Quelltext: die neue Methode und der Aufruf vor dem
  ersten Klick auf das Benutzername-Feld.

**Auswahl des Verfahrens bei DKB-VISA (1.0.15)**, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1),
ungetestet mangels Konto, mit `// Fork 1.0.15` markiert (`dkbvisa/WebAuth.loginWithSelenium`):
* Nach „Anmelden“ zeigt die DKB ein Popup „Authentifizierung“, in dem das Verfahren gewählt wird (Optionsfelder
  `seal_one` = DKB-App, `chip_tan_manual`, `chip_tan_qr`, `sms`, Knopf „Weiter“). Erst nach „Weiter“ geht die
  Anfrage an die App. Die Seite fügt das Popup **hinter** dem weiterhin vorhandenen Login-Formular ein. Der
  Selektor für „Weiter“, `//button[contains(@class,'button--primary')]`, traf deshalb den ersten Primärknopf der
  Seite – „Anmelden“ des verdeckten Formulars. Das Popup blieb stehen oder wurde geschlossen, die Anzeige der
  App-Freigabe erschien nie, und der Abruf endete mit „Die Loginseite wird trotz keinem bekannten Fehler noch
  immer angezeigt.“
* Optionsfeld und Knopf werden jetzt nur innerhalb des Popups gesucht
  (`//form[contains(@class,'selectMfaMethod')]//label[@for='seal_one']` bzw. `…//label[@for='chip_tan_manual']`,
  Knopf `…//button[@type='submit']`). Geklickt wird das Label, weil das Optionsfeld im Designsystem der Bank
  nicht sichtbar ist.
* Nach „Weiter“ wartet das Plugin bis zu 10 Sekunden auf die Anzeige „Bitte bestätige die Anmeldung mit deiner
  DKB-App.“, bevor die bisherige Warteschleife (alle 3 Sekunden, höchstens 60 Sekunden) beginnt.
* Neue Protokollzeilen auf normaler Stufe: „Auswahl gefunden …“, „Banking-App ist als Verfahren gesetzt …“
  und „DKB-App gewählt, Anzeige der Banking-App-Freigabe erschienen“ bzw. „… nach 10 Sekunden nicht erschienen“.
* Übertragbar auf anderen Quelltext: die drei Selektoren in der Verfahrensauswahl ersetzen und nach dem Klick
  auf „Weiter“ auf den Selektor der App-Freigabe (`appDetectPath`) warten.

## Fehler melden

Fehler bitte als [Issue](https://github.com/ajoe/hibiscus.mashup/issues/new/choose) mit der Vorlage
„Fehler beim Abruf“ melden. Am meisten hilft dabei der **Diagnose-Bericht** (ab 1.0.12):

1. Abruf wie gewohnt starten, bis der Fehler auftritt.
2. Menü **Mashup → Diagnose-Bericht kopieren (für Fehlermeldungen)** – der Bericht liegt jetzt in der
   Zwischenablage; gesendet wird nichts.
3. Im Issue in das Feld „Diagnose-Bericht“ einfügen und **vor dem Absenden durchsehen**.

Der Bericht enthält die Versionen von Plugin, Jameica, Hibiscus, Java, Betriebssystem und Selenium – bei
Selenium auch (seit 1.0.13), aus welcher Datei die Klassen geladen werden (`~/.jameica/plugins/…`), und
die noch gefundenen Add-ons `hibiscus.scripting.*` –, die Browser-Einstellung, je Mashup-Konto nur BLZ,
Kontoart und den Tag des letzten Saldos sowie die letzten 20 Warnungen und Fehler des Plugins aus
`jameica.log` (mit gekürztem Stacktrace). In den Log-Zeilen sind IBAN, E-Mail-Adressen, Beträge, Nummern
ab 6 Ziffern und der Benutzername des Rechners ersetzt. Namen in Fehlermeldungen kann das Plugin nicht
erkennen – deshalb der Blick vor dem Absenden.

Ist die Selenium-Zeile älter als die im Plugin (`lib/selenium-…-4.55.0.jar` seit 1.0.7), lädt ein altes
Add-on – dazu steht seit 1.0.13 im Protokoll beim Start eine Warnung; Abhilfe im Abschnitt „Voraussetzungen
für den Bank-Abruf“.

**Support-Paket bitte nicht verschicken.** Ist in den Sync-Optionen eines Kontos „Erstelle ein
Support-Paket bei einem Websync-Fehler“ eingeschaltet (und das Log-Level auf TRACE), legt das Plugin bei
einem Fehler ein ZIP auf dem Desktop ab. Es enthält ein Bildschirmfoto bzw. den Inhalt der Bankseite und
das vollständige Log – also Namen, IBAN und Umsätze; ersetzt werden nur Benutzername und Passwort der
Bank. Die Meldung im Plugin nennt „persönlich an den Entwickler“ als Empfänger; einen solchen Weg gibt es
im Fork nicht. Das Paket ist trotzdem nützlich: selbst hineinschauen (Bildschirmfoto: An welcher Stelle
blieb der Abruf stehen?) und das Ergebnis mit eigenen Worten ins Issue schreiben. Danach das Log-Level
wieder auf INFO stellen.

## Stand der Institute

Der Fork kann nur mit eigenen Zugängen getestet werden; vorhanden ist nur PayPal. Rückmeldungen zu
anderen Instituten bitte als [Issue](https://github.com/ajoe/hibiscus.mashup/issues/new/choose)
(Vorlage „Fehler beim Abruf“ bzw. „Abruf funktioniert“) – die Tabelle wird danach aktualisiert.

| Institut | Stand | Hinweis |
|---|---|---|
| PayPal (API) | ✅ getestet | Abruf über die NVP-API, zuletzt mit 1.0.12 (16.12.2026, Jameica/Hibiscus 2.14.0) |
| N26 | 👍 von Nutzern bestätigt | Abruf mit 1.0.1 im Forum bestätigt; Übersetzung der Buchungstypen (1.0.4) ungetestet |
| Volkswagen Bank (auch Audi/Skoda/Seat) | 👍 von Nutzern bestätigt | neue Login-Adresse (1.0.2): Erfolg mit derselben Änderung im Forum gemeldet; Audi/Skoda/Seat offen. Zwischenseite „Kreditkarte aktivieren“ überspringen (1.0.8, [#5](https://github.com/ajoe/hibiscus.mashup/issues/5)): ungetestet |
| DKB-VISA | 🔧 angepasst, ungetestet | Nightly-Änderungen (1.0.5); auf Friendly Captcha warten (1.0.8, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1)); Zustand der Prüfung im Protokoll, 180 s statt 90 s, neuer Anmelden-Knopf (1.0.14, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1)); Popup zur Auswahl des Verfahrens (1.0.15, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1)) |
| Advanzia Bank (auch gebührenfrei, free, Tagesgeld) | 🔧 angepasst, ungetestet | neue Anmeldeseite `id.advanzia.com` (1.0.8, [#2](https://github.com/ajoe/hibiscus.mashup/issues/2)); Piwik-PRO-Einwilligungs-Overlay vor dem ersten Klick ausblenden (1.0.15, ungetestet mangels Konto) |
| Hanseatic Bank | 🔧 angepasst, ungetestet | Nightly-Änderungen (1.0.5) |
| Miles & More | 🔧 angepasst, ungetestet | Nightly-Änderungen (1.0.5) |
| Bank of Scotland | 🔧 angepasst, ungetestet | Nightly-Änderungen (1.0.5); Excel-Import über POI 6 (1.0.7) |
| easybank / Barclays (Kreditkarte) | 👍 von Nutzern bestätigt | Anmeldung/TAN an der neu gestalteten easybank-Seite (1.0.12, [#19](https://github.com/ajoe/hibiscus.mashup/issues/19)): Abruf am 16.12.2026 mit 1.0.13 von einem Nutzer bestätigt (Linux, Jameica 2.12.0, Hibiscus 2.12.4, Java 25); dabei lief der ganze Weg bis zur Excel-Auswertung über POI 6 (1.0.7) fehlerfrei durch |
| Barclays (Tagesgeld) | 🔧 angepasst, ungetestet | Nightly-Änderungen (1.0.5) |
| Santander Consumer Bank | 🔧 angepasst, ungetestet | Netzwerk-Mitschnitt über CDP statt BrowserUp; Erkennung über die BLZ (1.0.10) |
| Akbank, American Express, BW-Bank, Credit Europe Bank, Ikano Bank, ING, LBB, LeasePlan Bank, onvista bank, Postbank, Suresse Direkt Bank, TF Bank, WeltSparen | ❔ ungetestet | unverändert aus dem Original übernommen (nur gemeinsamer Browserstart, neue Bibliotheken) |
| Openbank | 🔧 angepasst, ungetestet | Tabelle des „.xls“-Downloads liest jetzt `HtmlTabellenLeser` statt jsoup (1.0.9) |
| DAB BNP Paribas, Consors Finanz | ❔ ungetestet | unverändert, aber ohne `htmlunit-websocket-client` (1.0.9): die Anmeldeseiten werden mit HtmlUnit und eingeschaltetem JavaScript gelesen – benutzt dort eine Seite `new WebSocket(...)`, bricht dieses Skript ab |

✅ selbst getestet · 👍 von Nutzern bestätigt · 🔧 im Fork geändert, aber ungetestet · ❔ ungetestet

## Offene Punkte

* **Getestet (15.12.2026, Jameica 2.12 / Hibiscus 2.12.4 / Java 21):** Umstieg von
  `hibiscus.mashup` 0.9.48 + `finance.websync` 0.9.83 über den Ordner `updates/`: zwei Starts,
  altes Plugin entfernt, Konten unverändert, Sync-Backend von Hibiscus geladen. Im ersten
  (Übergangs-)Start meldet Hibiscus zusätzlich, dass `WebSynchronizeBackend` nicht geladen werden
  kann – das ist dort erwartet, weil Mashup in diesem Start absichtlich nicht startet.
* **Getestet (15.12.2026):** Umsatzabruf PayPal (NVP-API über HtmlUnit, ohne Browser) – fehlerfrei,
  auch nachdem alle Add-ons `hibiscus.scripting.*` deinstalliert waren (HtmlUnit kommt aus `lib/`).
  Ein weiteres Update derselben Version 1.0.0 über „Manuell aktualisieren…“ hat funktioniert.
* **Getestet (16.12.2026, Jameica 2.14.0 / Hibiscus 2.14.0 / Java 21):** 1.0.8 startet nach dem
  Update von Jameica und Hibiscus ohne Fehler; Umsatzabruf PayPal fehlerfrei. Build, Unit-Tests und
  Bibliotheksprüfung laufen auch lokal gegen 2.14.0. Browser-Institute unter 2.14 noch ungetestet.
* **Getestet (16.12.2026, Jameica 2.14.0 / Hibiscus 2.14.0 / Java 21):** 1.0.11 mit den Korrekturen aus
  1.0.10 (u. a. Saldo-Abgleich in `DataWorker`, PayPal-Rechnungsnummer): Umsatzabruf PayPal fehlerfrei, Saldo
  übernommen, keine Warnungen im Protokoll. Der Abruf brachte keine neuen Umsätze – der Saldo-Abgleich mit neuen
  Umsätzen ist damit noch nicht geprüft.
* **Getestet (16.12.2026, Jameica 2.14.0 / Hibiscus 2.14.0 / Java 21):** 1.0.12 (Stand vor der easybank-Anpassung) startet nach dem Update ohne
  Fehler; Menüpunkt *Mashup → Diagnose-Bericht kopieren* ohne Fehler, Umsatzabruf PayPal fehlerfrei, keine
  Warnungen des Plugins im Protokoll. Nicht geprüft: der neue Hinweis bei Abruffehlern (erscheint nur bei einem
  Fehler), die Browser-Institute und die easybank-Anpassung.
* **Nicht in Jameica geprüft (16.12.2026):** 1.0.13 – Build mit allen Prüfwerkzeugen (259 Unit-Tests,
  Bibliotheksprüfung, SpotBugs, PMD, CPD, ArchUnit) und beide Läufe auf GitHub Actions sind grün, das ZIP wurde
  aber nicht eingespielt und kein Bankabruf gestartet. Damit sind die neuen Menüpunkte *Fehler melden* und
  *Support (Forum)*, die Meldung überflüssiger Add-ons beim Start, die Selenium-Herkunft im Diagnose-Bericht,
  `docs/FAQ.md` im ZIP und der Windows-7-Hinweis (Issue #20) ungetestet; easybank (Issue #19) hat der Nutzer
  bestätigt, siehe der nächste Punkt. Zuletzt in Jameica geprüft: 1.0.12 mit PayPal.
* **Von einem Nutzer bestätigt (16.12.2026):** easybank / Barclays-Kreditkarte mit 1.0.13 – „es läuft jetzt
  problemlos durch“ ([#19](https://github.com/ajoe/hibiscus.mashup/issues/19)). Die in 1.0.12 angepasste Anmeldung
  (Warten auf ein bedienbares Benutzername-Feld) und die TAN-Eingabe (Feld zur Laufzeit gesucht) funktionieren
  also an der neu gestalteten Seite. Genannt sind Linux, Jameica 2.12.0, Hibiscus 2.12.4 und OpenJDK 25 – eine
  Umgebung, in der das Plugin hier nicht selbst getestet wird. Ob der Nutzer die
  überflüssigen Add-ons `hibiscus.scripting.*` vorher deinstalliert hatte, ist nicht gemeldet – der Abruf hat in
  jedem Fall funktioniert. Nicht bestätigt: Barclays Tagesgeld.
* **N26 (1.0.1):** Der Abruf brach seit August 2025 ab, weil N26 den Button „CSV herunterladen“ in
  „Herunterladen“ umbenannt hat. 1.0.1 sucht den Button über `data-testid='download-csv-submit-button'`.
  **Von einem Forennutzer bestätigt (15.12.2026):** Abruf funktioniert wieder.
* **Nightly-Änderungen (1.0.5):** DKB-VISA, Hanseatic Bank, Miles & More, Bank of Scotland und
  Barclays Tagesgeld sowie die allgemeinen Selenium-Verbesserungen sind aus den Nightlies übernommen,
  aber **ungetestet** (kein Zugang). Nicht übernommen: Firefox für DKB-VISA (Firefox ist im Fork
  entfernt), BrowserUp 3 bei Santander (dort CDP), archivierte Institute.
* **Bibliotheken aus der Basis (1.0.6):** Guava aus Hibiscus und commons-logging aus Jameica.
  Lokal getestet mit genau diesen Jars statt der eigenen: HtmlUnit-Abruf, Selenium mit headless
  Chrome, `WebDriverWait`/`ExpectedConditions` samt `and`/`or` (nutzen Guavas `Function` und `Joiner`).
  Falls Hibiscus Guava einmal nicht mehr mitliefert, muss es wieder ins Plugin.
* **Neue Bibliotheksversionen (1.0.7):** Kompiliert ohne Codeänderung außer `ZipFileUtils`. Lokal
  getestet mit Guava/commons-logging aus der Basis: HtmlUnit-Abruf, Selenium 4.55 mit headless Chrome,
  `WebDriverWait`/`ExpectedConditions`. **In Jameica getestet (15.12.2026, Jameica 2.12.0 / Java 21):**
  Update 1.0.6 → 1.0.7, Java-Prüfung (min. 17), PayPal-Abruf über HtmlUnit 5.9 – fehlerfrei. **Ungetestet:** Bankseiten der Browser-Institute mit
  Selenium 4.55 und HtmlUnit 5.9, Excel-Import über POI 6 (Bank of Scotland, Barclays-Kreditkarte).
* **N26 (1.0.4):** Englische Buchungstypen werden übersetzt (`Presentment` → Kartenzahlung,
  `Direct Debit` → Lastschrift, `Credit/Debit Transfer` → Gutschrift bzw. Überweisung). Vorher stand
  bei Kartenzahlungen „Presentment“ in Art und Verwendungszweck. Weil Hibiscus doppelte Umsätze über
  eine beim Anlegen gespeicherte Prüfsumme aus u. a. Art und Verwendungszweck erkennt, passt der
  N26-Abruf vorhandene Umsätze des Kontos einmalig an (Art, Verwendungszweck, Prüfsumme –
  `N26Altbuchungen`). **Ungetestet** mit echtem N26-Konto; vorher Backup anlegen.
* **Volkswagen Bank (1.0.2):** `banking.vwfs.de/PBODE-FE-UI` leitet seit August 2026 auf die Werbeseite
  `www.vwfs.de` um. 1.0.2 nutzt `https://banking.volkswagenbank.de/#/login` und `…/#/accountoverview`
  (Formularfelder dort unverändert, am 15.12.2026 geprüft). **Ungetestet** (kein VW-Bank-Zugang);
  ein Forennutzer meldet Erfolg mit derselben Änderung. Ob Audi/Skoda/Seat Bank dieselbe Adresse
  nutzen, ist offen. Das Demokonto (`banking.vwfs.de/demokonto`) gibt es nicht mehr.
* **Nicht getestet** mit Instituten, die einen Browser brauchen. Besonders zu prüfen: Start über `BrowserFactory`
  (Chrome und Edge), das erste Nachladen des Selenium Managers (1.0.9, auch ohne Zugang zu Maven Central),
  Camouflage-Modus, der neue Netzwerk-Mitschnitt bei Santander und die TAN-/Captcha-Dialoge.
* Der Menüpunkt „FAQ - Häufige Fragen und Antworten“ (bis 1.0.13 „Ursprüngliche Projektseite (FAQ)“) öffnet seit
  1.0.14 die Fork-FAQ <https://github.com/ajoe/hibiscus.mashup/blob/main/docs/FAQ.md> statt der
  Website-FAQ auf derrichter.de. Daneben gibt es
  (ab 1.0.8) den Menüpunkt „Projektseite auf GitHub“, der https://github.com/ajoe/hibiscus.mashup/ öffnet,
  und (ab 1.0.13) „Fehler melden“ (Issue-Liste https://github.com/ajoe/hibiscus.mashup/issues) sowie
  „Support (Forum)“ (https://homebanking-hilfe.de/forum/index.php?f=33). Der „Über“-Dialog verlinkt
  ebenfalls die GitHub-Seite des Forks und nennt, bis zu welcher Version Sebastian Richter die
  Original-Plugins entwickelt hat (Hibiscus Mashup 0.9.48 bzw. Finance.Websync 0.9.83).
* Die mitgelieferten Bibliotheken sind seit 1.0.7 auf dem Stand vom 15.12.2026 (siehe oben).
* Das Plugin-ZIP ist nicht signiert; Jameica prüft Signaturen nur bei Repositories mit Zertifikat.
* Das ZIP ist durch die mitgelieferten Bibliotheken rund 32 MB groß (war bis 1.0.8 rund 48 MB; 1.0.9 hat
  zuerst die Programmteile des Selenium Managers für vier Betriebssysteme, 10,9 MB, auf das Nachladen beim
  ersten Browser-Abruf umgestellt – siehe „Browser und Treiber“ – und danach `htmlunit-websocket-client`,
  `jsoup`, `commons-validator` und `word-wrap`/`guava-mini` entfernt, zusammen 2,9 MB). Größter Rest ist
  POI mit OOXML-Teil (≈ 13 MB für die Excel-Auszüge von Akbank, Barclays und Bank of Scotland), dann
  HtmlUnit. Der OOXML-Teil davon (poi-ooxml, poi-ooxml-lite, xmlbeans und curvesapi, zusammen 10,1 MB) ist
  seit 1.0.9 abschaltbar – siehe
  „Eigener .xlsx-Leser als Vorschau“ weiter oben; aus dem ZIP genommen wird er, wenn der Weg bestätigt ist.
* Geprüft, aber nicht gemacht: `org.jetbrains:annotations` (30 kB) bleibt, weil 351 Selenium-Klassen auf
  `org.jetbrains.annotations.ApiStatus$Internal` verweisen und die Bibliotheksprüfung jede Lücke meldet;
  `opencsv` (237 kB) und `org.json` (89 kB, PayPal-Antworten) durch andere Bibliotheken zu ersetzen würde
  zwei Stellen mit echten Bankantworten betreffen, die ohne Kontozugang nicht prüfbar sind; HtmlUnit durch
  etwas Schlankeres zu ersetzen passt nicht, weil 28 Dateien `org.htmlunit` importieren.
