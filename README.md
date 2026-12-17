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
Repository stehen in [ENTWICKLUNG.md](ENTWICKLUNG.md#eigenes-plugin-repository).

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

zu **einem** Jameica-Plugin `hibiscus.mashup` (Version 1.0.x, aktuell 1.0.15) zusammen. Es wird als
normales Plugin-ZIP ausgeliefert. Der Quelltext ist aus den Original-Plugins rekonstruiert und wird hier
weiterentwickelt; zusätzliche Add-ons sind nicht mehr nötig.

**Häufige Fragen:** Eine aktualisierte, gekürzte Übernahme der Website-FAQ des Originals – was für den
Fork noch gilt, was entfällt oder ersetzt ist, Hinweise zu PayPal und zum Support über GitHub-Issues –
steht in [`docs/FAQ.md`](docs/FAQ.md) und liegt dem Plugin-ZIP bei.

**Für Entwickler:** Bauen, Herkunft des Quelltexts, technische Details zum Plugin-Repository, die vollständige
Liste der Änderungen gegenüber den Original-Plugins und die Testvermerke stehen in
[`ENTWICKLUNG.md`](ENTWICKLUNG.md); Arbeitsregeln für Beiträge in [`AGENTS.md`](AGENTS.md).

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
* Beim ersten Browser-Abruf lädt das Plugin den **Selenium Manager** (ein kleines Programm, das den Treiber
  sucht) einmal je Selenium-Version von Maven Central nach `~/.cache/selenium/manager/<Selenium-Version>/`.
* Voraussetzung dafür ist nur ein Zugang zu `repo1.maven.org` und der dortigen Datei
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
    `selenium-manager.exe`, sonst `selenium-manager`) – z. B. aus einem eigenen Build (siehe
    [ENTWICKLUNG.md](ENTWICKLUNG.md#selenium-manager-im-build)).
* Ein Fehlversuch behindert den Abruf nicht: Das Plugin schreibt nur einen Hinweis ins Protokoll
  (`[WebSync:SeleniumManager]`) und überlässt Selenium das Suchen – wie vor 1.0.9.
* Reihenfolge: zuerst Chrome, bei Fehlschlag Edge. Festlegen lässt sich das in
  `<Benutzerordner>/cfg/de.derrichter.finance.websync.connector.BrowserFactory.properties`
  mit `browser=auto` (Standard), `browser=chrome` oder `browser=edge`.
* Standardmäßig läuft der Browser unsichtbar (`--headless=new`). Zur Fehlersuche lässt er sich unter
  *Datei → Einstellungen → Mashup* mit „Browser sichtbar starten (zur Fehlersuche)“ für alle Konten
  sichtbar starten (ab 1.0.8, gespeichert als `visible=true` in derselben `.properties`-Datei).
* Downloads der Banken landen in `<temp>/chromedriver-downloads`, das Treiber-Log in
  `<Benutzerordner>/chromedriver.log` (Jameica-Arbeitsordner).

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

## Was ist neu?

Was sich in welcher Version geändert hat, steht bei den [Releases](https://github.com/ajoe/hibiscus.mashup/releases)
und im [`ChangeLog.txt`](src/main/plugin/ChangeLog.txt), das auch im Plugin-ZIP liegt. Die technische Liste
aller Änderungen gegenüber den Original-Plugins steht in
[ENTWICKLUNG.md](ENTWICKLUNG.md#änderungen-gegenüber-den-original-plugins).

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
