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

Weitere Hilfe: [Häufige Fragen (FAQ)](docs/FAQ.md) · für Entwickler: [ENTWICKLUNG.md](ENTWICKLUNG.md)

## Installation über das Plugin-Repository (empfohlen)

Am einfachsten wird das Plugin direkt in Jameica aus dem Plugin-Repository dieses Projekts installiert.
Neue Versionen bietet Jameica dann ebenfalls dort an.

1. *Empfohlen:* vorher ein Backup anlegen (*Datei → Backups verwalten*).
2. In Jameica *Datei → Einstellungen → Plugins* öffnen, auf **„Repositories bearbeiten…“** klicken und diese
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
[Releases](https://github.com/ajoe/hibiscus.mashup/releases) herunterladen und unter *Datei → Einstellungen →
Plugins* beim Eintrag **Hibiscus.Mashup** über **„Manuell aktualisieren…“** einspielen (bei einer
Erstinstallation „Plugin manuell installieren…“).

## Voraussetzungen für den Bank-Abruf

* **Jameica ab 2.12.0** mit **Java 17** oder neuer und **Hibiscus ab 2.12.0**.
* **Google Chrome, Microsoft Edge oder Firefox** für Institute, die über den Browser abgerufen werden. Bei
  `browser=auto` versucht das Plugin zuerst Chrome, dann Edge und dann Firefox; `browser=firefox` wählt Firefox
  direkt. Fehlen Chrome und Edge, lädt das Plugin „Chrome for Testing“. Fehlt Firefox, lädt es unter Linux und
  macOS die offizielle Version von Mozilla; unter Windows muss Firefox einmal manuell installiert werden.
  Windows 7 wird nicht unterstützt.
* Die früheren Add-ons **`hibiscus.scripting.*`** (selenium, htmlunit, poi, chromedriver …) braucht Mashup nicht
  mehr. Sie sollten unter *Datei → Einstellungen → Plugins* deinstalliert werden – sie können sonst ältere
  Bibliotheken unterschieben. **Ausnahme:** Verlangt ein anderes Plugin ein Add-on (z. B. SyncusGnampfus oder
  hibiscus.syncNorthTommy das Add-on `hibiscus.scripting.htmlunit`), bleibt es installiert – siehe
  [FAQ](docs/FAQ.md#alte-add-ons-hibiscusscripting).

Der passende Treiber für den Browser wird automatisch ermittelt; dazu lädt das Plugin beim ersten Abruf einmalig
den Selenium Manager von Maven Central. Klappt das nicht (Firewall, Proxy), helfen `selenium.manager.url` oder
`SE_MANAGER_PATH` – siehe [FAQ → Browser, Treiber und Selenium Manager](docs/FAQ.md#browser-treiber-und-selenium-manager).
Der Browser läuft unsichtbar; zur Fehlersuche lässt er sich unter *Datei → Einstellungen → Mashup* mit
„Browser sichtbar starten (zur Fehlersuche)“ sichtbar starten.

## Umstieg für bestehende Nutzer (Migration)

Es muss **nichts migriert** werden: Konten, Umsätze, Kontooptionen und Einstellungen bleiben erhalten.

1. Backup anlegen (*Datei → Backups verwalten*).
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
[Rundgang](docs/FAQ.md#rundgang-durch-umgebaute-bankseiten) (Menü *Mashup → Rundgang durch umgebaute Bankseiten…*).

**Kein Support-Paket posten** – es enthält Bildschirmfotos und Seiten der Bank mit Namen, IBAN und Umsätzen.
Mehr zu beidem: [FAQ → Diagnose-Bericht und Support-Paket](docs/FAQ.md#diagnose-bericht-und-support-paket).
Fragen zur Bedienung: [homebanking-hilfe-Forum](https://homebanking-hilfe.de/forum/index.php?f=33)
(Menü *Mashup → Support (Forum)*).

## Stand der Institute

Getestet werden kann nur mit eigenen Zugängen – vorhanden ist nur PayPal. Bitte melden, ob ein Abruf
klappt: [Issue](https://github.com/ajoe/hibiscus.mashup/issues/new/choose) mit der Vorlage „Abruf funktioniert“ bzw. „Fehler beim Abruf“.

| Institut | Stand | zuletzt geändert | Hinweise / FAQ |
|---|---|---|---|
| PayPal (API) | ✅ getestet | zuletzt mit dem Stand von 1.0.25 geprüft | [Einrichten, API-Zugang, Abruf-Intervall und Fehler 11002](docs/FAQ.md#paypal) |
| N26 | 👍 von Nutzern bestätigt | 1.0.25 – wartet auf die Download-Seite, mit Testversion bestätigt | Überweisungen: [Empfängerprüfung ungetestet](docs/FAQ.md#überweisungen-und-die-empfängerprüfung) · Browser: [Browser, Treiber und Selenium Manager](docs/FAQ.md#browser-treiber-und-selenium-manager) |
| Volkswagen Bank (auch Audi/Skoda/Seat) | 👍 von Nutzern bestätigt | 1.0.17 – Abrufzeitraum ([#27](https://github.com/ajoe/hibiscus.mashup/issues/27)), mit Testversion bestätigt; Audi/Skoda/Seat offen | [Fehlende Umsätze und Grenzen (15 Monate, Kreditkarte 12)](docs/FAQ.md#volkswagen-bank-es-fehlen-umsätze) · [Alle Umsätze neu abrufen](docs/FAQ.md#alle-umsätze-neu-abrufen) |
| easybank / Barclays (Kreditkarte) | 👍 von Nutzern bestätigt | 1.0.12 ([#19](https://github.com/ajoe/hibiscus.mashup/issues/19)); 1.0.25 – keine zweite TAN-Abfrage mehr, bestätigt ([#74](https://github.com/ajoe/hibiscus.mashup/issues/74)); bei langsamer Umsatzseite bricht der Abruf bis 1.0.25 ab, erst ab 1.0.26 behoben, mit Testversion bestätigt ([#42](https://github.com/ajoe/hibiscus.mashup/issues/42)) | [easybank / Barclays](docs/FAQ.md#easybank--barclays) |
| DKB-VISA | 👍 von Nutzern bestätigt | Mit der Hibiscus-Nightly [auch direkt über FinTS](docs/FAQ.md#dkb-visa-über-fints-abrufen), ohne dieses Plugin. 1.0.18 – länger warten, Abruf direkt am Konto; die [Anti-Roboter-Prüfung](docs/FAQ.md#dkb-visa-anti-roboter-prüfung-wird-nicht-fertig) kann lange dauern, bei einem Nutzer je nach Rechner 4 Minuten bis 2,5 Stunden ([#26](https://github.com/ajoe/hibiscus.mashup/issues/26)); das Plugin wartet deshalb bis zu 3 Stunden | [Über FinTS abrufen](docs/FAQ.md#dkb-visa-über-fints-abrufen) · [Anti-Roboter-Prüfung wird nicht fertig](docs/FAQ.md#dkb-visa-anti-roboter-prüfung-wird-nicht-fertig) |
| Advanzia Bank (auch gebührenfrei, free, Tagesgeld) | 👍 von Nutzern bestätigt | 1.0.17 – neues Kundenportal ([#25](https://github.com/ajoe/hibiscus.mashup/issues/25)), Kreditkarte und gebührenfrei mit Testversion bestätigt, auch ohne abgelehnte Umsätze. 1.0.19 – Fremdwährungen bestätigt; ältere Umsätze aus PDF-Rechnungen und neues Tagesgeld-Portal in dieser Fassung noch ungetestet; free offen. 1.0.20 – Anmeldung per App wählbar, mit Testversion bestätigt | [Anmeldung per App statt SMS](docs/FAQ.md#advanzia-anmeldung-per-app-statt-sms) · [gebührenfrei.de: nur die letzten Monate](docs/FAQ.md#gebührenfreide-nur-die-letzten-monate) |
| Openbank (früher Santander Consumer Bank AG) | 👍 von Nutzern bestätigt | 1.0.19 – neue Seiten nach der Umstellung auf Openbank ([#21](https://github.com/ajoe/hibiscus.mashup/issues/21)); Giro- und Tagesgeldkonten mit Testversion bestätigt, Kreditkarten bestätigt: ältere Umsätze aus PDF-Abrechnungen ab 1.0.20, richtige Reihenfolge und bis zu 24 Monate ab 1.0.24 | [Openbank (früher Santander Consumer Bank AG)](docs/FAQ.md#santander-consumer-bank--openbank) · Überweisungen: [Empfängerprüfung ungetestet](docs/FAQ.md#überweisungen-und-die-empfängerprüfung) |
| Ayvens Bank (früher LeasePlan Bank) | 👍 von Nutzern bestätigt | 1.0.19 – neues Online-Banking ([#33](https://github.com/ajoe/hibiscus.mashup/issues/33)), mit Testversion bestätigt; SMS-Code mit 8 Stellen erst ab 1.0.24, mit Testversion bestätigt | [Ayvens Bank](docs/FAQ.md#ayvens-bank-früher-leaseplan-bank) |
| Raisin (früher WeltSparen) | 👍 von Nutzern bestätigt | 1.0.19 – neue Seiten ([#34](https://github.com/ajoe/hibiscus.mashup/issues/34)); die Kundenkennung muss jetzt die E-Mail-Adresse sein, nicht mehr die Kontonummer. 1.0.24 – [einzelne Tages- und Festgelder](docs/FAQ.md#raisin-einzelne-tages--und-festgelder), noch ungetestet | [Einzelne Tages- und Festgelder](docs/FAQ.md#raisin-einzelne-tages--und-festgelder) · Kundenkennung = E-Mail-Adresse |
| easybank / Barclays (Tagesgeld, Festgeld) | 👍 von Nutzern bestätigt | 1.0.19 – neue Seiten ([#35](https://github.com/ajoe/hibiscus.mashup/issues/35)); Tagesgeld bestätigt, Festgeld offen | [easybank / Barclays](docs/FAQ.md#easybank--barclays) |
| Bank of Scotland (Tagesgeld) | 👍 von Nutzern bestätigt | 1.0.22 – neues Banking (seit 1.0.20) und Konten ohne angezeigten Kontostand ([#38](https://github.com/ajoe/hibiscus.mashup/issues/38)), beides bestätigt | [Bank of Scotland](docs/FAQ.md#bank-of-scotland-tagesgeld) |
| Hanseatic Bank | 🔧 ungetestet | im Fork angepasst | [Hanseatic Bank](docs/FAQ.md#hanseatic-bank) · Alternative: SyncusGnampfus (siehe [Wiki-Tabelle](https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting)) |
| Ikano Bank (Fleks Horten Tagesgeld) | 👍 von einem Nutzer bestätigt | erst ab 1.0.24 – neues Portal der Bank, mit Testversion bestätigt ([#40](https://github.com/ajoe/hibiscus.mashup/issues/40)) | [Ikano Bank](docs/FAQ.md#ikano-bank-fleks-horten-tagesgeld) · Kreditkarte: siehe Ikea Family Visa |
| DWS Altersvorsorge (Depot) | ✅ getestet, außer Käufen | neu ab 1.0.27; nur Altersvorsorgeverträge von `online.dws.de`, nicht MorgenFund; für einzelne Fonds zusätzlich `hibiscus.depotviewer` ([Einrichten](docs/FAQ.md#dws-altersvorsorge-einrichten), [#77](https://github.com/ajoe/hibiscus.mashup/issues/77)) | [Einrichten](docs/FAQ.md#dws-altersvorsorge-einrichten) |
| Ikea Family Visa (Ikano Bank) | 👍 von einem Nutzer bestätigt | neu ab 1.0.26, mit Testversion bestätigt; nur E-Mail-Adresse und Freigabe jeder Anmeldung in der App ([Einrichten](docs/FAQ.md#ikea-family-visa-einrichten), [#75](https://github.com/ajoe/hibiscus.mashup/issues/75)) | [Einrichten](docs/FAQ.md#ikea-family-visa-einrichten) |
| Consors Finanz | 👍 von einem Nutzer bestätigt | erst ab 1.0.24 – neues Portal der Bank, mit Testversion bestätigt ([#48](https://github.com/ajoe/hibiscus.mashup/issues/48)) | [Consors Finanz](docs/FAQ.md#consors-finanz) |
| C24 Bank | 👍 von Nutzern bestätigt | 1.0.23 – mit Testversion und einem Konto bestätigt; ab 1.0.27 auch Pockets, bestätigt ([#76](https://github.com/ajoe/hibiscus.mashup/issues/76)); Anmeldung per QR-Code mit der C24-App, nach dem [C24-Plugin von cinatic](https://github.com/cinatic/SyncusGnampfusCehTwentyFortus); in 1.0.22 noch ohne Funktion; ab 1.0.24 klappt auch die Abmeldung ([#43](https://github.com/ajoe/hibiscus.mashup/issues/43)) | [C24 Bank](docs/FAQ.md#c24-bank) |
| Akbank | 👍 von einem Nutzer bestätigt | erst ab 1.0.24 – neuer Menüpunkt und Semikolon in der Beschreibung, mit Testversion bestätigt ([#53](https://github.com/ajoe/hibiscus.mashup/issues/53)) | [Akbank](docs/FAQ.md#akbank) |
| American Express | ❔ ungetestet | Amex lässt den Browser des Plugins oft nicht zu ([#55](https://github.com/ajoe/hibiscus.mashup/issues/55)). Erst ab 1.0.24 – [Umsätze aus einer CSV-Datei](docs/FAQ.md#american-express-umsätze-aus-einer-csv-datei), mit echter Datei noch ungetestet | [Umsätze aus einer CSV-Datei](docs/FAQ.md#american-express-umsätze-aus-einer-csv-datei) |
| BW-Bank, Nexent Bank (früher Credit Europe Bank N.V.), DAB BNP Paribas, ING, Suresse Direkt Bank | ❔ ungetestet | unverändert aus dem Original | [Ungetestete Institute](docs/FAQ.md#ungetestete-institute) · ING-Überweisungen: [Empfängerprüfung ungetestet](docs/FAQ.md#überweisungen-und-die-empfängerprüfung) |
| Postbank (Kreditkarte) | 🔧 ungetestet | erst ab 1.0.28 – neu für die umgebaute Seite der Bank ([#78](https://github.com/ajoe/hibiscus.mashup/issues/78)), noch ohne echten Zugang geprüft; laut Rückmeldung geht die Karte auch direkt über FinTS in Hibiscus | [Postbank](docs/FAQ.md#postbank-kreditkarte) |
| ADAC Visa, LBB Visa, Miles & More, Openbank S.A. (Spanien), onvista bank | ❌ geht nicht mehr | ab 1.0.24 nicht mehr wählbar, ab 1.0.25 ganz entfernt, die alten Anmeldeseiten gibt es nicht mehr ([#54](https://github.com/ajoe/hibiscus.mashup/issues/54)). Kunden der früheren Santander Consumer Bank, die jetzt Openbank heißt, wählen „Openbank“. Miles & More ruft Hibiscus selbst über FinTS ab ([Einrichten](docs/FAQ.md#miles--more-über-fints-einrichten)) | [Miles & More über FinTS einrichten](docs/FAQ.md#miles--more-über-fints-einrichten) · Openbank: [Openbank (früher Santander Consumer Bank AG)](docs/FAQ.md#santander-consumer-bank--openbank) |
| TF Bank (Kreditkarte, Tagesgeld) | 👍 Kreditkarte von einem Nutzer bestätigt | erst ab 1.0.24 – Kreditkarte neu, mit Testversion bestätigt; Tagesgeld umgebaut, noch ungetestet ([#52](https://github.com/ajoe/hibiscus.mashup/issues/52)) | [TF Bank](docs/FAQ.md#tf-bank-kreditkarte-tagesgeld) |
| Bank Norwegian (Kreditkarte, Sparkonto) | 👍 von einem Nutzer bestätigt | erst ab 1.0.24 – neu, mit Testversion bestätigt (Sparkonto: Anmeldung und Kontostand bestätigt; dort gab es keine Umsätze); Freigabe jeder Anmeldung in der App der Bank ([#51](https://github.com/ajoe/hibiscus.mashup/issues/51)) | [Bank Norwegian](docs/FAQ.md#bank-norwegian-kreditkarte-sparkonto) |
| Trade Republic (Konto, Depot) | 👍 von einem Nutzer bestätigt | neu ab 1.0.24, Konto und Depot [im Forum bestätigt](https://homebanking-hilfe.de/forum/topic.php?t=28648), Gemeinschaftskonto ab 1.0.27 noch ungetestet; Freigabe jeder Anmeldung in der App oder per Code, für einzelne Wertpapiere zusätzlich `hibiscus.depotviewer` ([Einrichten](docs/FAQ.md#trade-republic-konto-und-depot-einrichten)) | [Konto und Depot einrichten](docs/FAQ.md#trade-republic-konto-und-depot-einrichten) |
| Amazon VISA (Zinia) | 🔧 ungetestet | neu ab 1.0.24 ([Einrichten](docs/FAQ.md#amazon-visa-zinia-einrichten)) | [Einrichten](docs/FAQ.md#amazon-visa-zinia-einrichten) |
| Bausparkasse Schwäbisch Hall | 👍 von zwei Nutzern bestätigt | neu ab 1.0.24, Bausparverträge und Darlehen, auch mehrere ([Unterkonto](docs/FAQ.md#bausparkasse-schwäbisch-hall-umstellung-von-mahoe)); Code bei der Anmeldung noch ungetestet | [Umstellung von Mahoe](docs/FAQ.md#bausparkasse-schwäbisch-hall-umstellung-von-mahoe) |
| BBVA (Girokonto) | 👍 von einem Nutzer bestätigt | neu ab 1.0.24, [im Forum bestätigt](https://homebanking-hilfe.de/forum/topic.php?t=28648), höchstens 89 Tage zurück; Anmeldung im sichtbaren Browserfenster, einen SMS-Code geben Sie dort ein | [BBVA](docs/FAQ.md#bbva-girokonto) |
| Revolut Business (nur Geschäftskonten) | 🔧 ungetestet | neu ab 1.0.24, über die API von Revolut mit eigenem API-Schlüssel ([Einrichten und Umstieg von HibiscusRevolut](docs/FAQ.md#revolut-business-einrichten)) | [Einrichten](docs/FAQ.md#revolut-business-einrichten) · [Umstieg von HibiscusRevolut](docs/FAQ.md#umstieg-von-hibiscusrevolut) |

✅ selbst getestet · 👍 von Nutzern bestätigt · 🔧 im Fork geändert, aber ungetestet · ❔ ungetestet · ❌ geht derzeit nicht –
Einzelheiten je Institut: [ENTWICKLUNG.md](ENTWICKLUNG.md#stand-der-institute-im-einzelnen).
Alle Banken, auch mit fremden Add-ons (SyncusGnampfus, syncNorthTommy, depotviewer, PSD2):
[Tabelle im Jameica-Wiki](https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting)
Links zu allen bekannten Add-ons: [FAQ → Welche Add-ons für Hibiscus gibt es?](docs/FAQ.md#welche-add-ons-für-hibiscus-gibt-es-und-wo-bekomme-ich-sie)

## Was ist neu?

Siehe [Releases](https://github.com/ajoe/hibiscus.mashup/releases) und
[`ChangeLog.txt`](src/main/plugin/ChangeLog.txt) (liegt auch im Plugin-ZIP).

## Lizenz

Weitergabe und Veränderung nur **unentgeltlich und nicht kommerziell** – gemäß Freigabe des Originalautors
Sebastian Richter vom 04.12.2026 ergänzend zu CC BY-NC-ND 4.0. Einzelheiten: [`LICENSE.md`](LICENSE.md),
[`URHEBER.md`](URHEBER.md), [Freigabe](docs/Freigabe-Sebastian-Richter-2026-12-04.md) und der
Original-Lizenzhinweis [`LICENSE.txt`](src/main/plugin/LICENSE.txt); für mitgelieferte Bibliotheken gelten
deren eigene Lizenzen. Alle diese Dateien liegen auch im Plugin-ZIP.
