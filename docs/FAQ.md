# Häufige Fragen (FAQ) zum Fork „Hibiscus Mashup (inkl. Finance.Websync)"

Diese Datei ist eine **gekürzte, aktualisierte Übernahme** der FAQ der ursprünglichen
Projektseite [hibiscus-mashup.derrichter.de](https://hibiscus-mashup.derrichter.de/)
(FAQ-Bereich, aufgerufen am 16.12.2026). Sie ist bewusst **nicht** eine 1:1-Kopie: Einträge,
die für den Fork nicht mehr gelten, sind als „entfällt" oder „ersetzt" markiert; Details zu
Installation, Umstieg, Institute und Lizenz stehen im [README](../README.md), Bauen und die Technik des
Plugin-Repositorys in [ENTWICKLUNG.md](../ENTWICKLUNG.md); beides wird hier nicht dupliziert.

> **Hinweis zu dieser Datei:** Die Inhalte beruhen auf den FAQ-Beiträgen des Originalprojekts
> und sind teils **paraphrasiert bzw. adapted** (u. a. weil sich durch den Fork Voraussetzungen,
> Menüpunkte und Unterstützungswege geändert haben; die Website-FAQ ist nicht Teil des aus dem
> Bytecode rekonstruierten Quelltexts und daher nicht durch ihn gedeckt). Der Fork-Text ist nicht
> Original-Quelltext des Projekts. Alle Inhalte unterliegen der CC BY-NC-ND 4.0 mit der Freigabe
> von Sebastian Richter vom 04.12.2026: Weitergabe nur unentgeltlich und nicht kommerziell,
> mit Urhebernennung (siehe [LICENSE.md](../LICENSE.md) und [URHEBER.md](../URHEBER.md)).

## Ursprung und Urheber

Die folgende Tabelle dokumentiert den Ursprung der Inhalte nach dem Muster von
[`Freigabe-Sebastian-Richter-2026-12-04.md`](Freigabe-Sebastian-Richter-2026-12-04.md).

| was | wo | Autor/Urheber | Datum | abgerufen |
|---|---|---|---|---|
| FAQ der Website (allgemeine Einträge, Handhabung, PayPal, Fehlermeldungen) | <https://hibiscus-mashup.derrichter.de/> | Sebastian Richter (ursprünglicher Hauptentwickler, siehe [URHEBER.md](../URHEBER.md)) | laufend; Abrufstand 16.12.2026 | 16.12.2026 |
| Freigabe zur Weiterentwicklung im Fork (CC BY-NC-ND 4.0, nicht kommerziell, mit Urhebernennung) | Forenbeitrag derrichter.de | Sebastian Richter | 04.12.2026 | [Freigabe-Sebastian-Richter-2026-12-04.md](Freigabe-Sebastian-Richter-2026-12-04.md) |

Die Website-FAQ ist weiterhin über derrichter.de erreichbar; der Menüpunkt „FAQ - Häufige Fragen und Antworten"
(bis 1.0.13 „Ursprüngliche Projektseite (FAQ)") im Mashup-Menü von Jameica zeigt seit 1.0.14 auf
diese Fork-FAQ (<https://github.com/ajoe/hibiscus.mashup/blob/main/docs/FAQ.md>). **Ersetzt:** Der Support über das frühere Community-Forum
(`scripting-forum.derrichter.de`) ist eingestellt. Der Fork bietet stattdessen die
GitHub-Issues des Forks (Menüpunkt „Fehler melden", ab 1.0.13) und das externe
homebanking-hilfe-Forum (Menüpunkt „Support (Forum)", ab 1.0.13); Details im
[README](../README.md). Die alten Foren-Einträge der Website-FAQ sind hier nur noch als
„ersetzt" geführt (Abschnitt „Früher Support – heute GitHub und Forum").

## Früher Support – heute GitHub und Forum

Die Website-FAQ enthielt zwei Einträge zum Community-Forum:

* **Forum-Menü-Platz** (Website-ID 97) – *ersetzt:* Das Community-Forum
  `scripting-forum.derrichter.de` ist eingestellt. Der Menüpunkt „Online-Supportforum" entfällt
  damit; seit 1.0.13 gibt es stattdessen die Menüpunkte „Fehler melden" (Issue-Liste auf GitHub)
  und „Support (Forum)" (das homebanking-hilfe-Forum, das auch dieses Plugin behandelt).
* **Die Antwort** (Website-ID 98) – *ersetzt:* Die forumbezogene Hilfe/Kommunikation läuft heute
  über die GitHub-Issues des Forks und das externe homebanking-hilfe-Forum.

Heute gelten dafür die GitHub-Issues des Forks:

* **Fehlermeldung / Problem beim Abruf:** Issue-Vorlage „Fehler beim Abruf"
  (`.github/ISSUE_TEMPLATE/fehler.yml`, Menüpunkt „Fehler melden"). Am meisten hilft der
  **Diagnose-Bericht** (ab 1.0.12, Menü „Diagnose-Bericht kopieren"). Bitte die dort geforderten
  Angaben machen; in Logs, Issues und Tests **keine persönlichen Daten** (Namen, IBANs,
  Kartennummern, Beträge, Zugangsdaten) posten.
* **Abruf funktioniert / Instituts-Status:** Issue-Vorlage „Abruf funktioniert"
  (`.github/ISSUE_TEMPLATE/abruf-funktioniert.yml`). Damit lässt sich melden, dass ein Institut
  nach einer Änderung mit echten Zugängen arbeitet; der Maintainer pflegt daraus den
  Abschnitt „Stand der Institute" im [README](../README.md).

Die Website-FAQ verweist in ihrer Fußzeile weiterhin auf das (jetzt tote) Forum und erklärt,
E-Mail-Support werde nicht beantwortet – der offizielle Weg ist der GitHub-Issue des Forks.

Der Hinweis in den Fehlermeldungen des Sync-Jobs verweist seit 1.0.12 nicht mehr auf das alte
Support-Forum und das „Rundum-Sorglos-Paket", sondern auf die GitHub-Seite des Forks: die
neueste Version unter Releases, eine Suche in den Issues und der **Diagnose-Bericht**
(`DiagnoseBericht.HINWEIS_BEI_FEHLER`, Menü „Diagnose-Bericht kopieren"). Fehlermeldungen der
Institute, die noch „das Forum" nennen, meinen damit die GitHub-Seite des Forks.

## Allgemeine Informationen

### Systemvoraussetzungen und notwendige Komponenten

*Mindestvoraussetzung ist ein Desktop-PC oder Notebook/Laptop* (eine Version für Tablets oder
Mobilgeräte wird nicht angeboten und ist nicht geplant). Dieses muss keine großen Anforderungen
erfüllen; als Betriebssysteme werden alle gängigen wie Windows, macOS, Linux oder z. B. FreeBSD
unterstützt.

Als Hauptplattform wird **Jameica** benötigt, auf dem die Banking-Software aufbaut. Für die
grundsätzliche Funktion ist als Haupt-Plugin **Hibiscus** für Jameica erforderlich.

**Aktuell (Fork):** Alle Java-Bibliotheken sind im Plugin enthalten oder kommen aus Jameica bzw.
Hibiscus – **zusätzliche Plugins sind nicht mehr nötig** (die alten Add-ons
`hibiscus.scripting.*` entfallen; ab 1.0.7 sollten sie deinstalliert werden). Die maßgebliche
Tabelle steht im [README → Voraussetzungen für den Bank-Abruf](../README.md#voraussetzungen-für-den-bank-abruf):

| Komponente | nötig? | wofür |
|---|---|---|
| Jameica ≥ 2.12.0 mit Java ≥ 17 | **ja** | Plattform (ab 1.0.7; HtmlUnit 5 und POI 6 brauchen Java 17, Jameica selbst seit 2.12) |
| Hibiscus ≥ 2.12.0 | **ja** | Konten, Umsätze; liefert auch Guava und PDFBox mit |
| Google Chrome **oder** Microsoft Edge | **ja** bei Browser-Instituten | der eigentliche Browser; fehlt beides, lädt Selenium Manager „Chrome for Testing" von Google |
| `hibiscus.scripting.selenium`, `.htmlunit`, `.poi`, `.chromedriver` | **nein** | stecken jetzt im Plugin bzw. werden durch Selenium Manager ersetzt |
| `hibiscus.scripting.browserupproxy`, `.geckodriver`, `.phantomjsdriver`, `.pdfbox` | **nein** | nicht mehr verwendet |
| Suresse Direkt Bank | – | braucht keinen Browser (JSON-API) |

Die Website-FAQ nannte noch „Java (JRE) … mindestens Version 8 Update 221+" und „zwei zusätzliche
Plugins" – **entfällt/ersetzt**: Der Fork verlangt Java ≥ 17 (Jameica ≥ 2.12.0) und braucht keine
zusätzlichen Plugins mehr.

### Umstieg von den originalen Einzel-Plugins

Der Umstieg von den getrennten Original-Plugins (Hibiscus Mashup + Finance.Websync) auf den
gemeinsamen Fork läuft **ohne Migration der Daten** – Jameica und Hibiscus halten die Konten und
Umsätze. Der genaue Ablauf steht im [README → Umstieg für bestehende Nutzer (Migration)](../README.md#umstieg-für-bestehende-nutzer-migration).

Die Website-FAQ verwies damals auf das „Rundum-Sorglos-Paket" – **ersetzt:** Das Paket gibt es
für den Fork nicht mehr; Bezugsquelle ist das **eigene Plugin-Repository** des Forks (siehe
[README → Installation über das Plugin-Repository](../README.md#installation-über-das-plugin-repository-empfohlen)).

### Neues non-HBCI-Konto anlegen

So legt man ein Konto für ein Institut an, das Hibiscus „non-HBCI" (nicht im Hibiscus-Standard
enthalten) ist: In Jameica ein neues Konto anlegen und das Institut aus der Liste wählen; die
Zugangsdaten werden im Mashup-Hibiscus-Konto hinterlegt. Der Menüpunkt „Neues non-HBCI Konto
anlegen" ist im Mashup-Menü weiterhin vorhanden.

Die Website-FAQ nannte noch die Option „non-HBCI Plugins online suchen…", mit der man
zusätzliche Institut-Plugins nachlud – **entfällt:** Der Fork bringt alle Bibliotheken und
Institute mit; es werden keine Zusatz-Plugins mehr geladen oder benötigt.

### Abrufen eines non-HBCI-Kontos

Nach dem Anlegen und dem ersten Initial-Abruf ruft das Plugin die Umsätze automatisch ab. Welches
Institut mit welchem Verfahren (Screen-Scraping, API oder JSON) arbeitet und ob ein Abruf aktuell
geprüft ist, steht im [README → Stand der Institute](../README.md#stand-der-institute) – die
Institutsliste der Website-FAQ ist teils veraltet und wird dort nicht dupliziert.

### Zurücksetzen eines Kontos / neuer Komplettabruf

**Hinweis:** Vor jedem dieser Versuche sollte ein Backup existieren – Jameica erstellt dieses im
Normalfall automatisch.

Bei jedem non-HBCI-Konto gilt unabhängig vom aktuellen „Kontosaldo-Datum": enthält das Konto keine
Umsätze oder sind alle gelöscht, wird ein **Komplettabruf** aller verfügbaren Umsätze durchgeführt
(`DataWorker.isToDoFullSync`). Ab einem Komplett-Abruf bzw. nach dem ersten Initial-Abruf werden nur
die Umsätze seit der letzten Kontonsynchronisierung abgerufen; liegt die letzte Synchronisierung
mehr als 14 Tage zurück, wird der Abruf 14 Tage vor das letzte Datum gesetzt.

**Entfällt:** Die Website-FAQ beschrieb einen manuellen Reset über den Kontextmenü-Punkt
„Erweitert → Saldo und Datum zurücksetzen…". Diesen Menüpunkt gibt es im Fork **nicht** – der
Quelltext enthält kein Menü und keine Einstellung, die einen Reset auslöst (die Kontext-Flags
`ctx.konto.saldo.force` / `ctx.konto.umsatz.force` liest der Sync-Job nur; gesetzt werden sie im
Plugin nie). Der Komplettabruf läuft deshalb **nur automatisch** – wenn ein Konto kein
Kontosaldo-Datum hat oder keine Umsätze enthält (z. B. nach dem Löschen aller Umsätze in
Hibiscus). Wer alle Umsätze erneut abrufen möchte, löscht sie; der nächste Abruf ist dann
automatisch ein Komplettabruf.

Institute-spezifische Eigenheiten (z. B. der interne „Filter zurücksetzen"-Schritt beim
Santander-Scraping) behandelt das Plugin selbst; sie sind keine Bedienelemente für Nutzer.

## PayPal-Hilfe

### PayPal-API (aktuell relevant)

Die Website-FAQ hatte einen eigenen Eintrag „PayPal-API". Er ist **weiterhin gültig**; der Fork
ergänzt die Option **„API-Synchronisation aktivieren (kein ScreenScrapping)"** (in
`hibiscus/mashup/crossover/websync/institute/paypal/Collector.java` und `ApiCollector.java`,
Meta-Schlüssel `API-Synchronisation aktivieren (kein ScreenScrapping)`, Default `false`). Ist sie auf `true`, wird die klassische
NVP/SOAP-API statt des Screen-Scrapings verwendet. Die allgemeinen Hinweise zu den PayPal-Zugängen
stehen in [ENTWICKLUNG.md](../ENTWICKLUNG.md) (Abschnitt „Fehlerbehebung PayPal“).

Die Website-FAQ beschrieb den Weg, die API zu beantragen und die Signatur zu hinterlegen:

1. **API-Berechtigung beantragen** bei PayPal
   (<https://www.paypal.com/businessmanage/credentials/apiAccess>) – dort die
   „NVP/SOAP-API-Integration (klassisch)" wählen.
2. Die **API-Signatur (und den API-Benutzernamen/Passwort)** in der PayPal-Übersicht anzeigen und
   in den Hibiscus-Kontodaten (Meta) des Mashup-Kontos **manuell eintragen**.
3. Ist keine gültige Signatur hinterlegt bzw. die API nicht freigegeben, läuft der Abruf weiterhin
   über das Screen-Scraping der PayPal-Webseite.

Der Fork bietet zusätzlich ein **flexibel einstellbares Abruf-Intervall**, damit die API nicht
starr auf „einen Tag pro Abruf" festgelegt ist. Zur Einordnung der API-Grenzen aus der Website-FAQ:

* PayPal liefert pro Abruf **100 Transaktionen**. Übersteigt ein Zeitraum diese Zahl, kommt die
  Fehlermeldung `Fehler-Code: 11002: The number of results were truncated...` und **Hibiscus
  bricht ab** (die Umsätze werden nicht teilweise übernommen).
* **Abhilfe:** Das **Abruf-Intervall heruntersetzen** (z. B. auf „einen Tag"), damit kein
  Zeitraum mehr als 100 Transaktionen enthält.
* Ist der hinterlegte Wert leer oder keine Zahl, gibt es **keinen Fallback**: Der API-Abruf
  bricht dann ab (`ApiPull.getTransData` meldet „Das API-Abrufintervall wurde nicht gesetzt"
  bzw. einen Lesefehler beim Einlesen des Wertes). Wer die API nutzt, sollte das Intervall
  bewusst setzen.

Die technischen Einzelheiten der API-Synchronisation (NVP/SOAP, Signaturen, Intervall-Logik) sind
im Code (`hibiscus/mashup/crossover/websync/institute/paypal/ApiCollector.java` und
`Collector.java`, `finance/websync/institute/paypal/ApiUtils.java` und `ApiPull.java`) und nicht
vollständig in der Website-FAQ abgebildet; für die PayPal-Behandlung maßgeblich ist [ENTWICKLUNG.md](../ENTWICKLUNG.md).

## Bekannte Fehlermeldungen (Website-FAQ, teils veraltet)

Die Website-FAQ hatte Einträge zu „Bekannte Fehlermeldungen". Für den Fork gelten folgende
Einschätzungen:

* **„Unlimited Strength Java Cryptography Extension"** (die alte Java-8-Restriktion, Website-ID
  94) – **entfällt:** Der Fork verlangt Java ≥ 17 (Jameica ≥ 2.12.0). Die alte „Unlimited
  Strength"-Datei für Java 8 ist für den Fork nicht nötig; die Java-Krypto ist seit Java 11+
  ohne policy-Datei unlimited. Der Hinweis der Website ist für den Fork nicht mehr anwendbar.
* **Fehlermeldungen zu Instituten, die „nur mit mobileTAN" laufen** (Advanzia, AK Bank,
  LeasePlan, Fidor): Die Website-FAQ listet diese Institute mit damaligen Einschränkungen
  (z. B. „nur mit mobileTAN", „Fidor: Kontoführung wird Ende 2023 eingestellt"). **Ersetzt:** Der
  maßgebliche, aktuelle Stand (welche Institute laufen, mit welcher TAN, was getestet ist) steht
  im [README → Stand der Institute](../README.md#stand-der-institute). Die Website-Liste ist
  veraltet und wird hier nicht dupliziert.
* **„non-HBCI Plugins online suchen…"** – siehe „Entfällt/ersetzt" (Abschnitt „Neues non-HBCI
  Konto anlegen").

Für konkrete Fehlermeldungen (Bank-Seite, Selenium, CSV/Export) gilt: Die genaue Meldung als
GitHub-Issue einreichen (Vorlage „Fehler beim Abruf", Menü „Fehler melden"), am besten mit dem
Diagnose-Bericht aus dem Menü „Diagnose-Bericht kopieren" (ab 1.0.12), damit der Maintainer sie
mit dem heutigen Institut-Stand prüfen kann.

## Stand der Institute (Verweis, keine Duplizierung)

Die Website-FAQ enthielt eine Liste der unterstützten Institute mit damaligem Stand. **Diese
Liste ist für den Fork veraltet** und wird bewusst nicht hierher kopiert. Der allein maßgebliche,
laufend gepflegte Stand steht im [README → Stand der Institute](../README.md#stand-der-institute).

## Quellen-Übersicht der übernommenen Website-Einträge

Zur Nachvollziehbarkeit, welcher Website-Eintrag in diese Datei geflossen ist und wie er bewertet
wurde (Abrufstand 16.12.2026):

| Website-ID | Website-Titel | Bewertung im Fork |
|---|---|---|
| 101 | (Einleitung/Übersicht der FAQ) | übernimmt der Fork-README |
| 75 | Systemvoraussetzungen und notwendige Komponenten | übernommen, adaptiert (Java 17, keine Zusatz-Plugins) |
| 77 | Neues non-HBCI-Konto | übernommen; „Plugins online suchen…" entfällt |
| 78 | Abrufen eines non-HBCI-Kontos | übernommen; Instituts-Status im README |
| 79 | Automatische und manuelle Updates | übernommen; „Rundum-Sorglos-Paket" ersetzt durch eigenes Repository |
| 93 | Zurücksetzen eines Kontos / Komplettabruf | übernommen, adaptiert (manueller Reset entfällt; nur automatischer Komplettabruf) |
| 94 | Unlimited Strength Java (Fehlermeldungen) | entfällt (Java 17+) |
| 95 | non-HBCI Plugins online suchen… (Fehlermeldungen) | entfällt/ersetzt (keine Zusatz-Plugins) |
| 96 | PayPal-API | übernommen, aktualisiert (Fork-Option + Truncation-Fakten) |
| 97 | Forum-Menü-Platz | ersetzt („Fehler melden" und „Support (Forum)" ab 1.0.13) |
| 98 | Die Antwort (Forum) | ersetzt (GitHub-Issues und homebanking-hilfe-Forum) |

Der Fork-Text dieser Datei ist adaptation/paraphrase der Website-Inhalte und unterliegt derselben
Lizenz und Freigabe wie der übrige Fork (CC BY-NC-ND 4.0, nicht kommerziell, mit Urhebernennung;
siehe [LICENSE.md](../LICENSE.md), [URHEBER.md](../URHEBER.md) und die
[Freigabe](Freigabe-Sebastian-Richter-2026-12-04.md)).
