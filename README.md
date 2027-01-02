# Hibiscus.Mashup (inkl. Finance.Websync) – ein Jameica-Plugin

> **Originalprojekt:** The Hibiscus-Mashup Project
> **Gründer und ursprünglicher Hauptentwickler:** Sebastian Richter
> **Ursprüngliche Projektseite:** https://hibiscus-mashup.derrichter.de/
> **Weiterentwicklung/Fork:** hibiscus.mashup-finance.websync
>
> Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.

Hibiscus.Mashup ruft Umsätze von Instituten ab, die Hibiscus nicht über HBCI/FinTS erreicht („non-HBCI“) –
etwa Kreditkarten, PayPal oder Tagesgeldkonten – und führt sie als Konten in Hibiscus. Dieser Fork vereint die
früheren Plugins `hibiscus.mashup` 0.9.48 und `finance.websync` 0.9.83 zu **einem** Plugin
(Version 1.0.x, aktuell 1.0.27); zusätzliche Add-ons sind nicht mehr nötig.

Weitere Hilfe: [Häufige Fragen (FAQ)](docs/FAQ.md) · für Entwickler: [docs/ENTWICKLUNG.md](docs/ENTWICKLUNG.md)

## Installation über das Plugin-Repository (empfohlen)

Am einfachsten wird das Plugin direkt in Jameica aus dem Plugin-Repository dieses Projekts installiert.
Neue Versionen bietet Jameica dann ebenfalls dort an.

1. _Empfohlen:_ vorher ein Backup anlegen (_Datei → Backups verwalten_).
2. In Jameica _Datei → Einstellungen → Plugins_ öffnen, auf **„Repositories bearbeiten…“** klicken und diese
   Adresse hinzufügen:

   ```
   https://ajoe.github.io/hibiscus.mashup/
   ```

3. Auf den Reiter **„Verfügbare Plugins“** wechseln, bei Bedarf oben das Repository auswählen und bei
   **Hibiscus.Mashup** auf **„Installieren…“** bzw. **„Aktualisieren…“** klicken.
4. Jameica zeigt beim ersten Mal das Zertifikat des Repositorys und fragt, ob es ihm vertrauen soll. Den
   Fingerabdruck mit dem in der [FAQ](docs/FAQ.md#zertifikat-des-plugin-repositorys) vergleichen und bestätigen.
   Bei der Installation prüft Jameica dann die Signatur des Plugins.
5. Jameica neu starten.

Wer vom alten Hibiscus.Mashup 0.9.48 umsteigt, beachtet bitte auch den
[Umstieg](#umstieg-für-bestehende-nutzer-migration).

**Ohne Repository:** `hibiscus.mashup-1.0.27.zip` unter
[Releases](https://github.com/ajoe/hibiscus.mashup/releases) herunterladen und unter _Datei → Einstellungen →
Plugins_ beim Eintrag **Hibiscus.Mashup** über **„Manuell aktualisieren…“** einspielen (bei einer
Erstinstallation „Plugin manuell installieren…“).

## Voraussetzungen für den Bank-Abruf

- **Jameica ab 2.12.0** mit **Java 17** oder neuer und **Hibiscus ab 2.12.0**.
- **Google Chrome, Microsoft Edge oder Firefox** für Institute, die über den Browser abgerufen werden. Bei
  `browser=auto` versucht das Plugin zuerst Chrome, dann Edge und dann Firefox; `browser=firefox` wählt Firefox
  direkt. Fehlen Chrome und Edge, lädt das Plugin „Chrome for Testing“. Fehlt Firefox, lädt es unter Linux und
  macOS die offizielle Version von Mozilla; unter Windows muss Firefox einmal manuell installiert werden.
  Windows 7 wird nicht unterstützt.
- Die früheren Add-ons **`hibiscus.scripting.*`** (selenium, htmlunit, poi, chromedriver …) braucht Mashup nicht
  mehr. Sie sollten unter _Datei → Einstellungen → Plugins_ deinstalliert werden – sie können sonst ältere
  Bibliotheken unterschieben. **Ausnahme:** Verlangt ein anderes Plugin ein Add-on (z. B. SyncusGnampfus oder
  hibiscus.syncNorthTommy das Add-on `hibiscus.scripting.htmlunit`), bleibt es installiert – siehe
  [FAQ](docs/FAQ.md#alte-add-ons-hibiscusscripting).

Der passende Treiber für den Browser wird automatisch ermittelt; dazu lädt das Plugin beim ersten Abruf einmalig
den Selenium Manager von Maven Central. Klappt das nicht (Firewall, Proxy), helfen `selenium.manager.url` oder
`SE_MANAGER_PATH` – siehe [FAQ → Browser, Treiber und Selenium Manager](docs/FAQ.md#browser-treiber-und-selenium-manager).
Der Browser läuft unsichtbar; zur Fehlersuche lässt er sich unter _Datei → Einstellungen → Mashup_ mit
„Browser sichtbar starten (zur Fehlersuche)“ sichtbar starten.

## Umstieg für bestehende Nutzer (Migration)

Es muss **nichts migriert** werden: Konten, Umsätze, Kontooptionen und Einstellungen bleiben erhalten.

1. Backup anlegen (_Datei → Backups verwalten_).
2. Neue Version über das [Plugin-Repository](#installation-über-das-plugin-repository-empfohlen) oder über
   **„Manuell aktualisieren…“** einspielen – nicht über „Plugin manuell installieren…“, das lehnt Jameica für ein
   installiertes Plugin ab.
3. **Jameica neu starten.** Mashup merkt das alte Plugin `finance.websync` zum Entfernen vor und bittet um einen
   weiteren Neustart; in dieser Sitzung bleibt es absichtlich inaktiv.
4. **Jameica ein zweites Mal starten** – danach läuft alles mit den bisherigen Konten.

Sonderfälle (Jameica im schreibgeschützten Programmordner, `finance.websync` vorher deinstallieren) und wo
welche Daten liegen: [FAQ → Umstieg](docs/FAQ.md#umstieg-von-den-originalen-einzel-plugins).

## Fehler melden

Fehler bitte als [Issue](https://github.com/ajoe/hibiscus.mashup/issues/new/choose) mit der Vorlage „Fehler beim Abruf“ melden und den
**Diagnose-Bericht** mitschicken:

1. Abruf wie gewohnt starten, bis der Fehler auftritt. Ab 1.0.19 erscheint ein Fenster mit dem Knopf **„Problem melden…“**
   (auch später: Menü **Mashup → Diagnose-Bericht**). Bei falschen Umsätzen ohne Fehlermeldung (ab 1.0.24): das Konto einzeln
   abrufen und danach den Bericht über das Menü öffnen.
2. Den Bericht **durchsehen**: IBAN, Beträge und Kontoinhaber sind verdeckt, andere Namen kann das Plugin übersehen.
3. **„Kopieren und neu melden“** öffnet das Formular auf GitHub mit Institut und Versionen. Dort den Bericht in das Feld
   „Diagnose-Bericht“ einfügen; von selbst gesendet wird nichts.

Hat eine Bank ihre Seiten ganz umgebaut, hilft außerdem ein
[Rundgang](docs/FAQ.md#rundgang-durch-umgebaute-bankseiten) (Menü _Mashup → Rundgang durch umgebaute Bankseiten…_).

**Kein Support-Paket posten** – es enthält Bildschirmfotos und Seiten der Bank mit Namen, IBAN und Umsätzen.
Mehr zu beidem: [FAQ → Diagnose-Bericht und Support-Paket](docs/FAQ.md#diagnose-bericht-und-support-paket).
Fragen zur Bedienung: [homebanking-hilfe-Forum](https://homebanking-hilfe.de/forum/index.php?f=33)
(Menü _Mashup → Support (Forum)_).

## Stand der Institute

Getestet werden kann nur mit eigenen Zugängen – vorhanden ist nur PayPal. Bitte melden, ob ein Abruf
klappt: [Issue](https://github.com/ajoe/hibiscus.mashup/issues/new/choose) mit der Vorlage „Abruf funktioniert“ bzw. „Fehler beim Abruf“.

Bezeichnungen und Reihenfolge entsprechen der [FAQ](docs/FAQ.md#banken-und-institute-im-einzelnen). Die
Versions- und Testgeschichte steht in [docs/ENTWICKLUNG.md](docs/ENTWICKLUNG.md#stand-der-institute-im-einzelnen).

| Institut                         | Stand                                     | Hinweise / FAQ                                                                                                                         |
| -------------------------------- | ----------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------- |
| Advanzia Bank                    | 👍 von Nutzern bestätigt                  | [Kundenportal und App-Anmeldung](docs/FAQ.md#advanzia-bank); free.at offen                                                             |
| Akbank                           | 👍 von einem Nutzer bestätigt             | [FAQ](docs/FAQ.md#akbank)                                                                                                              |
| Amazon VISA (Zinia)              | 🔧 ungetestet                             | [Einrichten](docs/FAQ.md#amazon-visa-zinia)                                                                                            |
| American Express                 | ❔ ungetestet                             | [CSV-Import](docs/FAQ.md#american-express-umsätze-aus-einer-csv-datei); Browser-Abruf oft blockiert                                    |
| Ayvens Bank                      | 👍 von einem Nutzer bestätigt             | [FAQ](docs/FAQ.md#ayvens-bank); früher LeasePlan Bank                                                                                  |
| Bank Norwegian                   | 👍 von einem Nutzer bestätigt             | [Kreditkarte und Sparkonto](docs/FAQ.md#bank-norwegian)                                                                                |
| Bank of Scotland                 | 👍 von zwei Nutzern bestätigt             | [nur Tagesgeld](docs/FAQ.md#bank-of-scotland)                                                                                          |
| Bausparkasse Schwäbisch Hall     | 👍 von zwei Nutzern bestätigt             | [Umstellung von Mahoe und mehrere Verträge](docs/FAQ.md#bausparkasse-schwäbisch-hall)                                                  |
| BBVA                             | 👍 von einem Nutzer bestätigt             | [nur Girokonto, höchstens 89 Tage](docs/FAQ.md#bbva)                                                                                   |
| C24 Bank                         | 👍 von Nutzern bestätigt                  | [QR-Code und Pockets](docs/FAQ.md#c24-bank)                                                                                            |
| Consors Finanz                   | 👍 von einem Nutzer bestätigt             | [neues Portal](docs/FAQ.md#consors-finanz)                                                                                             |
| DKB-VISA                         | 👍 von Nutzern bestätigt                  | [FinTS](docs/FAQ.md#dkb-visa-über-fints-abrufen) · [Anti-Roboter-Prüfung](docs/FAQ.md#dkb-visa-anti-roboter-prüfung-wird-nicht-fertig) |
| DWS Altersvorsorge               | ✅ getestet, außer Käufen                 | [Einrichten](docs/FAQ.md#dws-altersvorsorge); einzelne Fonds mit `hibiscus.depotviewer`                                                |
| easybank / Barclays              | 👍 von Nutzern bestätigt                  | [Kreditkarte und Tagesgeld; Festgeld offen](docs/FAQ.md#easybank--barclays)                                                            |
| gebührenfrei.de                  | 👍 von Nutzern bestätigt                  | [nur etwa 6 Monate; PDF-Rechnungen nicht gelesen](docs/FAQ.md#gebührenfreide)                                                          |
| Hanseatic Bank                   | 🔧 ungetestet                             | [im Fork angepasst](docs/FAQ.md#hanseatic-bank)                                                                                        |
| Ikano Bank                       | 👍 von einem Nutzer bestätigt             | [nur Fleks Horten Tagesgeld](docs/FAQ.md#ikano-bank)                                                                                   |
| Ikea Family Visa                 | 👍 von einem Nutzer bestätigt             | [E-Mail-Adresse und App-Freigabe](docs/FAQ.md#ikea-family-visa)                                                                        |
| Miles & More                     | 👍 über Hibiscus/FinTS bestätigt          | [Einrichten](docs/FAQ.md#miles--more); im Plugin nicht mehr wählbar                                                                    |
| N26                              | 👍 von einem Nutzer bestätigt             | [FAQ](docs/FAQ.md#n26); Überweisungen: [Empfängerprüfung ungetestet](docs/FAQ.md#überweisungen-und-die-empfängerprüfung)               |
| PayPal                           | ✅ getestet                               | [NVP-API einrichten](docs/FAQ.md#paypal)                                                                                               |
| Postbank                         | 🔧 ungetestet                             | [nur Kreditkarten im Plugin](docs/FAQ.md#postbank); Girokonten und laut Rückmeldung auch die Kreditkarte: FinTS in Hibiscus            |
| Raisin                           | 👍 von einem Nutzer bestätigt             | [einzelne Tages- und Festgelder ungetestet](docs/FAQ.md#raisin)                                                                        |
| Revolut Business                 | 🔧 ungetestet                             | [nur Geschäftskonten, API-Schlüssel](docs/FAQ.md#revolut-business)                                                                     |
| Openbank/Santander Consumer Bank | 👍 von Nutzern bestätigt                  | [Giro-, Tagesgeld- und Kreditkarten](docs/FAQ.md#openbank-santander-consumer-bank)                                                     |
| TF Bank                          | 👍 Kreditkarte von einem Nutzer bestätigt | [Tagesgeld ungetestet](docs/FAQ.md#tf-bank)                                                                                            |
| Trade Republic                   | 👍 von einem Nutzer bestätigt             | [Konto und Depot; Gemeinschaftskonto ungetestet](docs/FAQ.md#trade-republic)                                                           |
| BW-Bank                          | ❔ ungetestet                             | [FAQ](docs/FAQ.md#bw-bank)                                                                                                             |
| MercedesCard Visa                | ❔ ungetestet                             | [FAQ](docs/FAQ.md#mercedescard-visa)                                                                                                   |
| PAYBACK Visa                     | ❔ ungetestet                             | [FAQ](docs/FAQ.md#payback-visa)                                                                                                        |
| Nexent Bank                      | ❔ ungetestet                             | [früher Credit Europe Bank N.V.](docs/FAQ.md#nexent-bank)                                                                              |
| DAB BNP Paribas                  | ❔ ungetestet                             | [HtmlUnit-Konflikt möglich](docs/FAQ.md#dab-bnp-paribas)                                                                               |
| ING                              | ❔ ungetestet                             | [Saldo und Überweisungen](docs/FAQ.md#ing); [Empfängerprüfung ungetestet](docs/FAQ.md#überweisungen-und-die-empfängerprüfung)          |
| Suresse Direkt Bank              | ❔ ungetestet                             | [JSON-API, kein Browser](docs/FAQ.md#suresse-direkt-bank)                                                                              |
| Volkswagen Bank                  | 👍 von Nutzern bestätigt                  | [auch Audi/Skoda/Seat offen](docs/FAQ.md#volkswagen-bank); [Abrufzeitraum](docs/FAQ.md#volkswagen-bank-es-fehlen-umsätze)              |

### Nicht mehr unterstützt

| Institut                | Stand       | Hinweise / FAQ                                                                                  |
| ----------------------- | ----------- | ----------------------------------------------------------------------------------------------- |
| ADAC Visa, LBB Visa     | ❌ entfernt | Kreditkartengeschäft abgegeben; [Details](docs/FAQ.md#nicht-mehr-unterstützt)                   |
| Openbank S.A. (Spanien) | ❌ entfernt | anderes Online-Banking als die deutsche Openbank; [Details](docs/FAQ.md#nicht-mehr-unterstützt) |
| onvista bank            | ❌ entfernt | Geschäftsbetrieb eingestellt; [Details](docs/FAQ.md#nicht-mehr-unterstützt)                     |

Miles & More ist im Plugin nicht mehr wählbar, wird aber weiterhin von Hibiscus über FinTS abgerufen
([Einrichten](docs/FAQ.md#miles--more)).

✅ selbst getestet · 👍 von Nutzern bestätigt · 🔧 im Fork geändert, aber ungetestet · ❔ ungetestet · ❌ nicht mehr unterstützt

Alle Banken, auch mit fremden Add-ons (SyncusGnampfus, syncNorthTommy, depotviewer, PSD2):
[Tabelle im Jameica-Wiki](https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting)
Links zu allen bekannten Add-ons: [FAQ → Welche Add-ons für Hibiscus gibt es?](docs/FAQ.md#welche-add-ons-für-hibiscus-gibt-es-und-wo-bekomme-ich-sie)

## Was ist neu?

Siehe [Releases](https://github.com/ajoe/hibiscus.mashup/releases) und
[`ChangeLog.txt`](src/main/plugin/ChangeLog.txt) (liegt auch im Plugin-ZIP).

## Lizenz

Weitergabe und Veränderung nur **unentgeltlich und nicht kommerziell** – gemäß Freigabe des Originalautors
Sebastian Richter vom 04.12.2026 ergänzend zu CC BY-NC-ND 4.0. Einzelheiten: [`LICENSE-Sebastian-Richter-Projekt.md`](docs/LICENSE-Sebastian-Richter-Projekt.md),
[`URHEBER-Sebastian-Richter-Projekt.md`](docs/URHEBER-Sebastian-Richter-Projekt.md), [Freigabe](docs/Freigabe-Sebastian-Richter-2026-12-04.md) und der
Original-Lizenzhinweis [`LICENSE.txt`](src/main/plugin/LICENSE.txt); für mitgelieferte Bibliotheken gelten
deren eigene Lizenzen. Alle diese Dateien liegen auch im Plugin-ZIP.
