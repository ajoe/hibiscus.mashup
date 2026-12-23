# Hibiscus Mashup (inkl. Finance.Websync) – ein Jameica-Plugin

> **Originalprojekt:** The Hibiscus-Mashup Project
> **Gründer und ursprünglicher Hauptentwickler:** Sebastian Richter
> **Ursprüngliche Projektseite:** https://hibiscus-mashup.derrichter.de/
> **Weiterentwicklung/Fork:** hibiscus.mashup-finance.websync
>
> Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.

Hibiscus Mashup ruft Umsätze von Instituten ab, die Hibiscus nicht über HBCI/FinTS erreicht („non-HBCI“) –
etwa Kreditkarten, PayPal oder Tagesgeldkonten – und führt sie als Konten in Hibiscus. Dieser Fork vereint die
früheren Plugins `hibiscus.mashup` 0.9.48 und `finance.websync` 0.9.83 zu **einem** Plugin
(Version 1.0.x, aktuell 1.0.17); zusätzliche Add-ons sind nicht mehr nötig.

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

3. Über **„Plugins online suchen…“** das Repository „Hibiscus Mashup“ wählen und **Hibiscus Mashup**
   installieren bzw. aktualisieren.
4. Jameica zeigt beim ersten Mal das Zertifikat des Repositorys und fragt, ob es ihm vertrauen soll. Den
   Fingerabdruck mit dem in der [FAQ](docs/FAQ.md#zertifikat-des-plugin-repositorys) vergleichen und bestätigen.
   Bei der Installation prüft Jameica dann die Signatur des Plugins.
5. Jameica neu starten.

Wer vom alten Hibiscus Mashup 0.9.48 umsteigt, beachtet bitte auch den
[Umstieg](#umstieg-für-bestehende-nutzer-migration).

**Ohne Repository:** `hibiscus.mashup-1.0.17.zip` unter
[Releases](https://github.com/ajoe/hibiscus.mashup/releases) herunterladen und unter *Datei → Einstellungen →
Plugins* beim Eintrag **Hibiscus Mashup** über **„Manuell aktualisieren…“** einspielen (bei einer
Erstinstallation „Neues Plugin installieren…“).

## Voraussetzungen für den Bank-Abruf

* **Jameica ab 2.12.0** mit **Java 17** oder neuer und **Hibiscus ab 2.12.0**.
* **Google Chrome oder Microsoft Edge** für Institute, die über den Browser abgerufen werden. Fehlt beides,
  lädt das Plugin „Chrome for Testing“. Windows 7 wird nicht unterstützt.
* Die früheren Add-ons **`hibiscus.scripting.*`** (selenium, htmlunit, poi, chromedriver …) werden nicht mehr
  gebraucht und sollten unter *Datei → Einstellungen → Plugins* deinstalliert werden – sie können sonst ältere
  Bibliotheken unterschieben. Das Plugin warnt beim Start im Protokoll, wenn es noch welche findet.

Der passende Treiber für den Browser wird automatisch ermittelt; dazu lädt das Plugin beim ersten Abruf einmalig
den Selenium Manager von Maven Central. Klappt das nicht (Firewall, Proxy), helfen `selenium.manager.url` oder
`SE_MANAGER_PATH` – siehe [FAQ → Browser, Treiber und Selenium Manager](docs/FAQ.md#browser-treiber-und-selenium-manager).
Der Browser läuft unsichtbar; zur Fehlersuche lässt er sich unter *Datei → Einstellungen → Mashup* mit
„Browser sichtbar starten (zur Fehlersuche)“ sichtbar starten.

## Umstieg für bestehende Nutzer (Migration)

Es muss **nichts migriert** werden: Konten, Umsätze, Kontooptionen und Einstellungen bleiben erhalten.

1. Backup anlegen (*Datei → Backups verwalten*).
2. Neue Version über das [Plugin-Repository](#installation-über-das-plugin-repository-empfohlen) oder über
   **„Manuell aktualisieren…“** einspielen – nicht über „Neues Plugin installieren…“, das lehnt Jameica für ein
   installiertes Plugin ab.
3. **Jameica neu starten.** Mashup merkt das alte Plugin `finance.websync` zum Entfernen vor und bittet um einen
   weiteren Neustart; in dieser Sitzung bleibt es absichtlich inaktiv.
4. **Jameica ein zweites Mal starten** – danach läuft alles mit den bisherigen Konten.

Sonderfälle (Jameica im schreibgeschützten Programmordner, `finance.websync` vorher deinstallieren) und wo
welche Daten liegen: [FAQ → Umstieg](docs/FAQ.md#umstieg-von-den-originalen-einzel-plugins).

## Fehler melden

Fehler bitte als [Issue](https://github.com/ajoe/hibiscus.mashup/issues/new/choose) mit der Vorlage „Fehler beim Abruf“ melden und den
**Diagnose-Bericht** mitschicken:

1. Abruf wie gewohnt starten, bis der Fehler auftritt.
2. Menü **Mashup → Diagnose-Bericht kopieren (für Fehlermeldungen)** – der Bericht liegt jetzt in der
   Zwischenablage; gesendet wird nichts.
3. Im Issue in das Feld „Diagnose-Bericht“ einfügen und **vor dem Absenden durchsehen**: IBAN, Beträge und
   ähnliches sind verdeckt, Namen in Fehlermeldungen kann das Plugin aber nicht erkennen.

**Kein Support-Paket posten** – es enthält Bildschirmfotos und Seiten der Bank mit Namen, IBAN und Umsätzen.
Mehr zu beidem: [FAQ → Diagnose-Bericht und Support-Paket](docs/FAQ.md#diagnose-bericht-und-support-paket).
Fragen zur Bedienung: [homebanking-hilfe-Forum](https://homebanking-hilfe.de/forum/index.php?f=33)
(Menü *Mashup → Support (Forum)*).

## Stand der Institute

Getestet werden kann nur mit eigenen Zugängen – vorhanden ist nur PayPal. Bitte melden, ob ein Abruf
klappt: [Issue](https://github.com/ajoe/hibiscus.mashup/issues/new/choose) mit der Vorlage „Abruf funktioniert“ bzw. „Fehler beim Abruf“.

| Institut | Stand | zuletzt geändert |
|---|---|---|
| PayPal (API) | ✅ getestet | zuletzt mit 1.0.12 geprüft |
| N26 | 👍 von Nutzern bestätigt | 1.0.4 (Buchungstypen) |
| Volkswagen Bank (auch Audi/Skoda/Seat) | 👍 von Nutzern bestätigt | 1.0.17 – Abrufzeitraum ([#27](https://github.com/ajoe/hibiscus.mashup/issues/27)), mit Testversion bestätigt; Audi/Skoda/Seat offen |
| easybank / Barclays (Kreditkarte) | 👍 von Nutzern bestätigt | 1.0.12 ([#19](https://github.com/ajoe/hibiscus.mashup/issues/19)) |
| DKB-VISA | ⚠️ eingeschränkt | 1.0.17 – Cookie-Overlay, Fenster bei der App-Freigabe ([#26](https://github.com/ajoe/hibiscus.mashup/issues/26), [#28](https://github.com/ajoe/hibiscus.mashup/issues/28)); seit Dezember 2026 dauert bei mehreren Nutzern die [Anti-Roboter-Prüfung](docs/FAQ.md#dkb-visa-anti-roboter-prüfung-wird-nicht-fertig) zu lange, bei einem klappte der Abruf mit 1.0.17 ([#31](https://github.com/ajoe/hibiscus.mashup/issues/31)); 1.0.18 wartet länger (ungetestet) |
| Advanzia Bank (auch gebührenfrei, free, Tagesgeld) | 👍 von Nutzern bestätigt | 1.0.17 – neues Kundenportal ([#25](https://github.com/ajoe/hibiscus.mashup/issues/25)), Kreditkarte und gebührenfrei mit Testversion bestätigt, auch ohne abgelehnte Umsätze; free und Tagesgeld offen |
| Bank of Scotland, Barclays (Tagesgeld), Hanseatic Bank, Miles & More, Openbank, Santander Consumer Bank | 🔧 ungetestet | im Fork angepasst |
| Akbank, American Express, BW-Bank, Consors Finanz, Credit Europe Bank, DAB BNP Paribas, Ikano Bank, ING, LBB, LeasePlan Bank, onvista bank, Postbank, Suresse Direkt Bank, TF Bank, WeltSparen | ❔ ungetestet | unverändert aus dem Original |

✅ selbst getestet · 👍 von Nutzern bestätigt · ⚠️ derzeit gestört (auch mit älteren Versionen) · 🔧 im Fork geändert, aber ungetestet · ❔ ungetestet –
Einzelheiten je Institut: [ENTWICKLUNG.md](ENTWICKLUNG.md#stand-der-institute-im-einzelnen)

## Was ist neu?

Siehe [Releases](https://github.com/ajoe/hibiscus.mashup/releases) und
[`ChangeLog.txt`](src/main/plugin/ChangeLog.txt) (liegt auch im Plugin-ZIP).

## Lizenz

Weitergabe und Veränderung nur **unentgeltlich und nicht kommerziell** – gemäß Freigabe des Originalautors
Sebastian Richter vom 04.12.2026 ergänzend zu CC BY-NC-ND 4.0. Einzelheiten: [`LICENSE.md`](LICENSE.md),
[`URHEBER.md`](URHEBER.md), [Freigabe](docs/Freigabe-Sebastian-Richter-2026-12-04.md) und der
Original-Lizenzhinweis [`LICENSE.txt`](src/main/plugin/LICENSE.txt); für mitgelieferte Bibliotheken gelten
deren eigene Lizenzen. Alle diese Dateien liegen auch im Plugin-ZIP.
