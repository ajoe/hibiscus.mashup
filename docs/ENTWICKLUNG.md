# Entwicklung – Hibiscus.Mashup (inkl. Finance.Websync)

> **Originalprojekt:** The Hibiscus-Mashup Project
> **Gründer und ursprünglicher Hauptentwickler:** Sebastian Richter
> **Ursprüngliche Projektseite:** https://hibiscus-mashup.derrichter.de/
> **Weiterentwicklung/Fork:** Hibiscus.Mashup (Fork)
> **Projektseite:**  https://github.com/ajoe/hibiscus.mashup/
>
> Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.

Diese Datei richtet sich an Entwickler. Für Nutzer: [README](../README.md) (Installation, Voraussetzungen,
Fehler melden, Stand der Institute) und [FAQ](FAQ.md) (Einzelheiten). Weitere Unterlagen:

- [`AGENTS.md`](../AGENTS.md) – **Arbeitsregeln, vor der ersten Änderung lesen:** kleine, markierte Änderungen am
  übernommenen Code, Lizenz und Kopfzeilen, Bauen und Testen, Bibliotheksprüfung, Releases, bekannte Fehler
  des Originals
- [`docs/Release-Anleitung.md`](Release-Anleitung.md) – ein Release Schritt für Schritt
- [`docs/Alte-Add-ons-Abhaengigkeiten.md`](Alte-Add-ons-Abhaengigkeiten.md) – welche fremden Plugins die Plugins aus
  dem alten Repository noch verlangen
- [`docs/Wiki-Banken-Tabelle.txt`](Wiki-Banken-Tabelle.txt) – Vorlage für die Banken-Tabelle im Jameica-Wiki
- [`qualitaet/README.md`](../qualitaet/README.md) – Qualitätswerkzeuge, Berichte und Baselines
- [`src/main/plugin/ChangeLog.txt`](../src/main/plugin/ChangeLog.txt) – Änderungen je Version

Der Urhebervermerk muss in **jeder** Quelldatei erhalten bleiben (ist in allen Dateien unter `src/` eingetragen)
und darf in Forks nicht entfernt werden – Kopf für neue Dateien siehe AGENTS.md, Abschnitt 2.

## Herkunft des Quelltexts

Zusammengeführt sind diese beiden bisher getrennt installierten Plugins:

| bisher            | Version             | Inhalt                                                  |
| ----------------- | ------------------- | ------------------------------------------------------- |
| `hibiscus.mashup` | 0.9.48 (Build 625)  | Oberfläche, Konten-Assistent, Sync-Backend für Hibiscus |
| `finance.websync` | 0.9.83 (Build 1177) | Web-Scraping-Bibliothek der einzelnen Institute         |

Der Quelltext ist **aus dem Bytecode rekonstruiert** (Vineflower 1.12.0) – Kommentare und lokale
Variablennamen des Originals fehlen. Die Original-Metadaten (beide `plugin.xml`, ChangeLogs,
Lizenztexte) liegen unverändert in [`original/`](../original/).

Änderungen gegenüber dem Dekompilat sind im Code mit `// Fork x.y.z: Grund` markiert (alle Stellen: `grep -rn "// Fork" src/main/java`) und unter
[Änderungen gegenüber den Original-Plugins](#änderungen-gegenüber-den-original-plugins) beschrieben.

Grundlage sind die **Stable-Versionen** (Mashup 0.9.48, Websync 0.9.83). Die danach nur als Nightly
veröffentlichten Änderungen (Mashup 0.9.48-nightly, Websync 0.9.83-nightly) sind seit **1.0.5**
übernommen. Ermittelt wurden sie so: Klassen beider Stände byteweise vergleichen (3 bzw. 16 geänderte
Klassen), beide Stände mit Vineflower dekompilieren und die Quelltexte vergleichen, dann die
Unterschiede von Hand in den umgebauten Fork-Code übertragen (Markierung `// Fork 1.0.5`).

## Aufbau des Codes

Zwei Paketbäume unter `src/main/java/de/derrichter/` – entsprechend den beiden früheren Plugins:

| Paket                                                 | Inhalt                                                                                                                                                                                                                                                                                      |
| ----------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `finance/websync/institute/<bank>/`                   | die Arbeit an der Bankseite: `WebAuth` (Anmeldung, TAN), `WebPull` (Umsätze holen), `WebUtils` (Selektoren, Hilfen), `InstitutOptions` (BLZ, Adressen); bei manchen Banken `WebPush` (Überweisung) oder `ApiPull`                                                                           |
| `finance/websync/connector/`                          | Start von Browser und HtmlUnit: `BrowserFactory`, `BrowserOptions`, `SeleniumManagerResolver`, `HtmlUnitWebClientInit`, `NetworkCapture`                                                                                                                                                    |
| `finance/websync/utils/`                              | gemeinsame Helfer (Text, Dateien, Excel, Zip); `webdrivertools/` mit `SeleniumUtils`, `HTMLUnitUtils`, `FriendlyCaptcha`                                                                                                                                                                    |
| `hibiscus/mashup/crossover/websync/institute/<bank>/` | die Anbindung an Hibiscus: je Institut ein `Collector` (Abruf; bei mehreren Produkten z. B. `Collector_Kk`, `Collector_Tg`) bzw. `Transfer` (Überweisung), abgeleitet von `crossover/interact/KontoSyncHandler` (`isSupported`, `run`, `insertProperties` für die Sync-Optionen des Kontos) |
| `hibiscus/mashup/crossover/interact/`                 | `MashupChecker` (Liste aller Collector; der erste, dessen `isSupported` passt, ruft ab), `Auth`/`ApiAuth` (Zugangsdaten, ruft `WebAuth.loginWithSelenium` bzw. `loginWithHTMLUnit` per Reflection auf), `DataWorker` (Zeitraum, Umsätze und Saldo nach Hibiscus)                            |
| `hibiscus/mashup/crossover/websync/`                  | das Sync-Backend für Hibiscus (`WebSynchronizeBackend`, Jobs für Kontoauszug und Überweisung)                                                                                                                                                                                               |
| `hibiscus/mashup/gui/`, `tools/`, `diagnose/`         | Oberfläche (Konto-Assistent, Einstellungen, Dialoge), Start-Aufgaben (`LegacyWebsyncRemover`, `LegacyAddonsMelder`, `Migration`), Diagnose-Bericht                                                                                                                                          |

Ein neues Institut braucht beides – die Klassen unter `finance/websync/institute/` und einen `Collector` –
sowie Einträge in `MashupChecker`: die `InstitutOptions` in `getWebSyncInstituteParameter` (Institutsliste
des Konto-Assistenten) und den `Collector` in der Liste der Abrufe. Unit-Tests liegen unter `src/test/java` (nur Logik ohne Bank und
Browser, siehe AGENTS.md Abschnitt 3).

## Ein Institut anpassen

Der übliche Fall: Eine Bank hat ihre Seite geändert, ein Nutzer meldet einen Fehler. Es gibt keine Testzugänge;
geprüft wird über die Rückmeldung des Nutzers.

1. **Diagnose-Bericht** aus dem Issue lesen (Versionen, Browser, die letzten Warnungen und Fehler). Fehlt er,
   danach fragen – nicht nach dem Support-Paket (enthält Namen, IBAN und Umsätze).
2. **Stelle finden:** Die Protokollzeilen nennen Institut und Schritt (`[WebSync:<Bank>] [<Methode>] …`).
   Öffentlich erreichbare Teile der Bankseite (Anmeldeseite, ausgelieferte JavaScript-Bündel) zeigen oft, was
   sich geändert hat. Wenn der Nutzer mithelfen kann: Browser sichtbar starten lassen (_Datei → Einstellungen →
   Mashup_) und beschreiben lassen, wo der Abruf stehen bleibt.
3. **Ändern** nach AGENTS.md: so klein wie möglich, jede Stelle mit `// Fork x.y.z: Grund`; bei der Gelegenheit
   feste Pausen vor dem Klick durch `WebDriverWait` ersetzen. Zusätzliche `Logger.info`-Zeilen an den
   unsicheren Stellen helfen beim nächsten Bericht (ohne persönliche Daten).
4. **Beschreiben:** ChangeLog (was, wo, warum), hier unter
   [Institute](#institute), Tabelle [Stand der Institute](#stand-der-institute-im-einzelnen) und die Kurzfassung im README
   (🔧 angepasst, ungetestet).
5. **Bestätigen lassen:** Nach dem Release im Issue um eine Rückmeldung bitten (Vorlage „Abruf funktioniert“)
   und danach den Stand auf 👍 setzen.

## Bauen

Voraussetzungen: JDK 17 oder neuer (JDK 21 oder neuer, damit auch Error Prone prüft), eine lokale
Jameica-Installation mit Hibiscus und Maven 3.10 oder neuer – oder der mitgelieferte Maven Wrapper
(`./mvnw` bzw. `mvnw.cmd`, lädt Maven 3.10.3).

Jameica und Hibiscus liegen nicht in Maven Central und werden zum Kompilieren aus der lokalen Installation
gelesen. Die Pfade stehen in `.mvn/maven.config` (nicht in Git; Vorlage `.mvn/maven.config.example`):
`-Djameica.home=` ist der Programmordner von Jameica, `-Dhibiscus.home=` der Plugin-Ordner von Hibiscus –
meist `<Jameica-Ordner>/plugins/hibiscus` (Linux `~/.jameica`, macOS `~/Library/jameica`, Windows
`C:\Users\<Name>\.jameica`).

Die Basis-Jars werden bei jedem Build von der `pom.xml` selbst registriert: sieben Executions
(`basis-*`) des `maven-install-plugin` laufen in der Phase `validate`, also bevor Maven die
`provided`-Abhängigkeiten auflösen muss, und installieren die Jars mit `install:install-file`
(Version `local`) ins lokale Maven-Repository. Pfade, `-Dmaven.repo.local` und Settings kommen aus
`.mvn/maven.config` bzw. der Kommandozeile; Optionen auf der Kommandozeile haben Vorrang. Fehlt ein
Jar, bricht der Build mit dem Dateinamen ab.

Die Oberflächenbibliothek SWT kommt aus `lib/swt/<Ordner>` von Jameica. Voreingestellt ist `win64` (auch für die
GitHub-Builds, die unter Linux das win64-Paket nutzen). Enthält das eigene Jameica-Paket nur einen anderen Ordner, meldet der Build
ein fehlendes `swt.jar`; dann `-Dswt.platform=` mit dem Ordnernamen in `.mvn/maven.config` ergänzen: `linux64`, `linux-arm64`,
`macos64`, `macos-aarch64` oder `win-aarch64` (ab 1.0.20). Es zählt das Paket, nicht das Betriebssystem. Dann:

```bash
./mvnw -B verify              # Windows: mvnw.cmd -B verify
```

`verify` kompiliert, führt die Unit-Tests aus, prüft die Bibliotheken gegen die angegebene
Jameica-/Hibiscus-Installation und baut das ZIP (siehe [AGENTS.md](../AGENTS.md), Abschnitt 3 und 4). Seit 1.0.10
laufen dabei auch die Qualitätswerkzeuge (Maven Enforcer, Error Prone, SpotBugs mit FindSecBugs, PMD, CPD,
ArchUnit, JaCoCo); vorhandene Funde stehen in Ausgangslisten, nur neue brechen ab – siehe
[qualitaet/README.md](../qualitaet/README.md). Abkürzungen (`-DskipTests`, einzelne Werkzeuge abschalten,
Besonderheiten von PowerShell und Git Bash) stehen in AGENTS.md, Abschnitt 3.

### Trusted Checksums (Integrität der Maven-Artefakte)

Die committeten `*.sha512`-Dateien in `.mvn/checksums/` enthalten die SHA-512-Prüfsummen
aller Artefakte, die Maven aus Maven Central auflöst (Abhängigkeiten und Build-Plugins).
Maven Resolver (Trusted Checksums, seit Maven 3.9) prüft sie bei jedem Build gegen die
aufgelösten Artefakte – auch aus dem lokalen Cache. Ändert sich ein Artefakt nach der
Aufzeichnung, bricht der Build ab. Die GitHub-Action `build.yml` läuft mit den
entsprechenden `-D`-Flags und `--strict-checksums`.

Die Hashdatei ist der Vertrauensanker: Beim Aufzeichnen wird dem Inhalt von Maven Central
vertraut; danach erkennt jede spätere Änderung. Nach bewussten Änderungen an Abhängigkeiten
oder Plugins neu aufzeichnen (Befehl und Ablauf in `.mvn/checksums/README.md`) und die
Hashdatei committen.

Die sieben Basis-JARs (Version `local`, aus der lokalen Installation) sind nicht enthalten:
`failIfMissing=false` lässt die Prüfung für sie aus, in der CI werden die Basis-ZIPs von
willuhn.de per SHA-256 geprüft. Eine von einem Build erzeugte `checksums-local.sha512` wird
deshalb nicht committet.

Ergebnis: `target/hibiscus.mashup-<version>.zip`

```
hibiscus.mashup/
├── plugin.xml
├── hibiscus.mashup.jar        ← Klassen aus beiden Plugins
├── lib/                       ← alle Bibliotheken: Selenium 4.55 (Selenium Manager ohne die
│                                 Programmteile für vier Betriebssysteme – siehe „Selenium Manager
│                                 im Build“), HtmlUnit 5.10, commons-lang3/-io/-codec, json,
│                                 opencsv u. a. (28 JARs in lib/, plus hibiscus.mashup.jar)
├── img/                       ← Icons und Institutslogos beider Plugins
├── FAQ.md, Freigabe-Sebastian-Richter-2026-12-04.md
├── docs/                        ← LICENSE-Sebastian-Richter-Projekt.md, URHEBER-Sebastian-Richter-Projekt.md und Freigabe-Sebastian-Richter-2026-12-04.md
├── LICENSE.txt
└── ChangeLog.txt
```

Die Repository-Dokumentation liegt unter `docs/`. `LICENSE-Sebastian-Richter-Projekt.md` und
`URHEBER-Sebastian-Richter-Projekt.md` werden im Plugin-ZIP nur dort abgelegt; die Freigabe liegt zusätzlich
im Plugin-Hauptverzeichnis. `ENTWICKLUNG.md` wird nicht mitgeliefert; in `URHEBER-Sebastian-Richter-Projekt.md`
verweist der Link darauf auf die Repository-URL.

Weitere Maven-Properties: `plugin.url` (`<url>` in der `plugin.xml` des ZIPs), `plugin.homepage`,
`plugin.buildnumber`, `selenium.manager.binaries.mitliefern` (`true` = Selenium Manager mitsamt den
Programmteilen aller vier Betriebssysteme mitliefern) und `bibliotheken-pruefung.skip`.

## Plugin lokal testen

Jameica lädt beim Start automatisch alle Verzeichnisse unter `<Jameica-Ordner>/plugins/`, die eine
`plugin.xml` enthalten – eine entpackte Installation wird also ohne weitere Registrierung geladen
(nur ein Neustart von Jameica ist nötig; ein Plugin-Neustart allein gibt es nicht).

1. ZIP bauen (`./mvnw -B verify`, schneller mit `-DskipTests`; Windows entsprechend mit `mvnw.cmd`).
2. In Jameica unter _Datei → Einstellungen → Plugins_ beim Eintrag **Hibiscus.Mashup** „Manuell
   aktualisieren…“ wählen und `target/hibiscus.mashup-<version>.zip` einspielen; Jameica neu starten.
   Alternativ das ZIP direkt entpacken (gleiche Wirkung, ohne Dialog):
   `unzip -o target/hibiscus.mashup-<version>.zip -d <Jameica-Ordner>/plugins/` – dabei werden
   `hibiscus.mashup.jar`, `plugin.xml`, `lib/`, `img/` und `lang/` ersetzt; danach Jameica neu starten.
   Für reine Java-Änderungen genügt sogar ein Patch des installierten Jars (Jameica vorher schließen):
   `./mvnw -B compile -DskipTests`, dann aus `target/classes`
   `zip -u <Jameica-Ordner>/plugins/hibiscus.mashup/hibiscus.mashup.jar 'de/derrichter/.../Klasse*.class'`
   (das `*` zieht die inneren Klassen mit ein); Sprachdateien lassen sich ohne Build kopieren
   (`src/main/plugin/lang/*.properties` nach `plugins/hibiscus.mashup/lang/`). Vor dem Commit/Push
   trotzdem einmal den vollständigen `./mvnw -B clean verify` laufen lassen.
3. Protokoll: `<Jameica-Ordner>/jameica.log`. Mehr Einzelheiten mit dem Log-Level DEBUG oder TRACE in den
   Jameica-Einstellungen (danach wieder auf INFO).
4. Zur Fehlersuche an Browser-Instituten den Browser sichtbar starten (_Datei → Einstellungen → Mashup_).
5. Den Menüpunkt _Mashup → Diagnose-Bericht_ ausprobieren – so sieht auch der Bericht eines Nutzers aus.

Ohne eigenen Bankzugang lässt sich so nur prüfen, dass das Plugin startet, die Menüpunkte gehen und PayPal
abruft (eigener Zugang des Maintainers); siehe [Testvermerke](#testvermerke).

## Selenium Manager im Build

**Seit 1.0.9** ist das _Programm_ des Selenium Managers nicht mehr im Plugin-ZIP enthalten – es
kommt beim ersten Browser-Abruf. Grund: das jar `selenium-manager-<Version>.jar` liefert das
Programm viermal aus – für Windows, macOS, Linux x86_64 und Linux arm64 – gepackt 10,9 MB, also rund
ein Viertel des Plugin-ZIPs (48,4 MB). Im Build werden diese vier Ordner aus dem jar entfernt
(Klassen und Lizenztexte bleiben enthalten, das jar wiegt dann nur noch 87 kB), und
`SeleniumManagerResolver` holt die für das eigene Betriebssystem nötige Datei von Maven Central nach
`~/.cache/selenium/manager/<Selenium-Version>/` – genau dorthin, wo Selenium sie selbst sucht. Geladen
wird dafür das unveränderte jar (11,0 MB); behalten wird nur das eigene Programm (3,8 MB unter
Windows). Bei Netzfehlern gibt es bis zu drei Versuche; die 15 Sekunden zum Verbinden schließen den TLS-Aufbau
und die Zertifikatsprüfung durch Jameica ein. Scheitern sie, erklärt `DownloadFehler` das in Fortschritt und Fehlermeldung
mit Adresse, Grund und Zielordner; ebenso, wenn der Selenium Manager den Treiber nicht laden kann (dessen Grund steht erst in
der zweiten Zeile der Selenium-Meldung). Das geschieht einmal je Selenium-Version – danach bleibt es wie bisher. Das Plugin-ZIP ist
damit 36,7 MB groß; die weiteren in 1.0.9 entfallenen Bibliotheken (siehe „Kleinere Bibliotheken“)
bringen es auf 32,2 MB. `mvn -B package -Dselenium.manager.binaries.mitliefern=true` lässt das jar
unverändert; die vier Programmteile liegen bei jedem Build unter `target/manager-programmteile/`.
Hat ein altes Add-on `hibiscus.scripting.selenium` Vorrang, steckt das Programm in dessen jar, bei Selenium 4.34 für Linux
noch unter `linux/`. `SeleniumManagerResolver.stecktImJar` erkennt beides und lädt dann nichts (1.0.24).

Der Netzwerk-Mitschnitt (früher BrowserUp-Proxy, nur Santander) läuft über das Chrome-DevTools-Protokoll des
Browsers selbst.

## Umstieg von 0.9.48 – Technik

Den Ablauf für Anwender beschreibt das README ([Umstieg für bestehende Nutzer](../README.md#umstieg-für-bestehende-nutzer-migration)),
Einzelheiten die [FAQ](FAQ.md#umstieg-von-den-originalen-einzel-plugins). Das neue Plugin heißt weiterhin
**`hibiscus.mashup`** und behält alle Paket- und Klassennamen: Konten, Einstellungen und Arbeitsordner verweisen
per Klassen- bzw. Plugin-Namen darauf, Jameica behandelt den Umstieg deshalb wie ein Update von 0.9.48 auf 1.0.x.
**Ein Umbenennen von Plugin oder Paketen würde diese Verknüpfungen brechen** und eine echte Datenmigration
erfordern.

Die bisherigen Versionen stehen im Jameica-Log (`tools/UpdateNotice`): die von `finance.websync`
beim Start, an dem das alte Plugin gefunden wird, die von `hibiscus.mashup` beim ersten
erfolgreichen Start nach dem Update. Ist es jeweils die letzte Original-Version
(`hibiscus.mashup` 0.9.48, `finance.websync` 0.9.83), erscheint sie nur als DEBUG; jede andere
Version erscheint als WARN mit dem Hinweis, dass dieser Umstieg nicht getestet ist.

## Eigenes Plugin-Repository

Der Fork liefert sein Plugin-Repository über **GitHub Pages** aus – gehostet im
verwaisten Branch `repository` (ohne gemeinsame Historie mit `main`). Der
Workflow `.github/workflows/plugin-repository.yml` hält ihn aktuell: Beim
Veröffentlichen eines Releases (und manuell über _Actions → Plugin-Repository →
Run workflow_) nimmt er `src/repository/repository.xml` aus dem Standard-Branch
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
Release um ein ZIP wächst; ältere Fassungen gibt es in den GitHub-Releases. Seit 1.0.16 signiert der Workflow
das ZIP auf Pages und legt das Zertifikat dazu (siehe „Signatur des Plugin-Repositorys“ unten).

**Einmalige Einrichtung:** Der Branch `repository` muss zuerst durch einen Lauf
des Workflows entstehen (zum Testen _Actions → Plugin-Repository → Run
workflow_, oder ein Release veröffentlichen). Danach die Quelle in den
Repository-Einstellungen (_Settings → Pages_) auf Branch `repository` stellen.

Für dieses Repository ist beides erledigt (seit 17.12.2026). Lief der Workflow bei einem Release nicht oder
schlug er fehl, lässt er sich für ein vorhandenes Release nachholen:
`gh workflow run plugin-repository.yml --repo ajoe/hibiscus.mashup -f tag=vX.Y.Z`.

### Signatur des Plugin-Repositorys

Seit 1.0.16 ist das ZIP im Plugin-Repository signiert. Jameica prüft dabei (nachgelesen im Bytecode von
Jameica, `de.willuhn.jameica.update.*` und `RepositoryService.checkSignature`):

- **Zertifikat:** `<plugins certificate="https://ajoe.github.io/hibiscus.mashup/hibiscus.mashup.pem">` in
  `repository.xml`. Jameica lädt die PEM-Datei beim Öffnen des Repositorys und prüft sie mit dem eigenen
  TrustManager. Ein selbst ausgestelltes Zertifikat zeigt Jameica beim ersten Mal an und fragt, ob es ihm
  vertrauen soll; danach merkt es sich das. Lehnt der Nutzer ab, überspringt Jameica die Gruppe.
- **Signatur:** `<Download-URL>.sha1`, also `hibiscus.mashup/hibiscus.mashup-X.Y.Z.zip.sha1` neben dem ZIP.
  Trotz des Namens ist das **kein Hashwert**, sondern die binäre SHA1withRSA-Signatur des ZIPs
  (`de.willuhn.security.Signature`, PKCS#1 v1.5 – dasselbe Format wie `openssl dgst -sha1 -sign`).
- **Regeln** (`Repository.enforceSignaturePolicy`): Eine `.sha1` ohne Zertifikat lehnt Jameica ab. Ohne
  `.sha1` fragt es beim Installieren „… wurde vom Herausgeber nicht signiert …“ und kann das Plugin **nicht
  automatisch** installieren („unsigned plugins cannot be installed automatically“). Eine falsche Signatur
  bricht die Installation ab („Signatur des Plugins … ungültig“).

Der Workflow holt `src/repository/hibiscus.mashup.pem` aus dem Standard-Branch, prüft, dass das Attribut
`certificate` darauf zeigt, und signiert im Schritt „ZIP signieren“ mit dem privaten Schlüssel aus dem Secret
`PLUGIN_SIGNATUR_KEY`. Vorher prüft er, dass das Zertifikat RSA ist, nicht abgelaufen ist (Warnung, wenn es
in weniger als einem Jahr abläuft) und zum Schlüssel passt; danach prüft er die Signatur gegen das Zertifikat.
Fehlt das Secret oder die PEM-Datei, bricht der Lauf ab – es gibt keinen stillen Rückfall auf ein unsigniertes
Repository. Der SHA-256-Fingerabdruck des Zertifikats steht in der Zusammenfassung des Laufs.

**Einmalige Einrichtung** (der private Schlüssel kommt nie ins Git):

```bash
openssl req -x509 -newkey rsa:4096 -sha256 -days 3650 -nodes -keyout mashup-signatur.key -out src/repository/hibiscus.mashup.pem -subj "/CN=Hibiscus Mashup Fork Plugin-Signatur"
```

```bash
gh secret set PLUGIN_SIGNATUR_KEY --repo ajoe/hibiscus.mashup < mashup-signatur.key
```

```bash
openssl x509 -in src/repository/hibiscus.mashup.pem -noout -fingerprint -sha256
```

Danach `mashup-signatur.key` an einem sicheren Ort außerhalb des Repositorys aufbewahren (z. B. im
Passwortmanager), die PEM-Datei auf `main` committen und den Fingerabdruck in `docs/FAQ.md`
(„Zertifikat des Plugin-Repositorys“) eintragen. Geht der Schlüssel verloren oder läuft das Zertifikat ab,
braucht es ein neues Paar; alle Nutzer müssen dann dem neuen Zertifikat einmal vertrauen (im FAQ ankündigen).

Lokal prüfen, ob eine Signatur zu Jameica passt (mit dem `de_willuhn_util.jar` aus `<jameica>/lib/de_willuhn_util/`
lässt sich alternativ `de.willuhn.security.Signature verify` nutzen, das aber einen JKS-Keystore verlangt):

```bash
openssl dgst -sha1 -verify <(openssl x509 -in hibiscus.mashup.pem -noout -pubkey) -signature hibiscus.mashup-X.Y.Z.zip.sha1 hibiscus.mashup-X.Y.Z.zip
```

Die ZIPs in den GitHub-Releases bleiben unsigniert (dort steht die SHA-256-Prüfsumme im Release-Text); Jameica
prüft Signaturen nur bei der Installation aus einem Repository.

### Aufbau

Der allgemeine Aufbau – wie `repository.xml`, `plugin.xml` und das ZIP
zusammenwirken und wie Jameica sie ausliest – steht im
[Jameica-Wiki](https://www.willuhn.de/wiki/doku.php?id=develop:repository); die
Vorlage liegt unter `src/repository/repository.xml`. `-Dplugin.url=…` beim Build setzt
nur die `<url>` in der `plugin.xml` des ZIPs (Standard: Download im GitHub-Release); für das Repository auf
Pages schreibt der Workflow sie ohnehin um.

## Änderungen gegenüber den Original-Plugins

Nach Themen geordnet, innerhalb eines Themas nach Version (AGENTS.md, Abschnitt 1).

**Dokumentation (1.0.28)**

- Browserauswahl (1.0.28): Die Erklärung zu `browser=auto|chrome|edge|firefox` steht jetzt in `docs/FAQ.md`
  („Browser auswählen“) statt in der README; die README nennt nur noch die Browser-Voraussetzung und verlinkt
  auf die FAQ. Kein Code geändert; `BrowserFactory.configuredBrowser()` liest weiterhin `browser` aus
  `cfg/de.derrichter.finance.websync.connector.BrowserFactory.properties`.
- `ENTWICKLUNG.md`, `LICENSE-Sebastian-Richter-Projekt.md` und `URHEBER-Sebastian-Richter-Projekt.md` liegen im
  Repository unter `docs/`. Die Verweise in README, FAQ, Release-Anleitung, AGENTS.md und Workflows
  sind angepasst. Im Plugin-ZIP liegen beide Dokumente ausschließlich unter `docs/`; die Freigabe bleibt zusätzlich
  im Hauptverzeichnis. Im Repository-Root liegt zusätzlich die gewünschte leere `LICENSE.md`.

### Zusammenführung und Entferntes

**Zusammenführung**

- `plugin.xml`: nur noch `<import plugin="hibiscus">`; Version 1.0.0; Lizenzzeile ergänzt.
- `HibiscusMashup` (Konstruktor): statt „finance.websync muss installiert sein" jetzt
  `LegacyWebsyncRemover` (neu): merkt ein noch vorhandenes `finance.websync` per `.deletemarker`
  zum Löschen beim nächsten Start vor.
- `WebSynchronizeBackend`, `InfoDialog`: Versionsinfo von Finance.Websync aus `hibiscus.mashup.jar`.
- `plugin.xml`, `LicenseControl` (1.0.28): Die im Lizenzfenster angezeigte Beschreibung enthält keinen Zusatz „Finance.Websync“ mehr. Auch eine noch vorhandene veraltete `finance.websync_info.xml` aus älteren Installationen wird nicht angezeigt; historische Urheber- und Original-Lizenzangaben bleiben unverändert.

**Stufe 1 – entfernt**

- Archiv-Code (`_archiv`), Firefox/GeckoDriver, PhantomJS, BrowserUp-Proxy.
- Eigener Chromium-/ChromeDriver-Download samt Prüfsumme von derrichter.de, Entpacker für
  dmg/tar/tar.gz/tar.bz2, alle Versionsprüfungen der Add-ons (`utils/check/*` außer Java).
- Selbst-Installer, eigene Update-Suche, Repository-Browser und Forums-Links im Menü.
- Datei-Migration aus Hibiscus-Scripting-Zeiten, die fremde Skripte löschte und Jameica-
  Konfigurationsdateien umschrieb. Die Normalisierung der Kontodaten (`Migration.runOnDBobjects`)
  bleibt.
- Ungenutzte Klassen (`OnlineUtils`, `SecurityUtils`, `ObjectFactory`, `RequestMethod`,
  `ImageUtils`, alte Postbank-Seite `*_oldSite`, ungenutzte `InstitutOptions_*`).

**Stufe 3 – Logger und Dialoge**

- Rund 1 400 Aufrufe der Form `Method LogInfo = externalLogger.getMethod("info", …);
LogInfo.invoke(LogInfo, …)` sind jetzt direkte Aufrufe von `Logger`, `WebProgressMonitor` und
  `WebDialogs`. Die Parameter `Class<?> externalLogger/-ProgressMonitor/-DialogInterface` sind aus
  allen Methoden entfernt, `WebLogger` ist entfallen.
- Die Fehlerbehandlung der Dialoge fängt jetzt die eigentliche Ausnahme statt
  `InvocationTargetException` (sonst wäre ein Abbruch durch den Benutzer nicht mehr erkannt worden).
- Nur der Login-Aufruf in `crossover/interact/Auth` bleibt reflektiv (wählt die Institutsklasse
  zur Laufzeit) – mit angepassten Parameterlisten.
- `img/300/eye.png` (1.0.25): Von 512×512 auf 48×48 Pixel verkleinert. Das Symbol für den Passwort-
  Sichtbarkeitsknopf bleibt gleich; nur die HiDPI-Datei entspricht jetzt den anderen 300-%-Symbolen.
- **Vier Logos erneuert (1.0.25)**, in allen Stufen (100, 150, 200, 300 %) und ohne Änderung am Java-Code, die Dateinamen bleiben:
  `ingdibasepa` (Ausschnitt des alten Logos ohne „DiBa“ und SEPA-Zeichen), `barclaysvisa` (easybank-Logo aus `barclays`, Visa-Zeichen aus
  `original/nicht-genutzt/300/institutlogo-amazonvisa.png`), `weltsparen` (Höhe auf zwei Drittel, damit das Zeichen wieder ein Kreis ist) und
  `c24` (neu verkleinert aus der Fassung in Commit 27b7cc8, 1280×895). Neue Logos nie auf 120×40 strecken, sondern mit Rand einpassen.
  Alle vier haben weißen Grund: Dunkle Schrift auf Transparenz ist bei dunkler Oberfläche kaum zu lesen.
  Deshalb ebenso auf weißen Grund gesetzt: `advanziabank`, `banknorwegian`, `bbva`, `crediteuropebank`, `leaseplanbank` und `revolut`.

**Bereinigung des Repositorys (1.0.9)** – keine Änderung am Plugin-ZIP, nur Ordnerstruktur und
Build-Konfiguration:

- **22 ungenutzte Bilder** nach `original/nicht-genutzt/` verschoben (nicht gelöscht). Der Build
  kopiert `src/main/plugin` vollständig, `original/` ist nicht im Build. Die 22 sind: 11
  Institut-Logos als echte Alt-Varianten der genutzten Logos (`dkb` gegenüber `dkbvisa`,
  `mercedesbenzbank` gegenüber `mercedescard`, `payback` gegenüber `paybackvisa` und weitere),
  5 Finance.Websync-Symbole und 6 Mashup-/Test-Reste. Die beiden Ausnahmen
  (`financewebsync-icon-64x64.png` und `program-test.png`) werden nur im Referenzmaterial unter
  `original/` genannt und sind im Live-Build nicht referenziert.
  Seit 1.0.25 liegen dort auch ihre vergrößerten Fassungen (`150/`, `200/`, `300/`) und das Logo `amazonvisa`,
  zusammen 58 Bilder. Bis dahin waren sie noch im ZIP.
- **Die drei verwaisten Checksum-Dateien** in `src/main/plugin/lib/json-java/`
  (`json-20190722.jar.{md5,sha1,asc}.txt`) wurden entfernt (der Nutzer braucht sie nicht mehr;
  sie gehören zum alten Vor-Maven-Stand, das jar war nie im Repo – `org.json` kommt über Maven
  `org.json:json:20261213`; die `.asc.txt` ist ohne den Schlüssel des Originalautors nicht neu
  erzeugbar). `LICENSE.txt` und `README.md` (Quelltext der Originalbibliothek) bleiben erhalten.
- **Die sieben ungenutzten Klassen** (`server/AbstractUpdate`, `PassportRegistry`,
  `WebPassportList`, `TANDialog`, `DialogFactory`, `GenericObjectHashMap`, `GenericObjectSQL`)
  wurden mit `// Fork 1.0.9` als vermutlich überflüssig und entfernbar markiert; seit 1.0.25 sind sie entfernt.
- **pom.xml:** der feste `httpclient`-4.5.14-Pin wurde entfernt (der Code importiert
  `org.apache.http` nicht direkt – nur ein Logger-Name in `HtmlUnitWebClientInit` –, die Version
  kommt aus der HtmlUnit-Auflösung) und `commons-codec` 1.23.0 mit einem Erklärkommentar
  versehen (kommt nur transitiv über HtmlUnit, die mitgelieferte Kopie bleibt).

### Bibliotheken

**Stufe 2 – Bibliotheken und Browser**

- Selenium, HtmlUnit, POI (bis 1.0.24) und alle kleinen Bibliotheken liegen in `lib/` des Plugins (bis 1.0.6
  gleiche Versionen wie in den bisherigen Add-ons; ab 1.0.7 neuere, siehe unten).
- Ab 1.0.7 auf aktuelle Versionen angehoben (Stand 15.12.2026): Selenium 4.31 → 4.55,
  HtmlUnit 4.4 → 5.9 (ab 1.0.18: 5.10), POI 5.3 → 6.0.1, dazu commons-lang3/-text/-codec/-io/-compress,
  json und opencsv. Die transitiven Abhängigkeiten (u. a. httpclient/httpcore/httpmime,
  bis 1.0.24 auch curvesapi, xmlbeans, SparseBitSet, log4j-api und commons-collections4) kommen mit. Dafür ist jetzt Java 17 nötig
  (HtmlUnit 5, POI 6). `commons-validator`, `jsoup`, `word-wrap` und `guava-mini` entfallen ab 1.0.9 wieder –
  siehe „Kleinere Bibliotheken“.
  Einzige Codeänderung: In `ZipFileUtils` ist `ArchiveException` ab commons-compress 1.28 eine
  `IOException` (ab 1.0.25 ohne commons-compress, siehe unten). `commons-exec`, `commons-net` und Brotli werden nicht mehr gebraucht; neu sind
  JetBrains-`annotations` (von Selenium).
- Ab 1.0.3 nicht mehr enthalten, weil nicht benötigt: Byte Buddy (nur für Seleniums `Augmenter`
  und `WebDriverDecorator`; der Netzwerk-Mitschnitt nutzt `HasCdp` direkt) und `commons-math3`
  (nur für die Formelberechnung in POI; das Plugin liest nur Zellwerte). Ausschlüsse in `pom.xml`.
- Ab 1.0.8 nicht mehr enthalten, weil nicht benötigt: die 11 OpenTelemetry-Artefakte von
  `selenium-remote-driver` (rund 1 MB). Die einzigen OpenTelemetry-Aufrufe von Selenium sitzen im
  `enableTracing`-Zweig der `RemoteWebDriver(URL,…)`-Konstruktoren (Property
  `webdriver.remote.enableTracing`); das Plugin baut nur lokale `ChromeDriver`/`EdgeDriver`/`FirefoxDriver` mit
  fertigem `CommandExecutor` und erreicht diesen Zweig nie. Die 8 Tracing-Klassen von Selenium
  bleiben im Jar; `io/opentelemetry/` ist in der Bibliotheksprüfung als entbehrlich dokumentiert.
- Ab 1.0.25 nicht mehr enthalten: `commons-compress` (1,1 MB). Nur `ZipFileUtils` nutzte es, und das Plugin packt damit nur
  (`compressDirectory`: Support-Paket in `SysUtils`, Screenshot-Archiv in `HTMLUnitUtils`). Das macht jetzt `java.util.zip`: gleiche
  Pfade und Namen im Archiv, `.DS_Store` weiter ausgelassen, Änderungszeit der Dateien bleibt erhalten. Entfallen sind Unix-Rechte,
  Besitzer und symbolische Links im Archiv sowie die ungenutzten Methoden `extractAll`, `extract`, `isPosixFileStore` und
  `getPosixPermissionsAsInt`/`-AsSet`. Die `optional`-Regeln für zstd, xz, Brotli und ASM in der Bibliotheksprüfung sind weg.
  Für die Tests kommt `commons-compress` weiter über `poi-ooxml` mit. Test: `ZipUndDateiUtilsTest`.
- Ab 1.0.25 nicht mehr enthalten: `commons-text` (265 kB). Das Plugin brauchte daraus nur `StringEscapeUtils.unescapeHtml4` (HTML-Zeichen
  wie `&auml;`) und `WordUtils.wrap` (Zeilenumbruch in Fehlertexten von PayPal und Suresse, Zeilenzahl im Passwort-Dialog). Beides macht
  die neue Klasse `finance/websync/utils/TextUmwandlung` (`unescapeHtml4`, `umbrechen`) mit gleichem Ergebnis. Sie kennt bewusst nur die
  252 Namen aus HTML 4: Mit weiteren (`&apos;`, `&plus;`) sähen Umsatztexte anders aus als die schon gespeicherten, und Umsätze könnten
  doppelt erscheinen. Einziger Unterschied: Bei einer ungültigen Nummer über `&#1114111;` bleibt der Text stehen, commons-text brach mit
  einer Ausnahme ab. `opencsv` verweist nur in ungenutzten Teilen darauf (dort ausgeschlossen, `optional`-Regel). `commons-text` ist noch
  Testabhängigkeit, `TextUmwandlungTest` vergleicht beide. Übertragbar: Import und Aufrufe ersetzen, die Klasse als Ganzes übernehmen.
- Ab 1.0.6 aus der Basis genommen statt mitgeliefert: Guava (Hibiscus, `guava-31.1-jre`, samt
  `failureaccess`) und `commons-logging` (Jameica, 1.2). Alle Jars landen in **einem** gemeinsamen
  Classloader in der Reihenfolge Jameica → Hibiscus → Plugin, die erste gefundene Klasse gewinnt.
  Die eigenen Kopien wurden deshalb schon vorher größtenteils verdeckt. Selenium 4.31 brauchte aus
  Guava nur `Function` und `Joiner`, Selenium 4.55 (ab 1.0.7) nur noch `MediaType.OCTET_STREAM`;
  alles gibt es in 31.1. Entfallen sind auch Guavas Begleit-Jars. In `pom.xml` als `provided`.
  `jspecify` war in 1.0.6 ebenfalls ausgeschlossen, ist ab 1.0.7 aber wieder enthalten, weil
  `selenium-json` 4.55 die Annotation `@Nullable` zur Laufzeit abfragt.
- Nicht als mitgelieferte Plugin-Bibliothek: Hibiscus' `httpclient5` (HtmlUnit braucht – auch in der neuesten
  Version 5.9 – `httpclient` 4.5 im Paket `org.apache.http`, fest verbaut in `WebClient`, `Cookie`,
  `XMLHttpRequest`), Jameicas Rhino (HtmlUnit nutzt den eigenen Fork `htmlunit-core-js`),
  `commons-lang` 2 und `commons-collections` 3 (andere Pakete als lang3/collections4). Jameica referenziert
  selbst `org.apache.commons.lang.StringUtils`; `commons-lang` 2.6 steht deshalb zusätzlich als `provided` in
  `pom.xml`, damit SpotBugs den Analyse-Classpath vollständig hat. Es wird nicht ins Plugin-ZIP kopiert.
- Neu: `connector/BrowserFactory` + `BrowserOptions` – ein einziger Startpunkt für alle
  26 Sammler/Überweisungen (vorher je ein eigener Block mit Gecko-/Chrome-/Proxy-Varianten).
  Chrome, Edge oder Firefox (ab 1.0.25), Treiber über Selenium Manager, Proxy aus den Jameica-Einstellungen,
  Camouflage-Modus mit gepatchtem Treiber bei Chromium und dynamisch geladener Buster-Erweiterung 3.4.2.
- Neu: `connector/NetworkCapture` – liest Netzwerk-Antworten über das DevTools-Protokoll
  (ersetzt den HAR-Mitschnitt von BrowserUp).
- commons-lang 2 → commons-lang3.

**Lizenzdokumentation und „Über“-Dialog (1.0.22)**

- `URHEBER.md` listet die aktuell mitgelieferten Bibliotheken und ihre Lizenzen. Die neuen Dateien
  `selenium_info.xml`, `poi_info.xml` und `curvesapi_info.xml` (beide bis 1.0.24), `commons_info.xml`, `json_info.xml`,
  `opencsv_info.xml` und `annotationen_info.xml` ergänzen die Angaben im Lizenzfenster; `LicenseControl`
  liest sie wie die bisherigen `lib/*info.xml`-Dateien ein.
- Für das mitgelieferte `org.json:json:20261213` nennen Jar-POM und Upstream **Public Domain**. Daher sind
  `json_info.xml`, `URHEBER.md`, `lib/json-java/LICENSE.txt` und die veraltete Lizenzstelle in der README
  angeglichen; der alte JSON.org-Text mit „Good, not Evil“ galt nicht mehr für diese Jar-Fassung.
- Die vorhandenen Hinweise `htmlunit_info.xml` und `fonts_info.xml` wurden auf die aktuelle HtmlUnit-Projekt-
  und Apache-Lizenz-URL beziehungsweise die in den Font-Dateien enthaltenen GPL-/OFL-Angaben angeglichen;
  `URHEBER.md` nennt für Linux Biolinum nun ebenfalls GPL mit Font-Exception und SIL OFL 1.1.
- Seit 1.0.25 sind die mitgelieferten Fonts Open Sans und Linux Biolinum entfernt (auch `fonts_info.xml`
  und die Einträge in `URHEBER.md`); die Dialoge verwenden die Systemschrift. Jameica liefert keine eigenen
  Font-Dateien mit.
- `InfoDialog` (Menü „Über“) zeigt seit 1.0.22 keine E-Mail-Adresse des Originalautors mehr und nennt in
  der Lizenzzeile zusätzlich die Freigabe vom 04.12.2026. Der Absatz „Weiterentwicklung (Fork)“ steht jetzt
  ganz oben (`// Fork 1.0.22`).
- `docs/Freigabe-Sebastian-Richter-2026-12-04.md` enthält jetzt neben der Zusammenfassung den wörtlichen
  Originaltext von Forumsbeitrag #p11729.

**IBAN-Zerlegung mit iban-commons (1.0.8)**

- IBAN-Zerlegung mit **iban-commons** statt OBanToo (Issue #14): Hibiscus hat OBanToo ab 2.14.0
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

**Kleinere Bibliotheken (1.0.9)** – Plugin-ZIP von 36,7 auf 32,2 MB (−2,9 MB), alle Änderungen mit
`// Fork 1.0.9` markiert:

- **`htmlunit-websocket-client` (2,3 MB) im Build ausgeschlossen** (`pom.xml`, `<exclusions>` des
  HtmlUnit-Artefakts). Das jar enthält ausschließlich `org/htmlunit/jetty/**` (1 281 Klassen) – die
  Jetty-Programmteile, mit denen ein _Seitenskript_ in HtmlUnit eine WebSocket-Verbindung aufbaut.
  HtmlUnit selbst bleibt unverändert. Eingeschaltetes JavaScript gibt es nur an vier Stellen:
  `dabbnpparibas/WebPull` (zwei), `consorsfinanzbnpparibas/WebPull` (eine, bis 1.0.23) und
  `utils/webdrivertools/HTMLUnitUtils` (zwei); die eigentlichen Umsatzabrufe laufen über Formulare, HTTP
  und CSV-/HTML-Dateien, und beim Selenium-Abruf verbindet sich der echte Browser selbst.
  **Restrisiko:** Benutzt eine dieser Bankseiten aus ihrem Skript trotzdem eine WebSocket-Verbindung,
  bricht genau dieses Skript ab. An einer erfundenen Testseite gemessen: ohne das jar meldet HtmlUnit
  einen Skriptfehler (`NoClassDefFoundError: org/htmlunit/jetty/http/HttpCookieStore`), das Dokument wird
  danach unverändert gelesen (Titel, DOM, XPath-Auswahl identisch) – nur die Änderung, die das Skript
  nach `new WebSocket(…)` am Dokument vornehmen wollte, bleibt aus. Mit dem jar läuft das Skript an dieser
  Stelle durch. Die Bankseiten sind ohne Kontozugang nicht prüfbar; meldet DAB BNP Paribas
  einen Fehler, die `exclusions` in `pom.xml` wieder entfernen.
- **jsoup (581 kB) ersetzt durch `utils/HtmlTabellenLeser`** (neue Klasse, als Ganzes übernehmbar).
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
"ISO-8859-15")` aufrufen. **Seit 1.0.25 entfernt**, zusammen mit dem Abruf der Openbank S.A. (siehe unten).
- **commons-validator (203 kB) ersetzt durch `utils/NummernPruefung`** (neue Klasse, als Ganzes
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
  Kartennummern _nicht_ geprüft. Abgedeckt durch `NummernPruefungTest`.
- **word-wrap und guava-mini (zusammen 34 kB) ersetzt durch `WordUtils.wrap`** aus dem bereits
  mitgelieferten commons-text (`gui/dialogs/security/PasswordDialog`; ab 1.0.25 `TextUmwandlung`). Der umgebrochene Text wird dort nur
  gezählt, um die Höhe des Dialogs zu bemessen; gemessen an 64 erfundenen Texten waren 14 Umbrüche
  unterschiedlich (commons-text zerteilt Worte mit Bindestrich nicht, sondern nur zu lange Worte), Inhalt
  und Reihenfolge bleiben gleich.
- Passend dazu die Regeln in `src/test/resources/bibliotheken-pruefung.txt`: eine Regel
  `optional org/htmlunit/jetty/` statt zwei (`jmx`, `xml`) und ohne `com/google/re2j/` und
  `org/apache/commons/digester/`, weil diese jars nicht mehr im Plugin liegen.

### Werkzeuge, Tests und Build

**Code-Qualität**

- OpenRewrite-Rezept `qualitaet/rewrite.yml` (ausführen mit `mvn rewrite:run`): u. a. String-Vergleiche
  mit `==` korrigiert (z. B. Proxy-Erkennung `sysProxyInfoHTTP == "DIRECT"`), unnötige Casts,
  Klammern und Variablen, ungenutzte Importe, Diamond-Operator, `@Override`.
- Decompiler-Namen (`var123`, `catch (Exception var45)`) durch sprechende Namen ersetzt.
- `int varNNN = false;` → `boolean`, fehlende Generics-Casts, Unboxing in `DataWorker`,
  Superkonstruktor in `WebSyncJobGroup`.

**Qualitätssicherung (1.0.8)**

- Unit-Tests in `src/test/java` (JUnit 6) für Logik ohne Bank und Browser: Betrags- und
  Textfunktionen, Sortierung der Umsätze, Zip/Dateien, N26-Buchungstypen (mit erfundener
  Beispiel-CSV), Übersetzung der PayPal-Meldungen. Bekannte Fehler des Originals sind dort
  dokumentiert, aber nicht korrigiert (Liste in [AGENTS.md](../AGENTS.md)).
- Bibliotheksprüfung in `mvn verify` (`de.derrichter.build.BibliothekenPruefung`): meldet Klassen,
  die zur Laufzeit fehlen würden, Klassen, die doppelt in Plugin und Basis liegen, sowie Methoden
  und Felder, die das Plugin in Jameica/Hibiscus aufruft, die es dort nicht gibt. Dabei fiel auf,
  dass PDFBox erst ab Hibiscus 2.10.21 mitgeliefert wird. Die Mindestversion ist jetzt Hibiscus 2.12.0:
  Das ist die zu Jameica 2.12 gehörende Hibiscus-Linie; ältere 2.10.x auf Jameica 2.12 sind ungetestet.
- GitHub Actions baut jeden Push gegen die aktuellen offiziellen Jameica-/Hibiscus-Pakete und gegen
  die Mindestversion (Jameica 2.12.0, Hibiscus 2.12.1);
  Dependabot meldet neue Bibliotheksversionen; Issue-Vorlagen für Fehler und Erfolgsmeldungen.
- Sechs veraltete Bibliotheksaufrufe ersetzt (`FileSysUtils`, `ZipFileUtils`, `// Fork 1.0.8`).

**Jameica und Hibiscus 2.14 (1.0.8)**

- Hibiscus 2.14: `Configuration` hat dort die neue Methode `getIdentifier()`; `PinTanWebConfigImpl`
  implementiert sie jetzt (Pfad der Konfigurationsdatei, wie Hibiscus' eigener PIN/TAN-Zugang).
  Aufgefallen beim ersten Build gegen die aktuellen Pakete von willuhn.de.
- Jameica 2.14: `Application.getBuildnumber()` ist veraltet und liefert immer 1, die Build-Nummer
  von Hibiscus ist dort `null`. Die Zeile „System-Info“ im Synchronisierungsprotokoll
  (`WebSynchronizeBackend`) nennt bei Jameica und Hibiscus deshalb nur noch Version und Build-Datum.

**Abhängigkeitsgraph (1.0.14)**

- GitHub Actions übermittelt den Abhängigkeitsgraphen seit 1.0.14 selbst (Schritt im Lauf „aktuell“, damit
  Dependabot die Bibliotheken aus Maven Central inklusive ihrer Übergangsabhängigkeiten sieht). Grund: Githubs
  eigene Funktion „Automatic dependency submission“ führte bei jedem Push ein nacktes `mvn validate` aus, das
  die Jameica-/Hibiscus-Jars nicht findet (nicht in Maven Central, Pfade aus `.mvn/maven.config` nicht in Git)
  und deshalb fehlschlug; sie ist in den Repository-Einstellungen ausgeschaltet.

**Testversionen (1.0.17)**

- Ein Tag `vX.Y.Z-testN` startet `.github/workflows/testversion.yml`: Build über `build.yml` (jetzt auch per
  `workflow_call` mit der Eingabe `version`), dann eine Vorabversion mit ZIP auf GitHub. Vorgehen:
  [Release-Anleitung](Release-Anleitung.md#testversion-für-einzelne-nutzer).
- `plugin-repository.yml` überspringt Vorabversionen. Bisher hätte auch eine von Hand veröffentlichte Vorabversion das
  Plugin-Repository ersetzt, denn `release: published` unterscheidet nicht.
- Jameica vergleicht bei `Version.compareTo` nur die Zahlen (`1.0.17-test1` = `1.0.17`), bei `equals` auch die Endung.
  Deshalb bietet die Online-Suche das fertige Release auch Testern an, ein Rückschritt auf eine ältere Version wird
  dagegen abgelehnt (`Manifest.canDeploy`).

**Bibliotheksprüfung abschaltbar (1.0.15)**

- `-Dbibliotheken-pruefung.skip=true` schaltet die Bibliotheksprüfung in `mvn verify` ab (Standard wie bisher
  über `skipTests`). Nützlich gegen eine lokale Installation unter der Mindestversion, gegen die die Prüfung
  nicht bestehen kann; die übrigen Qualitätswerkzeuge prüfen weiter. In GitHub Actions läuft sie immer.

### Neue Funktionen

**Ressourcen und toter Code bereinigt (1.0.27)**:

- `FileSysUtils.forceDeleteTarget`: Der beim Fallback von `Files.walkFileTree` geöffnete `Stream<Path>` wird nun mit
  Try-with-Resources auch bei einem Fehler geschlossen. Der Löschalgorithmus und die öffentlichen Signaturen bleiben
  unverändert.
- `FileSysUtils.replaceKeyWithRadndomInBinary`: Eingabe-, Ausgabe- und Zwischenspeicher werden mit Try-with-Resources
  geschlossen. Zufallskennung, binäre Ersetzung und die öffentliche Methode bleiben unverändert.
- `hanseaticbank/WebPull`: Das feste `localTest = false` und der damit unerreichbare `else`-Zweig zum Lesen einer lokalen
  CSV-Datei sind entfernt. Der bisher ausgeführte Browserablauf bleibt unverändert; ein Abruf mit echtem Zugang wurde
  nicht durchgeführt.
- `SeleniumUtils`: Der doppelte Import von `EntwicklerHinweis` ist entfernt.
- `SysUtils` und `StatementWorker`: Produktionscode unverändert. `SysUtilsDatumTest`, `StatementWorkerTest` und
  `ZipUndDateiUtilsTest` sichern das bisherige Verhalten bei ungültigen Daten, Locale, Zeitzone, Sortierung und binären
  Dateien. Eine Umstellung auf `java.time` ist deshalb nicht Teil dieses Stands.

**Kontonummer aus der IBAN vorschlagen (1.0.27)**:

- `AccountCreator.schlageKontonummerVor` füllt die leere Kontonummer einmalig mit den letzten 10 Ziffern der eingegebenen IBAN. Aufgerufen wird es bei
  jeder Änderung des Felds IBAN, der Vorschlag bleibt änderbar. Bisher füllte nur „Prüfen“ (`AccountAssistantWizard.checkIBAN`) die Nummer aus.
- `IbanTeile.kontonummerVorschlag` verlangt eine gültige deutsche IBAN mit einer BLZ des Instituts. Etwas Falsches kann der Vorschlag kaum eintragen:
  `createHibiscusAccount` lehnt eine Kontonummer, die nicht in der deutschen IBAN steht, ohnehin ab.
- Nur bei der ersten Kontoart (`ACCOUNT_ART_IDENT` 1): Kreditkarten und das Depot von Trade Republic haben eigene Nummern.

**Ablagepfad des Support-Pakets in den Synchronisierungsoptionen (1.0.25)**:

- `WebSynchronizeBackend.getPropertyNames` ersetzt über `SyncPropertiesHelper.addSupportPackPath` den Schalter „Erstelle ein Support-Paket bei
  einem Websync-Fehler“ durch `Schlüssel|Anzeigename (true/false)`; der Anzeigename nennt den Ordner aus `FileSysUtils.getUsersDesktop()`.
- Diese Schreibweise kennt nur eine angepasste Hibiscus-Fassung (`SynchronizeOptionsDialog`, Konstante `DATAKEY_WRAPPED_LABEL`). Das offizielle
  Hibiscus würde den ganzen Text als Schlüssel speichern, der Schalter wäre wirkungslos. Fehlt die Konstante, bleibt er deshalb unverändert.
  `SyncPropertiesHelperTest` prüft beide Fälle.

**Browser sichtbar starten (1.0.8)**, [#6](https://github.com/ajoe/hibiscus.mashup/issues/6):

- Die Original-Plugins starteten den Browser immer unsichtbar. Neu ist ein Reiter „Mashup“ in Jameicas
  Einstellungen (`gui/ext/EinstellungenExtension`, in `plugin.xml` als Erweiterung von
  `de.willuhn.jameica.gui.internal.views.Settings`, gespeichert über `SettingsChangedMessage`) mit dem
  Schalter „Browser sichtbar starten (zur Fehlersuche)“. Ist er gesetzt, lässt `BrowserFactory.start` bei
  allen Instituten `--headless` weg und meldet das im Fortschrittsfenster und im Log. Übertragbar auf
  anderen Quelltext: an der Stelle, an der der Browser seine Startargumente bekommt, `--headless`
  abhängig von einer globalen Einstellung weglassen.

**Eingestellte Institute und ungenutzter Code entfernt (1.0.25)**:

- LBB (ADAC Visa, LBB Visa), Miles & More, Openbank S.A. (Spanien) und onvista bank: Pakete `institute/lbb`, `milesandmore`, `openbank` und `onvistabank` in
  `finance/websync` und `hibiscus/mashup/crossover/websync`, ihre Logos und die Einträge in `MashupChecker` (Collector und Transfer). Alte Konten dieser Banken
  erkennt das Plugin nicht mehr. Santander (heute Openbank) ist nicht betroffen.
- Nur davon benutzt und mit entfernt: `HtmlTabellenLeser`, `StringCharUtils.replaceDoubleQuotesInDoubleQuotes`, `SeleniumUtils.getSortedDatesAsStringOfAllWebElements`
  und `WebDialogs.askSecCodeforTransaction`. Weitere Klassen und Methoden ohne Aufrufer nennt das ChangeLog.
- Sehen nur ungenutzt aus und bleiben: `VersionImpl` und die `WebSynchronizeJobProvider…` für Kontoauszug und Auslandsüberweisung. Jameica und Hibiscus laden sie selbst.
- Der letzte Stand mit diesem Code ist Version 1.0.24 (Tag `v1.0.24`).

**Gemeinsamer Ablauf für Abrufe mit Browser (1.0.25)**:

- `crossover/interact/BrowserAbruf` (neue Klasse, als Ganzes übernehmbar) enthält, was bisher in jedem `Collector` steht: Reihenfolge der Schritte, Fortschritt, Fehlermeldung,
  Bildschirmfoto, Support-Paket, Passwort vergessen, Browser beenden. Ein Institut liefert nur `starteBrowser`, `anmelden`, `lese`, `importiere` und `abmelden`.
- Benutzt von BBVA und Bank Norwegian (beide neu im Fork). Übernommene Institute erst umstellen, wenn sie ohnehin angefasst werden und jemand den Abruf testen kann:
  Sie weichen im Detail ab, TF Bank lässt zum Beispiel den Browser nach einer fehlgeschlagenen Abmeldung offen.
- `BrowserAbrufTest` prüft die Reihenfolge ohne Browser und Bank, auch für Fehler in jedem Schritt und „Abbrechen“.

**Eigener .xlsx-Leser (Vorschau ab 1.0.9, fest ab 1.0.25)**:

- Die Institute brauchen Excel-Auszüge nur als Text für ihre Buchungserkennung. `utils/XlsxTextLeser` liest das erste Blatt einer `.xlsx` deshalb mit Mitteln
  des JDK (`java.util.zip` und StAX). Der Text jeder Zelle entspricht `Cell.toString()` von Apache POI 6: Formeltext statt Ergebnis, `TRUE`/`FALSE`, Fehlertext
  wie `#DIV/0!`, leere Zelle leer, ein Datum nur bei Datumsformat _und_ gültigem Excel-Datum, sonst der reine Zahlenwert.
- `utils/ExcelDatum` gibt Datumswerte im Format der Zelle aus, mit `java.time`: erkennt Datumsformate, rechnet die Zahl um (Tage ab 1900 mit dem erfundenen
  29.02.1900 oder ab 1904) und setzt die Bausteine des Formats ein.
- Bis 1.0.24 war der Leser eine Vorschau zum Einschalten (`xlsx.eigener.leser`). **Seit 1.0.25 liest er jede `.xlsx`** (Issue
  [#22](https://github.com/ajoe/hibiscus.mashup/issues/22)); der Schalter ist weg, eine gespeicherte Einstellung bleibt ohne Wirkung. **Apache POI ist nicht mehr
  im Plugin**, nur noch `poi-ooxml` als Testabhängigkeit zum Vergleich. Entfallen sind poi, poi-ooxml, poi-ooxml-lite, xmlbeans, curvesapi, SparseBitSet,
  log4j-api und commons-collections4 (in `opencsv` nur für das ungenutzte Bean-Mapping, dort ausgeschlossen).
- Das alte Add-on `hibiscus.scripting.poi` kann das Lesen damit nicht mehr stören; die Zeile „Apache POI“ im Diagnose-Bericht ist entfallen.
- Banken mit `.xlsx`: Akbank (`SeleniumUtils.downloadStatementAndConvert`), Barclays-/easybank-Kreditkarte (`WebPull_Kk`) und Bank of Scotland (`WebPull`), dazu
  die Beschreibung von Dateien im Diagnose-Bericht und Rundgang (`Dateiaufbau`).
- Das alte Format `.xls` liefert keine Bank mehr, das Lesen ist seit 1.0.25 entfernt: `downloadStatementAndConvert` bricht bei einer unbekannten Dateiart mit
  einer Meldung ab (vorher kam ein Abruf ohne Umsätze heraus), `Dateiaufbau` nennt eine `.xls` nur noch mit Namen, ohne Inhalt. Die „.xls“ der Openbank war eine
  HTML-Tabelle, auch dieser Abruf ist seit 1.0.25 entfernt.
- Stand 31.12.2026: Bei der Akbank von einem Nutzer bestätigt, auch Buchungs- und Wertstellungsdatum
  ([#22](https://github.com/ajoe/hibiscus.mashup/issues/22#issuecomment-8256971113), Version nicht genannt; vorher mit 1.0.24-test9). Bei der
  Barclays-/easybank-Kreditkarte durch die erfolgreichen Abrufe von zwei Nutzern mit 1.0.25 und 1.0.26-test1 bestätigt
  ([#74](https://github.com/ajoe/hibiscus.mashup/issues/74), [#42](https://github.com/ajoe/hibiscus.mashup/issues/42)). Die Bank of Scotland ist nur mit erfundenen Auszügen geprüft.
- Vor der Umstellung im Vergleich mit POI gefunden und behoben (1.0.25): Datumswerte ab 1904 lagen vier Jahre daneben, maskierte Zeichen wie `_x000D_` blieben im
  Text stehen, eine Zelle mit leerem `<v>` brach den Abruf ab, `t="n"` ohne `<v>` ergab „0.0“ statt leer.
- Tests: `XlsxTextLeserTest` (alle Zellarten und Formate gegen POI, von Hand geschriebene Dateien), `XlsxBankauszugTest` (erfundene Auszüge im Aufbau der drei
  Banken, auch in den Schreibweisen anderer Programme), `ExcelDatumTest` (über 40 Formate mit je rund 2000 Werten gegen POI) und `ExcelTextAusgabeTest` (festgehaltene
  Ausgabe für die Institute). Einmalig zusätzlich mit LibreOffice neu gespeichert und verglichen (30.12.2026): gleich.
- Bewusste Abweichungen von POI: eine Formel ohne eigenen Formeltext liefert den gespeicherten Wert und meldet das im Log; ein Datum nach ISO 8601 (`t="d"`) liefert
  dessen Text statt einer Ausnahme; in `ExcelDatum` die Fälle, in denen POI falsch rechnet oder das Format nicht erkennt (`ExcelDatumTest.abweichungenVonPoi`).
- Übertragbar auf anderen Quelltext: Wo ein Institut ein Arbeitsblatt in Text umwandelt, den zentralen
  Helfer `ExcelTextUtils.getSheetAsText(File, Format, boolean)` aufrufen (Stufe 0) und dort `.xlsx`
  von `XlsxTextLeser` lesen lassen.

**Diagnose-Bericht (1.0.12)** – neue Klassen in `hibiscus/mashup/diagnose/` und
`gui/action/DiagnoseKopieren`, Menüpunkt in `plugin.xml`; der übernommene Code ist unverändert. Erzeugt
einen anonymisierten Text für Fehlermeldungen (Inhalt siehe [FAQ → Diagnose-Bericht und Support-Paket](FAQ.md#diagnose-bericht-und-support-paket)) und legt ihn in die
Zwischenablage. Maskierung und Log-Auszug sind mit erfundenen Daten getestet (`DiagnoseMaskierungTest`,
`DiagnoseLogAuszugTest`). Seit 1.0.24 wird auch eine gekürzte IBAN in Kontobezeichnungen ersetzt.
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

**Noch verlangte Add-ons ausnehmen (1.0.20)** – `LegacyAddonsMelder` riet bisher bei jedem gefundenen Add-on zum
Deinstallieren, auch wenn ein anderes Plugin es als Pflicht verlangt (SyncusGnampfus und hibiscus.syncNorthTommy:
`hibiscus.scripting.htmlunit`). Neue Methode `findVerlangt`: liest die `plugin.xml` aller Plugin-Ordner und sammelt
`<import plugin="hibiscus.scripting.…">` ohne `required="false"`; die Add-ons selbst zählen nicht mit. Protokoll und
Diagnose-Zeile nennen die verlangenden Plugins, zum Deinstallieren geraten wird nur beim Rest. Gelesen wird mit dem
XML-Parser des JDK, weil `Dependency.isRequired()` ein laufendes Jameica braucht. Welche Plugins betroffen sind:
[`docs/Alte-Add-ons-Abhaengigkeiten.md`](Alte-Add-ons-Abhaengigkeiten.md).

**Einheitlicher Hinweis in den Institute-Meldungen (1.0.14)** – neue Klasse `finance/websync/utils/EntwicklerHinweis`,
sonst nur Textstellen im übernommenen Code (kein Verhalten geändert):

- Die Meldungen der Institute baten in fünf Wortvarianten darum, „den Entwickler im Forum zu informieren“ –
  214 Stellen in 82 Dateien, verteilt über `finance/websync/institute/` und
  `hibiscus/mashup/crossover/websync/`. Das Support-Forum des Originals ist eingestellt, gemeldet wird in den
  Issues dieses Projekts. Alle diese Stellen nennen jetzt einheitlich den Text der neuen Konstanten
  `EntwicklerHinweis.TEXT`: „Bitte informieren Sie die Entwickler im Github-Projekt 'hibiscus.mashup'. Danke für
  Ihre Mithilfe.“ – der Satz steht damit genau einmal im Projekt.
- Übertragbar auf anderen Quelltext: am schnellsten finden sich die Stellen über die früheren Formulierungen
  („den Entwickler im Forum“, „dem Entwickler im Forum melden“, „informieren Sie im Forum den Entwickler“); dort
  den Satz durch `EntwicklerHinweis.TEXT` ersetzen (Import `de.derrichter.finance.websync.utils.EntwicklerHinweis`)
  und die neue Klasse mit übernehmen. Der bisherige Nachsatz „Danke für Ihre Mithilfe.“ entfällt, weil er jetzt
  im neuen Satz steckt.
- Zusammengehörige Stellen, die bei einer Übertragung **gleichlautend** bleiben müssen: In
  `hibiscus/mashup/crossover/websync/institute/americanexpress/Collector` wird eine Anmelde-Meldung mit
  `error.getMessage().replace(…)` umgeschrieben – Suchtext und Ersatztext enthalten beide
  `EntwicklerHinweis.TEXT`. Nur eine der beiden Seiten zu ändern, lässt den `replace` ins Leere laufen.
- Seit 1.0.24 nennen auch die Hinweise, die nur allgemein „ansonsten im Forum melden“ sagten, `EntwicklerHinweis.TEXT` (sieben Stellen:
  `americanexpress/WebPull` drei, `dkbvisa/WebPull` zwei, `barclays/WebPull_Kk` und `volkswagenfinancialservices/WebPull` je eine,
  mit `// Fork 1.0.24` markiert).
- Ebenfalls in 1.0.24: `WebSynchronizeBackend` nennt bei unverträglichen alten Plugins nicht mehr „(Weitere Informationen im Forum)“, und
  `hibiscus/mashup/utils/JameicaNewVersion` verweist bei veraltetem Jameica auf willuhn.de statt auf das „Rundum-Sorglos-Paket“ (zwei Stellen).
- Bewusst **nicht** geändert: die internen Log-Zeilen
  („Entwickler-Info: …“). Der Tipp des Diagnose-Berichts (1.0.12) braucht seinen Satz zu „das Forum“ nicht mehr,
  weil die Institute-Meldungen jetzt selbst nach GitHub verweisen.

**Verdeckte Eingabefelder auf Fehler-Fotos (1.0.17, Issue #28)** – neue Klasse
`finance/websync/utils/webdrivertools/VerdeckteEingaben`, im übernommenen Code nur zwei Zeilen in `SeleniumUtils`
(`takeErrorScreenshotInTemp`, `takeErrorScreenshotOnDesktop`): statt `((TakesScreenshot) driver).getScreenshotAs(…)`
jetzt `VerdeckteEingaben.bildschirmfoto(driver, …)`. Die Methode setzt vor dem Foto ein `<style>` mit
`input:not([type='hidden']), textarea { -webkit-text-security: disc !important; }` in die Seite und entfernt es danach
(auch wenn das Foto scheitert). Chrome und Edge zeigen den Inhalt dann wie ein Passwort als Punkte; Platzhalter und
Seitentext bleiben lesbar, die Werte der Felder unverändert. Scheitert das Skript, entsteht das Foto wie bisher (Warnung
im Log). Nicht verdeckt: Felder in iframes, der Seitenquelltext im Support-Paket und die Fotos nach einer Überweisung
(`WebPush` der Institute). Test `VerdeckteEingabenTest` (Reihenfolge, Fehlerfälle); die Wirkung des CSS mit einer
nachgebauten Seite in Chrome geprüft.

### Fehlerbehebungen

**Fehlerbehebung PayPal** (`institute/paypal/ApiPull`, `ApiUtils`)

- Absturz `StringIndexOutOfBoundsException` beim letzten Feld der NVP-Antwort behoben.
- `STARTDATE`/`ENDDATE` als echtes UTC im ISO-8601-Format (vorher Lokalzeit, 12-h-Uhr, ohne Füllnullen).
- `L_SEVERITYCODE0` wird korrekt abgeschnitten.

**Fehler aus der statischen Analyse (1.0.10)**, gefunden mit Error Prone und SpotBugs, mit `// Fork 1.0.10` markiert.
Übertragbar auf anderen Quelltext jeweils an der genannten Methode:

- `paypal/ApiUtils.getErrorString` und `suresse/JsonUtils.getErrorString`: `replaceAll("\\", "")` → `replace("\\", "")`.
  Der reguläre Ausdruck war ungültig; statt der Fehlermeldung der Bankseite kam eine `PatternSyntaxException`.
- `connector/HtmlUnitWebClientInit.connConfig`: `ProxyConfig proxyConfigSet` wird mit `new ProxyConfig()` statt
  `null` angelegt. Sobald ein Proxy (System oder Jameica) eingestellt war, brach jeder HtmlUnit-Abruf mit einer
  `NullPointerException` ab (ungetestet mangels Proxy).
- `utils/FileSysUtils.getTheNewestFiles`: Ergebnis so groß wie die Zahl der gefundenen Dateien, Schleife bis
  `files.length` statt `files.length - 1`. Vorher blieb ein Platz `null` (Log-Archive für die Support-Datei).
- `utils/SysUtils.parse`: Zeilenumbruch ab Position 27 statt 28 (`pos > 27`); ungenutzt.
- `sql/GenericObjectHashMap.getAttributeNames`: `keySet().toArray(new String[0])` statt `(String[])keySet().toArray()`
  (immer `ClassCastException`); Klasse seit 1.0.25 entfernt.
- `passport/AbstractWebPassport.close`: rief sich selbst auf (`StackOverflowError` über
  `WebPassportPinTanWeb.close` → `super.close`); jetzt leer.
- `manager/WebPassportUtils.string2BigDecimal`: Ergebnis von `setScale(2, HALF_EVEN)` wird übernommen; ungenutzt, seit 1.0.25 entfernt.
- Log-Zeilen in `HtmlUnitWebClientInit` (Proxy), `SeleniumUtils` (Shadow-DOM-Pfad) und `StringCharUtils.createMD5Hash`
  geben Arrays mit `Arrays.toString` aus statt ihrer Speicheradresse. In `advanziabank/WebPull.getTransData`
  („CSV-Zeile … ist in PDF-Rechnung enthalten“, INFO) steht stattdessen die Zeilennummer, weil der Inhalt
  Umsatzdaten sind.
- `paypal/ApiPull.getTransData` (`&INVNUM=`): `rechnungsnummer = shrinkString(…).replace(…)` – das Ergebnis der
  Bereinigung wurde verworfen. Ein `;` in der Rechnungsnummer verschob die Spalten der internen CSV (im Kommentar
  stand dann ein anderes Feld statt der PayPal-Notiz). Die Rechnungsnummer selbst wird nicht übernommen;
  Verwendungszweck und Hibiscus-Prüfsumme bleiben gleich.
- `crossover/interact/DataWorker.syncDataAndAccount` (gilt für alle Institute): zwei Vergleiche von `Double`-Salden
  mit `==`/`!=` prüften auf dasselbe Objekt statt auf denselben Wert; jetzt über `doubleValue()`:
  `checkSaldo_KS_SS != givenSaldo` (Prüfung „Auszugssaldo nicht aktuell“, war immer wahr) und
  `givenSaldo == storedTransSaldo` (Zurücksetzen von „Buchungen erwartet“, war immer falsch). Vergleiche zwischen
  `double` und `Double` waren schon richtig. Außerdem ein Hinweis-Kommentar: `givenSaldoGet` ist immer `true`, alle
  Zweige mit `!givenSaldoGet` laufen nie (Code unverändert).
- Santander Consumer Bank (`santanderconsumerbank/Collector.isSupported` und `.run`, `Transfer.isSupported`,
  `HibiscusMashup.shutDown`): `konto.getBLZ().equals(InstitutOptions.BLZ)` verglich einen String mit einer Liste
  und war immer falsch; jetzt `InstitutOptions.BLZ.contains(konto.getBLZ())` wie bei der Postbank. Konten wurden
  bisher nur über die BIC `SCFBDE33XXX` erkannt (die beide BLZ haben); neu erkannt werden Konten ohne oder mit
  abweichender BIC.
- Gefundene, aber bewusst **nicht** behobene Fehler (z. B. unmöglicher
  Cast in `PassportImpl.getHandle`): Tabelle in [AGENTS.md](../AGENTS.md), Abschnitt 6; an den Stellen
  mit `@SuppressWarnings` und `// Fork 1.0.10` begründet.

**Support-Paket (1.0.14)**, mit `// Fork 1.0.14` markiert (`utils/webdrivertools/SeleniumUtils.takeSeleniumSnapshot`):

- Das Kopieren des Chromedriver-Logs ins Support-Paket schlug immer mit einer `NullPointerException` fehl
  (Meldung „Selenium-Snapshot erstellen fehlerhaft: null“): Die System-Property `chromedriver.logfile.path`
  wird nie gesetzt. Kopiert wird jetzt die Datei `chromedriver.log`, die der Browser-Start im
  Jameica-Arbeitsordner anlegt (wie `BrowserFactory`), und nur wenn sie existiert. Betrifft alle Institute mit
  Selenium-Snapshot.

**Hinweis zum Support-Paket (1.0.24)**, mit `// Fork 1.0.24` markiert (`hibiscus/mashup/utils/SysUtils.createSupportPack`):

- Die Meldung nach dem Erstellen bat, das Paket „immer nur persönlich an den Entwickler“ zu schicken. Diesen Weg gibt es im Fork nicht. Sie bittet jetzt,
  das Paket nicht zu verschicken oder zu veröffentlichen, nennt den Grund (Namen, IBAN, Umsätze) und verweist auf den Diagnose-Bericht.
- In der Meldung zum fehlenden Log-Level TRACE steht „danach“ statt „nach dem Versand des Support-Pakets“. Am Inhalt des Pakets ändert sich nichts.

**Browserstart im Camouflage-Modus (1.0.20)**, [#34](https://github.com/ajoe/hibiscus.mashup/issues/34), mit `// Fork 1.0.20` markiert, betrifft Raisin,
American Express und Openbank:

- Rund jeder sechste Start mit Chrome scheiterte („SyntaxError: Invalid or unexpected token“), danach lief der Abruf mit Edge. Das Plugin ersetzt in einer
  Kopie des Treibers die Kennung `cdc_…` durch eine zufällige. Sie steht dort als Name in JavaScript (`window.cdc_…`) und durfte mit einer Ziffer
  beginnen. `FileSysUtils.replaceKeyWithRadndomInBinary` beginnt jetzt immer mit einem Buchstaben.
- `BrowserFactory.launch` schließt einen Browser wieder, dessen Start nach dem Öffnen scheitert. Bisher blieben Fenster und Treiber offen. Den Wechsel
  zu Edge samt Grund nennt jetzt auch das Fortschrittsfenster.
- macOS mit Apple-Prozessor beendete die geänderte Treiberkopie sofort (Exit-Code 137), weil ihre Signatur nicht mehr stimmt. `signiereAufMac`
  signiert sie lokal neu.
- Geprüft mit Chrome 159 unter macOS: vorher 2 von 12 Starts mit Edge und je ein übriges Chrome, nachher 30 von 30 mit Chrome, nichts übrig.

**Buster-Erweiterung dynamisch geladen (1.0.25)**, mit `// Fork 1.0.25` markiert:

- Buster ist jetzt 3.4.2 (Manifest Version 3, Chrome ≥ 123) statt 2.0.1 (`buster-rapi2.crx`) und wird nicht mehr
  mitgeliefert. Die GitHub-Release v3.4.2 (16.11.2026) liefert nur ZIPs, getrennt für Chrome, Edge und Firefox.
  Neue Klasse `connector/BusterErweiterung` lädt beim ersten Camouflage-Start das ZIP des jeweiligen Browsers
  von GitHub, vergleicht die festgehaltene SHA-256-Prüfsumme und entpackt es in
  `~/.cache/hibiscus-mashup/buster/3.4.2/<browser>/`. `BrowserFactory` lädt den entpackten Ordner über
  `--load-extension` statt über `addExtensions` (Firefox: `HasExtensions.installExtension` nach dem Start).
  Nur American Express und Weltsparen/Raisin nutzen den Camouflage-Modus; mit echtem Zugang noch nicht geprüft.
- Abhängigkeit: GPLv3, Urheber Armin Sebastian (`dessant/buster`). Bei einem Update Version, Dateinamen und
  Prüfsummen in `BusterErweiterung` aus der Release-API übernehmen und Manifest-Version sowie
  Mindest-Chrome-Version prüfen. Keine automatische Aktualisierung zur Laufzeit.

**Firefox als dritter Browser (1.0.25)**, mit `// Fork 1.0.25` markiert:

- `BrowserFactory` kennt jetzt `Browser.FIREFOX` (Einstellung `browser=firefox`; `auto` versucht Chrome, Edge,
  dann Firefox). Treiber ist der Geckodriver über den Selenium Manager; neu ist die Abhängigkeit
  `selenium-firefox-driver` im `pom.xml`. Firefox-Optionen laufen über `FirefoxOptions` (Präferenzen statt
  Chromium-Argumenten, `-headless`); im Camouflage-Modus gibt es keinen gepatchten Treiber (kein `cdc_`-Merkmal
  im Geckodriver), sondern `dom.webdriver.enabled=false` und zweiter Start ohne „Headless“ im User-Agent.
- Neue Klasse `connector/FirefoxDownload` sucht zuerst einen installierten Firefox (bekannte Pfade,
  `FIREFOX_BIN`); sonst lädt sie die aktuelle offizielle Version von `download.mozilla.org` in
  `~/.cache/hibiscus-mashup/firefox/<Version>/` (Linux: `.tar.xz` mit `tar`, macOS: `.dmg` mit `hdiutil`).
   Das Archiv wird vor dem Entpacken gegen die SHA-256-Prüfsumme aus der `SHA256SUMS`-Liste des Releases
   (`ftp.mozilla.org/pub/firefox/releases/<Version>/SHA256SUMS`, Pfad aus der Weiterleitungs-Zieladresse) geprüft
   (1.0.28, `FirefoxDownload.pruefePruefsumme`).
  Windows bietet Mozilla nur einen Installer-EXE an – dort wird eine klare Fehlermeldung gezeigt statt
  automatisch zu installieren. Mit echtem Zugang noch nicht geprüft.

**HtmlUnit aus einem alten Add-on (1.0.20)**, [#40](https://github.com/ajoe/hibiscus.mashup/issues/40), mit `// Fork 1.0.20` markiert:

- Mit dem Add-on `hibiscus.scripting.htmlunit` 4.4.0 lädt Jameica dessen HtmlUnit statt des mitgelieferten. Methoden fehlen dann
  (`NoSuchMethodError`), Bankseiten laufen nicht (`CSS.escape`). Betroffen sind die Abrufe mit HtmlUnit: easybank Tagesgeld, Ikano Bank und
  Consors Finanz (beide bis 1.0.23), DAB BNP Paribas und PayPal (API). Neue Klasse `connector/AddonKonflikt`: `HtmlUnitWebClientInit` warnt damit im Protokoll und im
  Fortschritt, der Diagnose-Bericht nennt Fassung und Herkunft von HtmlUnit.
- Ein solcher `LinkageError` ist keine `Exception` und lief an jeder Fehlerbehandlung vorbei: Der Abruf blieb ohne Meldung hängen.
  `WebSynchronizeJobKontoauszug`, `WebSynchronizeJobSepaUeberweisung` und `Fehlerstelle.beschreibeAufbau` fangen ihn jetzt ab.

### Institute

#### Advanzia Bank (auch gebührenfrei, free, Tagesgeld)

**Neue Anmeldeseite (1.0.8)**, ungetestet mangels Konto, mit `// Fork 1.0.8` markiert:

- **Advanzia** (auch gebührenfrei, free, Advanzia-Tagesgeld), [#2](https://github.com/ajoe/hibiscus.mashup/issues/2):
  Die Anmeldung liegt jetzt auf `id.advanzia.com` und hat keinen Usercentrics-Cookie-Banner mehr, auf den das
  Plugin 60 Sekunden gewartet hat. Neu werden Anmeldeformular, Knopf `data-testid="loginButton"`, Auswahl
  „SMS-Versand“ bzw. Warten auf App-Freigabe und das Code-Feld `otp-1` (sendet nach 6 Ziffern selbst ab)
  erkannt (`advanziabank/WebAuth`, `WebUtils`). Das von der neuen Seite zusätzlich eingeblendete
  Einwilligungs-Overlay des Piwik PRO Consent Managers fehlte damals noch; behandelt wird es in 1.0.15
  (siehe unten, „Einwilligungs-Overlay auf der Advanzia-Anmeldeseite (1.0.15)“).

**Einwilligungs-Overlay auf der Advanzia-Anmeldeseite (1.0.15)**, ungetestet mangels Advanzia-Konto, mit
`// Fork 1.0.15` markiert:

- **Advanzia** (auch gebührenfrei, free, Tagesgeld), [#2](https://github.com/ajoe/hibiscus.mashup/issues/2):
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

**Einwilligungs-Overlay: „Alle ablehnen“ und Prüfung aller Treffer (1.0.16)**, ungetestet mangels
Advanzia-Konto, mit `// Fork 1.0.16` markiert:

- **Advanzia** (auch gebührenfrei, free, Tagesgeld), [#2](https://github.com/ajoe/hibiscus.mashup/issues/2):
  `schliesseEinwilligungsOverlay` klickt jetzt „Alle ablehnen“ (`#ppms_cm_reject-all`) statt „Alle zustimmen“;
  das Plugin erteilt keine Einwilligung mehr im Namen des Nutzers. Fehlt der Knopf, wird das Overlay wie
  bisher per JavaScript ausgeblendet, zugestimmt wird nie. Overlay und Knopf werden über _alle_ Treffer des
  zusammengesetzten CSS-Selektors gesucht (`sichtbaresElement`, über `findElements`):
  `ExpectedConditions.visibilityOfElementLocated` und `invisibilityOfElementLocated` prüften nur den ersten
  Treffer im Dokument und übersahen so ein sichtbares Overlay hinter einem unsichtbaren Element bzw.
  meldeten es zu früh als geschlossen. Die Wartezeit ist ein Parameter; zusätzlich zum Aufruf vor dem
  ersten Klick (5 Sekunden) schaut `advanziabank/WebAuth` nach „Anmelden“ noch einmal 2 Sekunden lang nach
  (vor `checkTANRequest`), weil ein nur per JavaScript ausgeblendetes Overlay nach dem Seitenwechsel
  wiederkommen kann. Test: `EinwilligungsOverlayTest` mit nachgebauter Seite. Übertragbar auf anderen
  Quelltext: Knopf-Selektor tauschen, Sichtbarkeit über alle Treffer prüfen, zweiter Aufruf nach „Anmelden“.

**Neues Kundenportal (1.0.17)**, [#25](https://github.com/ajoe/hibiscus.mashup/issues/25), mit 1.0.17-test3 von zwei Nutzern bestätigt (gebührenfrei.de und Advanzia-Kreditkarte, siehe Testvermerke), mit
`// Fork 1.0.17` markiert, Kern in der neuen Klasse `advanziabank/NeuesPortal`:

- Hinter der Anmeldung von gebührenfrei.de liegt eine neue Einzelseiten-Anwendung (`mein.gebuhrenfrei.com/#/`) ohne Suchformular.
  Die Advanzia-Kreditkarte (`mein.advanzia.com/b2b/de/`) nutzt dasselbe Portal; ob free.at umgestellt ist, ist offen. Erkannt wird das neue Portal an der Seite selbst
  (`data-testid="card-balance"`), nicht an der Marke. Sonst läuft der bisherige Abruf.
- Grundlage sind Strukturangaben eines Nutzers (Elemente und Schreibmuster ohne Inhalte, 18. und 19.12.2026). Der Programmcode der
  Umsatzseite ist ohne Anmeldung nicht zugänglich.
- Gesucht wird nur über `data-testid`, weil die Klassennamen einen wechselnden Zusatz tragen: `balance` (Saldo, Kreditrahmen,
  verfügbar), `transactions-view-all`, `month-navigation`, `previousmonthbutton`, `transaction` mit `-merchant`, `-date`
  (`TT.MM.JJ`), `-amount` (Ausgaben negativ).
- Ist nichts offen, fehlt in `balance` der Saldo und der erste Betrag ist der Kreditrahmen. `salden` erkennt das an zwei Beträgen mit positivem ersten
  und rechnet den Saldo als verfügbar minus Kreditrahmen (`1.0.19`, [#2](https://github.com/ajoe/hibiscus.mashup/issues/2), mit 1.0.19-test7
  am 27.12.2026 von einem Nutzer bestätigt).
- Beim Monatswechsel wartet das Plugin, bis Monatsname **und** Liste gewechselt haben und mehrere Abfragen lang gleich bleiben; bei
  leerer Liste rund 10 Sekunden, weil „leer“ und „lädt noch“ nicht unterscheidbar sind.
- Abgelehnte Umsätze zeigt das Portal mit Datum in der Liste (Rückmeldung zu 1.0.17-test3). Wie sie gekennzeichnet sind, ist
  unbekannt; übersprungen wird eine Zeile, deren Texte außer dem Händlernamen, Klassennamen, `data-*`-, `aria-label`- oder
  `title`-Werte „abgelehnt“, „declin“, „reject“, „refus“, „storn“ oder „cancel“ enthalten (1.0.17-test4, am 21.12.2026 von
  einem Nutzer bestätigt; welches Kennzeichen griff, ist nicht gemeldet). Seit 1.0.19 kommen die Umsätze aus der Schnittstelle
  (siehe unten).
- Übertragbar auf anderen Quelltext: Klasse als Ganzes übernehmen, dazu je eine Verzweigung in `WebAuth.loginWithSelenium` (Warten auf
  die Startseite), `WebAuth.logoutWithSelenium` und am Anfang von `WebPull.getTransData`.

**Fremdwährungen und PDF-Rechnungen im neuen Kundenportal (1.0.19)**, neue Klassen `advanziabank/KartenUmsaetze` und
`advanziabank/RechnungsPdf`, `NeuesPortal` liest die Umsätze nicht mehr aus der Seite:

- Die Umsatzliste zeigt Umsätze in fremder Währung nur in dieser Währung (`-40,11 $`); der Abruf brach daran ab. Den Euro-Betrag
  liefert die Schnittstelle, die auch das Portal nutzt. Das Plugin ruft sie im angemeldeten Browser mit `fetch` auf:
  - `/api/customers/profile/v2/`: `customerProfile.accounts[].accountId`. Bei mehr als einem Konto bricht der Abruf ab; die Konto-ID
    bleibt bei einer neuen Karte gleich.
  - `/api/accounts/{id}/transactions/{Jahr}/{Monat ab 0}`: `amount` in Euro (Ausgaben negativ), `foreignAmount` mit `amount`,
    `currency` (ISO-Code) und `conversionRate` oder `null`, `status` (bisher nur `APPROVED` gesehen; andere werden nicht übernommen
    und gemeldet), `merchantName`, `transactionDate`. Eine Antwort kann mehrere Monate enthalten (`months`). Reicht nur einige Monate
    zurück (das Portal zeigt den laufenden und die 5 Monate davor); für ältere Monate kommt eine leere Liste, `months` nennt den
    Monat trotzdem.
  - `/api/accounts/{id}/statements`: Rechnungen mit `statementId`, `forYear` und `forMonth` (Monat, in dem der Abrechnungszeitraum
    beginnt), bei Nutzern bis 2020 zurück. `/api/accounts/{id}/statements/{statementId}/download` liefert die PDF ohne Dateinamen.
- Die Schnittstelle hat Vorrang, je Kalendermonat: Liefert sie Umsätze (auch nur abgelehnte), gelten nur diese. Für frühere Monate
  mit leerer Liste kommen die Umsätze aus den Rechnungen, deren Zeitraum in diesem, im Vor- oder im Folgemonat beginnt (die des
  Vormonats enthält die ersten Tage, weil der Zeitraum etwa vom 4. bis zum 3. läuft); übernommen werden nur Umsätze mit Datum in solchen Monaten (eine Rechnung kann später gebuchte Umsätze von vor ihrem Zeitraum enthalten).
  Der laufende Monat kommt nie aus einer Rechnung: Leer heißt dort „noch keine Umsätze“. Ein Fehler im laufenden oder in den 5 Monaten davor
  bricht den Abruf ab: Für die jüngsten Monate gibt es womöglich noch keine Rechnung, Umsätze würden unbemerkt fehlen, und der nächste
  Abruf reicht nur 14 Tage vor den letzten zurück. Fehler bei älteren Monaten werden gemeldet, dann zählen die Rechnungen. Rechnungen
  werden nur geladen, wenn ein Monat sie braucht.
- Rechnungs-PDF (PDFBox, `;` zwischen den Spalten): Tabelle `Datum;Beschreibung;[Ort;]Betrag EUR`, Belastungen positiv,
  Saldozeilen und Zeilen ohne Datum vorne (Lastschrifteinzugs- und Mindestbetrag) übersprungen. Fremdwährung in der Beschreibung
  als `NAME - USD 11,45 (KURS 1,1127)`, auch ohne Nachkommastellen; bei `NAME - EU1 - USD …` gilt nur der letzte Teil.
  Kopfzeile in drei Fassungen gesehen (2021 ohne Abrechnungszeitraum); gelesen wird nur „Rechnung vom“.
  Gegenprobe: Ergeben `ALTER SALDO` und die gelesenen Umsätze nicht `NEUER SALDO`, warnt das Protokoll, der Abruf läuft weiter.
- Fehlermeldungen nennen den Pfad ohne Konto- und Rechnungs-ID (`NeuesPortal.ohneKennungen`), weil sie im Diagnose-Bericht landen.
- Gebucht wird der Euro-Betrag. Verwendungszweck ist der Händlername aus der jeweiligen Quelle, aus der Rechnung ohne Fremdwährung.
  Fremdbetrag, Kurs und (aus der Rechnung) Ort stehen im Kommentar (`Betrag Fremdwährung: -11,45 USD`, `Wechselkurs: 1,1127`,
  `Ort: …`). Weil jeder Monat aus genau einer Quelle kommt, überschneiden sie sich nicht.
- Umsätze aus dem bisherigen Abruf hatten Beschreibung und Ort im Verwendungszweck; bei einem großen Abrufzeitraum können sie
  einmal doppelt angelegt werden. Ebenso, wenn der letzte Abruf mehr als 5 Monate zurückliegt: Dann kommen die 14 Tage Überlappung aus
  der Rechnung, die Händler anders schreiben kann als die Schnittstelle.
- Übertragbar auf anderen Quelltext: beide Klassen als Ganzes übernehmen; in `NeuesPortal` den Abruf der Umsätze ersetzen.

**Neues Kundenportal des Tagesgelds (1.0.19)**, neue Klasse `advanziabank/TagesgeldPortal`, mit `// Fork 1.0.19` markiert:

- Das Tagesgeld (`mein.advanziakonto.com`) ist eine eigene Einzelseiten-Anwendung, fast ohne `data-testid`. Erkannt wird sie an einem
  Element mit der Klasse `deposit-account-header…` (Kopf mit dem Kontostand). Die Anmeldung wartet schon auf ein `div` mit `account`
  in der Klasse und braucht keine Änderung.
- Schnittstellen, im angemeldeten Browser per `fetch` (Abruf wie bei der Kreditkarte):
  - `/api/deposit/accounts/details`: `currentBalance`, `currencyIso3`.
  - `/api/deposit/transactions/{vonJahr}/{vonMonat}/{bisJahr}/{bisMonat}` (Monate ab 1), das Plugin fragt je Kalenderjahr ab:
    `transactionDate`, `amount` mit Vorzeichen, `type` (`credit`, `debit`, `interest`, `tax`, `other`), `referenceNumber`; `text`
    ist nur ein interner Code (z. B. `1002`). Bei Nutzern bis 2023 zurück vollständig, das Portal bietet Jahre bis 2004 an.
  - Kontoauszüge (`/api/deposit/statements`, PDF, auch Jahreszinsbescheinigungen) werden nicht gebraucht.
- Verwendungszweck und Umsatzart sind der Text, den das Portal für `type` zeigt (Einzahlung, Auszahlung, Zinsertrag, Steuer; sonst
  „Sonstige“ mit Meldung). `referenceNumber` ist die Kundenreferenz: Sie geht in die Prüfsumme von Hibiscus ein, sonst fielen zwei
  gleiche Einzahlungen am selben Tag zusammen. Eine stornierte Zinsbuchung kommt als Paar mit gleicher Referenz und wird übernommen.
- Abmelden über `/logout` wie im neuen Kartenportal.
- Das Fenster „Stellen wir sicher, dass Ihre Daten aktuell sind“ stört die Schnittstellen nicht und wird nicht geschlossen.
- Übertragbar auf anderen Quelltext: Klasse als Ganzes übernehmen, dazu je eine Verzweigung am Anfang von `WebPull.getTransData`
  und in `WebAuth.logoutWithSelenium`.

**Zwei-Faktor-Authentifizierung per App wählbar (1.0.20)**, Beitrag von hrtner ([PR #39](https://github.com/ajoe/hibiscus.mashup/pull/39)), Freigabe per
App am 27.12.2026 mit 1.0.20-test3 von ihm bestätigt, mit `// Fork 1.0.20` markiert:

- **Advanzia** (auch gebührenfrei, free, Tagesgeld): Im Reiter „Mashup“ der Einstellungen (Datei -> Einstellungen) gibt es
  die Menüauswahl „Zwei-Faktor-Authentifizierung“ mit „SMS-Versand“ (Standard) und „Authentifizierung über App“; gespeichert
  wird `loginmethode=SMS|APP` in `WebUtils.properties`. Auf der neuen Anmeldeseite wählt `WebUtils.waehleNeueLoginMethode`
  bei Einstellung `APP` die Option „Authentifizierung über App“ (`LoginRoute--menu_item` mit Text „Authentifizierung über App“),
  wartet auf den dreistelligen Abgleichcode (`AppConfirmStep--code_container h2`), zeigt ihn zum Vergleich mit der App an und
  wartet dabei wie bisher bis zu 3 Minuten auf die Freigabe. Bietet die Seite die Option nicht an (Smartphone-App nicht
  aktiviert), wird wie bisher „SMS-Versand“ gewählt. Bei mehreren Geräten gilt das erste. Der alte Login-Ablauf bleibt unverändert.
- Lehnt der Nutzer in der App ab, läuft die Sitzung ab oder verschickt die Bank keine Anfrage, bricht der Abruf sofort mit der
  Meldung der Bank ab (`warteAufAppCode`, `warteAufAppFreigabe`, Texte in `NEU_APP_FEHLER`), statt die 3 Minuten abzuwarten.
- Der Code steht in `AppFreigabeHinweis` (wie bei der DKB): Das Fenster hält den Abruf nicht an und schließt sich nach Freigabe oder
  Ablehnung von selbst, „Abbrechen“ beendet das Warten. Bis 1.0.20-test4 war es ein Dialog, den man nach der Freigabe noch mit „OK“
  schließen musste. In dieser Fassung noch nicht mit einem Konto geprüft.
- Menüpunkt, Codefeld und Fehlertexte stammen aus dem öffentlichen Skript der Anmeldeseite (`/js/main.….js`) und ihrer Textdatei
  (`/locales/de/translation.json`), bei allen vier Marken gleich (Stand 27.12.2026). Ändert die Bank die Seite, dort zuerst nachsehen.
- Übertragbar auf anderen Quelltext: die Einstellung und die Verzweigung in `waehleNeueLoginMethode`, dazu die Methoden
  `waehleAppLoginMethode`, `warteAufAppCode`, `leseAppCode`, `appHinweis`, `warteAufAppFreigabe` und die Selektoren. Test: `AppAnmeldungTest`.

#### DKB-VISA

**Abruf auch über FinTS (gemeldet 30.12.2026, [#26](https://github.com/ajoe/hibiscus.mashup/issues/26#issuecomment-8237015816)):** Hibiscus ruft Kreditkarten seit der Nightly vom 21.12.2026 per HKKKU/HKKKS ab
([willuhn/hibiscus#169](https://github.com/willuhn/hibiscus/pull/169)). Das Institut bleibt im Plugin, solange die Mindestversion von Hibiscus das nicht kann;
danach prüfen, ob es aus der Auswahl genommen wird. Umstellung laut Nutzer: Bankzugang neu synchronisieren, Hibiscus legt ein neues Kartenkonto an, Umsätze
per Export und Import übernehmen; das alte Konto auf FinTS umzustellen scheiterte (Fehlermeldung nicht bekannt).

**Friendly Captcha (1.0.8)**, ungetestet mangels Konto, mit `// Fork 1.0.8` markiert:

- **DKB-VISA**, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1): Die Anmeldeseite prüft per Friendly
  Captcha (automatische Rechenaufgabe im Browser). Das Plugin wartet jetzt bis zu 90 Sekunden, bis das Feld
  `frc-captcha-response` eine Lösung enthält, bevor es „Anmelden“ klickt (neue Klasse
  `utils/webdrivertools/FriendlyCaptcha`, Aufruf in `dkbvisa/WebAuth`).

**Anti-Roboter-Prüfung bei DKB-VISA robuster gemacht (1.0.14)**, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1),
mit `// Fork 1.0.14` markiert, ungetestet mangels Konto:

- **Länger und mit Status warten** (`utils/webdrivertools/FriendlyCaptcha`): Die automatische Prüfung (Friendly
  Captcha) braucht auf manchen Rechnern deutlich länger als die bisher maximal 90 Sekunden. Die neue Konstante
  `FriendlyCaptcha.STANDARD_WARTEZEIT` (180 Sekunden) ist jetzt der gemeinsame Standard für alle Aufrufer.
  Neu liest das Plugin zusätzlich den Zustand des Widgets aus dem Friendly-Captcha-SDK (`getState()` über das
  Elternelement von `iframe.frc-i-widget`) und schreibt ihn ins Protokoll: wartend, laufend, Antwort wird geprüft,
  gelöst, übersprungen oder Fehler. Meldet das Widget einen Fehler, bricht der Abruf nicht mehr erst nach dem
  Timeout ab, sondern sofort und mit dem Grund der Bank. Bei einem Fehler helfen die Protokollzeilen
  „Zustand des Widgets: …“ und „noch keine Antwort nach …s, …“ weiter.
- **Prüfung nachholen, falls die Seite sie nicht startet**: Bleibt das Widget länger als 10 Sekunden im Zustand
  „unactivated“, ruft das Plugin `start()` des SDK-Objekts auf. Normalerweise startet die Bank die Prüfung selbst,
  sobald in ihr Formular getippt wird.
- **Knopf „Anmelden“ finden** (`dkbvisa/WebAuth`): Die Anmeldeseite nutzt inzwischen die Knöpfe ihres
  Designsystems (`class="_sui-button … _sui-button--large …"`); der bisherige Selektor
  `//button[contains(@class,'button--primary') and contains(@class,'large')]` trifft dort kein Element mehr.
  Der Selektor ist jetzt eine UNION beider Varianten und erkennt zusätzlich den Knopf über seinen Text („Anmelden“).
- **Cookie-Overlay ablehnen** (`dkbvisa/WebAuth`): Die Seite blendet ihre Usercentrics-Auswahl erst nach einigen
  Sekunden ein, dann im Shadow-DOM, und liegt über dem Login-Formular – sie fängt sonst den Klick auf „Anmelden“
  ab. Das Plugin lehnt Cookies jetzt vorsorglich ab (`SeleniumUtils.closeCookieLaw` mit `#usercentrics-cmp-ui,#deny`).
  Ein fehlendes Overlay ist kein Fehler, und schlägt das Schließen fehl, steht nur eine Protokollzeile da und es
  geht weiter. Im Headless-Betrieb (Standard) erschien das Overlay in keinem unserer Versuche, im sichtbaren Fenster
  nach rund 13 Sekunden – dieser Teil ist ohne echten Login nicht nachprüfbar.
- **Meldungen der Seite im Protokoll**: Wenn die Bank trotz bekannter Abläufe auf der Anmeldeseite bleibt, stehen
  jetzt die Adresse (`getCurrentUrl()`) und die sichtbaren Meldungen der Seite im Protokoll, bevor die Meldung
  „Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt.“ kommt. Getippte Zugangsdaten werden
  vorher ersetzt (neue private Methode `meldeHinweiseDerSeite` in `dkbvisa/WebAuth`). Steht die Bank dagegen in
  der Warteschleife für die Freigabe per Banking-App und die Anzeige dazu verschwindet schon nach drei
  Sekunden, kommt jetzt die Protokollzeile „Anzeige der Banking-App-Freigabe schon nach drei Sekunden nicht
  mehr gefunden. Aktuelle Seite: …“ – niemand konnte in der Zeit bestätigen, das Verfahren war also ein
  anderes; bisher war dazu nur die Meldung über die angeblich noch angezeigte Loginseite zu lesen.

**Auswahl des Verfahrens bei DKB-VISA (1.0.15)**, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1),
ungetestet mangels Konto, mit `// Fork 1.0.15` markiert (`dkbvisa/WebAuth.loginWithSelenium`):

- Nach „Anmelden“ zeigt die DKB ein Popup „Authentifizierung“, in dem das Verfahren gewählt wird (Optionsfelder
  `seal_one` = DKB-App, `chip_tan_manual`, `chip_tan_qr`, `sms`, Knopf „Weiter“). Erst nach „Weiter“ geht die
  Anfrage an die App. Die Seite fügt das Popup **hinter** dem weiterhin vorhandenen Login-Formular ein. Der
  Selektor für „Weiter“, `//button[contains(@class,'button--primary')]`, traf deshalb den ersten Primärknopf der
  Seite – „Anmelden“ des verdeckten Formulars. Das Popup blieb stehen oder wurde geschlossen, die Anzeige der
  App-Freigabe erschien nie, und der Abruf endete mit „Die Loginseite wird trotz keinem bekannten Fehler noch
  immer angezeigt.“
- Optionsfeld und Knopf werden jetzt nur innerhalb des Popups gesucht
  (`//form[contains(@class,'selectMfaMethod')]//label[@for='seal_one']` bzw. `…//label[@for='chip_tan_manual']`,
  Knopf `…//button[@type='submit']`). Geklickt wird das Label, weil das Optionsfeld im Designsystem der Bank
  nicht sichtbar ist.
- Nach „Weiter“ wartet das Plugin bis zu 10 Sekunden auf die Anzeige „Bitte bestätige die Anmeldung mit deiner
  DKB-App.“, bevor die bisherige Warteschleife (alle 3 Sekunden, höchstens 60 Sekunden) beginnt.
- Neue Protokollzeilen auf normaler Stufe: „Auswahl gefunden …“, „Banking-App ist als Verfahren gesetzt …“
  und „DKB-App gewählt, Anzeige der Banking-App-Freigabe erschienen“ bzw. „… nach 10 Sekunden nicht erschienen“.
- Übertragbar auf anderen Quelltext: die drei Selektoren in der Verfahrensauswahl ersetzen und nach dem Klick
  auf „Weiter“ auf den Selektor der App-Freigabe (`appDetectPath`) warten.

**Cookie-Overlay während der Anmeldung (1.0.17)**, [#26](https://github.com/ajoe/hibiscus.mashup/issues/26),
von Nutzern bestätigt (19. und 23.12.2026), mit `// Fork 1.0.17` markiert:

- Im gemeldeten Fall erschien das Usercentrics-Overlay nach dem Ausfüllen der Felder und blieb offen, bis die
  Anti-Roboter-Prüfung nach 180 Sekunden abgebrochen wurde: `closeCookieLaw` (1.0.14) kam erst **nach** der Prüfung
  an die Reihe. Jetzt lehnt `dkbvisa/WebUtils.lehneCookieOverlayAb` das Overlay vor den Klicks auf beide Felder und in
  jeder Warterunde ab (kurzes Skript ohne Wartezeit: `#deny` im offenen Shadow-DOM von `#usercentrics-cmp-ui`).
  Dafür hat `FriendlyCaptcha.warteAufLoesung` eine Variante mit einem `Runnable` je Warterunde.
- Das Overlay zieht den Fokus auf sich, beim Tippen können also Zeichen verloren gehen. Vor „Anmelden“ prüft das
  Plugin deshalb die Länge beider Feldinhalte und bricht sonst ab, statt einen Fehlversuch auszulösen.
- Geprüft am 18.12.2026 an der öffentlichen Anmeldeseite (ohne Eingaben): Markup, Verdecken des Formulars,
  Fokus und das Schließen per Skript.
- Rückmeldung zu 1.0.17-test1 (19.12.2026): Das Overlay war vor der Prüfung abgelehnt, sie blieb trotzdem 180 Sekunden
  auf `solving`. Das Overlay ist also **nicht** die Ursache. Offen ist, ob der (laut Nutzer stets stark ausgelastete,
  12 Jahre alte) Rechner zu langsam ist oder Friendly Captcha einem ferngesteuerten Browser eine schwerere Aufgabe stellt;
  60 Warterunden dauerten dort 45 bis 57 statt gut 30 Sekunden. Im normalen Chrome desselben Rechners läuft der Balken.
- Daraufhin: `dkbvisa/WebUtils.fuelleFeldAus` leert ein unvollständiges Feld und füllt es neu aus (höchstens drei
  Versuche); die Zeile „noch keine Antwort nach …“ nennt die Antwortzeit des Browsers.
- Rückmeldung zu 1.0.17-test2 (19.12.2026, versuchsweise 600 Sekunden Wartezeit): Felder richtig ausgefüllt, die Prüfung
  stand nach 10 Minuten bei höchstens 10 %; im normalen Chrome desselben Rechners dauert sie höchstens 3 Sekunden. Ein langsamer
  Rechner allein erklärt das nicht. Friendly Captcha erhöht die Schwierigkeit laut
  [Enterprise-Doku](https://developer.friendlycaptcha.com/docs/v2/enterprise/) nach einer Risikobewertung und laut
  [Doku zu Brute-Force-Angriffen](https://developer.friendlycaptcha.com/docs/v2/use-cases/brute-force-attacks) mit jeder
  weiteren Anfrage derselben Kennung. Dass genau das hier greift, ist die wahrscheinlichste Erklärung, aber nicht bewiesen;
  andere Nutzer kamen mit demselben Plugin in unter einer Minute durch (#1). Die Wartezeit steht deshalb wieder auf
  180 Sekunden, und `FriendlyCaptcha.abbruchHinweis` nennt den Grund in der Fehlermeldung.
- Gemessen am 19.12.2026 (Apple M2 Pro, Chrome 159, headless, eigene Testseite: WebAssembly in vier Workern in einem
  fremden iframe): Startoptionen des Plugins und Netzwerk-Protokoll (nachgestellt über das DevTools-Protokoll, ohne
  chromedriver) bremsen die Rechnung nicht, alle Varianten rund 1,0 s. Für Windows und alte Rechner ist das kein Beweis.
- Bewusst nicht gemacht: den Browser gegenüber der Anti-Roboter-Prüfung tarnen.
- Übertragbar auf anderen Quelltext: das Skript `JS_COOKIES_ABLEHNEN` vor jedem Feld und in der Warteschleife ausführen.

**Hinweisfenster bei der Freigabe in der DKB-App (1.0.17)**, [#28](https://github.com/ajoe/hibiscus.mashup/issues/28),
am 23.12.2026 von zwei Nutzern bestätigt, mit `// Fork 1.0.17` markiert:

- Wunsch eines Nutzers: Nach der oft langen Anti-Roboter-Prüfung verpasst man leicht die Freigabe in der App, zumal der
  Browser meist unsichtbar läuft. Bei HBCI zeigt Hibiscus dafür ein Fenster.
- Neue Klasse `crossover/callback/AppFreigabeHinweis`: ein nicht-modales SWT-Fenster (über dem Hauptfenster, mit Logo und
  „Abbrechen“), das den Abruf nicht anhält. `close()` schließt es von selbst; `istAbgebrochen()` meldet „Abbrechen“ oder
  das Schließkreuz. Ohne Oberfläche passiert nichts. Liegt in `crossover.callback`, weil Finance.Websync nur diese
  Schnittstellen kennen darf (ArchUnit).
- `dkbvisa/WebAuth`: Fenster vor der Warteschleife auf die App-Freigabe öffnen, im `finally` schließen; „Abbrechen“ beendet
  das Warten mit Meldung. Die Schleife wartet jetzt bis zu 3 statt 1 Minute; läuft die Anfrage bei der DKB früher ab,
  verschwindet die Anzeige auf der Seite und die Schleife endet wie bisher.
- Das Fenster von Hibiscus beim HBCI-Abruf gehört zu Hibiscus und lässt sich vom Plugin aus nicht ändern.
- Übertragbar auf andere Institute mit Warteschleife auf eine App-Freigabe (Santander, Volkswagen Bank, Advanzia), erst wenn
  dort jemand testen kann.

**Länger auf die Anti-Roboter-Prüfung warten (1.0.18)**, [#26](https://github.com/ajoe/hibiscus.mashup/issues/26), [#28](https://github.com/ajoe/hibiscus.mashup/issues/28),
von einem Nutzer bestätigt, mit `// Fork 1.0.18` markiert:

- Rückmeldung vom 22.12.2026 (1.0.17-test2, schnellerer Rechner, Windows 11): Die Prüfung rechnet mit rund 50 % CPU-Last und
  ist nach etwa 13 Minuten fertig; das Plugin hatte nach 10 Minuten abgebrochen. Der Schluss aus 1.0.17, längeres Warten
  helfe nicht, galt also nur für den alten Rechner. Auf zwei Fehler-Fotos aus #28 stand der Balken beim Abbruch
  bei rund 60 %.
- `FriendlyCaptcha.warteAufLoesung`: `maxWarten` (180 Sekunden) gilt nur noch, wenn die Prüfung nicht rechnet. Meldet das
  Widget `solving` oder `verifying` (ersatzweise das Antwortfeld `.SOLVING`/`.VERIFYING`), wartet das Plugin bis zu
  `RECHEN_WARTEZEIT` (3 Stunden; bis 1.0.18-test3 30 Minuten). Andere Zustände von höchstens 30 Sekunden Dauer unterbrechen das nicht (`istAbgelaufen`).
- Nach 60 Sekunden öffnet sich das Fenster `AppFreigabeHinweis` mit „Abbrechen“. Meldungen nach einem Abbruch enthalten
  „OperationCanceled“, damit der Collector kein Fehler-Foto anlegt; das gilt jetzt auch für das Fenster zur App-Freigabe.
- Bestätigt am 23.12.2026 (1.0.18-test1): Prüfung nach knapp 20 Minuten fertig, danach klappten Anmeldung und Freigabe in der App.
  Mit 1.0.18-test3 und unsichtbarem Browser dauerte sie auf demselben Rechner rund 23 Minuten; am sichtbaren Browser liegt es
  also nicht.
- Rückmeldung vom 23.12.2026, abends: auf einem noch schnelleren Rechner rund 240 Sekunden, auf dem langsamen knapp 2,5 Stunden; die
  Anmeldung klappte auch danach. Der Fortschrittsbalken lief dort zweimal durch (Grund unbekannt). Daher 3 Stunden Wartezeit. Die
  Zeile „läuft weiter“ erscheint nach 5 Minuten nur noch etwa alle 5 Minuten.

**„Saldo/Umsätze abrufen…“ am Konto bei ausgeschalteten Sync-Optionen (1.0.18)**, [#26](https://github.com/ajoe/hibiscus.mashup/issues/26), DKB-VISA und Santander
Consumer Bank (dort ungetestet), mit `// Fork 1.0.18` markiert:

- Beide `Collector`-Klassen arbeiten nach der Anmeldung alle Konten derselben Anmeldekennung ab und richteten sich dabei nur nach
  deren Sync-Optionen. Waren Saldo und Umsätze aus, meldete der Abruf Erfolg, ohne etwas abzurufen.
- Startet der Nutzer den Abruf am Konto, setzt Hibiscus (`KontoFetchUmsaetze`) `ctx.konto.saldo.force` und
  `ctx.konto.umsatz.force`. Für dieses Konto (`istStartkonto`) gelten jetzt die übergebenen Werte.
- Rückmeldung vom 23.12.2026 (DKB-VISA, 1.0.18-test3): Umsätze und Saldo kommen auch bei ausgeschalteten Sync-Optionen an.
- Ab 1.0.19 durch `AbrufRunde` ersetzt (nächster Abschnitt).

**Nur Konten des laufenden Abrufs (1.0.19)**, [#21](https://github.com/ajoe/hibiscus.mashup/issues/21), DKB-VISA (ungetestet) und Santander Consumer Bank
(mit 1.0.19-test2 am 26.12.2026 von einem Nutzer bestätigt), mit `// Fork 1.0.19` markiert, neue Klasse `crossover/websync/AbrufRunde`:

- Beide `Collector`-Klassen rufen mit einer Anmeldung mehrere Konten ab. Sie nahmen dabei alle Konten der Anmeldekennung mit
  eingeschalteten Sync-Optionen, auch wenn der Nutzer nur ein Konto abrufen wollte und auch solche mit anderem Zugangsweg (z. B.
  Enablebanking). Der Merker `hasAlreadySynced` am Konto überlebte den Abruf: Der nächste Abruf in derselben Sitzung wurde übersprungen.
- Hibiscus übergibt an `SynchronizeBackend.execute` genau die Aufträge eines Abrufs, und zwar nur die dieses Zugangswegs: am Konto
  einen, von der Startseite alle ausgewählten in einem Aufruf (`KontoFetchUmsaetze`, `Synchronize`). `WebSynchronizeBackend.execute`
  hält sie in `AbrufRunde` fest, `Collector.run` fragt dort nach Saldo und Umsätzen und hakt jedes abgerufene Konto ab.
- Bewusst beibehalten: Von der Startseite aus genügt eine Anmeldung für alle ausgewählten Konten einer Kennung, weil jede weitere
  eine TAN bzw. bei der DKB eine neue Anti-Roboter-Prüfung kosten kann.
- Übertragbar auf anderen Quelltext: `AbrufRunde` und `execute` übernehmen, in beiden `run`-Methoden `hasAlreadySynced` durch
  `istOffen`/`erledigt` und die Sync-Optionen durch `mitSaldo`/`mitUmsatz` ersetzen, das Zurücksetzen in `HibiscusMashup.shutDown` streichen.

**Ausgetauschte Ladeanimation bricht den Abruf nicht mehr ab (1.0.18)**, [#31](https://github.com/ajoe/hibiscus.mashup/issues/31), betrifft alle Institute mit Browser,
mit `// Fork 1.0.18` markiert:

- Rückmeldung vom 22.12.2026 (1.0.17, Debian, Chrome 159): Der erste Abruf endete mit `StaleElementReferenceException` beim
  `scrollIntoView`, der zweite klappte. Welcher Schritt des Abrufs es war, zeigt der gekürzte Bericht nicht.
- Ursache: `SeleniumUtils.waitForPageLoading` sucht die Ladeanimation und scrollt dann dorthin
  (`scrollElementInMiddleOfScreen`). Ersetzt die Seite das Element dazwischen, wurde die Ausnahme nicht abgefangen.
- Jetzt fängt `waitForPageLoading` sie ab und sucht erneut; `waitCyclus` begrenzt das auf 60 Versuche. Test: `LadeanimationTest`.
- Ein Abruf mit 1.0.18-test2 lief am 23.12.2026 durch. Ob die Seite die Animation dabei ausgetauscht hat, ist nicht bekannt.

#### Ayvens Bank (früher LeasePlan Bank)

**Neues Online-Banking (1.0.19)**, [#33](https://github.com/ajoe/hibiscus.mashup/issues/33), von einem Nutzer bestätigt, mit `// Fork 1.0.19`
markiert, neue Klasse `leaseplanbank/NeuesPortal` (ersetzt die Abläufe in `WebAuth`, `WebPull` und `WebUtils`):

- `sparen.leaseplanbank.de` gibt es nicht mehr. Unter `sparen.ayvensbank.de` läuft eine neue Anwendung (Next.js); nur die Adresse zu
  tauschen genügt nicht. Das Formular mit Benutzername und Passwort steht unter `/anmelden`, die Startseite zeigt einen QR-Code.
- Felder `username`, `password`, `smsCode`, Knöpfe über `data-testid`. Ob die Anmeldung vollständig ist, zeigt `/api/auth/session`
  (`user.isOtpVerified`). Falsche Eingaben markiert die Seite mit `aria-invalid`, andere Meldungen stehen in `main [role=alert]`.
- `/api/savings/account-current` liefert `accounts[].amount`, `/api/savings/transactions` alle Umsätze des ersten Kontos mit `date`,
  `reference`, `description`, `amount`. Der Zeitraum wird im Plugin gefiltert. Welche weiteren Felder das Konto hat, ist nicht bekannt;
  passt kein Wert zur Kontonummer, gibt es bei einem Konto einen Hinweis, bei mehreren einen Abbruch.
- Die Felder nach der Anmeldung sind aus dem öffentlich ausgelieferten Code der Seite abgeleitet. Stimmt der Aufbau nicht, nennt die
  Fehlermeldung die Feldnamen (keine Inhalte).
- Geprüft am 26.12.2026 mit Chrome 159 an einem Nachbau: falscher und richtiger SMS-Code, vertrauter Browser, falsches Passwort, Sperre.
- Mit 1.0.19-test4 am 26.12.2026 von einem Nutzer mit echtem Konto bestätigt („Läuft und passt alles“).
- SMS-Code mit 8 Stellen (1.0.24, am 30.12.2026 von einem Nutzer mit Testversion bestätigt, `// Fork 1.0.24`): Seit Ende Dezember 2026 verschickt die Bank 8 statt 6 Stellen. `WebDialogs.askTAN` lässt nur
  genau 6 zu, `WebAuth` fragt deshalb mit `askSecCode` nach 6 bis 10. Das Feld der Seite nimmt bis zu 30 Zeichen an (öffentliches Skript, 30.12.2026).

#### Raisin (früher WeltSparen)

**Neue Seiten (1.0.19)**, [#34](https://github.com/ajoe/hibiscus.mashup/issues/34), mangels Konto nur am Nachbau getestet, mit `// Fork 1.0.19`
markiert, neue Klasse `weltsparen/NeueSeite` (ersetzt die Abläufe in `WebAuth`, `WebUtils` und den Anfang von `WebPull.getTransData`):

- Adressen unter `https://www.raisin.com/de-de/`. Das Feld `email` heißt `username` und verlangt eine E-Mail-Adresse. Das Friendly Captcha
  löst die Seite beim Absenden selbst.
- Cookie-Fenster `#usercentrics-cmp-ui` mit offenem Shadow-DOM, Knopf `#deny`, wird beim Warten auf die Umsatzseite und den Kontostand geklickt. Auch die mTAN-Abfrage (`#otp-code`) kann in einem offenen
  Shadow-DOM unter `[data-otp-shadow-host]` stehen; XPath findet sie dort nicht, deshalb sucht `JS_FINDE` über CSS in beiden Bereichen.
- Statt der mTAN kann „Bestätigung in der Raisin-App“ erscheinen; gewartet wird bis zu 5 Minuten mit `AppFreigabeHinweis`.
- Kontostand: Element nach der Beschriftung „Raisin-Konto:“ bzw. „Verfügbares Guthaben:“ im Kopf der Umsatzseite `/account-transactions/`. Die
  Kennungen `total-balance` und `available-balance` stehen nur im Skript: Der Textbaustein der Seite überschreibt `data-testid` mit seiner eigenen,
  leeren Angabe `testId`, im HTML fehlen sie deshalb. Daran scheiterten 1.0.19-test4 und -test6. Das Dashboard, auf dem man nach der Anmeldung
  landet, blendet den Kontostand zusätzlich aus (`hideCustomerBalance`). Steht statt eines Betrags ein Text da („nicht verfügbar“), nennt ihn die Meldung. Solange die Bank lädt, steht im
  Kopf „0,00 €“, deshalb wartet `betrag` bei 0 noch 5 Sekunden auf einen anderen Wert. Abmelden steht im Kundenmenü (`data-cp-account-menu-trigger`).
- Umsatzdatei (CSV, erzeugt der Server unter `/accounts/…/transactions/export`): Der Code des Originals las feste Spalten. Bei einem Nutzer
  beginnen die Zeilen weiter mit zwei Daten (JJJJ-MM-TT, Trennzeichen `;`), in der sechsten Spalte steht aber keine Zahl; mehr ist
  nicht bekannt. Die neue Klasse `weltsparen/Umsatzdatei` ordnet die Spalten deshalb über Kopfzeile und Inhalt zu (ein Betrag, getrennte Spalten
  für Soll und Haben oder ein Kennzeichen) und liefert `WebPull.getTransData` die alte Reihenfolge. Zeilen ohne Betrag bleiben mit
  Warnung im Log weg. Steht kein Betrag mit Minus in der Datei, muss die Summe zum Kontostand passen, sonst bricht der Abruf ab. `aufbau` nennt in
  Meldungen Überschriften und Art der Inhalte, nie die Inhalte. `pruefeUmsatzdatei` meldet eine Datei, aus der sich kein Umsatz lesen lässt.
- Geprüft am 26.12.2026 mit Chrome 159 an einem Nachbau: mTAN falsch, richtig und gesperrt, App-Freigabe, Export mit mTAN, keine
  Umsätze, unbekannte Spalten, falsches Passwort, Kontonummer statt E-Mail, Startseite ohne Kontostand, Kontostand 0, Kontostand nicht verfügbar, Cookie-Fenster auf der Umsatzseite.
- Mit 1.0.19-test4 am 26.12.2026 von einem Nutzer mit echtem Konto bestätigt: Anmeldung und Abmeldung. Mit -test7 am 27.12.2026 läuft der
  Abruf über den Kontostand und die zweite mTAN bis zur Umsatzdatei. Mit 1.0.19 am
  27.12.2026 läuft er durch; ein schon vorhandener alter Umsatz kam beim ersten Abruf ein zweites Mal, danach nichts Doppeltes mehr.

**Einzelne Tages- und Festgelder (1.0.24)**, mit `// Fork 1.0.24` markiert, **mit echtem Konto ungetestet**. Adressen, Felder und Umsatzarten stammen aus den
öffentlichen Skripten von raisin.com. Dass es über die Unterkontonummer geht, zeigt [SyncusGnampfus](https://github.com/gnampf1/SyncusGnampfus); dessen Code steht
unter der GPL 2.0 und wurde deshalb nicht übernommen.

- **Auswahl:** `WebPull.getTransData` mit dem weiteren Parameter `unterkonto`. `Einlagendaten.kennung` macht aus `ABC111222333444` die Kennung `ABC_111_222_333_444`
  (Hibiscus erlaubt im Feld „Unterkonto“ keine Unterstriche). Leer oder ohne Ziffern: Raisin-Konto wie bisher. Alles andere bricht ab.
- **Laden:** `NeueSeite.ladeAnlage` öffnet `/deposits/details/?depositId=…`, bestätigt bei Bedarf und liest mit `NetworkCapture` die Antwort auf
  `…/dbff/…/deposits/<Kennung>`. Fertig ist die Seite mit `#deposit-transactions-section`; fehlt der Bereich nach 45 Sekunden, zählt trotzdem die Antwort. Bei einer
  unbekannten Kennung zeigt Raisin keine Meldung, deshalb dauert dieser Fehler so lange.
- **Auswerten:** `Einlagendaten.lies` nimmt `accounting.balance`, `available_balance` und `transactions`. Datum ist `value_date`, weil Raisin nur dieses anzeigt. Für den
  Zeitraum zählt der spätere Tag aus `value_date` und `creation_datetime`, sonst fehlten spät gebuchte Zinsen. `transaction_id` wird zur Transaktions-ID.
- **Vorzeichen:** Nicht bekannt ist, ob Abgänge mit Minus kommen. Ergibt die Summe wie geliefert den Kontostand, bleibt sie so; sonst wird sie mit Vorzeichen nach
  Umsatzart geprüft. Passt beides nicht, gelten gelieferte Minuszeichen, sonst die Umsatzart, jeweils mit Warnung. Unklare Arten brechen dann ab.
- **Eine Anmeldung:** `Collector.leseWeitere` liest nach dem ersten Konto alle offenen Konten derselben Kundenkennung (`AbrufRunde`). Deren Fehler erscheinen bei ihrem Konto.
- Geprüft am 30.12.2026 mit Chrome 159 an einem Nachbau: Abruf, mTAN vor der Anlage, unbekannte Kennung, Seite ohne Umsatzbereich, zweite Anlage in derselben Sitzung.
  **Offen:** echte Antwort, Vorzeichen, Verlängerung eines Festgelds, mehrere Konten in einem Abruf in Jameica.

#### Ikano Bank

**Neues Portal (1.0.24)**, [#40](https://github.com/ajoe/hibiscus.mashup/issues/40), mit `// Fork 1.0.24` markiert. Mit 1.0.24-test1 am 28.12.2026 von einem Nutzer
bestätigt: Tagesgeld mit zwei Umsätzen, Anmeldung mit Vertragsnummer. Offen: Benutzername, lange Umsatzlisten, mehrere Umsätze an einem Tag. Gebaut nach dem Rundgang eines Nutzers vom
28.12.2026 (Tagesgeld, Anmeldung mit Vertragsnummer) und der öffentlichen Anmeldeseite. Klassen in `institute/ikanobank`:

- **`Portalseite`:** Das Portal läuft mit PrimeFaces 15 und tauscht nach fast jeder Eingabe Teile der Seite aus. Jeder Schritt wartet auf
  `PrimeFaces.ajax.Queue.isEmpty()`. Fehlermeldungen kommen aus `.ui-messages-error`, `.ui-message-error` und `.ui-growl-error`. Diese Klassen stammen
  aus PrimeFaces, eine echte Meldung der Bank lag nicht vor.
- **`WebAuth`:** `contentForm:identificationNo` und `submitLoginIdNo` bei einer reinen Zahl, sonst erst `loginTypeRadio:1_clone` anklicken, dann
  `userName` und `submitLoginUser`. Das Passwortfeld behält bis zum Absenden den Fokus, weil die Seite es beim Verlassen austauscht. Angemeldet ist, wer
  unter `/iss/auth/` steht.
- **`Umsatzseite`:** Kontostand aus `creditinfoMinRepayAmo` (Seite nach der Anmeldung, wie bisher) oder `objgrpBalance`. Umsatzanzeige über das Menü, Zeitraum in
  `startdate_input` und `enddate_input`, Tabelle `transListDeposit`. Die Zellen enthalten zusätzlich eine ausgeblendete Überschrift (`.ui-column-title`).
- **Reihenfolge:** Sie wird am ersten und letzten Datum erkannt. Bei nur einem Tag gilt wie bisher „älteste zuerst“.
- **„zu viele Treffer“:** Diese Meldung stammt aus dem alten Abruf; ob es sie noch gibt, ist offen. Der Abruf sucht dann ab dem Tag der letzten Zeile weiter.
- Die Tabelle wird nach Überschriften gelesen, eine fehlende Wertstellung ist erlaubt. Damit könnte auch die Rote MasterCard laufen (nicht bekannt).
- **Nicht mit HtmlUnit weiterführen:** Beim Umschalten auf den Benutzernamen gerät HtmlUnit 5.10 in eine Schleife und schickt in Sekunden
  hunderte Anfragen an die Bank.
- Geprüft am 28.12.2026 mit Chrome 159 an einem Nachbau: beide Anmeldearten, beide Reihenfolgen, langsame Antworten, zu viele Treffer, Folgeabruf, keine
  Umsätze, abweichende Anzahl, falsches Passwort, abgelehnter Zeitraum, Abmeldung. Das Eintippen des Datums zusätzlich an der öffentlichen PrimeFaces-Demo.

#### Postbank

Neu gebaut in 1.0.28, [#78](https://github.com/ajoe/hibiscus.mashup/issues/78), **mit echtem Zugang ungetestet**. Grundlage sind ein Rundgang mit einer Karte ohne Umsätze und das öffentliche
Skript der Seite `banking.postbank.de`. Der alte Ablauf erkannte die Freigabe mit BestSign nicht mehr. `WebAuth`, `WebPull` und der `Collector` (jetzt auf Basis von `BrowserAbruf`) sind ersetzt,
`WebUtils` und die Zweige für Tagesgeld-, Spar- und Anlagekonten entfallen; `isSupported` ließ schon immer nur Kreditkarten zu und ist unverändert.

- **`WebAuth`:** Formulare `oneIdForm` und `passwordForm` (`data-test`), das Cookie-Fenster von Usercentrics liegt im Shadow DOM von `#usercentrics-root`. `db-banking-2fa-panel` bedeutet Freigabe mit
  BestSign. Angemeldet ist, wer eine andere Ansicht als `#/login` sieht. Den Hinweis `alertNotification` zeigt die Bank allen, er ist kein Fehler.
  Das Feld der Postbank ID übernimmt die Seite erst beim Verlassen (`updateOn: "blur"`), deshalb die Tabulatortaste vor „Weiter“; ohne sie meldet die Bank ein leeres Feld (1.0.28-test1).
- **`Bankseite`:** öffnet `#/banking/financial-overview/turnovers/<id>?date_start=…&date_end=…` und liest die Antworten von `api.olb.postbank.de` mit (`Antwortsammler`): `…/financial-overview`,
  `/products/<id>/balances`, `/products/credit-cards/<id>/limits` und `/products/<id>/transactions`. Steht in der Antwort `next`, klickt sie „Weitere Umsätze laden“.
- **Kein CSV-Export:** Bei Kreditkarten gibt es ihn nur je Abrechnungsmonat. Die JSON-Daten liefern den Zeitraum direkt und je Umsatz eine feste `id`.
- **`Kartendaten`:** Datum ist der Eingangstag (`receiptDate`, sonst `bookingDate`, `takenDate`), Valuta der Belegtag (`voucherDate`). Fremdwährung und Kurs stehen im Verwendungszweck. Saldo ist
  `bookedBalance`; `authorizations` und `prenotes` (vorgemerkt) fehlen. Umsätze mit künftigem `bookingDate` nennt die Seite „vorgebucht“; sie werden übernommen, ihre Anzahl steht in `jameica.log`.
- **Grenzen:** Der Filter der Bank erlaubt 18 Monate. Die Meldung `2fa-required-for-more-transactions` heißt, dass Umsätze vor den letzten 90 Tagen fehlen; der Abruf warnt dann nur.
- **Offen:** echte Umsätze (Felder, Vorzeichen des Saldos), mehrere Karten je Zugang, Zwischenseiten nach der Anmeldung.

#### DWS Altersvorsorge

Neu in 1.0.27, [#77](https://github.com/ajoe/hibiscus.mashup/issues/77), am 31.12.2026 vom Maintainer mit echtem Zugang getestet: Anmeldung, Gesamtwert und Bestand (Summe stimmt) gehen, die 3 gelieferten Umsätze hießen „Verwaltungskosten d. Vertrages“ und gelten seitdem als Verkauf (ebenfalls bestätigt). Jeder ausgelassene Umsatz steht mit Bezeichnung und Vorzeichen, ohne Beträge, in `jameica.log`. Gebaut nach dem Rundgang des Maintainers vom 31.12.2026 und dem öffentlichen Skript der Seite
`online.dws.de`. Pakete `finance/websync/institute/dwsaltersvorsorge` und `crossover/websync/institute/dwsaltersvorsorge` (`Collector` auf Basis von `BrowserAbruf`):

- **Bankleitzahl:** `99971300` ist keine echte BLZ. StarMoney und MoneyMoney führen das Depot ebenso. **Kontonummer** sind nur die Ziffern der Vertragsnummer, Buchstaben lässt Hibiscus nicht zu.
- **`WebAuth`:** Felder `username`, `password` und `login-button` (`data-test-id`). Angemeldet ist, wer eine andere Ansicht als `#login` sieht. Der Schlüssel `accessToken` im
  `sessionStorage` genügt nicht, ihn hat schon die Anmeldeseite. Im Rundgang kam keine TAN-Abfrage.
- **`Seite`:** Anfragen per `fetch` aus der Seite mit diesem Schlüssel und `x-tenant: dws`.
- **`WebPull`:** `/api/iks-depot-service/v1/depots` (Liste, `customerId`), `…/<id>` (`balance`), `…/portfolios` und `…/portfolios/<id>/investmentAccounts` (`units`, `fund.isin`, `fund.unitPrice`,
  `fund.priceDay`). Derselbe Fonds in mehreren Unterkonten wird zusammengefasst. Umsätze aus `/api/iks-transaction-service/v1/depots/<id>/history?since=…&until=…`.
- **Umsätze** (Aufbau aus dem Skript, durch den Test bestätigt): `isin`, `pending`, `reference`, `typeDescription` und `details` mit `amount`, `currency`, `priceDay`, `unitPrice`, `units`.
  Bei den Verwaltungskosten sind `units` und `amount` positiv und `credit` ist `false`; vermutlich steht `credit` für einen Zugang, ein Beispiel mit `true` fehlt. Bezeichnungen von Käufen sind noch nicht bekannt. `aktion` erkennt die Richtung an Wörtern und am Vorzeichen, Unklares wird gemeldet.
  Gebühren (`costInfo`) werden nicht ausgewertet.
- **Kennung der Aufträge:** aus Referenz, Unterkonto, Bezeichnung, ISIN, Preistag und Anteilen berechnet, weil die Teile einer Umschichtung dieselbe Referenz haben können und der Depot-Viewer nur 50 Zeichen speichert.
- **Weiter offen:** Meldungen bei falscher PIN, Abmeldung, mehrere Verträge je Zugang.
- **MorgenFund** (`online.morgenfund.com`) lädt dieselbe Programmdatei. Mit anderer Adresse und anderem `x-tenant` ließe sich der Abruf vermutlich dafür erweitern.

#### Ikea Family Visa

Neu in 1.0.26, [#75](https://github.com/ajoe/hibiscus.mashup/issues/75). Am 31.12.2026 mit 1.0.26-test2 von einem Nutzer bestätigt („Läuft und passt alles“). Gebaut nach dem Rundgang und den Angaben eines Nutzers vom 31.12.2026. Das Portal unter
`ikanobank.de` hat mit dem des Tagesgelds nichts gemeinsam, deshalb ein eigenes Institut. Pakete `finance/websync/institute/ikeafamilyvisa` und
`crossover/websync/institute/ikeafamilyvisa` (`Collector` auf Basis von `BrowserAbruf`):

- **Bankleitzahl:** `00000752` ist frei gewählt. Mit der BLZ der Ikano Bank würde deren Tagesgeld-Abruf das Konto übernehmen.
- **`WebAuth`:** E-Mail-Adresse in `#log-in-email`, dann bis zu 4 Minuten warten, bis die Adresse mit `/onlinebanking-kreditkarte` beginnt. Es gibt kein Passwort, deshalb
  läuft die Anmeldung nicht über `Auth.seleniumLogin`. `Auth.ohnePasswort` (`// Fork 1.0.26`) merkt sich nur die Kennung, damit das Support-Paket sie schwärzt.
- **`Kartenportal`:** Karte in der Übersicht wählen (`a.table-item[data-card-id]`), Beträge aus `.card-details`, Zeitraum in `fromDate` und `toDate`, Knopf „Herunterladen (CSV)“, der eine
  `Transaction.xlsx` liefert. „Keine Umsätze“ gilt nur, wenn die Seite es ausdrücklich schreibt, sonst bricht der Abruf nach 60 Sekunden ab.
- **Kontostand:** benutzter Betrag, Vorzeichen aus verfügbarem Betrag, Rahmen und Reservierungen (`Umsatztabelle.kartensaldo`).
- **`Umsatzdatei`:** keine Überschriften. Zeile 1 enthält den Namen, danach folgen Datum (`TT-MM-JJJJ`), Text und Betrag. Jede andere gefüllte Zeile bricht den Abruf ab.
- **Offen**, weil der Nutzer keine Einzelheiten nennt: Fehlermeldungen der Anmeldung (gesucht wird nach sichtbaren Elementen mit „error“ in der Klasse), ob der Export dem eingestellten
  Zeitraum folgt und wie weit er zurückreicht, ob reservierte Umsätze in der Datei stehen, mehrere Karten.
- Geprüft am 31.12.2026 mit Chrome 159 an einem Nachbau: Anmeldung mit Cookie-Fenster, unbekannte Adresse, ausbleibende Freigabe, eine und zwei Karten, falsche Endziffern, Export, keine
  Umsätze, Abmeldung.

#### C24 Bank

**Neu in 1.0.22, neu geschrieben in 1.0.23**, nach dem Plugin [HibiscusC24](https://github.com/cinatic/SyncusGnampfusCehTwentyFortus) von cinatic
([Erlaubnis](https://github.com/cinatic/SyncusGnampfusCehTwentyFortus/issues/1)). Mit 1.0.23-test1 von cinatic am 28.12.2026 mit einem Konto
bestätigt (Linux), mit 1.0.24-test1 von einem zweiten Nutzer (Windows 11). Pockets (Unterkonten) seit 1.0.27, siehe unten. Klassen in `institute/c24`:

- **`WebAuth`:** öffnet `https://banking.c24.de` im sichtbaren Browser und wartet 4 Minuten auf QR-Code und die 6 Ziffern aus der App (Eingabe im Browser). Angemeldet ist, wer einen Kontolink
  oder den sichtbaren Text „Überweisung“ sieht. Die offene Seite meldet laut Seitencode nach 5 Minuten selbst ab.
- **Seit 1.0.24** ([#43](https://github.com/ajoe/hibiscus.mashup/issues/43)): `/logout` ließ einen Nutzer angemeldet. `abmelden` klickt deshalb zuerst auf
  das Türsymbol oben auf der Seite (`fa-icon` mit `svg[data-icon='arrow-right-from-bracket']`, ohne Text, von einem Nutzer aus dem Browser kopiert) und ruft `/logout` nur
  noch ersatzweise auf. In 1.0.24-test2 suchte er nur nach dem Text „Abmelden“ und fand nichts. Eine Rückfrage nach dem Klick würde er bestätigen. Abgemeldet ist, wer
  wieder `app-login` sieht oder nach dem Klick weder Symbol noch Konten. Beim Warten auf die Anmeldung wird der Cookie-Hinweis (`app-cookie`) mit „Nur notwendige Cookies“ geschlossen.
  Abruf und Abmeldung mit 1.0.24-test5 am 29.12.2026 vom Melder bestätigt.
- **`Kontoseite`:** sucht den Link `/konto/intern/<Kontonummer>/detail` zur Nummer aus Hibiscus (ohne führende Nullen, sonst aus der IBAN). Passt keiner,
  bricht der Abruf ab. Die Vorlage nahm dann das erste Konto. Beim bestätigten Konto passte die Nummer.
- **Pockets (1.0.27)**, [#76](https://github.com/ajoe/hibiscus.mashup/issues/76), am 31.12.2026 vom Maintainer mit einem echten Pocket bestätigt (macOS): Laut Rundgang sind sie in der Übersicht als
  `/pocket/<Kontonummer>` verlinkt und haben eine eigene IBAN. `KONTOLINKS` und `KONTOLINK` kennen beide Adressen. Die Umsatzliste ist dieselbe wie beim
  Girokonto. Der Saldo steht in `app-account-pocket-fixed-deposit-header`, die vorgemerkten Zinsen dort in `.card-footer` zählen nicht. Bei mehreren
  verschiedenen Beträgen (vielleicht mit Sparziel) bricht der Abruf ab. Am Nachbau mit Chrome geprüft: Girokonto, Pocket nach Kontonummer und nach IBAN,
  leeres Pocket, Folgeabruf, langsame Seite, unbekannte Nummer, zwei Beträge.
- Die Seite bietet auch einen Export der Umsätze als CSV und XLSX mit Verwendungszweck, IBAN und Buchungsart. Der Abruf nutzt ihn nicht.
- Adresse und Inhalt wechseln nicht zugleich: Gelesen wird erst, wenn der angeklickte Link verschwunden und `app-transaction-list` da ist.
- Ältere Umsätze lädt die Seite nach, wenn `app-infinite-loading-anchor` ins Bild kommt. Überschriften ohne Datum gelten als Fehler, außer sie nennen
  vorgemerkte Umsätze (Beschriftung geraten).
- Der Seitencode der Bank ist absichtlich verschleiert und wurde nicht entschlüsselt.

#### easybank / Barclays (Kreditkarte)

**Anpassung an die neue easybank-Seite (1.0.12)**, mit `// Fork 1.0.12` markiert. Ein eigener easybank-Zugang
fehlt weiterhin; **am 16.12.2026 von einem Nutzer mit 1.0.13 bestätigt**: der Abruf der Kreditkarte läuft wieder
problemlos durch ([#19](https://github.com/ajoe/hibiscus.mashup/issues/19)):

- **easybank (Kreditkarte, ehemals Barclays)**, [#19](https://github.com/ajoe/hibiscus.mashup/issues/19):
  Die Bank hat die Seiten nach dem Rebranding zu easybank neu gestaltet; Anmelden und TAN-Eingabe waren nicht
  mehr möglich. Zwei Stellen in `institute/barclays/`:
  - _Anmeldung_ (`WebAuth_Kk.loginWithSelenium`): Nach `location.reload(true)` zeichnet die Seite das Formular
    neu, das Benutzername-Feld ist zu diesem Zeitpunkt nicht bedienbar – das vorherige Warten auf bloßes
    Vorhandensein (`presenceOfElementLocated`) führte beim Ausfüllen zu einer
    `ElementNotInteractableException`. Jetzt wird zuerst auf `elementToBeClickable` (Bedienbarkeit) gewartet
    und die Feld-Referenz festgehalten; nach dem Neuladen wird gewartet, bis das alte Feld veraltet ist
    (`stalenessOf` – die Seite hat inzwischen ein neues Feld), und dann erst auf `elementToBeClickable`,
    bevor das Formular ausgefüllt wird.
  - _TAN-Eingabe_ (`WebAuth_Kk`, `WebPull_Kk.getTransData`): Die Bank erzeugt die ID des TAN-Eingabefelds zur
    Laufzeit; die alte feste ID `OTPPassword-Full-field` gibt es nicht mehr (`NoSuchElementException`). Das
    Plugin sucht das Feld jetzt zur Laufzeit: das erste Texteingabefeld der TAN-Maske, bevorzugt mit
    `autocomplete="one-time-code"` (Anmeldung innerhalb `OTPContentContainer`, Abruf innerhalb
    `TransactionViewOTP`). Der Absende-Knopf (`submitTanPath`) bleibt wie vorher.
    Übertragbar auf anderen Quelltext: an der Anmelde-Stelle `presenceOfElementLocated` durch
    `elementToBeClickable` plus Referenz und `stalenessOf` nach dem Neuladen ersetzen, an der TAN-Stelle den
    festen Feld-Selektor durch den oben beschriebenen dynamischen XPath ersetzen.

**Verdeckte Knöpfe im unsichtbaren Fenster (1.0.24)**, [#42](https://github.com/ajoe/hibiscus.mashup/issues/42), mit `// Fork 1.0.24` markiert:

- Nach der Eingabe der mTAN lag im unsichtbaren Fenster (1900 × 1000) die Fußzeile über dem Knopf „Weiter“, der Klick brach mit
  `ElementClickInterceptedException` ab. Im sichtbaren, maximierten Fenster trat das bei einem anderen Nutzer nicht auf.
- `Formularfelder.klickeAuchVerdeckt` klickt wie bisher und löst den Knopf nur in diesem Fall über die Seite selbst aus. Eingesetzt für alle Knöpfe von
  Anmeldung, mTAN, Umsatzseite, Export und Abmeldung in `WebAuth_Kk` und `WebPull_Kk`. Am 31.12.2026 mit 1.0.24 von einem Nutzer bestätigt: Der Klick
  gelingt, die Anmeldung bei der Bank läuft durch. Der Abruf scheiterte danach an der zweiten TAN-Abfrage (nächster Punkt).

**Zweite TAN-Abfrage trotz richtiger mTAN (1.0.25)**, [#42](https://github.com/ajoe/hibiscus.mashup/issues/42) und [#74](https://github.com/ajoe/hibiscus.mashup/issues/74), mit `// Fork 1.0.25` markiert:

- Nach „Weiter“ prüfte der Abruf nach einer Sekunde, ob die TAN-Maske noch vorhanden ist, und fragte dann sofort erneut. Prüft die Bank die TAN länger, war
  die Maske noch da. Während der zweiten Abfrage schloss die Bank die Anmeldung ab, das TAN-Feld fehlte danach (`NoSuchElementException`).
- `Formularfelder.verschwindet` wartet bis zu 30 Sekunden, bis die Maske entfernt oder unsichtbar ist. Bleibt sie stehen, wird die Seite noch einmal auf
  eine Fehlermeldung geprüft und dann erneut gefragt. Eingesetzt nach der mTAN in `WebAuth_Kk.loginWithSelenium` und `WebPull_Kk.getTransData`.
  Am 31.12.2026 mit 1.0.25 von zwei Nutzern bestätigt: bei einem lief der ganze Abruf durch (#74), beim anderen die Anmeldung (#42).

**Langsamer Wechsel zur Umsatzseite (1.0.26)**, [#42](https://github.com/ajoe/hibiscus.mashup/issues/42), mit `// Fork 1.0.26` markiert:

- `WebPull_Kk.getTransData` klickt den Link „Alle Umsätze“ so lange an, bis er weg ist, bisher mit 2 Sekunden Pause. Kam die neue Seite während des zweiten
  Versuchs, fehlte der Link beim Hinscrollen (`NoSuchElementException`), und der Abruf brach ab.
- Jetzt wartet er bis zu 10 Sekunden auf das Verschwinden. Fehlt der Link mitten in einem Versuch, entscheidet die vorhandene Prüfung danach, ob die Seite
  gewechselt hat. Danach wartet er bis zu 20 Sekunden auf `TransactionViewOTP` oder `DateRangeSelector`. Am 31.12.2026
  mit 1.0.26-test1 von einem Nutzer bestätigt.

**Semikolon im Buchungstext (1.0.24)**, mit `// Fork 1.0.24` markiert:

- Die Excel-Auswertung wurde in strichpunkt-getrennten Text umgewandelt und wieder zerlegt. Ein Semikolon in einer
  Zelle verschob die folgenden Spalten; ein vorgemerkter Umsatz galt dadurch als gebucht.
- `WebPull_Kk.getTransData` nimmt die Zellen jetzt direkt aus `ExcelTextUtils.getSheetAsMatrix`. `getSheetAsText` bleibt
  für die anderen Institute unverändert. Bank of Scotland (`Umsatzseite`) und Akbank (`Umsatzzeile`, 1.0.24) setzen die Beschreibung
  danach selbst wieder zusammen.

**Browser nach fehlgeschlagener Abmeldung (1.0.24)**, mit `// Fork 1.0.24` markiert:

- `Collector_Kk.run` ließ den Browser offen, wenn die Abmeldung fehlschlug, vermutlich damit das Support-Paket die letzte
  Seite aufnehmen kann. Er wird jetzt nach dem Support-Paket beendet (`finally` am Ende von `run`).
- Übertragbar auf andere Institute mit `if (!logoutHasErrors)` vor `quitBrowserDriver`; sie sind unverändert.

**Vorgemerkte Umsätze melden (1.0.24)**, mit `// Fork 1.0.24` markiert, Standard aus:

- Vorgemerkte Umsätze der Auswertung zählt `WebPull_Kk.getTransData` nur und lässt sie aus. Mit der Sync-Option
  „Vorgemerkte Umsätze an andere Plugins melden“ sammelt es sie zusätzlich, und `VormerkungenMelder` schickt sie als
  `QueryMessage` an die Queue `hibiscus.mashup.umsatz.vorgemerkt`. Aufbau der Nachricht: Klassenkommentar.
- Gespeichert wird nichts, damit Dublettenprüfung und Saldo unverändert bleiben.

#### easybank / Barclays (Tagesgeld, Festgeld)

**Neue Seiten (1.0.19)**, [#35](https://github.com/ajoe/hibiscus.mashup/issues/35), an nachgebauten Seiten entwickelt, Tagesgeld am
27.12.2026 von einem Nutzer bestätigt (Festgeld ungetestet), mit `// Fork 1.0.19` markiert, neue Klasse `barclays/NeueTagesgeldSeite`:

- Ursache: `WebPull_Tg` öffnete `/tagesgeld/index`, prüfte dort den Saldo, las ihn dann aber auf der Seite nach der Anmeldung
  (`postLoginPage`) und füllte auch die Suchfelder dort aus. Früher war das dieselbe Seite, jetzt fehlt der Saldo auf der Startseite.
- Der Saldo wird auf der Umsatzseite gelesen und der Zeitraum dort eingetragen. `duration_field` wird auf den ersten Eintrag gestellt; das macht sonst das Skript
  `components-bundle.min.js`, das HtmlUnit als JavaScript-Modul nicht ausführt.
- Umsätze: Gibt es die Tabelle `umsaetze`, gilt der bisherige Code. Sonst liest `umsaetze` die Einträge `umsatz-item`, Spalten nach
  Beschriftung oder Kopfzeile, und folgt der Seitennummerierung. Abmelden über `btn-logout`, Erfolg an der Klasse `logout-page`.
- Belegt ist: der Saldo mit der Klasse `saldo text-nowrap` steht auf der Umsatzseite (Diagnose-Bericht in #35), die alte Adresse leitet auf
  `tagesgeld.easybank.de` um. Aus dem öffentlichen Stylesheet `app.css` erschlossen: Umsatzliste, Filter, Seitennummerierung, Abmeldeknopf.
- Unlesbares wird nie geraten: Der Abruf bricht ab, und `aufbau` beschreibt die Seite ohne persönliche Daten im Log.

#### Santander Consumer Bank

**mobileTAN-Eingabe (1.0.17)**, [#21](https://github.com/ajoe/hibiscus.mashup/issues/21), ungetestet mangels Konto, mit
`// Fork 1.0.17` markiert:

- Seit etwa Juni 2025 scheiterte der Abruf nach der SMS-TAN mit `NoSuchElementException … //input[@id='otp-input']`. Die
  Fehlerseiten eines Nutzers (21.12.2026) zeigen sechs Felder `otp-input-input-0` bis `-5` und die Knöpfe „Absenden“
  (`id="otp-input-submit"`) und dahinter „Abbrechen“. Der bisherige Pfad `//button[contains(@class,'SigningOverlay')][2]`
  hätte jetzt „Abbrechen“ getroffen.
- Laut dem öffentlich ausgelieferten Code der Seite (Komponente `SBInputOTP`) springt die Rücktaste in einem leeren Feld ins
  vorige, ein Fokus auf ein späteres Feld ins erste leere, und nach jeder Ziffer wandert der Fokus zeitversetzt weiter. Das
  bisherige feldweise Tippen (Klick, Löschen, Rücktaste, Ziffer) ist damit unzuverlässig. Eine eingefügte TAN verteilt die
  Komponente selbst auf alle sechs Felder.
- `WebUtils.trageNeueTanEin` löst deshalb im ersten Feld ein `paste`-Ereignis mit der TAN aus und wartet bis zu 10 Sekunden,
  bis alle Felder sie enthalten; sonst Abbruch mit Meldung. Zeigt die Seite die alten Felder, läuft der bisherige Weg.
  `WebUtils.TAN_ABSENDEN_PATH` sucht zuerst `otp-input-submit`, dann den alten Pfad.
- Geprüft am 21.12.2026 mit einem React-Nachbau der Felder (Chrome 159, DevTools-Protokoll): Die TAN steht danach in allen
  sechs Feldern, auch beim zweiten Versuch nach falscher TAN; der Knopf-Pfad trifft „Absenden“.
- Übertragbar auf anderen Quelltext: in `WebAuth.loginWithSelenium` vor dem feldweisen Tippen `trageNeueTanEin` aufrufen und
  `submitTanPath` für mobileTAN durch `TAN_ABSENDEN_PATH` ersetzen.
- Mit 1.0.18 von einem Nutzer bestätigt (Dezember 2026): Anmeldung samt SMS-TAN.

**Neue Kontoseiten von Openbank (1.0.19)**, [#21](https://github.com/ajoe/hibiscus.mashup/issues/21), von einem Nutzer bestätigt, mit
`// Fork 1.0.19` markiert, neue Klasse `santanderconsumerbank/NeueKontoseite`:

- `meine.santander.de` leitet auf `meine.openbank.de` um. Die Übersicht zeigt nur die letzten vier Ziffern der IBAN, die ganze steht im
  Link zum Konto (`…/<IBAN>/account_movements`, Tagesgeld `…/money_market/<IBAN>/movements`). Erst der Klick auf den Link wählt das
  Konto aus, die Adresse der Umsatzseite allein genügt nicht. Zur Sicherheit wird danach die IBAN im Kopf der Umsatzseite verglichen.
- Der Betrag im Kopf der Umsatzseite ist laut dem Skript der Bank `balances.available`, also der verfügbare Betrag. Der Saldo kommt aus
  der Kontokarte der Übersicht.
- Filter: Felder `startDate-input`/`endDate-input` (`react-datepicker`), frühestens heute vor 2 Jahren; ein früheres Datum verwirft die
  Seite ohne Meldung. Ob der Filter gilt, zeigt `#filter-date-range`. Der Export bildet die Daten mit `toISOString()`: In Deutschland wird
  aus dem Startdatum der Vortag (harmlos), aus dem Enddatum „heute“ gestern. Deshalb bleibt das Enddatum leer.
- Der Klick auf „Export“ holt die Daten erst und löst den Download selbst aus; ohne Umsätze gibt es keine Datei. Schlägt die Anforderung
  fehl, passiert auf der Seite nichts; `exportiere` klickt deshalb nach 30 Sekunden ein zweites Mal.
- Das Fenster zur Nutzungsvereinbarung wird nur über das Kreuz (`SBDialogTemplate__crossButton`) geschlossen, nie zugestimmt. Alle
  Klicks gehen per Skript an das Element selbst, damit sie kein darübergelegtes Fenster treffen.
- Die Klassennamen beginnen je Kontoart anders (`CurrentList__…`, `MoneyMarketList__…`), die Pfade suchen den gemeinsamen Teil.
- Geprüft am 24.12.2026: Pfade an den gespeicherten Seiten eines Nutzers; Ablauf mit Chrome 159 an einem Nachbau (Giro, Tagesgeld,
  vorbelegtes Datum, keine Umsätze, ausbleibende Datei, unbekannte IBAN).
- Mit 1.0.19-test1 am 25.12.2026 von einem Nutzer bestätigt: Giro- und Tagesgeldkonten, Salden und Beträge stimmen. Die CSV-Datei
  hat weiter die Spalten `Buchungsdatum;Wertstellung;Betrag(EUR);Saldo(EUR);Verwendungszweck`.
- Übertragbar auf anderen Quelltext: in `WebPull.getTransData` im Zweig ohne Kreditkarte die IBAN-Prüfung durch `oeffneKonto`, das
  Setzen des Zeitraums durch `setzeStartdatum` und den Export durch `exportiere` ersetzen, die Kontodetails überspringen.

**Neue Kreditkartenseite von Openbank (1.0.19)**, [#21](https://github.com/ajoe/hibiscus.mashup/issues/21), ungetestet mangels Konto, mit
`// Fork 1.0.19` markiert, neue Klasse `santanderconsumerbank/NeueKartenseite`:

- Die volle Kartennummer steht nirgends mehr. Der Link in der Übersicht (`…/cards/card/<erste sechs>-<letzte vier>-<UUID>/movements`)
  enthält den Anfang, die Kachel (`data-testid="holder"`) das Ende. Beides zusammen wählt die Karte aus, danach wird der Kopf der
  Kartenseite (`4111 11** **** 1111`) verglichen.
- Die Kartenseite hat weder Filter noch Export. Ihre Umsätze lädt sie von `/my_cards/<ID>/transactions`; der `NetworkCapture` filtert nur
  noch nach diesem Pfad, nicht mehr nach `api.santander.de`. `pending` zeigt die Bank als „Gebuchte Umsätze“ an, `authorized` als
  „Autorisierung“ (wird nicht übernommen).
- „Weitere Elemente laden“ schickt die Marke `reposCard` der letzten Antwort als Kopfzeile `Repos-Card` mit. Kommt dieselbe Marke zurück,
  verwirft die Seite die Antwort; `gebuchteUmsaetze` macht das genauso. Wie weit die Bank so zurückgeht, ist nicht bekannt.
- Die PDF-Abrechnungen liest der Abruf nur noch, wenn die Kartenseite nicht bis zum Startdatum reicht. Postbox:
  `#/communications/postbox/card_docs`, alle Einträge auf einer Seite, je Eintrag maskierte Kartennummer und ganzes Datum.
- Die Klicks per Skript zählen für Chrome nicht als Bedienung durch den Nutzer, ab dem zweiten Download fragt es deshalb nach. Dafür setzt
  `BrowserFactory` jetzt `profile.default_content_setting_values.automatic_downloads`.
- Geprüft am 26.12.2026: Pfade an den gespeicherten Seiten eines Nutzers (Kartenseite, Übersicht); Ablauf mit Chrome an einem Nachbau samt
  Mitschnitt (Nachladen, wiederholte Marke, keine Umsätze, Serverfehler, zwei Abrechnungen, unbekannte Karte). Die Postbox ist nur nach dem
  öffentlich ausgelieferten Skript der Bank nachgebaut, eine gespeicherte Seite gab es nicht.
- Rückmeldung zu 1.0.19-test3 (26.12.2026, zwei Nutzer): Karte, Kartenseite, Postbox und Download funktionieren, die erste PDF ist nicht
  lesbar. Seitdem bricht das den Abruf nicht mehr ab: `WebPull` übernimmt die übrigen Umsätze, warnt im Protokoll und schreibt den Aufbau
  der PDF anonym ins Log (`Kartenabrechnung.aufbau`, Ziffern als `#`, Wörter außer Überschriften als `X`).
- **PDF-Abrechnungen (1.0.20)**, gebaut nach so einem Aufbau (27.12.2026):
  - `Kartenabrechnung.lies`: Umsätze stehen zwischen „SALDOVORTRAG“ und „NEUER SALDO IN EURO“ als `TTMM Text TTMM Betrag [H]`. Das erste
    Datum gilt wie im Original als Valuta, das zweite als Buchungsdatum. Zeilen mit anderem Aufbau (Zwischensumme, Übertrag, Seitenkopf)
    werden übergangen; ob dabei etwas fehlt, zeigt die Summenprobe gegen den neuen Saldo. Zeilen in Fremdwährung kamen im Beispiel nicht
    vor. Passt das Muster `GBP 10,00 0,87654` nicht, bleiben Betrag und Kurs im Verwendungszweck.
  - Die Kartenseite zeigte bei dem Nutzer am 27.12. nur Umsätze ab 22.12., die letzten Abrechnungen waren vom 23.12. und 24.11. Das Original
    ließ die vom 23.12. aus, die Umsätze vom 24.11. bis 21.12. hätten gefehlt. Jetzt liest der Abruf jede Abrechnung ab dem Startdatum.
  - Dadurch steht fast jeder Umsatz einmal auf der Kartenseite und später in einer Abrechnung, mit womöglich anderem Text. Der Abgleich in
    `DataWorker` (`needTransDateAndOrValutaFusion`) verlangt gleichen Text, deshalb vergleicht `Kartenabrechnung` vorher nach Betrag und Datum.
  - Reihenfolge (1.0.24): Ein Nutzer hat am 28.12.2026 bestätigt, dass Umsätze ankommen, sie standen innerhalb eines Tages aber falsch herum. Die Abrechnung läuft von
    alt nach neu, die Kartenseite und `DataWorker` von neu nach alt. `Kartenabrechnung.alsZeilen` dreht deshalb jede Abrechnung um.
  - Gespeicherte Umsätze (1.0.24): Bei einem Komplettabruf mit 1.0.24-test7 kamen die Umsätze der Kartenseite doppelt (29.12.2026). Nur die aus der PDF wurden nach
    Betrag und Datum verglichen, und `DataWorker` überspringt beim Komplettabruf seinen zweiten Abgleich (`!isFullSync`). Außerdem fielen schon gespeicherte
    PDF-Umsätze ganz weg, dadurch waren die Zwischensalden älterer Umsätze falsch. Jetzt bekommen gespeicherte Umsätze beider Quellen ein Kennzeichen
    (`istGespeichert`, `alsZeilen`), `WebPull` setzt dafür Spalte 19 auf `true`. `DataWorker` speichert solche Zeilen nicht, rechnet sie aber in die
    Zwischensalden ein. Andere Institute setzen die Spalte immer auf `false`, für sie ändert sich nichts. Warum der strenge Vergleich von Hibiscus die Umsätze
    des Nutzers nicht erkannte, ist nicht geklärt. Geprüft mit `DataWorker` und einer Ersatz-Datenbank im Speicher (Komplettabruf, normaler Abruf).
  - Zeitraum (1.0.24), am 29.12.2026 mit 1.0.24-test7 von einem Nutzer bestätigt: Der Komplettabruf einer Karte reicht 730 statt 360 Tage zurück (`InstitutOptions.maxAbrufzeit`, genutzt im `Collector`), denn
    die Postbox enthält laut einem Nutzer die Abrechnungen von 24 Monaten. Sind ältere anders aufgebaut, endet das Lesen dort mit einer Warnung.
  - Geprüft am 27.12.2026 mit Chrome 159 am Nachbau über `WebPull.getTransData` mit erfundenen PDFs: Überschneidung mit der Kartenseite,
    schon gespeicherter Umsatz, Abrechnung vor dem Startdatum, unlesbare Abrechnung.
- Geprüft am 26.12.2026 mit Chrome 159 am Nachbau über `WebPull.getTransData`: erste Abrechnung unlesbar, erste lesbar und zweite nicht,
  zwei Karten nacheinander, keine Abrechnung, CSV-Datei erst nach dem zweiten Klick und gar nicht.
- Übertragbar auf anderen Quelltext: im Kreditkarten-Zweig von `WebPull.getTransData` `oeffneKarte`, `ladeUmsaetzeBis`,
  `gebuchteUmsaetze`, `abrechnungen` und `ladeAbrechnung` einsetzen, die PDF-Auswertung durch `Kartenabrechnung.lies`,
  `ohneKartenseite` und `alsZeilen` ersetzen, Kartenumsätze mit `istGespeichert` prüfen und in `DataWorker` Spalte 19 an beiden Stellen mit `contains` beachten.

#### Volkswagen Bank

**Zwischenseite „Kreditkarte aktivieren“ (1.0.8)**, ungetestet mangels Konto, mit `// Fork 1.0.8` markiert:

- **Volkswagen Bank**, [#5](https://github.com/ajoe/hibiscus.mashup/issues/5): Die Zwischenseite
  „Kreditkarte aktivieren“ nach dem Login wird mit „Später“ übersprungen (nie „Aktivieren“), danach wird die
  Kontoübersicht erneut aufgerufen (`volkswagenfinancialservices/WebUtils`, `WebPull`).

**Abrufzeitraum (1.0.17)**, [#27](https://github.com/ajoe/hibiscus.mashup/issues/27), mit 1.0.17-test3 von einem Nutzer bestätigt (siehe Testvermerke), mit
`// Fork 1.0.17` markiert:

- Das Feld `#range` ist ein React-Eingabefeld mit Maske (`00.00.0000 bis 00.00.0000`, `react-imask`). Nach jeder Änderung
  zerlegt die Seite den Inhalt an „bis“ und schreibt das Ergebnis zurück; ohne „bis“ ist es leer. Einzeln getippte Zeichen
  (`sendKeys`) verschwinden deshalb sofort, und beim Verlassen meldet die Seite „Pflichtfelder müssen ausgefüllt werden“. Der
  Abruf lief trotzdem weiter, mit dem Vorgabezeitraum der Bank (meist ab Beginn des Vormonats).
- Jetzt setzt `WebUtils.setzeZeitraum` den ganzen Wert auf einmal (`ZEITRAUM_SKRIPT`: nativer Setter, ein `input`-Ereignis,
  dann `focusout`, das die Suche startet) und prüft Feldinhalt und `#range-error`. Nicht übernommen heißt Abbruch mit Meldung.
- Die Bank erlaubt 15 Monate, bei Kreditkarten 12; der Komplettabruf fragt 450 Tage an. Bei „Umsätze vor dem TT.MM.JJJJ stehen
  nicht zur Verfügung“ wird mit diesem Datum einmal neu eingetragen, und es gilt auch für den weiteren Abruf.
- `WebPull` wartet nach dem Schließen des Filters bis zu 120 Sekunden auf den Filter-Knopf. Nur er unterscheidet „lädt noch“
  von „keine Umsätze“: Der Download-Knopf ist in beiden Fällen gesperrt.
- Geprüft am 20.12.2026 mit dem öffentlich ausgelieferten Datumsfeld der Bank in einer lokalen Testseite (Chrome 159,
  DevTools-Protokoll, ohne Anmeldung; das Formular darum herum ist nachgebaut): Tippen ergibt genau den gemeldeten Fehler, das
  Skript löst genau eine Suche mit dem richtigen Zeitraum aus, auch wenn das Fenster nicht im Vordergrund ist.
- Mit echtem Konto bestätigt am 20.12.2026 (1.0.17-test3): Komplettabruf über rund 15 Monate ohne Abbruch und ohne
  angepasstes Datum; da `setzeZeitraum` bei nicht übernommenem Wert abbricht, stand der Zeitraum im Feld.
- Übertragbar auf anderen Quelltext: Doppelklick, Strg+A und `sendKeys` auf `#range` durch `setzeZeitraum` ersetzen, vor der
  Prüfung des Download-Knopfs auf den Filter-Knopf warten.

#### Bank of Scotland: neues Banking

**Anmeldung (1.0.20)**, [#38](https://github.com/ajoe/hibiscus.mashup/issues/38), am 27.12.2026 mit 1.0.20-test1 von einem Nutzer bestätigt, mit `// Fork 1.0.20` markiert, neue Klasse
`bankofscotland/NeueAnmeldung`:

- `https://banking.bankofscotland.de/` leitet zu Keycloak (`/auth/realms/ebanking`) mit Seiten aus keycloakify (React). Jeder Schritt lädt
  eine neue Seite; die Adresszeile zeigt dabei immer `/`. Den Stand liefert `window.kcContext`: `pageId` (`login-username.ftl`,
  `login.ftl`, `sms-passcode.ftl`), `currentFlow`, `message` und `messagesPerField`. Nach der Anmeldung gibt es das Objekt nicht mehr.
- Felder: `#kc-form-login` mit `username`, danach `password`; `#kc-sms-code-login-form` mit `code` (sechs Ziffern, 5 Minuten gültig, danach ist
  das Feld gesperrt). Der Benutzername hat zehn Ziffern mit führenden Nullen. Die mTAN kommt laut Bank bei jeder Anmeldung.
- Sonderseiten: `level-1-error.ftl` und `level-2-error.ftl` (gesperrt), `error-futurae.ftl` (keine Mobilnummer), `login-update-password.ftl`,
  `retrieve-core.ftl` (neuer Benutzername, steht nicht in der Meldung des Plugins). „credential setup required“ am Benutzernamen heißt: neues
  Banking noch nicht aktiviert; die Seite fordert dann nach 3 Sekunden selbst einen Aktivierungscode an, deshalb bricht das Plugin sofort ab.
- Geprüft am 27.12.2026 mit Chrome 159: Felder auf der echten Seite gefunden (ohne Eingabe); alle Schritte und Sonderseiten mit dem
  öffentlich ausgelieferten Skript der Bank an einem lokalen Nachbau mit erfundenen Daten.

**Umsätze, Kontostand und Abmeldung (1.0.20)**, neue Klasse `bankofscotland/Umsatzseite`, gebaut nach dem Rundgang eines Nutzers und am
27.12.2026 mit 1.0.20-test2 von ihm bestätigt (Kontostand, Umsätze samt Zinsen und Steuern, nichts doppelt, Abmeldung):

- Das Banking ist eine React-Anwendung unter `/portal/`; das Tagesgeld heißt dort `iasa`. Klassennamen wie `sc-…` und `react-…`-Kennungen
  wechseln, verlässlich sind `href`, `data-testid`, `aria-label` und die sprechenden Klassen.
- Umsätze: Menü `/portal/iasa/turnover`, dort Kontostand (`ic-element__label`/`ic-element__value`), Tabelle (`data-testid=table-item`),
  Gesamtzahl (`pagination__count`, „1 - 50 von 253“) und zwei Knöpfe zum Herunterladen, „PDF“ und Excel. Ohne gewählten Zeitraum enthält die
  Datei nach dem Rundgang alle Umsätze; weniger als die Gesamtzahl meldet das Protokoll.
- Excel (`Umsätze_….xlsx`): Buchungstag, Wertstellung, Umsatzart, Verwendungszweck, Betrag. Betrag als Zahl in Euro mit
  Vorzeichen. Bei Zinsen und Steuern ist der Verwendungszweck leer.
- Bewusst nicht genutzt: die Schnittstelle `/bos-ebanking-service/iasa/turnovers` (Felder `amount`, `dateBooking`, `dateValue`, `description`,
  `type`). `amount` und `balance` sind ganze Zahlen, vermutlich Cent; Einheit und Vorzeichen gehen aus dem Rundgang nicht hervor.
- „Gesamtsaldo“ im Kopf ist womöglich die Summe mit Festgeld und wird deshalb nie allein verwendet, außer er ist null. Festgeldkonten sind
  nicht umgesetzt.
- Kontostand „-“ (1.0.22, [#38](https://github.com/ajoe/hibiscus.mashup/issues/38)): Bei einem Nutzer stand dort auch nach zwei Minuten nur „-“, vermutlich bei leerem Konto
  (nicht bestätigt; das Skript des Portals ist nur angemeldet abrufbar). `Umsatzseite.leiteHer` rechnet dann mit Gesamtsaldo und Summe der
  Umsätze: null, wenn einer der Werte null ist, sonst nur bei Gleichheit, sonst Abbruch.
- Die Datumsspalten der Excel-Datei sind Datumszellen. `Cell.toString()` liefert sie erst ab POI 6 im Format der Zelle, davor als
  „05-Dez.-2026“. Mit dem alten Add-on `hibiscus.scripting.poi` gewann dessen Fassung im gemeinsamen Klassenlader; `ExcelTextUtils.text`
  formatierte Datumszellen deshalb selbst (1.0.22). Seit 1.0.25 gibt `ExcelDatum` sie aus, ohne POI.
- Doppelte Umsätze nach der Umstellung ([#38](https://github.com/ajoe/hibiscus.mashup/issues/38)): Hibiscus erkennt Umsätze an einer Prüfsumme über Datum, Valuta, Art, Betrag und
  Verwendungszweck. Die alte Excel-Datei nannte im Verwendungszweck zusätzlich die IBAN des Referenzkontos und bei Einzahlungen Name und Kundenreferenz, die neue nur noch den
  eingegebenen Text (Auskunft eines Nutzers, 28.12.2026). Das liegt an der Bank, `Umsatzseite` lässt nichts weg. Es passiert nur einmal bei der Umstellung.
- Abmelden: Knopf mit `aria-label` „Abmelden. …“, danach zeigt die Bank `www.bankofscotland.de/banking/logout-tagesgeld`.
- Geprüft am 27.12.2026 mit Chrome 159 an einem Nachbau nach dem Rundgang (Anmeldung, Download, Abmeldung) mit erfundener Excel-Datei, gelesen
  mit POI und dem eigenen `.xlsx`-Leser. `WebUtils` und die alten Sicherheitsfragen in `WebAuth` werden nicht mehr gebraucht.

#### TF Bank

Umgebaut in 1.0.24 nach dem Rundgang eines Nutzers mit Kreditkarte ([#52](https://github.com/ajoe/hibiscus.mashup/issues/52)) und dem öffentlichen Skript der Seite, mit
`// Fork 1.0.24` markiert. Kreditkarte am 29.12.2026 von einem Nutzer mit Testversion bestätigt: Kontostand mit Vorzeichen, alle gebuchten Umsätze, beim
zweiten Abruf nichts doppelt. **Tagesgeld mit echtem Konto noch ungetestet.**

- **Umsätze:** `WebPull` liest die Antworten mit, die die Startseite nach der Anmeldung selbst lädt: `/api/creditcard/creditcard` und
  `/api/creditcard/transactions`, beim Tagesgeld `/api/deposit/agreement` und `/api/deposit/transactions`. Die Bank liefert alle Umsätze auf
  einmal, die Umsatzseite zeigt nur drei Monate mit je zehn Zeilen. Das Menü braucht der Abruf nicht mehr.
- **Karte oder Tagesgeld:** Eine Kundennummer gehört zu genau einem Vertrag; die Karte erkennt `Kontodaten` am Feld `creditLimit`.
- **Karte:** Betrag ist `invoiceAmount` (mit Vorzeichen), Datum `bookingDate`, Valuta `transactionDate`. `isBlockedAuthorization` heißt vorgemerkt,
  wird gezählt und nicht übernommen. Der Name aus `consumerClarity` bleibt weg, er kann sich nachträglich ändern.
- **Saldo der Karte:** Die Seite zeigt ihn ohne Vorzeichen. `Umsatztabelle.kartensaldo` leitet es aus verfügbarem Betrag, Rahmen und
  reserviertem Betrag ab.
- **Tagesgeld:** Datum, Art und Zweck wie bisher von der Seite, damit gespeicherte Umsätze nicht doppelt kommen.
- **Cookies:** Die Knöpfe sind keine Links mehr; `WebUtils.COOKIE_ACCEPT_PATH` trifft jetzt „Alles ablehnen“.
- **Neuanlage:** Kreditkarte als zweite Kontoart. Dafür musste `AccountAssistantWizard` den zweiten Knopf mit Kontoart 3 statt 1 anlegen, sonst trug er
  den Namen der ersten; vorher nutzte kein Institut `ACCOUNTTYPE2`. Die feste Kontonummer und die feste IBAN entfallen.
- Geprüft am 29.12.2026 mit Chrome 159: Cookie-Knopf und Anmeldefelder auf der öffentlichen Anmeldeseite, Abruf an einem Nachbau mit erfundenen Daten.

#### Bank Norwegian

Neu in 1.0.24 nach zwei Rundgängen eines Nutzers ([#51](https://github.com/ajoe/hibiscus.mashup/issues/51)). Der Nutzer hat den Abruf
mit 1.0.24-test6 bestätigt (Kontostand, Vorzeichen, Umsätze bis Januar 2025, nichts doppelt); es fehlten nur die drei neuesten Umsätze.
Mit 1.0.24-test10 erscheinen auch diese (bestätigt am 30.12.2026). Offen ist nur eine Meldung dazu, dass aus einem vorgemerkten Umsatz später
ein gebuchter ohne Dublette wird. Pakete
`finance/websync/institute/banknorwegian` und `crossover/websync/institute/banknorwegian`, eingetragen in `MashupChecker`.

- **Anmeldung** (`WebAuth`): Mobilnummer und Geburtsdatum, dann Freigabe in der App (bis zu 4 Minuten). Den Weg per SMS nutzt der Abruf nicht,
  weil die Bank danach keine Umsätze zeigt. Mobilnummern mit +49, 0049 oder führender Null werden umgeformt.
- **Kontostand und Umsätze** (`Portal`, `WebPull`): `/api/mypage/creditcard/`, `/api/v…/savingsaccount/` und
  `/api/v…/transaction/GetTransactionsFromTo`. Die Adressen enthalten Versionsnummern, deshalb liest der Abruf die Anfragen der Seite mit
  (neu: `NetworkCapture.requests`) und stellt sie im Browser mit denselben Kopfzeilen noch einmal, bei den Umsätzen mit eigenem Zeitraum.
- **Vorgemerkte Umsätze:** Die Seite fragt die Umsätze zweimal ab. Die zweite Liste enthält die neuesten, ohne `accountTransactionId` und mit anderem
  Text; im Kontostand sind sie schon enthalten, und die Seite zeigt sie wie gebuchte. Der Abruf stellt deshalb beide Anfragen unverändert noch einmal
  und zusätzlich die erste mit eigenem Zeitraum (`getLastDays` und `coreDown` auf `false`, Bedeutung nur aus dem Namen erschlossen). Umsätze ohne
  `accountTransactionId` speichert die neue Klasse `crossover/interact/VorgemerkteUmsaetze` wie der HBCI-Abruf von Hibiscus: mit
  `Umsatz.FLAG_NOTBOOKED` und Saldo 0, vor jedem Abruf gelöscht und danach neu angelegt. So gibt es keine Dubletten, wenn sich Text oder Datum bei der
  Buchung ändern; Kategorien und Notizen an vorgemerkten Umsätzen gehen dabei verloren. `DataWorker` bekommt den Kontostand ohne die vorgemerkten,
  damit die Zwischensalden stimmen, danach kommen sie wieder dazu. Schaltet man in Hibiscus den Abruf vorgemerkter Umsätze ab
  (`umsatz.fetchnotbooked`), werden sie nur gezählt. Das Protokoll nennt die Werte der Abfragen, die Zahl der vorgemerkten und den ältesten Umsatz.
- **Zuordnung:** Die Kontoart in Hibiscus entscheidet zwischen Karte und Sparkonto; das Sparkonto muss zur IBAN oder Kontonummer passen.
- **Bankleitzahl** `00000578` ist frei gewählt, in Norwegen gibt es keine. BIC laut Bank `NORWNOK1XXX`.
- Geprüft am 29.12.2026 mit Chrome 159 an einem Nachbau mit dem echten Anmeldeformular der Bank und erfundenen Daten, die vorgemerkten Umsätze
  zusätzlich über mehrere Abrufe mit dem echten `DataWorker` und einer Ersatz-Datenbank.

- **Freigabe:** Seit 1.0.24 zeigt `WebAuth.warteAufFreigabe` das Fenster `AppFreigabeHinweis`. Ein Abbruch lässt das gespeicherte Passwort stehen.

#### Trade Republic

Neu in 1.0.24, Konto und Depot am 31.12.2026 von einem Nutzer [im Forum](https://homebanking-hilfe.de/forum/topic.php?t=28648) bestätigt. Pakete `finance/websync/institute/traderepublic` und
`crossover/websync/institute/traderepublic`, eingetragen in `MashupChecker`. Ablauf und Formate stammen aus der öffentlichen Webseite der Bank
(`app.traderepublic.com`) und aus dem Lesen anderer offener Projekte, u. a. hibiscus.syncNorthTommy (GPL). Code wurde nicht übernommen.

- **Anmeldung** (`WebAuth`): normale Seite im **sichtbaren** Browser. Einem unsichtbaren Browser liefert die Bank statt der Skripte HTML, die Seite
  bleibt leer. Das wird nicht umgangen. `STAND` liest im Browser, welchen Schritt die Seite zeigt (Formular, App, Authenticator, SMS, Meldung). Die
  Nummer wird ohne +49 getippt, das Pluszeichen verwirft die Seite. Lehnt die Bank die PIN ab, wird sie vergessen (Sperre nach Fehlversuchen).
  Seit 1.0.27 erledigt `alleSchritte` mehrere Bestätigungen nacheinander, jede höchstens einmal: Nach dem Authenticator-Code zeigt
  die Seite immer noch die Freigabe in der App (Skript der Anmeldeseite, gelesen am 31.12.2026). Seit 1.0.27 bleibt die PIN bei Sperrzeit, allgemeinem
  Fehler und Abschlussmeldungen gespeichert (`nachPin`), und ein falscher Code lässt sich neu eingeben, höchstens dreimal (`mitWiederholung`). Beides
  erkennt der Abruf an den deutschen und englischen Texten der Seite; in anderen Sprachen gilt das vorherige Verhalten.
- **Kontonummer** (`Depotdaten.konto`, seit 1.0.27): Konto- oder Depotnummer muss zu einem Eintrag aus `accountPairs` passen, auch der Kontostand
  aus `cash` muss zu diesem Eintrag gehören. Sonst bricht der Abruf ab. Vorher galt bei nur einem Konto dessen Stand für jede Nummer, ein
  Gemeinschaftskonto hätte so die Daten des Einzelkontos bekommen (hibiscus.syncNorthTommy, Issue 22).
- **Gemeinschaftskonto** (`Kontowahl`, seit 1.0.27, nur mit erfundenen Daten geprüft): laut Skript der Seite (31.12.2026) ein eigenes Konto derselben
  Anmeldung. `/api/v1/account-manager/accounts/switchable` listet die Konten (`accountId`, `accountType` `ADULT`/`JOINT`, `status`),
  `POST /api/v2/auth/web/session` mit `subjectId` stellt die Sitzung um. Gewechselt wird nur, wenn die Nummer nicht zum offenen Konto passt. Danach muss
  `authAccountId` aus `accountPairs` das gewünschte Konto nennen. Je Konto ein Export (`WebPull.umsaetze`). Offen: ob der Wechsel ohne Freigabe geht und
  was im Export als `account_type` steht; etwas anderes als `DEFAULT` bricht ab und nennt den Wert. Geschäfts- und Kinderkonten bleiben außen vor.
- **Umsätze** (`WebPull.export`, `Exportzeile`, `Umsatzdaten`): CSV-Export `/api/v1/portfolio-analytics/transactions/export/` mit `request`,
  `status` und `download`, aus der Seite heraus per `fetch` abgerufen. Spalten werden über ihren Namen gelesen. Wirkung auf das Konto ist
  `amount + fee + tax`; Zeilen ohne Wirkung entfallen, unbekannte Arten werden gebucht. `transaction_id` ist die Transaktions-ID in Hibiscus.
- **Kontostand und Bestand** (`Depotdaten`, `Seite.frage`): WebSocket `wss://api.traderepublic.com`, Themen `accountPairs`, `cash`,
  `compactPortfolioByTypeV2`, `homeInstrumentExchange` und `ticker`. Anleihen stehen in Prozent und werden durch 100 geteilt, ohne
  Inflationsfaktor. Ohne Kurs zählt `averageBuyIn`. Fehlt der Bestand, bricht der Abruf ab, denn der Depot-Viewer ersetzt den alten vollständig.
- **Depot-Viewer** (`DepotMelder`): Queues `depotviewer.transaction` und `depotviewer.portfolio`. Der Kurswert (`kosten`) ist beim Kauf negativ,
  Gebühren und Steuern sind als Abzug positiv. Die Umsätze des Depot-Kontos legt der Depot-Viewer selbst an.
- **Kontoart bei der IBAN-Prüfung (1.0.27):** Konto und Depot haben dieselbe BLZ, `AccountAssistantWizard.checkIBAN` nahm deshalb immer `ACCOUNTTYPE1`.
  Jetzt fragt `KontoartDialog` bei allen Instituten mit zwei Kontoarten. Für die zweite werden IBAN, Kontonummer und BLZ nicht vorbelegt, sonst lehnt
  `AccountCreator` die Depotnummer ab („Kontonummer und IBAN passen nicht zusammen“). Auswahl am 31.12.2026 vom Maintainer in Jameica bestätigt.
- **Eine Anmeldung für alle Konten:** `crossover/websync/GemeinsameAnmeldung` rund um `AbrufRunde`.
- Geprüft am 30.12.2026 mit Chrome 159 auf der echten Seite, ohne Anmeldung: Eingabe bis zum PIN-Feld, beide Schnittstellen antworten mit 401, Kurse
  einer Aktie und eines Kryptowerts im erwarteten Format. Im Einzelnen offen, weil der Nutzer keine Einzelheiten nennt: Anmeldung per Code, Abmeldung.

#### Amazon VISA (Zinia)

Neu in 1.0.24, **mit echtem Konto noch ungetestet**. Pakete `finance/websync/institute/amazonzinia` und
`crossover/websync/institute/amazonzinia`. Der Ablauf der Schnittstelle wurde in hibiscus.syncNorthTommy (GPL) nachgelesen, Code nicht übernommen.

- **Ohne Browser:** `Verbindung` stellt die Anfragen mit `java.net.http` an `api.prod.cb.amazon.zinia.de`, für Tests austauschbar.
- **Anmeldung** (`JsonAuth`): Die Bank fragt nach Stellen der PIN. Dass sie bei der Anmeldung einen SMS-Code verlangen kann, ist angenommen und nicht
  beobachtet. Die Gerätekennung ist aus der E-Mail-Adresse abgeleitet, damit sie gleich bleibt.
- **Umsätze** (`JsonPull`): seitenweise bis zum Startdatum. Meldet die Bank `hasPendingRecords`, gibt es ältere nur mit SMS-Code; danach beginnt die
  Liste von vorn. Buchungsdatum ist `dateTime`, Valuta `settlementDate`, Transaktions-ID `id` (wie in hibiscus.syncNorthTommy).
- **Kontostand:** `currentBalance` ist die Schuld. Vorgemerkte (`AUTHORIZED`) sind nach dem Feld `currentAmountAuthorized` offenbar nicht enthalten und
  ändern ihn deshalb nicht; das ist mit einem echten Konto zu prüfen.

#### Bausparkasse Schwäbisch Hall

Neu in 1.0.24 nach einem Rundgang mit eigenem Konto. Pakete `finance/websync/institute/schwaebischhall` und
`crossover/websync/institute/schwaebischhall`, eingetragen in `MashupChecker`. Einen FinTS-Zugang bietet die Bausparkasse nicht an.

- **Anmeldung** (`WebAuth`): `/bin/bshweb/authentication` leitet auf `login.schwaebisch-hall.de` (Azure AD B2C) um, Felder `signInName`, `password`,
  Knopf `next`. `loginWithSelenium` läuft im unsichtbaren Browser. Angemeldet ist, wer auf `www.schwaebisch-hall.de` eine gültige Antwort von
  `/bin/bshweb/accountcontracts` bekommt. Den VR-Login nutzt der Abruf nicht.
- **Schutz vor der Sperre:** Laut Nutzungsbedingungen sperren drei falsche Eingaben den Zugang vorübergehend. Der Abruf gibt das Passwort deshalb nur einmal ein,
  einen Code höchstens zweimal. Ist die Anmeldekennung die Vertragsnummer oder ein Wort ohne Ziffern, versucht er es gar nicht erst im Hintergrund.
- **Code:** Die Nutzungsbedingungen nennen App, SMS und E-Mail. Bei den Abrufen im Hintergrund kam keine Abfrage, **die Seite dafür ist nicht bekannt**. Der Abruf füllt nur ein
  einzelnes Feld aus, das nach einem Code benannt ist. Sonst meldet das Protokoll „Unbekannte Seite bei der Anmeldung“ mit den Kennungen der
  sichtbaren Felder (ohne Inhalte), und `Collector.hole` öffnet den sichtbaren Browser für die Anmeldung durch den Nutzer.
- **Daten** (`WebPull`, `Vertragsdaten`): Die Seite des Vertrags lädt `….account_details.json?vtn=…`. Der Abruf übernimmt den Pfad aus der Seite und stellt die
  Anfrage im Browser noch einmal. Umsätze stehen nach Jahr und Monat (Monatsname) mit Tag, Betrag und Text, dazu ein Saldo je Jahr.
- **Prüfung:** Der Saldo eines Jahres muss dem des Vorjahres plus den Umsätzen entsprechen und der neueste dem Kontostand, sonst warnt der Abruf.
- **Wiedererkennen:** Die Bausparkasse liefert keine Kennung der Umsätze. `Vertragsdaten` bildet sie aus Tag, Betrag und laufender Nummer, damit zwei gleiche
  Zahlungen eines Tages erhalten bleiben.
- **Kontoassistent:** Die Bausparnummer steht nicht in einer IBAN mit der BLZ 62220000. Das Feld IBAN entfällt deshalb (`ASK_IBAN`), die Kontonummer heißt dort
  „Vertragsnummer“ (`ACCOUNTNR_LABEL`). Beide Angaben sind freiwillig, `AccountCreator.freiwilligeAngabe` liest sie.
- **Anmelde-Knopf:** `WebAuth.imHintergrund` klickt „Anmelden“ erst, wenn `#next` klickbar ist (`WebDriverWait` mit `elementToBeClickable`). Azure gibt den Knopf teils verzögert frei.
- **Vertragswahl über das Unterkonto:** Die Kernnummer (Kontonummer) passt auf mehrere Verträge (z. B. `12345678 T 03`, `T 04`, `T 05`). Das Unterkonto
  `T04%Bausparvertrag Sparphase` wählt den Vertrag: Code vor dem `%` gegen `contractletter` + `contractnumber`, Typ dahinter als Anfang von `type` (ohne Groß-/Kleinschreibung), weil das Unterkonto-Feld kurz ist (z. B. `T03%Bausparvertrag Darlehensph` für „Bausparvertrag Darlehensphase“). Die VTN (`vtn`) ist eine
  interne Kennung der Bank und wird nicht eingetragen. `Vertragsdaten.vertrag` und `WebPull.getTransData` nehmen das Unterkonto als Parameter.
- **Umsätze ohne Betrag:** `Vertragsdaten.auszug` überspringt sie nur, wenn das Feld `amount` vorhanden und `null` ist (Test `umsatzOhneBetragWirdAusgelassen`). Die Anzahl liefert `Auszug.ohneBetrag`, `WebPull` zeigt sie als Warnung im Abruf. Fehlt das Feld, bricht der Abruf ab (Test `umsatzOhneBetragsfeldBrichtAb`).
- **Leerer Jahressaldo:** Ein Jahr ohne Umsätze und ohne Saldo übernimmt den Saldo des Vorjahres (`Vertragsdaten.auszug`, Test `leererSaldoNimmtDenDesVorjahres`). Nur das älteste leere Jahr ohne Vorjahr gilt als 0.
- **Fehler je Konto:** `Collector` fängt Fehler je Konto in `imBrowser` und beim Import ab und trägt sie in `AbrufRunde.fehlgeschlagen` ein. `run` wirft sie nur für das betroffene Konto; die übrigen Konten werden importiert.
- **Migration von Mahoe:** `Migration.migrateSchwaebischHallAccounts` fragt beim Start, ob Konten der BLZ 62220000 mit Backend `de.frankmuenster.mahoe.MahoeSynchronizeBackend` umgestellt werden sollen. Nur nach Bestätigung wechselt `WebSynchronizeBackend`; Konto, Vertragsnummer und Umsätze bleiben erhalten. Das Protokoll nennt den Kontonamen nicht. Bei „Nein“ fragt es beim nächsten Start erneut.
  Die Änderung ist mit `// Fork 1.0.24` markiert.
- **Warnungen im Abruf:** Schwäbisch Hall warnt über `WebProgressMonitor.log` in `WebPull`, und zwar bei nicht passenden Salden und bei übersprungenen Umsätzen ohne Betrag (Anzahl aus `Auszug.ohneBetrag`). Der Warntext nennt bewusst keine Kontonummer.
- **Abruf je Konto:** `Collector.imBrowser` fängt Fehler je Konto beim Lesen ab, `run` beim Import. Ein gescheitertes Konto steht in `AbrufRunde.fehlgeschlagen`, sein eigener `run`-Aufruf wirft die Meldung, die übrigen Konten bleiben unberührt. Das ist nur mit dem Browser getestet, nicht als Unit-Test.
- **Migration ohne Rückweg:** Der Start fragt nur, solange Konten auf `MahoeSynchronizeBackend` stehen. Ein Zurückwechseln zu Mahoe ist nicht vorgesehen.
- **Dubletten nach der Umstellung:** Vom Nutzer am 30.12.2026 mit eigenem Konto geprüft: keine doppelten Umsätze, auch nicht in den zwei überlappenden Wochen. Der Befund gilt für dieses Konto und den ersten Abruf nach der Umstellung.
- **Offen:** `Migration.migrateBankAccounts` protokolliert weiterhin Kontonamen (`Konto '…' wird analysiert`). Das ist nicht Teil dieses Umbaus, sondern der bestehenden Migration.
- Das Logo ist selbst gezeichnet und nicht das der Bausparkasse.
- Geprüft am 30.12.2026 mit Chrome 159: mit eigenem Konto (Linux, ein Vertrag, gleicher Code auf 1.0.23) und an einem
  Nachbau mit erfundenen Daten: falsches Passwort, Code richtig, einmal und zweimal falsch, Abbruch, unbekannte Seite, zwei Verträge.
  Offen: echte Abfrage eines Codes, mehrere Verträge, Verträge in der Darlehensphase.

#### Revolut Business

Neu in 1.0.24, noch mit keinem echten Zugang getestet. Grundlage ist die
[offizielle Beschreibung der API](https://github.com/revolut-engineering/revolut-openapi) (`json/business.json`). Pakete
`finance/websync/institute/revolut` und `crossover/websync/institute/revolut`, eingetragen in `MashupChecker` (`getWebSyncInstituteParameter`,
`getApiWebSyncCollectors`). Aus [HibiscusRevolut](https://github.com/UB-GH/HibiscusRevolut) ist kein Code übernommen (GPL 3, andere Anmeldung).

- **Anmeldung** (`Zugang`, `Signaturschluessel`): API-Schlüssel als `Authorization: Bearer`. Die frühere Anmeldung über OAuth führt Revolut als veraltet.
  Schlüssel mit Zugriff auf Konten verlangen eine Signatur je Anfrage: Ed25519 über Zeitstempel (Millisekunden), Methode, Pfad ab `/api` und Abfrage
  ohne `?`, in den Köpfen `Revolut-Api-Timestamp` und `Revolut-Api-Signature`. `SignaturschluesselTest` rechnet das öffentliche Beispiel von Revolut nach.
- **Schlüssel im Wallet:** `mashup.revolut.<MD5 der Kundennummer>.signatur` und `.api`, für die Testumgebung mit `sandbox.` davor. Der Signaturschlüssel wird vor
  der Anzeige gespeichert, der API-Schlüssel nach der ersten Anfrage, außer Revolut lehnt ihn ab (HTTP 401). Ein gespeicherter Schlüssel wird nie
  automatisch gelöscht, weil Revolut ihn nur einmal anzeigt. Die Option „API-Schlüssel neu eingeben“ ersetzt ihn.
- **Abruf** (`ApiAbruf`): `/accounts`, `/accounts/{id}/bank-details` und `/transactions`, nur `GET`. Zeiträume in Stücken von 180 Tagen, weil Revolut zu große mit
  HTTP 504 beantwortet; je Seite 1000 Umsätze, die nächste endet beim letzten gelesenen `created_at` plus einer Mikrosekunde, doppelte fallen über die `id` weg.
- **Buchungstag:** Revolut filtert nach `created_at`, Hibiscus zeigt `completed_at`. Der Abruf beginnt deshalb 31 Tage früher und wählt danach nach dem Tag der Buchung aus.
- **Umwandlung** (`Umsatzdaten`): nur `state` = `completed` und nur der Teil (`leg`) des eigenen Kontos. Kennung ist `id/leg_id`, damit wiederholte Abrufe nichts doppeln.
  Kontostand ist `current_balance`, verfügbar ist `balance`.
- **Gebühr:** Ob `amount` die `fee` enthält, sagt die Beschreibung nicht. In ihrem Beispiel enthält er sie nicht, deshalb wird sie ein eigener Umsatz (Kennung mit
  `/fee`). `istGebuehrImBetrag` vergleicht das mit den Zwischensalden (`balance` je `leg`) und bricht ab, wenn sie überwiegend dagegen sprechen.
- **Konto:** je Währung ein Konto, Kryptowährungen fehlen. Die ID steht in der Option „Konto-ID bei Revolut“; Leeren führt zu einer neuen Auswahl.
- **Bankleitzahl** `00032500` ist die litauische 32500 mit Nullen davor. `isSupported` nimmt auch jede BIC, die mit `REVO` beginnt.
- Das Logo ist selbst gesetzt und nicht das von Revolut.
- Geprüft am 30.12.2026 nur mit Unit-Tests, die Anfragen gegen einen lokalen Server mit erfundenen Daten.
  Offen: Abruf mit echtem Schlüssel, Gebühren, Testumgebung von Revolut.

#### BBVA

Neu in 1.0.24, am 31.12.2026 von einem Nutzer [im Forum](https://homebanking-hilfe.de/forum/topic.php?t=28648) bestätigt. Pakete `finance/websync/institute/bbva` und `crossover/websync/institute/bbva`,
eingetragen in `MashupChecker`. Nur Girokonto. Grundlage sind die öffentlichen Skripte von `mobile.bbva.de` (Ember, gelesen am 30.12.2026).
Auch [SyncusGnampfus](https://github.com/gnampf1/SyncusGnampfus) ruft die BBVA ab; Code daraus ist nicht übernommen (GPL 2).

- **Anmeldung** (`WebAuth`): Felder `txtUser` und `txtPassword`, Knopf `btnLogin` (jeweils `data-id`), in mehreren Shadow-DOMs. Der Browser ist immer
  sichtbar. Der Abruf klickt genau einmal auf „Login“, weil die Bank nach drei falschen Eingaben sperrt. Bleibt die Seite danach unter `#/login/…`
  (SMS-Code, neues Passwort), wartet er 4 Minuten auf den Nutzer. Angemeldet ist, wer eine Seite außerhalb von `#/login` sieht.
- **Keine eigenen Anfragen** (`Portal`): Die Anfragen der Seite brauchen Kopfzeilen, die nur sie bilden kann (`tsec`, Botschutz). Der Abruf setzt deshalb nur
  die Adresse hinter dem `#` und liest die Antworten mit. `connector/Antwortsammler` wartet dazu auf `Network.loadingFinished`.
- **Konto:** `/financial-overview`, Zuordnung über die IBAN in `formats`, sonst über die Kontonummer. Kommt die Übersicht nach der Anmeldung nicht von selbst
  (Einwilligungen, neue Bedingungen), öffnet der Abruf nach 30 Sekunden `#/accounts`.
- **Umsätze:** `#/accounts/<id>/finder?fromDate=…&toDate=…&operationType=incomeAndExpenses`. Die Seite kann daneben auch die neuesten Umsätze ohne
  Zeitraum laden; gezählt wird nur, was den ersten Tag des Zeitraums in der Anfrage trägt. Solange die Antwort `pagination.nextPage` oder
  `pagination.links.next` enthält, rollt der Abruf die Liste ans Ende.
- **Zwei Formate** (`Umsatzdaten`), umgeschaltet durch die Bank (`horizonMovements`): `accountTransactions` und `data`. Die Suche im neuen Format filtert nach
  der Valuta, nicht nach dem Buchungstag; das fangen die 14 Tage Überlappung von `DataWorker` ab.
- **Vorzeichen:** Die Beträge gelten so, wie die Bank sie schickt. `Umsatzdaten.unstimmige` vergleicht sie mit dem Kontostand nach jedem Umsatz und warnt.
- **90 Tage:** Für ältere Umsätze verlangt die Bank einen SMS-Code, deshalb `MAX_DATASYNC_TIME` mit 89 Tagen. Kommt trotzdem eine Rückfrage, beantwortet der
  Nutzer sie im Fenster.
- **Gegenkonto:** nur, was in der Umsatzliste steht. Im bisherigen Format lädt die Seite es je Umsatz einzeln nach, das tut der Abruf nicht.
- **Abmeldung:** `#/logout-feedback?mode=logout`, ohne die Rückfrage des Menüs.
- Geprüft am 30.12.2026 mit Chrome 159: Die echte Anmeldeseite lädt und nimmt die Eingaben an, abgesendet wurde nichts. Alles ab dem Klick auf „Login“ nur an einem
  Nachbau mit erfundenen Daten: beide Formate mit mehreren Teilen, langsame Antworten, falsches Passwort, Störung, SMS-Code bei Anmeldung und Umsätzen,
  fehlender Teil, geschlossenes Fenster.
- Offen: Abruf mit echtem Zugang (Zweitfaktor bei jedem Abruf? Format? vorgemerkte Umsätze?), Tagesgeld und Karten.

#### Consors Finanz

- **Wählbar seit 1.0.20:** `InstitutOptions` und `Collector` aus `consorsfinanzbnpparibas` stehen jetzt in `MashupChecker`
  (`getWebSyncInstituteParameter`, `getPinTanWebSyncCollectors`). Im Original war der Code vorhanden, aber nicht eingetragen.
- **Bitte um Daten:** neue Klasse `gui/wizards/DatenHinweis`. `AccountAssistantControls.getAccountDescriptionLabel` hängt die Zeile
  „ungetestet, bitte Daten übermitteln“ an den Namen, `AccountCreator.open` zeigt vor dem Anlegen den Weg zum Rundgang. Seit 1.0.24 ist
  Consors Finanz bestätigt und `DatenHinweis.ADRESSEN` leer. Fehlen wieder einmal Daten zu einer Bank, genügt dort ein Eintrag.
- **Passwortfeld (1.0.20):** `WebAuth` suchte auch für das Passwort `loginForm:handle`, das Feld der Kontonummer; jetzt `loginForm:password`.

**Neues Portal (1.0.24)**, [#48](https://github.com/ajoe/hibiscus.mashup/issues/48), mit `// Fork 1.0.24` markiert. Am 29.12.2026 von einem
Nutzer bestätigt: Anmeldung ohne zweiten Faktor, Kontostand, Umsätze mit Datum und Vorzeichen, nichts doppelt beim zweiten Abruf. Gebaut nach dem
Rundgang eines Nutzers und den öffentlich abrufbaren Dateien der Bank (Anmeldeseite, Skript und Texte der Angular-Anwendung). Klassen in
`institute/consorsfinanzbnpparibas`:

- **`WebAuth`:** Felder `loginForm:handle` und `loginForm:password`; der Knopf `cfg-login-button` bleibt gesperrt, bis beide gültig sind. Fehler stehen in
  `.login-error-message` und in den Fenstern `alertModalErrorAccountBlocked`, `alertModalErrorSessionExpired` und `alertModalErrorAppTanLogin2FA`.
  Eine TAN-Eingabe hat die Anmeldeseite nicht. Das letzte Fenster verlangt eine Anmeldung in der App der Bank; sein Text enthält den Gerätenamen,
  deshalb steht im Protokoll ein eigener Text.
- **`Portal`:** Die Angular-Anwendung holt alles über `/api/jsonws/invoke`. Gelesen werden die Antworten auf ihre eigenen Anfragen (`NetworkCapture`), das Plugin
  stellt keine. Die Dienste tragen Versionsnummern im Namen (`hbaccount_1_5/get-account-details`, `hbtransactions_1_0/get-all-transactions`).
- **`Umsatzdaten`:** `accountBalance` ist der gebuchte Kontostand mit Vorzeichen, `amount` steht in Euro, die Daten sind Millisekunden seit 1970. Übernommen wird
  nur `status` `BOOKED`. Die CSS-Klasse `pending-transaction` tragen auch gebuchte Umsätze, sie taugt nicht als Merkmal.
- **Zeitraum:** Die Bank liefert alle Umsätze auf einmal, der Filter der Seite wirkt nur im Browser. Der Abruf begrenzt deshalb selbst.
- **Umsatzarten:** nur „Belastung“ und „Gutschrift“ nach dem Vorzeichen.
- Geprüft am 28.12.2026 mit Chrome 159 unter macOS an einem Nachbau: echte Angular-Anwendung der Bank, nachgebaute Anmeldeseite, erfundene Daten. Fälle: Abruf, begrenzter
  Zeitraum, 3005 Umsätze, keine Umsätze, vorgemerkter Umsatz, falsches Passwort, zu kurze Kontonummer, Anmeldung in der App verlangt, gesperrter Zugang, unbekannte
  Zwischenseite, falsches Konto in Hibiscus, Fehler des Umsatzdienstes. Der Collector lief dabei nicht mit.
- **Offen:** mit echtem Konto die Fehlermeldungen der Anmeldung, die verlangte Anmeldung in der App und mehrere Konten unter einem Zugang.

#### Akbank

**1.0.24**, [#53](https://github.com/ajoe/hibiscus.mashup/issues/53), mit `// Fork 1.0.24` markiert, am Nachbau der Seite geprüft, am 29.12.2026 mit 1.0.24-test9 von einem Nutzer bestätigt:

- Der Menüpunkt zur Kontenübersicht heißt „Ersparnisse“ statt „Meine Konten“ (`WebPull`). Ein Nutzer hat den neuen Namen mit seinem Konto erprobt. Der alte
  gilt nur noch, wenn es den neuen nicht gibt.
- Die Bank schreibt Semikolons in die Beschreibung (`Kapitalertragsteuer; Acc.No:… // …`). Die Zeile hatte dann zu viele Spalten, der Abruf brach mit
  `NumberFormatException: empty String` ab. Die neue Klasse `Umsatzzeile` setzt die Beschreibung wieder zusammen: Alle anderen Spalten sind fest, überzählige
  gehören also zu ihr. Aufruf in `WebPull` direkt vor dem Auslesen der Zeile.
- Begann die Beschreibung mit einer IBAN, fügte `WebPull` sie als zusätzliche Spalte ein und verschob alle folgenden. Sie wird jetzt als IBAN des Gegenkontos
  übernommen. Derselbe Fehler steckte in `crediteuropebank/WebPull`. In 1.0.24-test8 hätte er den Abruf abgebrochen, weil `DataWorker` dort die Markierung
  „gespeichert“ (Spalte 19) ohne Prüfung des Typs las; jetzt mit `Boolean.TRUE.equals`.

#### American Express

**Umsätze aus einer CSV-Datei (1.0.24)**, [#55](https://github.com/ajoe/hibiscus.mashup/issues/55), mit `// Fork 1.0.24` markiert, am 02.01.2027 von einem Nutzer mit einer echten Datei bestätigt. Amex erkennt den
gesteuerten Browser oft schon vor der Anmeldung, auch im Rundgang. Das Plugin umgeht solche Prüfungen nicht. Stattdessen meldet sich der Nutzer in seinem eigenen
Browser an und lädt die Umsätze herunter. Die Spalten stammen aus öffentlichen Programmen, die diese Datei lesen, nicht aus einer eigenen Datei.

- **Einstieg:** Sync-Option am Konto (`CsvAbruf.OPTION`, Standard aus), abgefragt als Erstes in `Collector.run`. Ist sie an, startet kein Browser. Im Servermodus und
  beim Abruf nur des Kontostands gibt es eine Meldung statt eines Fensters. Scheitert die Anmeldung im bisherigen Abruf, ergänzt `CsvAbruf.mitHinweis` die Meldung.
- **Fenster:** `gui/dialogs/CsvAuswahlDialog` kennt Amex nicht: Anleitung, Adresse, Prüfung der Datei und Leser des Betrags bekommt es übergeben. Es ist nicht modal.
- **Datei:** `UmsatzCsv` sucht die Spalten nach der Überschrift. Nötig sind „Datum“, „Beschreibung“ und „Betrag“; „Konto #“, „Betreff“ und „Erscheint auf Ihrer Abrechnung
  als“ gibt es nur mit allen Details. Vorzeichen, Umsatzart und Verwendungszweck entstehen wie im alten `WebPull`. Der liest nach der Position der Spalte und blieb unverändert,
  weil er sich nicht testen lässt. Gelesen wird mit `RFC4180Parser`: Der einfache `CSVParser` von opencsv behandelt `\` in einer Adresse als Steuerzeichen.
- **Karte:** „Konto #“ enthält die letzten fünf Ziffern, verglichen mit den Stellen 11 bis 15 des Unterkontos. Umsätze anderer Karten bleiben beim Konto, außer diese Karte
  hat selbst ein aktives Amex-Konto in Hibiscus.
- **Doppelte:** zuerst nach „Betreff“ (Transaktions-ID), dann nach Betrag und Tag. Jeder gespeicherte Umsatz zählt nur einmal. Treffer bekommen in Spalte 19 die Markierung
  „gespeichert“.
- **Kontostand:** Die Datei nennt keinen. Trägt der Nutzer den offenen Betrag ein, gilt dieser mit umgekehrtem Vorzeichen. Sonst gilt der bisherige Kontostand plus die neuen
  Umsätze ab dem Tag des letzten gespeicherten; ältere rechnet auch `DataWorker` nicht ein.
- **Mehrere Karten (1.0.28), ungetestet mit echten Dateien:** Das Fenster nimmt mehrere Dateien an. `Kartendateien` ordnet sie über „Konto #“ zu, jede Datei für sich: Umsätze einer
  Karte ohne Konto in Hibiscus bleiben nur dann bei einer anderen, wenn beide in derselben Datei stehen. Gleiche Umsätze aus überlappenden Dateien zählen einmal. Ohne „Konto #“ und
  „Betreff“ geht weiter nur eine Datei. Hibiscus ruft jede Karte einzeln ab, deshalb merkt sich `Dateimerker` die Auswahl zehn Minuten und je Karte für einen Abruf. Beim ersten Import
  einer Karte kommt das Fenster trotzdem, weil es nach dem offenen Betrag fragt.
- **Neue Downloads (1.0.28):** Solange der Nutzer nichts ausgewählt hat, sucht das Fenster alle zwei Sekunden im Ordner „Downloads“ nach Amex-Dateien mit allen Details, die seit dem
  Öffnen dazukamen. Übernommen wird erst mit dem Knopf.
- **SyncusGnampfus** meldet sich stattdessen als Android-App bei der Schnittstelle von Amex an. Das umgeht die Boterkennung und kommt hier nicht in Frage; Code daraus ist nicht übernommen (GPL 2).

### Diagnose: Aufbau am Fehlerpunkt, Fehlerfenster und Rundgang

**Neu in 1.0.19**, mit `// Fork 1.0.19` markiert. Ziel: Eine einzige Meldung soll reichen, um eine geänderte Bankseite anzupassen.

- **Aufbau ohne Inhalte** (`finance/websync/utils/aufbau/`): `Seitenaufbau` beschreibt eine Seite aus Selenium oder HtmlUnit
  (Elemente, Kennungen, Shadow-DOM, Rahmen; gleiche Zeilen zusammengefasst), `Dateiaufbau` CSV, MT940, JSON, PDF und Excel.
  `Anonym` lässt nur Wörter aus `Wortschatz` stehen; Kontodaten sind zusätzlich verboten. Werte von Eingabefeldern werden nie gelesen.
- **Fehlerpunkt** (`diagnose/Fehlerstelle`): `halteFest` ist die erste Zeile von `Auth.resetPassword`. Diese Methode rufen alle Institute mit
  Browser nach einem Fehler auf, bevor sie sich abmelden. PayPal (API) hat keine Seite. `beginne` und `melde` stehen in den `execute`-Methoden
  von `WebSynchronizeJobKontoauszug` und `WebSynchronizeJobSepaUeberweisung`; ein Abbruch durch den Nutzer („OperationCanceled“) zählt nicht.
  `BrowserFactory` und `HtmlUnitWebClientInit` merken sich dafür den zuletzt gestarteten Browser. Kopien der Dateien
  finden sich im Download-Ordner oder in `SysUtils.SUPPORT_TEMP_PATH`.
- **Fehler beim Import (1.0.24):** Dann ist der Browser schon zu und `Auth.resetPassword` nicht gelaufen. `DataWorker.syncDataAndAccount` ruft deshalb am Anfang
  des äußeren `catch` `Fehlerstelle.halteDateiFest` auf (`// Fork 1.0.24`), bevor die Kopie der Datei gelöscht wird. Institute ohne Datei (JSON-Antworten,
  PayPal-API) haben dort nur „Keine Datei heruntergeladen“.
- **Abrufe ohne Fehlermeldung (1.0.24):** `DiagnoseLogAuszug.gelungeneAbrufe` liest die letzten fünf Abrufe, die bis zu „Ergebnis des Sync“ kamen, aus
  `jameica.log`. Am übernommenen Code ist dafür nichts geändert; ändern sich die Meldungen von `DataWorker`, die Muster dort anpassen. Je Abruf höchstens
  40 Schritte. „Speichere Umsatz …“ und „Fusion …“ werden gezählt, die Kontobezeichnung (Santander, DKB) wird entfernt. Hat Jameica das Log
  inzwischen gepackt, fehlen ältere Abrufe.
- **Fenster** (`gui/dialogs/`): `FehlerFenster` und `BerichtFenster`, nicht modal; `MeldeAdresse` füllt die Felder von `fehler.yml` vor. Werden dort
  Feld-IDs umbenannt, die Klasse anpassen. In der Adresse stehen nur Institut und Versionen, nie der Bericht.
- **Rundgang** (`RundgangFenster`, `aufbau/Rundgang`): sichtbarer Browser, Abfrage jede Sekunde in einem eigenen Thread. Klicks merkt sich ein Skript im
  `sessionStorage`, JSON-Antworten liefert `NetworkCapture`. Seit 1.0.24 beendet ein einzelner geschlossener Reiter den Rundgang nicht mehr
  (`weiterMitAnderemReiter`): PDF-Downloads und Anmeldungen im eigenen Fenster schließen ihn von selbst. Erst wenn kein Fenster mehr offen ist, folgt der Bericht.
- Getestet am 27.12.2026 auf macOS mit Chrome 159 an einer erfundenen Bankseite: Fehlerpunkt mit Chrome und HtmlUnit, alle Fenster, Rundgang mit
  Anmeldung, Download und selbst geschlossenem Browser. Noch nicht in einem laufenden Jameica und nicht mit einer echten Bank.

Die übrigen Anpassungen an Institute (N26 1.0.1 und 1.0.4, Volkswagen Bank 1.0.2, Nightly-Änderungen 1.0.5,
Openbank 1.0.9, Santander 1.0.10) stehen unter [Testvermerke](#testvermerke) bzw. in den Abschnitten oben.

## Hintergrund zu einzelnen FAQ-Antworten

Code-Stellen hinter den Antworten in [docs/FAQ.md](FAQ.md), damit die FAQ ohne Klassennamen auskommt:

- **Hilfe:** Issue-Vorlagen `.github/ISSUE_TEMPLATE/fehler.yml` („Fehler beim Abruf“),
  `abruf-funktioniert.yml` und `neue-bank.yml` („Neue Bank“); der Hinweis bei einem Fehler im Abruf ist
  `DiagnoseBericht.HINWEIS_BEI_FEHLER`. Der FAQ-Abschnitt „Neue Bank anfragen“ unterscheidet die Anfrage nach
  einem neuen Institut von einem Fehler bei einem bereits unterstützten Institut.
- **Umstieg:** Die Konten verweisen per Klassenname auf
  `de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeBackend`; Einstellungsdateien heißen nach den
  Klassen, der Arbeitsordner nach dem Plugin. `finance.websync` wird über Jameicas Löschmarker
  `.deletemarker` in dessen Plugin-Ordner entfernt.
- **Komplettabruf:** `DataWorker.isToDoFullSync` – ohne Saldo-Datum oder ohne Umsätze. Den Beginn des
  Abrufs berechnet `DataWorker.getSimpleFromDate`: Saldo-Datum minus 14 Tage, höchstens bis zur Grenze, die
  das Institut übergibt (PayPal-API: 94 348 800 000 ms ≈ 1092 Tage). Die Kontext-Flags
  `ctx.konto.saldo.force` / `ctx.konto.umsatz.force` setzt Hibiscus bei „Saldo/Umsätze abrufen…“ am Konto, das Plugin liest sie nur;
  einen Menüpunkt zum Zurücksetzen gibt es deshalb nicht. Institutseigene Schritte wie „Filter zurücksetzen“
  beim Santander-Abruf sind keine Bedienelemente.
- **PayPal:** `hibiscus/mashup/crossover/websync/institute/paypal/ApiCollector.java` (API) und
  `Collector.java` (Webseite) wählen sich über die Konto-Option „API-Synchronisation aktivieren (kein
  ScreenScrapping)“ (Standard `false`; `ApiCollector.isSupported` setzt sie beim ersten Aufruf auf `true`).
  Beide Optionen und das Intervall „API-Abrufintervall (Std)“ stammen aus dem Original. Den Abruf macht
  `finance/websync/institute/paypal/ApiPull.getTransData` (NVP, Intervall in Stunden, ohne Rückfall auf die
  Webseite, wenn ein Wert fehlt), das API-Passwort verwaltet `crossover/interact/ApiAuth` (Hibiscus-Wallet
  bzw. PIN-Cache, Reset nach einem Fehler), die Meldungen übersetzt `ApiUtils`.

## Stand der Institute im Einzelnen

Die Kurzfassung steht im [README → Stand der Institute](../README.md#stand-der-institute). Bezeichnungen und Reihenfolge
entsprechen der [FAQ](FAQ.md#banken-und-institute-im-einzelnen); diese Tabelle enthält die Versions- und Testgeschichte.
README, FAQ und diese Tabelle werden zusammen gepflegt.

| Institut                         | Stand                                     | Versions- und Testgeschichte                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| -------------------------------- | ----------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Advanzia Bank                    | 👍 von Nutzern bestätigt                  | neue Anmeldeseite `id.advanzia.com` (1.0.8, [#2](https://github.com/ajoe/hibiscus.mashup/issues/2)); Piwik-PRO-Einwilligungs-Overlay vor dem ersten Klick ausblenden (1.0.15, ungetestet mangels Konto); „Alle ablehnen“ statt „Alle zustimmen“, alle Treffer geprüft, zweiter Blick nach „Anmelden“ (1.0.16, ungetestet); neues Kundenportal (1.0.17, [#25](https://github.com/ajoe/hibiscus.mashup/issues/25)): Kreditkarte mit Anmeldung, Saldo, Umsätze und Abmelden am 20.12.2026 mit 1.0.17-test3 bestätigt, Filter für abgelehnte Umsätze mit test4; Saldo einer Karte ohne offenen Betrag (1.0.19) und Fremdwährungen bestätigt; Kreditkarte mit Fremdwährung am 27.12.2026 von einem Nutzer mit 1.0.19 ([#2](https://github.com/ajoe/hibiscus.mashup/issues/2)); App-Anmeldung (1.0.20) mit Testversion bestätigt. free.at bleibt offen; das neue Tagesgeld-Portal `mein.advanziakonto.com` (1.0.19, [PR 36](https://github.com/ajoe/hibiscus.mashup/pull/36) und [PR 37](https://github.com/ajoe/hibiscus.mashup/pull/37)) wurde vom Autor mit eigenem Konto geprüft, die späteren Ergänzungen sind ungetestet                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| Akbank                           | 👍 von einem Nutzer bestätigt             | Menüpunkt „Ersparnisse“ und Semikolon in der Beschreibung (1.0.24), am 29.12.2026 mit 1.0.24-test9 bestätigt ([#53](https://github.com/ajoe/hibiscus.mashup/issues/53)); eigener `.xlsx`-Leser einschließlich Datum am 31.12.2026 bestätigt ([#22](https://github.com/ajoe/hibiscus.mashup/issues/22)), siehe [FAQ](FAQ.md#akbank)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| Amazon VISA (Zinia)              | 🔧 ungetestet                             | neues Institut (1.0.24), nur mit erfundenen Daten geprüft, siehe [FAQ](FAQ.md#amazon-visa-zinia)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| American Express                 | ✅ CSV-Import bestätigt                   | Abruf mit dem Browser unverändert aus dem Original, Amex lässt ihn oft nicht zu; 1.0.24 – CSV-Datei als zweiter Weg ([#55](https://github.com/ajoe/hibiscus.mashup/issues/55)), am 02.01.2027 mit einer echten Datei bestätigt; mehrere Karten auf einmal (1.0.28) ungetestet, siehe [FAQ](FAQ.md#american-express)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| Ayvens Bank                      | 👍 von einem Nutzer bestätigt             | früher LeasePlan Bank; neues Online-Banking `sparen.ayvensbank.de` (1.0.19, [#33](https://github.com/ajoe/hibiscus.mashup/issues/33)), am 26.12.2026 mit 1.0.19-test4 bestätigt; SMS-Code mit 8 Stellen (1.0.24) am 30.12.2026 mit Testversion bestätigt, siehe [FAQ](FAQ.md#ayvens-bank)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| Bank Norwegian                   | 👍 von einem Nutzer bestätigt             | Kreditkarte und Sparkonto, neues Institut (1.0.24): Kreditkarte am 30.12.2026 mit 1.0.24-test10 bestätigt, auch die vorgemerkten Umsätze; Sparkonto am 30.12.2026 bestätigt (Anmeldung und Kontostand, Umsätze gab es dort keine), siehe [FAQ](FAQ.md#bank-norwegian) ([#51](https://github.com/ajoe/hibiscus.mashup/issues/51))                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| Bank of Scotland                 | 👍 von zwei Nutzern bestätigt             | nur Tagesgeld; neues Banking (1.0.20, [#38](https://github.com/ajoe/hibiscus.mashup/issues/38)): Anmeldung, Kontostand, Umsätze und Abmeldung am 27.12.2026 mit 1.0.20-test2 bestätigt; Kontostand „-“ und Datum mit altem POI-Add-on (1.0.22) am 28.12.2026 bestätigt; Festgeld nicht umgesetzt, siehe [FAQ](FAQ.md#bank-of-scotland)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| Bausparkasse Schwäbisch Hall     | 👍 von zwei Nutzern bestätigt             | neues Institut (1.0.24): Abruf am 30.12.2026 mit einem Vertrag und mit drei Verträgen (Spar- und Darlehensphase) bestätigt; Code bei der Anmeldung ungetestet. Umstellung von Mahoe und mehrere Verträge mit Unterkonto, siehe [FAQ](FAQ.md#bausparkasse-schwäbisch-hall)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| BBVA                             | 👍 von einem Nutzer bestätigt             | nur Girokonto, höchstens 89 Tage zurück; neues Institut (1.0.24), am 31.12.2026 [im Forum](https://homebanking-hilfe.de/forum/topic.php?t=28648) bestätigt, ohne Einzelheiten; der gemeinsame Ablauf `BrowserAbruf` seit 1.0.25 ist damit noch nicht bestätigt, siehe [FAQ](FAQ.md#bbva)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| C24 Bank                         | 👍 von Nutzern bestätigt                  | neu in 1.0.22, dort ohne Funktion (falsche BLZ, Browser unsichtbar); 1.0.23-test1 mit einem Konto bestätigt; Abmeldung mit 1.0.24-test5; Pockets mit dem Stand von 1.0.27 ([#76](https://github.com/ajoe/hibiscus.mashup/issues/76)); Anmeldung per QR-Code mit der C24-App, siehe [FAQ](FAQ.md#c24-bank)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| Consors Finanz                   | 👍 von einem Nutzer bestätigt             | neues Portal (1.0.24) nach einem Rundgang, am 29.12.2026 mit Testversion bestätigt, siehe [FAQ](FAQ.md#consors-finanz) ([#48](https://github.com/ajoe/hibiscus.mashup/issues/48)). Seit 1.0.20 in `MashupChecker` eingetragen und wählbar                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| DKB-VISA                         | 👍 von Nutzern bestätigt                  | Seit der Hibiscus-Nightly vom 21.12.2026 auch über FinTS (ein Nutzer, [#26](https://github.com/ajoe/hibiscus.mashup/issues/26)); Hinweisfenster und 3 Minuten Wartezeit bei der App-Freigabe (1.0.17, [#28](https://github.com/ajoe/hibiscus.mashup/issues/28)), am 23.12.2026 von zwei Nutzern bestätigt; Nightly-Änderungen (1.0.5); auf Friendly Captcha warten (1.0.8, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1)); Zustand der Prüfung im Protokoll, 180 s statt 90 s, neuer Anmelden-Knopf (1.0.14, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1)); Popup zur Auswahl des Verfahrens (1.0.15, [#1](https://github.com/ajoe/hibiscus.mashup/issues/1)): Abruf am 17.12.2026 mit 1.0.15 von einem Nutzer bestätigt; Cookie-Overlay früher ablehnen, Felder neu ausfüllen (1.0.17, [#26](https://github.com/ajoe/hibiscus.mashup/issues/26)), von einem Nutzer bestätigt; bei ihm wird die Anti-Roboter-Prüfung aber nicht fertig. Am 21.12.2026 meldet ein zweiter Nutzer, bei dem der Abruf vorher klappte, dasselbe auch mit 1.0.16 ([#28](https://github.com/ajoe/hibiscus.mashup/issues/28)) – vermutlich stuft Friendly Captcha den gesteuerten Browser strenger ein; das Plugin umgeht die Prüfung bewusst nicht. Am 22.12.2026 wurde sie beim ersten Nutzer nach rund 13 Minuten fertig, deshalb bis zu 3 Stunden Wartezeit (1.0.18). Am 22.12.2026 bestätigt ein dritter Nutzer den Abruf mit 1.0.17 (95 Sekunden Prüfung, [#31](https://github.com/ajoe/hibiscus.mashup/issues/31)); sein erster Versuch brach beim Warten auf die Ladeanimation ab, behoben in 1.0.18. Am 23.12.2026 Abruf mit 1.0.18-test2 (rund 95 Sekunden Prüfung, [#31](https://github.com/ajoe/hibiscus.mashup/issues/31)) und mit 1.0.17 (zweiter Nutzer, [#28](https://github.com/ajoe/hibiscus.mashup/issues/28)) bestätigt; Abruf nach rund 23 Minuten Prüfung mit 1.0.18-test3 bestätigt, Anmeldung auch nach knapp 2,5 Stunden ([#26](https://github.com/ajoe/hibiscus.mashup/issues/26)); Details in der [FAQ](FAQ.md#dkb-visa) |
| DWS Altersvorsorge               | 👍 von Nutzern bestätigt, außer Käufen                 | neues Institut (1.0.27): Gesamtwert, Bestand und Verwaltungskosten mit einem echten Depot bestätigt, Käufe ungetestet; nur Altersvorsorgeverträge von `online.dws.de`, nicht MorgenFund; für einzelne Fonds zusätzlich `hibiscus.depotviewer`, siehe [FAQ](FAQ.md#dws-altersvorsorge) ([#77](https://github.com/ajoe/hibiscus.mashup/issues/77))                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| easybank / Barclays              | 👍 von Nutzern bestätigt                  | Kreditkarte: Anmeldung/TAN an der neu gestalteten easybank-Seite (1.0.12, [#19](https://github.com/ajoe/hibiscus.mashup/issues/19)), Abruf am 16.12.2026 mit 1.0.13 von einem Nutzer bestätigt (Linux, Jameica 2.12.0, Hibiscus 2.12.4, Java 25); 1.0.25 keine zweite TAN-Abfrage mehr, von einem Nutzer bestätigt ([#74](https://github.com/ajoe/hibiscus.mashup/issues/74)); bei langsamer Umsatzseite erst ab 1.0.26 behoben, mit Testversion bestätigt ([#42](https://github.com/ajoe/hibiscus.mashup/issues/42)). Tagesgeld: neue Seiten unter `tagesgeld.easybank.de` (1.0.19, [#35](https://github.com/ajoe/hibiscus.mashup/issues/35)), am 27.12.2026 mit 1.0.19 von einem Nutzer bestätigt; Festgeld offen. Nightly-Änderungen (1.0.5), siehe [FAQ](FAQ.md#easybank--barclays)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| gebührenfrei.de                  | 👍 von Nutzern bestätigt                  | neues Kundenportal (1.0.17, [#25](https://github.com/ajoe/hibiscus.mashup/issues/25)): Anmeldung, Saldo, Umsätze und Abmelden am 20.12.2026 mit 1.0.17-test3 bestätigt; PDF-Rechnungen über die Schnittstelle des Portals (1.0.19, [PR 36](https://github.com/ajoe/hibiscus.mashup/pull/36) und [PR 37](https://github.com/ajoe/hibiscus.mashup/pull/37)) vom Autor mit eigenem Konto geprüft, die späteren Ergänzungen ungetestet. Im neuen Portal nur etwa 6 Monate; ältere PDF-Rechnungen werden nicht gelesen, siehe [FAQ](FAQ.md#gebührenfreide)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| Hanseatic Bank                   | 🔧 ungetestet                             | im Fork angepasst, Nightly-Änderungen (1.0.5), siehe [FAQ](FAQ.md#hanseatic-bank)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| Ikano Bank                       | 👍 von einem Nutzer bestätigt             | nur Fleks Horten Tagesgeld; neues Portal (1.0.24), am 28.12.2026 mit 1.0.24-test1 bestätigt (Vertragsnummer, zwei Umsätze), siehe [FAQ](FAQ.md#ikano-bank) ([#40](https://github.com/ajoe/hibiscus.mashup/issues/40))                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| Ikea Family Visa                 | 👍 von einem Nutzer bestätigt             | Kreditkarte der Ikano Bank; neues Institut (1.0.26), am 31.12.2026 mit 1.0.26-test2 bestätigt, siehe [FAQ](FAQ.md#ikea-family-visa) ([#75](https://github.com/ajoe/hibiscus.mashup/issues/75))                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  |
| Miles & More                     | 👍 über Hibiscus/FinTS bestätigt          | im Plugin seit 1.0.24 nicht mehr wählbar, Code seit 1.0.25 entfernt; Karte seit 10/2025 bei der Deutschen Bank, die Adressen unter `kartenabrechnung.de` sind nicht mehr auflösbar (geprüft 29.12.2026) ([#54](https://github.com/ajoe/hibiscus.mashup/issues/54)). Die neue Karte ruft Hibiscus selbst über FinTS ab (Geschäftsvorfall HKKKU, Nightly ab 21.12.2026), am 30.12.2026 von einem Nutzer bestätigt ([#59](https://github.com/ajoe/hibiscus.mashup/issues/59)); Nightly-Änderungen (1.0.5), siehe [FAQ](FAQ.md#miles--more)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| N26                              | 👍 von einem Nutzer bestätigt             | Abruf mit 1.0.1 im Forum bestätigt; 1.0.25 wartet auf die Download-Seite, mit 1.0.25-test3 am 31.12.2026 von einem Nutzer bestätigt ([PR 63](https://github.com/ajoe/hibiscus.mashup/pull/63); ein neuer Umsatz kam später ebenfalls an, gemeldet am 01.01.2027); Übersetzung der Buchungstypen (1.0.4) ungetestet, siehe [FAQ](FAQ.md#n26)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| PayPal                           | 👍 von Nutzern bestätigt                               | Abruf über die NVP-API, zuletzt mit dem Entwicklungsstand von 1.0.25 (31.12.2026, nach der Umstellung des Abrufbeginns auf `java.time`), davor mit 1.0.12 (16.12.2026, Jameica/Hibiscus 2.14.0), siehe [FAQ](FAQ.md#paypal)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| Postbank                         | 🔧 ungetestet                             | nur Kreditkarten im Plugin; Girokonten und laut Rückmeldung auch die Kreditkarte über FinTS in Hibiscus. Abruf für die umgebaute Seite ganz neu (1.0.28, [#78](https://github.com/ajoe/hibiscus.mashup/issues/78)), nur an einer nachgebauten Seite geprüft, siehe [FAQ](FAQ.md#postbank)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| Raisin                           | 👍 von einem Nutzer bestätigt             | früher WeltSparen; neue Seiten unter `raisin.com` (1.0.19, [#34](https://github.com/ajoe/hibiscus.mashup/issues/34)), Abruf am 27.12.2026 mit 1.0.19 bestätigt; Kundenkennung seit 1.0.19 die E-Mail-Adresse; einzelne Tages- und Festgelder (1.0.24) ungetestet, siehe [FAQ](FAQ.md#raisin)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| Revolut Business                 | 🔧 ungetestet                             | nur Geschäftskonten; neues Institut (1.0.24) über die API von Revolut mit eigenem API-Schlüssel, nur mit Unit-Tests geprüft, siehe [FAQ](FAQ.md#revolut-business)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| Openbank/Santander Consumer Bank | 👍 von Nutzern bestätigt                  | früher Santander Consumer Bank AG; Netzwerk-Mitschnitt über CDP statt BrowserUp; Erkennung über die BLZ (1.0.10); neue mobileTAN-Felder (1.0.17, [#21](https://github.com/ajoe/hibiscus.mashup/issues/21)), Giro- und Tagesgeldkonten auf den neuen Openbank-Seiten (1.0.19-test1 und -test2); Kreditkarten: Kartenseite läuft (1.0.19), PDF-Abrechnungen neu gelesen (1.0.20, von einem Nutzer bestätigt), richtige Reihenfolge innerhalb eines Tages und Komplettabruf bis zu 24 Monate ohne doppelte Umsätze (1.0.24, mit 1.0.24-test8 und -test11 von zwei Nutzern am 30.12.2026 bestätigt), siehe [FAQ](FAQ.md#openbank-santander-consumer-bank)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| TF Bank                          | 👍 Kreditkarte von einem Nutzer bestätigt | Kreditkarte und Tagesgeld; Abruf aus den JSON-Daten der Seite, Kreditkarte neu (1.0.24), am 29.12.2026 mit Testversion bestätigt; Tagesgeld umgebaut und ungetestet, siehe [FAQ](FAQ.md#tf-bank) ([#52](https://github.com/ajoe/hibiscus.mashup/issues/52))                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| Trade Republic                   | 👍 von einem Nutzer bestätigt             | Konto und Depot, neues Institut (1.0.24): Konto und Depot am 31.12.2026 [im Forum](https://homebanking-hilfe.de/forum/topic.php?t=28648) bestätigt, ohne Einzelheiten; Änderungen in 1.0.27 (Kontonummer, Gemeinschaftskonto, Code-Eingabe) noch ohne echten Zugang geprüft, siehe [FAQ](FAQ.md#trade-republic)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| BW-Bank                          | ❔ ungetestet                             | unverändert aus dem Original übernommen (nur gemeinsamer Browserstart, neue Bibliotheken), siehe [FAQ](FAQ.md#bw-bank)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| MercedesCard Visa                | ❔ ungetestet                             | Kreditkarte über die BW-Bank; unverändert aus dem Original übernommen und noch ungetestet, siehe [FAQ](FAQ.md#mercedescard-visa)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| PAYBACK Visa                     | ❔ ungetestet                             | Kreditkarte über die BW-Bank; unverändert aus dem Original übernommen und noch ungetestet, siehe [FAQ](FAQ.md#payback-visa)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| Nexent Bank                      | ❔ ungetestet                             | früher Credit Europe Bank N.V.; unverändert aus dem Original übernommen (nur gemeinsamer Browserstart, neue Bibliotheken), siehe [FAQ](FAQ.md#nexent-bank)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| DAB BNP Paribas                  | ❔ ungetestet                             | unverändert, aber ohne `htmlunit-websocket-client` (1.0.9): die Anmeldeseiten werden mit HtmlUnit und eingeschaltetem JavaScript gelesen – benutzt dort eine Seite `new WebSocket(...)`, bricht dieses Skript ab, siehe [FAQ](FAQ.md#dab-bnp-paribas)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| ING                              | ❔ ungetestet                             | unverändert aus dem Original übernommen; das Plugin führt nur Saldo und Überweisungen aus, die Empfängerprüfung ist ungetestet, siehe [FAQ](FAQ.md#ing)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| Suresse Direkt Bank              | ❔ ungetestet                             | unverändert aus dem Original übernommen; Abruf über die JSON-API ohne Browser, siehe [FAQ](FAQ.md#suresse-direkt-bank)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| Volkswagen Bank                  | 👍 von Nutzern bestätigt                  | auch Audi/Skoda/Seat; neue Login-Adresse (1.0.2): Erfolg mit derselben Änderung im Forum gemeldet, Audi/Skoda/Seat offen; Zwischenseite „Kreditkarte aktivieren“ überspringen (1.0.8, [#5](https://github.com/ajoe/hibiscus.mashup/issues/5)) ungetestet; Abrufzeitraum wieder setzen (1.0.17, [#27](https://github.com/ajoe/hibiscus.mashup/issues/27)): am 20.12.2026 mit 1.0.17-test3 von einem Nutzer bestätigt; höchstens 15 Monate, bei Kreditkarten 12, siehe [FAQ](FAQ.md#volkswagen-bank)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |

### Nicht mehr unterstützt

| Institut                | Stand       | Versions- und Testgeschichte                                                                                                                                                                                                                                                                                                                                                                          |
| ----------------------- | ----------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| ADAC Visa, LBB Visa     | ❌ entfernt | Kreditkartengeschäft abgegeben, `adac.lbb.de` und `kkb.lbb.de` sind nicht mehr auflösbar (geprüft 29.12.2026); seit 1.0.24 nicht mehr in der Auswahl von `MashupChecker`, Code seit 1.0.25 entfernt ([#54](https://github.com/ajoe/hibiscus.mashup/issues/54))                                                                                                                                        |
| Openbank S.A. (Spanien) | ❌ entfernt | anderes Online-Banking als die deutsche Openbank; Online-Banking seit 15.07.2026 unter `openbank-espana-zweigniederlassung.de`, `openbank.de` gehört jetzt der früheren Santander Consumer Bank (geprüft 29.12.2026); seit 1.0.24 nicht mehr in der Auswahl von `MashupChecker`, Code seit 1.0.25 entfernt ([#54](https://github.com/ajoe/hibiscus.mashup/issues/54)). Letzter Stand mit Code: 1.0.24 |
| onvista bank            | ❌ entfernt | Geschäftsbetrieb eingestellt (Meldung auf `onvista-bank.de`, gelesen am 27.12.2026), die Anmeldeadresse leitet dorthin um; war nicht in `MashupChecker` eingetragen, Code seit 1.0.25 entfernt                                                                                                                                                                                                        |

Überweisungen (`WebPush` von ING, N26 und Openbank) kennen die Empfängerprüfung (Verification of Payee, Pflicht im Euroraum seit
09.10.2025) nicht: Im Code gibt es dafür keine Stelle, seitdem ist keine Überweisung getestet. Wer eines dieser Institute anfasst, muss zuerst
klären, wie die Bank das Ergebnis der Prüfung anzeigt, und es vor der Freigabe weitergeben.

👍 von Nutzern bestätigt · 🔧 im Fork geändert, aber ungetestet · ❔ ungetestet · ❌ nicht mehr unterstützt

## Testvermerke

Nach Version geordnet.

- **Getestet (15.12.2026, Jameica 2.12 / Hibiscus 2.12.4 / Java 21):** Umstieg von
  `hibiscus.mashup` 0.9.48 + `finance.websync` 0.9.83 über den Ordner `updates/`: zwei Starts,
  altes Plugin entfernt, Konten unverändert, Sync-Backend von Hibiscus geladen. Im ersten
  (Übergangs-)Start meldet Hibiscus zusätzlich, dass `WebSynchronizeBackend` nicht geladen werden
  kann – das ist dort erwartet, weil Mashup in diesem Start absichtlich nicht startet.
- **Getestet (15.12.2026):** Umsatzabruf PayPal (NVP-API über HtmlUnit, ohne Browser) – fehlerfrei,
  auch nachdem alle Add-ons `hibiscus.scripting.*` deinstalliert waren (HtmlUnit kommt aus `lib/`).
  Ein weiteres Update derselben Version 1.0.0 über „Manuell aktualisieren…“ hat funktioniert.
- **N26 (1.0.1):** Der Abruf brach seit August 2025 ab, weil N26 den Button „CSV herunterladen“ in
  „Herunterladen“ umbenannt hat. 1.0.1 sucht den Button über `data-testid='download-csv-submit-button'`.
  **Von einem Forennutzer bestätigt (15.12.2026):** Abruf funktioniert wieder.
- **Volkswagen Bank (1.0.2):** `banking.vwfs.de/PBODE-FE-UI` leitet seit August 2026 auf die Werbeseite
  `www.vwfs.de` um. 1.0.2 nutzt `https://banking.volkswagenbank.de/#/login` und `…/#/accountoverview`
  (Formularfelder dort unverändert, am 15.12.2026 geprüft). **Ungetestet** (kein VW-Bank-Zugang);
  ein Forennutzer meldet Erfolg mit derselben Änderung. Ob Audi/Skoda/Seat Bank dieselbe Adresse
  nutzen, ist offen. Das Demokonto (`banking.vwfs.de/demokonto`) gibt es nicht mehr.
- **N26 (1.0.4):** Englische Buchungstypen werden übersetzt (`Presentment` → Kartenzahlung,
  `Direct Debit` → Lastschrift, `Credit/Debit Transfer` → Gutschrift bzw. Überweisung). Vorher stand
  bei Kartenzahlungen „Presentment“ in Art und Verwendungszweck. Weil Hibiscus doppelte Umsätze über
  eine beim Anlegen gespeicherte Prüfsumme aus u. a. Art und Verwendungszweck erkennt, passt der
  N26-Abruf vorhandene Umsätze des Kontos einmalig an (Art, Verwendungszweck, Prüfsumme –
  `N26Altbuchungen`). **Ungetestet** mit echtem N26-Konto; vorher Backup anlegen.
- **N26 (1.0.25):** Die Download-Seite zeigt das Formular manchmal erst nach dem Rest der Seite. `WebPull.getTransData`
  suchte `#start-date-picker` nur einmal und brach dann ab; jetzt wartet es bis zu 30 Sekunden auf beide Datumsfelder.
- **Nightly-Änderungen (1.0.5):** DKB-VISA, Hanseatic Bank, Miles & More, Bank of Scotland und
  Barclays Tagesgeld sowie die allgemeinen Selenium-Verbesserungen sind aus den Nightlies übernommen,
  aber **ungetestet** (kein Zugang). Nicht übernommen: Firefox für DKB-VISA (Firefox ist im Fork
  entfernt), BrowserUp 3 bei Santander (dort CDP), archivierte Institute.
- **Bibliotheken aus der Basis (1.0.6):** Guava aus Hibiscus und commons-logging aus Jameica.
  Lokal getestet mit genau diesen Jars statt der eigenen: HtmlUnit-Abruf, Selenium mit headless
  Chrome, `WebDriverWait`/`ExpectedConditions` samt `and`/`or` (nutzen Guavas `Function` und `Joiner`).
  Falls Hibiscus Guava einmal nicht mehr mitliefert, muss es wieder ins Plugin.
- **Neue Bibliotheksversionen (1.0.7):** Kompiliert ohne Codeänderung außer `ZipFileUtils`. Lokal
  getestet mit Guava/commons-logging aus der Basis: HtmlUnit-Abruf, Selenium 4.55 mit headless Chrome,
  `WebDriverWait`/`ExpectedConditions`. **In Jameica getestet (15.12.2026, Jameica 2.12.0 / Java 21):**
  Update 1.0.6 → 1.0.7, Java-Prüfung (min. 17), PayPal-Abruf über HtmlUnit 5.9 – fehlerfrei. **Ungetestet:** Bankseiten der Browser-Institute mit
  Selenium 4.55 und HtmlUnit 5.9, Excel-Import über POI 6 (Bank of Scotland, Barclays-Kreditkarte).
- **Getestet (16.12.2026, Jameica 2.14.0 / Hibiscus 2.14.0 / Java 21):** 1.0.8 startet nach dem
  Update von Jameica und Hibiscus ohne Fehler; Umsatzabruf PayPal fehlerfrei. Build, Unit-Tests und
  Bibliotheksprüfung laufen auch lokal gegen 2.14.0. Browser-Institute unter 2.14 noch ungetestet.
- **Getestet (16.12.2026, Jameica 2.14.0 / Hibiscus 2.14.0 / Java 21):** 1.0.11 mit den Korrekturen aus
  1.0.10 (u. a. Saldo-Abgleich in `DataWorker`, PayPal-Rechnungsnummer): Umsatzabruf PayPal fehlerfrei, Saldo
  übernommen, keine Warnungen im Protokoll. Der Abruf brachte keine neuen Umsätze – der Saldo-Abgleich mit neuen
  Umsätzen ist damit noch nicht geprüft.
- **Getestet (16.12.2026, Jameica 2.14.0 / Hibiscus 2.14.0 / Java 21):** 1.0.12 (Stand vor der easybank-Anpassung) startet nach dem Update ohne
  Fehler; Menüpunkt _Mashup → Diagnose-Bericht kopieren_ ohne Fehler, Umsatzabruf PayPal fehlerfrei, keine
  Warnungen des Plugins im Protokoll. Nicht geprüft: der neue Hinweis bei Abruffehlern (erscheint nur bei einem
  Fehler), die Browser-Institute und die easybank-Anpassung.
- **Nicht in Jameica geprüft (16.12.2026):** 1.0.13 – Build mit allen Prüfwerkzeugen (259 Unit-Tests,
  Bibliotheksprüfung, SpotBugs, PMD, CPD, ArchUnit) und beide Läufe auf GitHub Actions sind grün, das ZIP wurde
  aber nicht eingespielt und kein Bankabruf gestartet. Damit sind die neuen Menüpunkte _Fehler melden_ und
  _Support (Forum)_, die Meldung überflüssiger Add-ons beim Start, die Selenium-Herkunft im Diagnose-Bericht,
  `docs/FAQ.md` im ZIP und der Windows-7-Hinweis (Issue #20) ungetestet; easybank (Issue #19) hat der Nutzer
  bestätigt, siehe der nächste Punkt. Zuletzt in Jameica geprüft: Entwicklungsstand von 1.0.25 mit PayPal (31.12.2026).
- **Von einem Nutzer bestätigt (16.12.2026):** easybank / Barclays-Kreditkarte mit 1.0.13 – „es läuft jetzt
  problemlos durch“ ([#19](https://github.com/ajoe/hibiscus.mashup/issues/19)). Die in 1.0.12 angepasste Anmeldung
  (Warten auf ein bedienbares Benutzername-Feld) und die TAN-Eingabe (Feld zur Laufzeit gesucht) funktionieren
  also an der neu gestalteten Seite. Genannt sind Linux, Jameica 2.12.0, Hibiscus 2.12.4 und OpenJDK 25. Ob der Nutzer die
  überflüssigen Add-ons `hibiscus.scripting.*` vorher deinstalliert hatte, ist nicht gemeldet – der Abruf hat in
  jedem Fall funktioniert. Nicht bestätigt: Barclays Tagesgeld.
- **1.0.14 und 1.0.15 (17.12.2026):** Build mit allen Qualitätswerkzeugen lokal und in GitHub Actions gegen die
  aktuelle Basis und die Mindestversion grün. Nicht geprüft: DKB-VISA und Advanzia (kein Zugang; die Änderungen
  beruhen auf den Protokollen aus Issue [#1](https://github.com/ajoe/hibiscus.mashup/issues/1) bzw.
  [#2](https://github.com/ajoe/hibiscus.mashup/issues/2) und den öffentlich erreichbaren Seiten).
- **Von einem Nutzer bestätigt (17.12.2026):** DKB-VISA mit 1.0.15 – Abruf funktioniert
  ([#1](https://github.com/ajoe/hibiscus.mashup/issues/1)). Damit sind das Warten auf die Anti-Roboter-Prüfung
  (Friendly Captcha, 1.0.14) und die Auswahl „DKB-App“ im Popup „Authentifizierung“ (1.0.15) bestätigt. Umgebung
  nicht genannt. Advanzia bleibt ungeprüft.
- **Installation aus dem Plugin-Repository (17.12.2026):** 1.0.15 lässt sich in Jameica aus
  `https://ajoe.github.io/hibiscus.mashup/` installieren, seit das ZIP auf GitHub Pages liegt (Workflow aus 1.0.16).
- **1.0.16 (18.12.2026):** Build mit allen Qualitätswerkzeugen (270 Unit-Tests) lokal und in GitHub Actions gegen
  die aktuelle Basis und die Mindestversion grün. Nicht geprüft: Advanzia (kein Zugang; die Änderung beruht auf dem
  Protokoll aus Issue [#2](https://github.com/ajoe/hibiscus.mashup/issues/2)). Kein Test von 1.0.16 in Jameica vor
  dem Release.
- **Installation aus dem Plugin-Repository (18.12.2026):** 1.0.16 lässt sich in Jameica aus dem signierten
  Repository `https://ajoe.github.io/hibiscus.mashup/` installieren.
- **Von einem Nutzer bestätigt (20.12.2026):** Volkswagen Bank (Tagesgeld) mit 1.0.17-test3 – Komplettabruf über rund
  15 Monate funktioniert, alle Umsätze kamen an ([#27](https://github.com/ajoe/hibiscus.mashup/issues/27)). Umgebung:
  Windows 11, Jameica und Hibiscus 2.15.0-nightly, Java 21, Browser sichtbar gestartet. Damit ist auch das Starten
  des Browsers über `BrowserFactory` mit Chrome unter Windows bestätigt.
- **Von zwei Nutzern bestätigt (20.12.2026):** neues Kundenportal mit 1.0.17-test3
  ([#25](https://github.com/ajoe/hibiscus.mashup/issues/25)) – Saldo samt Vorzeichen, Umsätze der letzten 6 Monate und
  Abmelden stimmen, bei gebührenfrei.de und bei der Advanzia-Kreditkarte (Windows 11, Jameica 2.15.0-nightly, Java 21).
  Fehler: Abgelehnte Umsätze wurden mit übernommen; der Filter in 1.0.17-test4 ist am 21.12.2026 bestätigt. Anmeldung über
  `id.advanzia.com` mit mobileTAN damit ebenfalls bestätigt ([#2](https://github.com/ajoe/hibiscus.mashup/issues/2)).
- **Von zwei Nutzern bestätigt (23.12.2026):** DKB-VISA mit 1.0.18-test2 ([#31](https://github.com/ajoe/hibiscus.mashup/issues/31)) und mit 1.0.18-test3
  ([#26](https://github.com/ajoe/hibiscus.mashup/issues/26), Abruf am Konto bei ausgeschalteten Sync-Optionen, Windows 11, Jameica 2.15.0-nightly, Java 21).
- **1.0.18 (23.12.2026):** Build mit allen Qualitätswerkzeugen (301 Unit-Tests) grün. Nicht geprüft: Wartezeit des Plugins über
  30 Minuten hinaus (erst nach 1.0.18-test3 angehoben), Santander (kein Zugang). Kein Test von 1.0.18 in Jameica vor dem Release.
- **1.0.19, PR 36 und PR 37 (Angaben des Autors corux, eigenes Konto, vor den Ergänzungen zu Fehlern, Vormonat und Gegenprobe):**
  gebührenfrei.de mit Fremdwährungen und PDF-Rechnungen sowie Advanzia-Tagesgeld; Anmeldung, Saldo, Umsätze und Abmelden fehlerfrei.
  Nicht geprüft: Advanzia-Kreditkarte, free.at, mehrere Karten, Zinsen und Steuer beim Tagesgeld.
- **1.0.19 (27.12.2026):** Build mit allen Qualitätswerkzeugen (376 Unit-Tests) grün. Mit Testversionen von Nutzern bestätigt: Santander Giro
  und Tagesgeld, Ayvens Bank, Advanzia-Saldo. Nicht geprüft: Raisin-Umsatzdatei, easybank Tagesgeld, die Ergänzungen zu PR 36 und PR 37,
  ältere Umsätze der Santander-Kreditkarten (PDF, fehlen noch) sowie Fehlerfenster und Rundgang in einem laufenden Jameica.
  Kein Test von 1.0.19 in Jameica vor dem Release.
- **Von einem Nutzer bestätigt (27.12.2026):** easybank Tagesgeld mit 1.0.19 ([#35](https://github.com/ajoe/hibiscus.mashup/issues/35)) – Abruf läuft durch,
  alle Umsätze kamen an. Festgeld nicht genannt.
- **Von einem Nutzer bestätigt (27.12.2026):** Bank of Scotland Tagesgeld mit 1.0.20-test2 ([#38](https://github.com/ajoe/hibiscus.mashup/issues/38)) – Kontostand, Umsätze
  samt Zinsen und Steuern, keine Doppelten. Advanzia-Anmeldung per App mit 1.0.20-test3 ([PR #39](https://github.com/ajoe/hibiscus.mashup/pull/39)), noch mit „OK“-Fenster.
- **1.0.21 (27.12.2026):** enthält 1.0.20, das nur als Testversion erschien. Build mit allen Qualitätswerkzeugen (404 Unit-Tests) grün.
  Nicht geprüft: Santander-Kreditkartenabrechnungen, selbstschließendes Fenster zur Advanzia-App mit echtem Konto, Consors Finanz, Browserstart
  unter Windows und Linux. Kein Test von 1.0.21 in Jameica vor dem Release.
- **1.0.22 (28.12.2026):** Logos und Namen für umbenannte Banken aktualisiert (Ayvens Bank, Raisin, easybank, Nexent Bank, ING, Santander Consumer Bank).
  Neue Logos in Root und HiDPI-Verzeichnissen (150/, 200/, 300/) ersetzt. Bei ING und Santander änderte sich nur der Name, nicht das Logo (ING folgte in 1.0.25). Namen in InstitutOptions und Collector mit `// Fork 1.0.22` markiert.
  Der Kurzname ist auch Teil des Schlüssels gespeicherter Passwörter. Wer ein Institut umbenennt, trägt den alten Namen in `PasswortSchluessel` ein;
  `PasswortSchluesselTest` meldet es sonst.
  Neu: C24 Bank mit QR-Code Login über Banking-App (Fork 1.0.22), ungetestet mangels Testzugang.
  Bank of Scotland (Kontostand „-“, Datum mit altem POI-Add-on, [#38](https://github.com/ajoe/hibiscus.mashup/issues/38)) am Nachbau mit Chrome 159 in sechs Fällen geprüft und am
  28.12.2026 von einem Nutzer mit echtem Konto und `hibiscus.scripting.poi` 5.3.0 bestätigt. Einige schon gespeicherte Umsätze kamen bei ihm mit anderem Verwendungszweck erneut an.
  Außerdem: Lizenzdokumentation (URHEBER.md, lib/*_info.xml) und „Über“-Dialog (InfoDialog) angepasst. Build mit allen Qualitätswerkzeugen grün.
- **1.0.23 (28.12.2026), C24 Bank:** am Nachbau mit Chrome 159 geprüft: späte Kontolinks, Klick ohne Wirkung, langsame Seite, späte Umsätze, langsames Nachladen,
  typografisches Minus, nicht lesbarer Betrag, falsche Kontonummer, Folgeabruf, Anmeldung und Abmeldung. Der Nachbau folgt den Selektoren der Vorlage. 1.0.23-test1
  von cinatic mit echtem Konto bestätigt (Linux, Java 21). Der erste Abruf scheiterte dort an einer Zeitüberschreitung beim Laden des Selenium Managers, der zweite klappte;
  seither wird das Laden wiederholt. Nicht geprüft: mehrere Konten, die Adresse zum Abmelden, Beschriftung vorgemerkter Umsätze.
  Die Wiederholung beim Laden und die kürzere Wartezeit am Ende der Umsatzliste kamen erst nach der Testversion dazu (nur Unit-Test bzw. Nachbau). Kein Test
  von 1.0.23 beim Maintainer in Jameica vor dem Release.
- **1.0.24 (30.12.2026):** Mit Testversionen (test1 bis test13) von Nutzern bestätigt: Ikano Bank, Santander-Kreditkarten, C24-Abmeldung, Consors Finanz, TF Bank (Kreditkarte),
  Bank Norwegian (Sparkonto nur Kontostand), Bausparkasse Schwäbisch Hall, Ayvens Bank mit 8-stelligem SMS-Code. Nicht mit echtem Zugang geprüft: Trade Republic, Amazon VISA, BBVA,
  Revolut Business, einzelne Raisin-Anlagen, American Express per CSV (bestätigt am 02.01.2027), TF Bank Tagesgeld, Akbank, easybank-Knopf „Weiter“. Trade Republic, Amazon VISA und BBVA kamen erst nach
  test13 dazu und waren in keiner Testversion. Kein Test von 1.0.24 beim Maintainer in Jameica vor dem Release.
- **1.0.25 (31.12.2026):** PayPal beim Maintainer mit dem Entwicklungsstand geprüft, N26 mit 1.0.25-test3 von einem Nutzer (ohne neue Umsätze). Die zweite
  TAN-Abfrage der easybank-Kreditkarte wurde noch am 31.12.2026 mit 1.0.25 von zwei Nutzern bestätigt. Nicht mit echtem Zugang
  geprüft: Bank of Scotland (Excel-Auszug), BBVA und Bank Norwegian (gemeinsamer Ablauf `BrowserAbruf`),
  American Express und Raisin im Camouflage-Modus, Firefox. Kein Test von 1.0.25 beim Maintainer in Jameica vor dem Release.
- **1.0.26 (31.12.2026):** easybank-Kreditkarte mit 1.0.26-test1 (langsame Umsatzseite) und Ikea Family Visa mit 1.0.26-test2 von je einem Nutzer bestätigt. test2
  enthielt auch schon den Wegfall der Mashup-Datenbank. Kein Test von 1.0.26 beim Maintainer in Jameica vor dem Release.
- **1.0.27 (31.12.2026):** C24-Pocket, DWS Altersvorsorge (Anmeldung, Gesamtwert, Bestand, Verwaltungskosten) und die Frage nach der Kontoart im Kontoassistenten vom
  Maintainer mit Entwicklungsständen in Jameica bestätigt. Nicht mit echtem Zugang geprüft: Trade Republic (Gemeinschaftskonto, App-Freigabe nach dem Code,
  erneute Code-Eingabe, Zuordnung über die Kontonummer), Käufe bei der DWS und die Hanseatic Bank nach dem Refactoring.
- **1.0.28 (noch nicht veröffentlicht):** Passwort-Alias `openbank → santander` in `PasswortSchluessel` ergänzt, damit gespeicherte Passwörter nach der Umbenennung von Santander zu Openbank weiter gefunden werden. `PasswortSchluesselTest` in einer isolierten Arbeitskopie grün (2 Tests).

**Zeichensatz des Protokolls (1.0.24):** Jameica schreibt `jameica.log` im Zeichensatz des Systems, der Bericht las es immer als UTF-8. Umlaute waren dann
unleserlich, und Namen mit Umlauten hätte `DiagnoseMaskierung` nicht erkannt. `DiagnoseSammler.zeilen` liest jede Zeile als UTF-8 und, wenn das nicht passt, als
Windows-1252.

### Noch offen

- **Browser-Institute:** Bestätigt sind bisher nur easybank (1.0.13), DKB-VISA (1.0.15, 1.0.17 und Testversionen von 1.0.18), Volkswagen Bank und Advanzia/gebührenfrei.de (1.0.17-test3, siehe oben). Besonders zu prüfen: Start über `BrowserFactory`
  (Chrome und Edge), das erste Nachladen des Selenium Managers (1.0.9, auch ohne Zugang zu Maven Central),
  Camouflage-Modus, der neue Netzwerk-Mitschnitt bei Santander und die TAN-/Captcha-Dialoge.

### Sonstiges

- Der Menüpunkt „FAQ - Häufige Fragen und Antworten“ (bis 1.0.13 „Ursprüngliche Projektseite (FAQ)“) öffnet seit
  1.0.14 die Fork-FAQ <https://github.com/ajoe/hibiscus.mashup/blob/main/docs/FAQ.md> statt der
  Website-FAQ auf derrichter.de. Daneben gibt es
  (ab 1.0.8) den Menüpunkt „Projektseite auf GitHub“, der https://github.com/ajoe/hibiscus.mashup/ öffnet,
  und (ab 1.0.13) „Fehler melden“ (Issue-Liste https://github.com/ajoe/hibiscus.mashup/issues) sowie
  „Support (Forum)“ (https://homebanking-hilfe.de/forum/index.php?f=33). Der „Über“-Dialog verlinkt
  ebenfalls die GitHub-Seite des Forks und nennt, bis zu welcher Version Sebastian Richter die
  Original-Plugins entwickelt hat (Hibiscus.Mashup 0.9.48 bzw. Finance.Websync 0.9.83).
- Die mitgelieferten Bibliotheken sind seit 1.0.7 auf dem Stand vom 15.12.2026 (siehe „Bibliotheken“); neue Versionen meldet Dependabot.
- Das Plugin-ZIP im GitHub-Release ist nicht signiert; im Plugin-Repository ist es seit 1.0.16 signiert
  (siehe „Signatur des Plugin-Repositorys“). Die Installation aus dem signierten Repository ist in Jameica
  bestätigt (17.12.2026); nicht gegen die Mindestversion 2.12.0 getestet.
- Bis 1.0.24 war das ZIP durch die mitgelieferten Bibliotheken rund 32 MB groß (war bis 1.0.8 rund 48 MB; 1.0.9 hat
  zuerst die Programmteile des Selenium Managers für vier Betriebssysteme, 10,9 MB, auf das Nachladen beim
  ersten Browser-Abruf umgestellt – siehe „Selenium Manager im Build“ – und danach `htmlunit-websocket-client`,
  `jsoup`, `commons-validator` und `word-wrap`/`guava-mini` entfernt, zusammen 2,9 MB). 1.0.25 hat Apache POI samt
  Begleitbibliotheken (siehe „Eigener .xlsx-Leser“) und `commons-compress` entfernt, das Release ist rund 16 MB groß.
- Geprüft, aber nicht gemacht: `org.jetbrains:annotations` (30 kB) bleibt, weil 351 Selenium-Klassen auf
  `org.jetbrains.annotations.ApiStatus$Internal` verweisen und die Bibliotheksprüfung jede Lücke meldet;
  `opencsv` (237 kB) und `org.json` (89 kB, PayPal-Antworten) durch andere Bibliotheken zu ersetzen würde
  zwei Stellen mit echten Bankantworten betreffen, die ohne Kontozugang nicht prüfbar sind; HtmlUnit durch
  etwas Schlankeres zu ersetzen passt nicht, weil 28 Dateien `org.htmlunit` importieren.
