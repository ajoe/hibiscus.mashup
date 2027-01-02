# Häufige Fragen (FAQ) zu Hibiscus.Mashup (inkl. Finance.Websync)

Hier stehen die Einzelheiten zur Kurzfassung im [README](../README.md). Die FAQ beruht auf der FAQ der
ursprünglichen Projektseite und ist für den Fork aktualisiert (Herkunft und Lizenz: [Anhang](#anhang-was-aus-der-faq-der-alten-projektseite-wurde)).
Bauen und Technik stehen in [ENTWICKLUNG.md](ENTWICKLUNG.md).

**Inhalt**

- [Hilfe bekommen](#hilfe-bekommen) – wo Fehler melden, wo Fragen stellen
  - [Neue Bank anfragen](#neue-bank-anfragen) – Wunsch nach Unterstützung eines Instituts
- [Testversion ausprobieren](#testversion-ausprobieren) – eine Korrektur vor dem Release testen
- [Diagnose-Bericht und Support-Paket](#diagnose-bericht-und-support-paket) – was der Bericht enthält, warum
  das Support-Paket nicht verschickt werden soll
  - [Rundgang durch umgebaute Bankseiten](#rundgang-durch-umgebaute-bankseiten)
  - [Support-Paket](#support-paket)
- [Voraussetzungen](#voraussetzungen) – Jameica, Hibiscus, Java, Browser
  - [Alte Add-ons `hibiscus.scripting.*`](#alte-add-ons-hibiscusscripting) – welche weg können, welche andere Plugins noch brauchen
- [Welche Bank behandelt welches Add-on?](#welche-bank-behandelt-welches-add-on) – Tabelle im
  Jameica-Wiki, Add-ons, die sich nicht vertragen
- [Welche Add-ons für Hibiscus gibt es, und wo bekomme ich sie?](#welche-add-ons-für-hibiscus-gibt-es-und-wo-bekomme-ich-sie) –
  Links zu allen bekannten Add-ons und ihren Repositories
  - [Umsätze und Depots abrufen](#umsätze-und-depots-abrufen)
  - [Dateien importieren](#dateien-importieren)
  - [Auswerten und bearbeiten](#auswerten-und-bearbeiten)
  - [Eigene Anwendungen, die mit Hibiscus zusammenarbeiten](#eigene-anwendungen-die-mit-hibiscus-zusammenarbeiten)
  - [Nicht mehr nutzbar oder eingestellt](#nicht-mehr-nutzbar-oder-eingestellt)
- [Browser, Treiber und Selenium Manager](#browser-treiber-und-selenium-manager) – Chrome, Edge oder Firefox, Firewall,
  Windows 7, Browser sichtbar starten
  - [Browser auswählen](#browser-auswählen) – `browser=auto`, `browser=chrome`, `browser=edge` oder `browser=firefox` einstellen
- [Zertifikat des Plugin-Repositorys](#zertifikat-des-plugin-repositorys) – Fingerabdruck zum Vergleichen
- [Umstieg von den originalen Einzel-Plugins](#umstieg-von-den-originalen-einzel-plugins) – was mit den Daten
  passiert, Ablauf, Sonderfälle
- [Konten anlegen und abrufen](#konten-anlegen-und-abrufen)
  - [Neues non-HBCI-Konto anlegen](#neues-non-hbci-konto-anlegen)
  - [Welche Umsätze werden abgerufen?](#welche-umsätze-werden-abgerufen)
  - [Alle Umsätze neu abrufen](#alle-umsätze-neu-abrufen)
  - [Überweisungen und die Empfängerprüfung](#überweisungen-und-die-empfängerprüfung)
- [Banken und Institute im Einzelnen](#banken-und-institute-im-einzelnen) – Einrichten und Besonderheiten je Institut
  - [Advanzia Bank](#advanzia-bank)
    - [Anmeldung per App statt SMS](#advanzia-anmeldung-per-app-statt-sms)
  - [Akbank](#akbank)
  - [Amazon VISA (Zinia)](#amazon-visa-zinia)
  - [American Express](#american-express)
    - [Umsätze aus einer CSV-Datei](#american-express-umsätze-aus-einer-csv-datei)
  - [Ayvens Bank](#ayvens-bank) – früher LeasePlan Bank
  - [Bank Norwegian](#bank-norwegian) – Kreditkarte und Sparkonto
  - [Bank of Scotland](#bank-of-scotland) – nur Tagesgeld
  - [Bausparkasse Schwäbisch Hall](#bausparkasse-schwäbisch-hall)
    - [Umstellung von Mahoe](#bausparkasse-schwäbisch-hall-umstellung-von-mahoe) – Rückfrage beim Start
  - [BBVA](#bbva) – nur Girokonto
  - [C24 Bank](#c24-bank)
  - [Consors Finanz](#consors-finanz)
  - [DKB-VISA](#dkb-visa)
    - [Über FinTS abrufen](#dkb-visa-über-fints-abrufen) – Abruf mit Hibiscus selbst, ohne dieses Plugin
    - [Anti-Roboter-Prüfung wird nicht fertig](#dkb-visa-anti-roboter-prüfung-wird-nicht-fertig)
  - [DWS Altersvorsorge](#dws-altersvorsorge)
  - [easybank / Barclays](#easybank--barclays) – Kreditkarte und Tagesgeld; Festgeld offen
  - [gebührenfrei.de](#gebührenfreide)
    - [Nur die letzten Monate](#gebührenfreide-nur-die-letzten-monate)
  - [Hanseatic Bank](#hanseatic-bank)
  - [Ikano Bank](#ikano-bank) – Fleks Horten Tagesgeld
  - [Ikea Family Visa](#ikea-family-visa)
  - [Miles & More](#miles--more)
    - [Über FinTS](#miles--more-über-fints) – Abruf mit Hibiscus selbst, ohne dieses Plugin
  - [N26](#n26) – Abruf und Empfängerprüfung
  - [PayPal](#paypal) – API-Zugang einrichten, Abruf-Intervall, Fehler 11002
  - [Postbank](#postbank) – nur Kreditkarten; Postbank ID, Kartennummer, BestSign
  - [Raisin](#raisin)
    - [Einzelne Tages- und Festgelder](#raisin-einzelne-tages--und-festgelder)
  - [Revolut Business](#revolut-business)
    - [Umstieg von HibiscusRevolut](#umstieg-von-hibiscusrevolut)
  - [Openbank/Santander Consumer Bank](#openbank-santander-consumer-bank)
  - [TF Bank](#tf-bank) – Kreditkarte und Tagesgeld
  - [Trade Republic](#trade-republic)
    - [Konto und Depot](#trade-republic-konto-und-depot) – Depotnummer, Depot-Viewer
  - [Ungetestete Institute](#ungetestete-institute)
    - [BW-Bank](#bw-bank)
    - [MercedesCard Visa](#mercedescard-visa)
    - [PAYBACK Visa](#payback-visa)
    - [Nexent Bank](#nexent-bank)
    - [DAB BNP Paribas](#dab-bnp-paribas)
    - [ING](#ing)
    - [Suresse Direkt Bank](#suresse-direkt-bank)
  - [Volkswagen Bank](#volkswagen-bank)
    - [Es fehlen Umsätze](#volkswagen-bank-es-fehlen-umsätze)
  - [Nicht mehr unterstützt](#nicht-mehr-unterstützt)
- [Anhang: Was aus der FAQ der alten Projektseite wurde](#anhang-was-aus-der-faq-der-alten-projektseite-wurde)

**Jameica-Ordner:** Wo hier `<Jameica-Ordner>` steht, ist der Arbeitsordner von Jameica gemeint – unter
Linux `~/.jameica`, unter macOS `~/Library/jameica`, unter Windows `C:\Users\<Name>\.jameica`. Dort liegen
u. a. das Protokoll `jameica.log`, die Plugins (`plugins/`) und die Einstellungen (`cfg/`).

## Hilfe bekommen

Das frühere Community-Forum (`scripting-forum.derrichter.de`) und der E-Mail-Support des Originalautors gibt
es nicht mehr. Heute gilt:

- **Fehler beim Abruf:** als [Issue auf GitHub](https://github.com/ajoe/hibiscus.mashup/issues/new/choose)
  mit der Vorlage „Fehler beim Abruf“ melden (Menü _Mashup → Fehler melden_) – mit dem
  [Diagnose-Bericht](#diagnose-bericht-und-support-paket). Bitte keine persönlichen Daten posten (Namen,
  IBAN, Kartennummern, Beträge, Zugangsdaten).
- **Abruf klappt:** gern mit der Vorlage „Abruf funktioniert“ melden. Da es zu den Banken keine Testzugänge
  gibt, ist jede Rückmeldung wertvoll; daraus wird der Stand der Institute im README gepflegt.
- **Fragen zur Bedienung:** das [homebanking-hilfe-Forum](https://homebanking-hilfe.de/forum/index.php?f=33)
  (Menü _Mashup → Support (Forum)_).

Fehlermeldungen des Plugins, die noch „das Forum“ nennen, meinen die GitHub-Seite des Forks. Seit 1.0.12
verweist der Hinweis bei einem Fehler im Abruf auf die neueste Version unter
[Releases](https://github.com/ajoe/hibiscus.mashup/releases), die Suche in den Issues und den Diagnose-Bericht.

### Neue Bank anfragen

Ist eine Bank in der [Tabelle der unterstützten Banken](https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting) nicht dabei,
kannst du den Wunsch nach Unterstützung als [Issue „Neue Bank“](https://github.com/ajoe/hibiscus.mashup/issues/new?template=neue-bank.yml)
melden. Für die erste Meldung genügt eine Beschreibung: Bank und öffentliche Anmeldeseite, gewünschte Kontoarten
(zum Beispiel Giro-, Tagesgeld- oder Kreditkartenkonto) und gewünschte Funktionen (zum Beispiel Saldo, Umsätze oder Depot).
Ein [Rundgang](#rundgang-durch-umgebaute-bankseiten) kann den Aufbau der Seiten zusätzlich liefern, ist aber nicht
notwendig.

Für eine bereits unterstützte Bank, die nicht (mehr) funktioniert, nimm stattdessen die Vorlage
„Fehler beim Abruf“ mit dem [Diagnose-Bericht](#diagnose-bericht-und-support-paket). Bitte keine persönlichen
Daten posten (Namen, IBAN, Kartennummern, Beträge, Umsätze, Zugangsdaten oder TANs) und **kein Support-Paket**
hochladen; Details stehen unter [Diagnose-Bericht und Support-Paket](#diagnose-bericht-und-support-paket).

## Testversion ausprobieren

Manche Korrekturen lassen sich nur mit einem Zugang zur betreffenden Bank prüfen. Dafür gibt es Testversionen; der
Link steht im jeweiligen Issue. Sie heißen z. B. `1.0.17-test1`, sind unter
[Releases](https://github.com/ajoe/hibiscus.mashup/releases) als „Pre-release“ markiert und werden nicht über das
Plugin-Repository angeboten.

1. Backup anlegen (_Datei → Backups verwalten_).
2. Das ZIP unter „Assets“ herunterladen, nicht entpacken.
3. _Datei → Einstellungen → Plugins_ → beim Eintrag **Hibiscus.Mashup** auf **„Manuell aktualisieren…“** klicken und das
   ZIP wählen. Testversionen sind nicht signiert. Der Knopf _Plugin manuell installieren…_ geht nicht, er meldet „Das Plugin
   ist bereits installiert.“
4. Jameica neu starten, abrufen und das Ergebnis im Issue melden, auch wenn alles klappt. Bei einem Fehler bitte mit
   [Diagnose-Bericht](#diagnose-bericht-und-support-paket).

Das fertige Release wird später wie gewohnt darüber installiert. Zurück auf eine **ältere** Version geht es so nicht:
Jameica meldet dann, das Plugin sei bereits in einer aktuelleren Version installiert.

## Diagnose-Bericht und Support-Paket

Den Bericht gibt es im Menü _Mashup → Diagnose-Bericht (für Fehlermeldungen)…_. Seit 1.0.19 öffnet ihn auch der Knopf
„Problem melden…“ in dem Fenster, das nach einem fehlgeschlagenen Abruf erscheint. Dort lässt er sich durchsehen, ändern,
kopieren und speichern; gesendet wird nichts. Wie er ins Issue kommt, steht im
[README → Fehler melden](../README.md#fehler-melden). Das Fenster nach einem Fehler lässt sich unter _Datei → Einstellungen →
Mashup_ abschalten.

**Was drinsteht:** die Versionen von Plugin, Jameica, Hibiscus, Java, Betriebssystem und Selenium – bei
Selenium auch (seit 1.0.13), aus welcher Datei die Klassen geladen werden, und die noch gefundenen
[alten Add-ons](#alte-add-ons-hibiscusscripting) –, die Browser-Einstellung, je Mashup-Konto nur BLZ,
Kontoart und den Tag des letzten Saldos sowie die letzten 20 Warnungen und Fehler des Plugins aus
`jameica.log` (mit gekürztem Stacktrace).

Seit 1.0.19 kommen die letzten zwei fehlgeschlagenen Abrufe dazu: Institut, Browser-Version, Fehlermeldung, die letzten
Schritte des Plugins und der **Aufbau** der Seite und der heruntergeladenen Datei, an der es scheiterte. Das sind die Elemente der
Seite mit ihren technischen Kennungen und Überschriften, keine Inhalte. Das Plugin merkt sich das in der Datei
`mashup-fehlerstellen.txt` im Jameica-Benutzerordner, damit der Bericht auch nach einem Neustart vollständig ist.

Seit 1.0.24 stehen auch die Schritte der letzten fünf Abrufe **ohne** Fehlermeldung im Bericht, mit Zeitraum und Anzahl der übernommenen
Umsätze. Fehlen Umsätze, sind sie doppelt oder falsch, obwohl der Abruf durchlief: das betroffene Konto noch einmal einzeln abrufen, gleich
danach den Bericht über das Menü öffnen und im Issue mit eigenen Worten beschreiben, was nicht stimmt. Scheitert erst der Import nach
Hibiscus, enthält der Bericht den Aufbau der heruntergeladenen Datei.

**Was verdeckt wird:** In den Log-Zeilen sind IBAN, E-Mail-Adressen, Beträge, Nummern ab 6 Ziffern und der
Benutzername des Rechners ersetzt, seit 1.0.19 auch Inhaber, Konto- und Kundennummer der Mashup-Konten. Andere Namen in
Fehlermeldungen kann das Plugin nicht erkennen – deshalb den Bericht vor dem Absenden durchsehen; „Wort überall entfernen“
hilft dabei. Im Aufbau einer Seite bleiben nur Wörter aus einer festen Liste lesbar („Umsätze“, „Anmelden“ …), alle anderen
erscheinen als `X`, Zahlen als `#`. Was in Eingabefeldern steht, liest das Plugin nicht. Kann das Plugin eine Kartenabrechnung von Openbank nicht lesen, beschreibt der
Bericht (seit 1.0.19) auch deren Aufbau: Ziffern erscheinen als `#`, Wörter außer Überschriften wie „Betrag“ als `X`.

Ist die Selenium-Version im Bericht älter als die im Plugin (4.55.0 seit 1.0.7), lädt ein altes Add-on –
siehe [Alte Add-ons](#alte-add-ons-hibiscusscripting).

### Rundgang durch umgebaute Bankseiten

Hat eine Bank ihr Online-Banking neu gebaut, reicht der Bericht zu einer einzelnen Seite nicht. Dafür gibt es seit 1.0.19
_Mashup → Rundgang durch umgebaute Bankseiten…_: Adresse der Anmeldeseite eingeben, dann im geöffneten Browser selbst
anmelden, Konto und Umsätze öffnen, die Umsätze herunterladen und abmelden. Das Plugin zählt dabei die aufgezeichneten
Ansichten. „Fertig“ zeigt das Ergebnis zur Durchsicht; bei langen Rundgängen bitte „Als Datei speichern…“ und die Datei auf
GitHub in das Textfeld ziehen.

Aufgezeichnet werden der Aufbau der Seiten, die angeklickten Knöpfe, die Feldnamen der Antworten der Bank und der Aufbau der
heruntergeladenen Dateien, alles mit denselben Ersetzungen wie oben. Passwort und TAN geben Sie nur im Browser ein, das Plugin
liest sie nicht. Am Ende werden der Browser und die heruntergeladenen Dateien gelöscht. Während des Rundgangs bitte keinen
Abruf starten, er würde den Browser schließen.

### Support-Paket

**Support-Paket bitte nicht verschicken.** Ist in den Sync-Optionen eines Kontos „Erstelle ein
Support-Paket bei einem Websync-Fehler“ eingeschaltet (und das Log-Level auf TRACE), legt das Plugin bei
einem Fehler ein ZIP auf dem Desktop ab. Es enthält ein Bildschirmfoto bzw. den Inhalt der Bankseite und
das vollständige Log – also Namen, IBAN und Umsätze; ersetzt werden nur Benutzername und Passwort der
Bank. Auf den Bildschirmfotos des Plugins (auch beim Fehler-Foto auf dem Desktop) erscheinen Eingabefelder
seit 1.0.17 nur als Punkte, der Anmeldename ist also nicht zu lesen; Namen, Umsätze und andere Inhalte der Seite
schon. Bis 1.0.23 nannte die Meldung im Plugin „persönlich an den Entwickler“ als Empfänger; einen solchen Weg gibt es
im Fork nicht. Nützlich ist das Paket trotzdem: selbst hineinschauen (An welcher Stelle blieb der Abruf
stehen?) und das Ergebnis mit eigenen Worten ins Issue schreiben. Danach das Log-Level wieder auf INFO
stellen.

## Voraussetzungen

Nötig ist ein Desktop-PC oder Notebook mit Windows, macOS oder Linux (eine Fassung für Tablets oder
Mobilgeräte gibt es nicht). Alle Java-Bibliotheken sind im Plugin enthalten oder kommen aus Jameica bzw.
Hibiscus **zusätzliche Plugins sind nicht mehr nötig**.

| Komponente                                                   | nötig?                        | wofür                                                        |
|--------------------------------------------------------------|-------------------------------|--------------------------------------------------------------|
| Jameica ≥ 2.12.0 mit Java ≥ 17                               | **ja**                        | Plattform (ab 1.0.7; HtmlUnit 5 braucht Java 17, Jameica selbst seit 2.12) |
| Hibiscus ≥ 2.12.0                                            | **ja**                        | Konten, Umsätze; liefert auch Guava und PDFBox mit           |
| Google Chrome, Microsoft Edge **oder** Firefox               | **ja** bei Browser-Instituten | der eigentliche Browser; fehlen Chrome und Edge, lädt Selenium Manager „Chrome for Testing“ von Google; fehlt Firefox, lädt das Plugin unter Linux/macOS die offizielle Version von Mozilla (unter Windows einmal manuell installieren) |
| `hibiscus.scripting.selenium`, `.htmlunit`, `.chromedriver`  | **nein**                      | stecken jetzt im Plugin bzw. werden durch Selenium Manager ersetzt; andere Plugins können sie [noch verlangen](#alte-add-ons-hibiscusscripting) |
| `hibiscus.scripting.poi`                                     | **nein**                      | Apache POI ist seit 1.0.25 nicht mehr im Plugin; andere Plugins können das Add-on [noch verlangen](#alte-add-ons-hibiscusscripting) |
| `hibiscus.scripting.browserupproxy`, `.geckodriver`,`.phantomjsdriver`, `.pdfbox` | **nein** | das Add-on `hibiscus.scripting.geckodriver` ist nicht mehr nötig. `geckodriver` für Firefox kommt über den Selenium Manager; die übrigen Add-ons werden nicht mehr verwendet |

Suresse Direkt Bank ist eine Ausnahme von der Browser-Voraussetzung: Der Abruf erfolgt über eine JSON-API und benötigt daher keinen Browser.

Die alte Projektseite nannte noch Java 8 und zwei zusätzliche Plugins – das gilt für den Fork nicht mehr.

### Alte Add-ons `hibiscus.scripting.*`

Die alten Add-ons `hibiscus.scripting.selenium` und `.htmlunit` sollten ab 1.0.7 unter
_Datei → Einstellungen → Plugins_ deinstalliert werden: Sie enthalten ältere Versionen derselben
Bibliotheken, die Jameica sonst vor denen dieses Plugins finden kann (bis 1.0.6 waren die Versionen gleich).
`hibiscus.scripting.poi` ist seit 1.0.25 nicht mehr nötig, weil Apache POI nicht mehr im Plugin liegt
(nur noch für Tests).
Auch `.chromedriver`, `.geckodriver`, `.browserupproxy` und `.pdfbox` können weg. `.chromedriver`, `.geckodriver` und
`.browserupproxy` verlangen `.selenium` und müssen deshalb vorher deinstalliert werden.

**Ausnahme: Ein anderes Plugin verlangt das Add-on noch.** Dann bleibt es installiert, solange dieses Plugin genutzt
wird; Jameica verweigert das Deinstallieren auch („Plugin … benötigt …“). Bekannt sind (Stand 27.12.2026):

| Plugin                                                                                                                                           | verlangt                                                                                                                    |
| ------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------- |
| [SyncusGnampfus](https://github.com/gnampf1/SyncusGnampfus), [hibiscus.syncNorthTommy](https://github.com/NorthTommy/hibiscus.syncNorthTommy)    | `.htmlunit`                                                                                                                 |
| [hibiscus.docmanager](https://github.com/faiteanu/hibiscus.docmanager), [hibiscus.ly.toolkit](https://github.com/littleyoda/hibiscus.ly.toolkit) | `.htmlunit`, `.selenium`, `.chromedriver` und das entfernte `finance.websync` – laufen deshalb mit diesem Plugin nicht mehr |

Das alte Repository `scripting-updates.derrichter.de` wird bald abgeschaltet. `hibiscus.scripting.htmlunit` 4.4.0
bietet dann noch das Repository von SyncusGnampfus an (`https://www.gnampf.cyou/hibiscus`). Bleibt das
Add-on installiert, können Abrufe von easybank Tagesgeld, Ikano Bank und Consors Finanz (beide bis 1.0.23), DAB BNP Paribas und PayPal scheitern, weil
Jameica dann das ältere HtmlUnit lädt ([#40](https://github.com/ajoe/hibiscus.mashup/issues/40)). Ab 1.0.20 warnt das Plugin beim Abruf davor. Einzelheiten: [Wer braucht die alten Add-ons noch?](Alte-Add-ons-Abhaengigkeiten.md)

Seit 1.0.13 schreibt das Plugin beim Start ins Protokoll (`<Jameica-Ordner>/jameica.log`), welche dieser
Add-ons es noch findet – mit `WARN`, wenn `.selenium`, `.htmlunit` oder `.poi` dabei sind. Ab 1.0.20 steht dabei,
welche weg können und welche ein anderes Plugin noch verlangt. Der Diagnose-Bericht zeigt sie in der Zeile
„Frühere Add-ons“. Gelöscht werden diese Add-ons dabei nicht: Anders als das alte
`finance.websync` erhält kein `hibiscus.scripting.*`-Ordner einen `.deletemarker`; die Deinstallation
bleibt manuell (siehe oben).

Wer selbst nachsehen will: Im Ordner `<Jameica-Ordner>/plugins` liegt je Plugin ein Unterordner. Unter
Linux und macOS geht das auch im Terminal (unter macOS `~/.jameica` durch `~/Library/jameica` ersetzen):

```bash
ls ~/.jameica/plugins/                                        # was ist überhaupt installiert?
grep -o 'version="[^"]*"' ~/.jameica/plugins/*/plugin.xml      # Versionen aller Plugins und Add-ons
ls ~/.jameica/plugins/hibiscus.mashup/lib | grep -i selenium   # 4.55.0 → Fork 1.0.7 oder neuer
```

Fehlt in `plugins/hibiscus.mashup/lib` ein Selenium-Jar, stammt das Plugin noch aus dem Original (0.9.x).
Liegt in `plugins/` ein Add-on-Ordner `hibiscus.scripting.*`, den kein anderes Plugin verlangt, sollte das Add-on
deinstalliert und Jameica neu gestartet werden.

## Welche Bank behandelt welches Add-on?

Die Tabelle mit allen Banken steht im Jameica-Wiki:
**[Unterstützte Banken via Scripting bzw. Hibiscus-Addons](https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting)**.
Sie nennt zu jeder Bank das passende Add-on (dieses Plugin, SyncusGnampfus, hibiscus.syncNorthTommy,
hibiscus.depotviewer, hibiscus.ly.psd2 …), den Stand und Besonderheiten. Dieses Plugin heißt dort „Hibiscus.Mashup (Fork)“.
Die Tabelle gilt für die neueste Version; „ab 1.0.x“ heißt, dass ältere Versionen das noch nicht können.

Nur die Institute dieses Plugins: [README → Stand der Institute](../README.md#stand-der-institute),
Einzelheiten in [ENTWICKLUNG.md → Stand der Institute im Einzelnen](ENTWICKLUNG.md#stand-der-institute-im-einzelnen).
Sie stehen im Assistenten zum Anlegen eines non-HBCI-Kontos zur Auswahl.

Gibt es für eine Bank mehrere Add-ons, hängt es davon ab, welches beim Anlegen des Kontos gewählt wurde.

`hibiscus.docmanager` (holt Dokumente der Baader Bank, DKB und DekaBank, keine Umsätze) und die Bibliothek
`hibiscus.ly.toolkit` verlangen die alten Plugins `hibiscus.mashup`/`finance.websync` und laufen deshalb mit diesem Fork nicht mehr
(siehe [Wer braucht die Plugins aus dem alten Repository noch?](Alte-Add-ons-Abhaengigkeiten.md)).
SyncusGnampfus und `hibiscus.syncNorthTommy` verlangen weiterhin das Add-on
`hibiscus.scripting.htmlunit` 4.4.0+; ist es neben diesem Fork installiert, können Abrufe von
easybank Tagesgeld, Ikano Bank (bis 1.0.23), DAB BNP Paribas und PayPal scheitern
(siehe [Alte Add-ons `hibiscus.scripting.*`](#alte-add-ons-hibiscusscripting)).

## Welche Add-ons für Hibiscus gibt es, und wo bekomme ich sie?

Stand: 27.12.2026. Grundlage sind die [Plugin-Liste im Jameica-Wiki](https://www.willuhn.de/wiki/doku.php?id=start#alle_bekannten_jameica-plugins),
die dortige Seite [„Scripting“](https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting), die
Plugin-Repositories der Autoren und eine Suche auf GitHub. Add-ons, die nur anderswo oder in Foren angeboten werden, können fehlen;
Ergänzungen gern als [Issue](https://github.com/ajoe/hibiscus.mashup/issues/new/choose).

**Installieren:** Unter _Datei → Einstellungen → Plugins → Repositories bearbeiten_ die Repository-Adresse
eintragen, das Add-on unter „Verfügbare Plugins“ auswählen und Jameica neu starten. Ohne Repository: das ZIP von der Projektseite über
„Neues Plugin installieren…“ einspielen.

Die Aufnahme in die Liste ist keine Empfehlung: Die fremden Add-ons wurden hier nicht getestet. Ein Add-on für den
Bankabruf bekommt meist die Zugangsdaten der Bank – bitte nur von Quellen installieren, denen man vertraut. Fragen und
Fehler bitte beim jeweiligen Projekt melden.

### Umsätze und Depots abrufen

Welches Add-on zu welcher Bank passt: [Tabelle im Jameica-Wiki](https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting).

| Add-on                                                                             | wofür                                                                                                 | Repository für Jameica                                                                                                                                      |
| ---------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [Hibiscus.Mashup (inkl. Finance.Websync)](https://github.com/ajoe/hibiscus.mashup) | dieses Plugin                                                                                         | `https://ajoe.github.io/hibiscus.mashup/`                                                                                                                   |
| [SyncusGnampfus](https://github.com/gnampf1/SyncusGnampfus)                        | American Express, BBVA, Hanseatic Bank, Raisin, Scalable Capital                                      | `https://www.gnampf.cyou/hibiscus`                                                                                                                          |
| [hibiscus.syncNorthTommy](https://github.com/NorthTommy/hibiscus.syncNorthTommy)   | Amazon VISA (Zinia), Trade Republic                                                                   | `https://northtommy.linkpc.net/hibiscus/`                                                                                                                   |
| [HibiscusC24](https://github.com/cinatic/SyncusGnampfusCehTwentyFortus)            | C24 Bank                                                                                              | keines, [ZIP](https://github.com/cinatic/SyncusGnampfusCehTwentyFortus/releases); braucht `Playwright` und `org.json` aus dem Repository von SyncusGnampfus |
| [HibiscusRevolut](https://github.com/UB-GH/HibiscusRevolut)                        | Revolut Business                                                                                      | keines, muss selbst gebaut werden; meldet sich auf einem Weg an, den Revolut als veraltet führt ([Umstieg](#umstieg-von-hibiscusrevolut))                   |
| [hibiscus.paypal](https://github.com/willuhn/hibiscus.paypal)                      | PayPal-Geschäftskonten ([Anleitung](https://www.willuhn.de/wiki/doku.php?id=support:hibiscus.paypal)) | `https://www.willuhn.de/products/jameica/updates`                                                                                                           |
| [hibiscus.ly.psd2](https://github.com/littleyoda/hibiscus.ly.psd2)                 | viele Banken über [Enable Banking](https://enablebanking.com/open-banking-apis) (Beta)                | `https://www.open4me.de/hibiscus/`                                                                                                                          |
| [hibiscus.depotviewer](https://github.com/littleyoda/hibiscus.depotviewer)         | Depots abrufen, auswerten und offline führen                                                          | `https://www.open4me.de/hibiscus/`                                                                                                                          |

### Dateien importieren

| Add-on                                                                     | wofür                                                                                                  | Repository für Jameica                                           |
| -------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------- |
| [hibiscus.ibankstatement](https://github.com/ds10git/ibankstatement)       | heruntergeladene Kontoauszüge den Konten zuordnen und importieren                                      | `https://hibiscus.tvbrowser.org/`                                |
| [Hibiscus-Depot](https://github.com/Toast-Kuchen/hibiscus-depot)           | Depots und Umsatzdateien, u. a. Interactive Brokers, Trade Republic, Bitpanda, easybank, Openbank, ING | `https://toast-kuchen.github.io/hibiscus-auswertung`             |
| [Hibiscus-Bankimport](https://github.com/Toast-Kuchen/hibiscus-bankimport) | zeigt Guthaben der Depots und Offline-Konten an einer Stelle (Importe macht Hibiscus-Depot)            | wie Hibiscus-Depot                                               |
| [DataTransfer](https://github.com/istra711/DataTransfer)                   | Überweisungen aus QR-Codes und Rechnungen (OCR); ersetzt QRtransfer und OCRtransfer                    | keines, [ZIP](https://github.com/istra711/DataTransfer/releases) |

### Auswerten und bearbeiten

| Add-on                                                                            | wofür                                                                                                             | Repository für Jameica                                            |
| --------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------- |
| [hibiscus.ly.reports](https://github.com/littleyoda/hibiscus.ly.reports)          | Auswertungen, eigene Berichte, Automatisierung, Suche nach doppelten Umsätzen, MCP-Schnittstelle für KI-Programme | `https://www.open4me.de/hibiscus/`                                |
| [hibiscus.duplikate](https://github.com/littleyoda/hibiscus.duplikate)            | doppelte Umsätze finden (zuletzt 2016 geändert; hibiscus.ly.reports kann das auch)                                | `https://www.open4me.de/hibiscus/`                                |
| [Hibiscus-Auswertung](https://github.com/Toast-Kuchen/hibiscus-auswertung)        | Einnahmen, Ausgaben, Vermögen, Berichte                                                                           | `https://toast-kuchen.github.io/hibiscus-auswertung`              |
| [Hibiscus-Steuer](https://github.com/Toast-Kuchen/hibiscus-steuer)                | Jahressummen je Steuerposten (in Vorbereitung)                                                                    | wie Hibiscus-Auswertung                                           |
| [hibiscus.splittransaction](https://github.com/ds10git/hibiscus.splittransaction) | einen Umsatz in mehrere aufteilen                                                                                 | `https://hibiscus.tvbrowser.org/`                                 |
| [hibiscus.contextcopy](https://github.com/ds10git/hibiscus.contextcopy)           | Werte eines Kontos oder Umsatzes über das Kontextmenü kopieren                                                    | `https://hibiscus.tvbrowser.org/`                                 |
| [hibiscus.mcp](https://github.com/ruhrgut8en/hibiscus-mcp)                        | lesender Zugriff für KI-Programme                                                                                 | `https://raw.githubusercontent.com/ruhrgut8en/hibiscus-mcp/main/` |

### Eigene Anwendungen, die mit Hibiscus zusammenarbeiten

- [OpenJVerein](https://openjverein.github.io/) – Vereinsverwaltung
- [SynTAX](https://www.willuhn.de/products/syntax) – Finanzbuchhaltung für Selbständige
- [ContractManager](https://github.com/janrieke/contractmanager) – Verträge und Kündigungsfristen (zuletzt 2023 geändert)
- [Hibiscus Payment-Server](https://www.willuhn.de/products/hibiscus-server) mit
  [hibiscus.xmlrpc](https://github.com/willuhn/hibiscus.xmlrpc) und [hibiscus.soap](https://github.com/willuhn/hibiscus.soap)
- Erweiterungen für Jameica selbst (`jameica.ical`, `jameica.webadmin`, `jameica.messaging` …):
  [Plugin-Liste im Wiki](https://www.willuhn.de/wiki/doku.php?id=start#alle_bekannten_jameica-plugins)

### Nicht mehr nutzbar oder eingestellt

| Add-on                                                                                                                                                                             | Grund                                                                                                                               |
| ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------- |
| Original [`hibiscus.mashup` und `finance.websync`](https://hibiscus-mashup.derrichter.de/)                                                                                         | durch dieses Plugin ersetzt ([Umstieg](#umstieg-von-den-originalen-einzel-plugins))                                                 |
| `hibiscus.scripting.*`                                                                                                                                                             | nur noch behalten, wenn ein anderes Add-on sie verlangt ([Einzelheiten](#alte-add-ons-hibiscusscripting))                           |
| [hibiscus.docmanager](https://github.com/faiteanu/hibiscus.docmanager), [hibiscus.ly.toolkit](https://github.com/littleyoda/hibiscus.ly.toolkit)                                   | verlangen das alte `finance.websync` und laufen deshalb neben diesem Plugin nicht ([Einzelheiten](Alte-Add-ons-Abhaengigkeiten.md)) |
| [hibiscus.transferwise](https://github.com/willuhn/hibiscus.transferwise)                                                                                                          | Wise bietet den Abruf über die Schnittstelle nicht mehr an                                                                          |
| [DKB-Kreditkarte (seiferma)](https://github.com/seiferma/io.github.seiferma.jameica.hibiscus.dkb.creditcard), [hibiscus.ffb.depot](https://github.com/bmarwell/hibiscus.ffb.depot) | Projekte archiviert (letzte Änderung 2021 bzw. 2018)                                                                                |

## Browser, Treiber und Selenium Manager

- Der Treiber (`chromedriver`, `msedgedriver` bzw. `geckodriver`) wird vom **Selenium Manager** passend zur
  installierten Browserversion ermittelt und bei Bedarf in `~/.cache/selenium` geladen. Die frühere eigene
  Download-Quelle (`scripting-updates.derrichter.de`) wird nicht mehr benutzt.
- Den Selenium Manager (ein kleines Programm, das den Treiber sucht) lädt das Plugin beim ersten Browser-Abruf
  einmal je Selenium-Version von Maven Central nach `~/.cache/selenium/manager/<Selenium-Version>/`. Dafür
  braucht es nur Zugang zu `repo1.maven.org` (Datei `selenium-manager-<Version>.jar` und deren `.sha256`;
  die Prüfsumme wird kontrolliert). Der in Jameica eingestellte Proxy wird benutzt.
- Den Treiber lädt der Selenium Manager beim Hersteller des Browsers: für Chrome von `googlechromelabs.github.io` und
  `storage.googleapis.com`, für Edge von `msedgedriver.microsoft.com` und für Firefox `geckodriver` ebenfalls über den
  Selenium Manager. Fehlt Firefox selbst, lädt `FirefoxDownload` unter Linux und macOS die offizielle Version von Mozilla
  in `~/.cache/hibiscus-mashup/firefox` (vor dem Entpacken gegen die SHA-256-Prüfsumme aus der `SHA256SUMS`-Liste
   des Releases geprüft); unter Windows muss Firefox einmal manuell installiert werden. Nach einem Update
  des Browsers kann das erneut nötig sein.
- **Schlägt ein Download fehl**, nennt die Fehlermeldung ab 1.0.24 die Adresse und den Grund. Öffnen Sie die Adresse im
  Browser: Geht das auch dort nicht, sperrt vermutlich eine Firewall, ein Virenscanner oder ein Proxy den Zugriff.
- **Kommt der Selenium Manager nicht an** (Firewall, kein Zugang zu Maven Central), hilft eines von drei Dingen:
  - `selenium.manager.url=https://<spiegel>/` in
    `<Jameica-Ordner>/cfg/de.derrichter.finance.websync.connector.BrowserFactory.properties` – der Spiegel
    muss die Dateien wie Maven Central enthalten (`<Version>/selenium-manager-<Version>.jar` und dieselbe
    Datei mit Endung `.sha256`);
  - `SE_MANAGER_PATH=<pfad>` als Umgebungsvariable: Selenium benutzt das dort angegebene Programm direkt,
    das Plugin lädt dann nichts herunter;
  - die Datei von Hand in `~/.cache/selenium/manager/<Selenium-Version>/` ablegen (Windows:
    `selenium-manager.exe`, sonst `selenium-manager`). Sie steckt in der Datei `selenium-manager-<Version>.jar` aus der
    Fehlermeldung. Diese lässt sich auf einem anderen Rechner laden und wie eine ZIP-Datei öffnen. Das Programm liegt darin unter
    `org/openqa/selenium/manager/` im Ordner `windows`, `macos`, `linux-x86_64` oder `linux-arm64`.
- Bei Netzfehlern versucht es das Plugin bis zu dreimal (ab 1.0.23). Klappt es auch dann nicht, steht der Grund in der
  Fehlermeldung (vor 1.0.24 nur im Protokoll, `[WebSync:SeleniumManager]`), und der Browser startet meist nicht. Oft reicht es, den Abruf erneut zu starten.
- **Windows 7 und älter wird nicht unterstützt:** Der Selenium Manager startet dort nicht (Abbruch mit
  Exit-Code -1073741819), und aktuelle Versionen von Chrome (seit 110) und Edge gibt es für Windows 7 nicht
  mehr. Das Plugin erkennt Windows 7, lädt den Selenium Manager dann nicht und erklärt die Lage in Protokoll,
  Fortschrittsanzeige und Fehlermeldung (seit 1.0.13,
  [#20](https://github.com/ajoe/hibiscus.mashup/issues/20)). Browser-Abrufe (z. B. N26) brauchen ein neueres
  Windows.
- **Browser sichtbar:** Normalerweise läuft der Browser unsichtbar. Zur Fehlersuche lässt er sich unter
  _Datei → Einstellungen → Mashup_ mit „Browser sichtbar starten (zur Fehlersuche)“ für alle Konten sichtbar
  starten (ab 1.0.8, gespeichert als `visible=true` in derselben Datei).
- Downloads der Banken landen in `<Temp-Ordner>/chromedriver-downloads`, das Treiber-Protokoll in
  `<Jameica-Ordner>/chromedriver.log` (bei Firefox: `geckodriver.log`).
- **Camouflage-Modus (Buster):** Die Erweiterung Buster 3.4.2 wird nicht mehr mitgeliefert. Beim ersten
  Camouflage-Start lädt `BusterErweiterung` das ZIP des jeweiligen Browsers (Chrome, Edge oder Firefox) von GitHub,
  prüft die festgehaltene SHA-256-Prüfsumme und entpackt es in
  `~/.cache/hibiscus-mashup/buster/3.4.2/<browser>/`. Betroffen sind nur American Express und Weltsparen/Raisin.

### Browser auswählen

Standardmäßig verwendet das Plugin `browser=auto` und versucht nacheinander Chrome, Edge und Firefox. Ab 1.0.20
nennt das Fortschrittsfenster den Grund, wenn ein Browser nicht starten konnte.

Um einen bestimmten Browser zu erzwingen, öffnen Sie im Jameica-Ordner die Datei

```text
cfg/de.derrichter.finance.websync.connector.BrowserFactory.properties
```

Existiert sie noch nicht, legen Sie sie an. Tragen Sie dann eine der folgenden Zeilen ein und speichern Sie die
Datei:

```properties
browser=auto
```

```properties
browser=chrome
```

```properties
browser=edge
```

```properties
browser=firefox
```

`browser=auto` ist der Standard. Mit `browser=firefox` startet das Plugin direkt Firefox. Die Einstellung gilt
für alle Institute, die über den Browser abgerufen werden. In den Mashup-Einstellungen gibt es dafür keinen
Schalter; dort lässt sich nur der sichtbare Start zur Fehlersuche einstellen.

## Zertifikat des Plugin-Repositorys

Seit 1.0.16 ist das Plugin im [Plugin-Repository](../README.md#installation-über-das-plugin-repository-empfohlen)
digital signiert. Beim ersten Öffnen des Repositorys (Reiter „Verfügbare Plugins“) zeigt Jameica das
Zertifikat des Forks an und fragt, ob es ihm vertrauen soll. Es ist selbst ausgestellt, deshalb kennt Jameica
es noch nicht. Bitte den angezeigten Fingerabdruck mit diesem vergleichen und nur dann vertrauen:

- Ausgestellt für: `Hibiscus Mashup Fork Plugin-Signatur`, gültig vom 17.12.2026 bis 14.12.2036
- SHA-256: `D1:F0:D2:40:2D:58:BD:33:F1:46:22:FB:64:C4:C5:6D:94:FC:BE:F6:11:9B:6E:F0:F7:3C:AE:48:DE:55:00:0B`
- SHA-1: `6B:78:CB:3D:84:3E:AE:23:71:D0:D5:39:FD:8D:7E:47:6F:C5:C8:E0`

Danach merkt sich Jameica das Zertifikat. Bei der Installation meldet es „Digitale Signatur des Plugins …
korrekt“ und fragt nicht mehr nach einer fehlenden Signatur. Ein signiertes Plugin kann Jameica auch
automatisch aktualisieren; ohne Signatur geht das nicht.

- **Zertifikat abgelehnt:** Jameica zeigt das Repository dann ohne Plugins. Die vertrauten Zertifikate stehen
  unter _Datei → Einstellungen → Zertifikate_.
- **„Signatur des Plugins … ungültig. Installation abgebrochen“:** Das ZIP passt nicht zur Signatur. Bitte nicht
  manuell installieren, sondern als [Issue](https://github.com/ajoe/hibiscus.mashup/issues) melden.
- **ZIP aus den Releases:** Die ZIPs unter Releases sind nicht signiert. Wer sie über „Manuell aktualisieren…“
  einspielt, kann sie mit der SHA-256-Prüfsumme im Release-Text vergleichen.

## Umstieg von den originalen Einzel-Plugins

Der Umstieg von den getrennten Original-Plugins (Hibiscus.Mashup 0.9.48 und Finance.Websync) läuft **ohne
Migration der Daten**: Jameica behandelt ihn wie ein normales Update. Die Kurzfassung steht im
[README](../README.md#umstieg-für-bestehende-nutzer-migration).

| Daten                                                              | Ort                                                               | Beim Umstieg                                                                 |
| ------------------------------------------------------------------ | ----------------------------------------------------------------- | ---------------------------------------------------------------------------- |
| Non-HBCI-Konten, Umsätze, Salden                                   | Hibiscus-Datenbank (`<Jameica-Ordner>/hibiscus/h2db`)             | bleiben                                                                      |
| Kontooptionen (Benutzername, Kreditkarten-Nr., Camouflage-Modus …) | an den Konten in der Hibiscus-Datenbank                           | bleiben                                                                      |
| Mashup-Einstellungen                                               | `<Jameica-Ordner>/cfg/de.derrichter.hibiscus.mashup.*.properties` | bleiben                                                                      |
| Mashup-Datenbank                                                   | `<Jameica-Ordner>/hibiscus.mashup/h2db/mashup`                    | wird seit 1.0.26 nicht mehr angelegt; vorhandene Dateien bleiben unverändert |
| Mashup-Arbeitsordner (`passports/`)                                | `<Jameica-Ordner>/hibiscus.mashup/`                               | bleibt                                                                       |
| Plugin-Ordner `plugins/hibiscus.mashup`, `plugins/finance.websync` | nur Programmdateien                                               | werden ersetzt bzw. entfernt                                                 |

Ablauf:

1. _Empfohlen:_ unter _Datei → Backups verwalten_ ein Backup anlegen.
2. Neue Version einspielen – **nicht** über _Plugin manuell installieren…_: Das lehnt Jameica für ein schon
   installiertes Plugin immer ab („Das Plugin ist bereits installiert.“). Stattdessen eine dieser Möglichkeiten:
   - aus dem [Plugin-Repository](../README.md#installation-über-das-plugin-repository-empfohlen)
     (Reiter _Verfügbare Plugins_),
   - unter _Datei → Einstellungen → Plugins_ das installierte **Hibiscus.Mashup** auswählen,
     **„Manuell aktualisieren…“** klicken und die ZIP-Datei der aktuellen Version von den
     [Releases](https://github.com/ajoe/hibiscus.mashup/releases) wählen,
   - bei geschlossenem Jameica die ZIP-Datei in den Ordner `<Jameica-Ordner>/updates/` kopieren.

   Jameica spielt das ZIP beim nächsten Start ein und ersetzt dabei den alten Plugin-Ordner.

3. **Jameica neu starten.** Mashup findet das alte Plugin `finance.websync`, merkt es zum Entfernen vor und
   meldet: _„… wurde automatisch zum Entfernen vorgemerkt … Bitte starten Sie Jameica neu.“_ In dieser
   Sitzung bleibt Mashup absichtlich inaktiv, damit nicht zwei Programmstände gleichzeitig laufen.
4. **Jameica ein zweites Mal neu starten.** Jameica löscht den Ordner `plugins/finance.websync`, danach läuft
   Mashup normal mit allen bisherigen Konten.

Das alte Plugin muss also **nicht von Hand gelöscht werden**. Sonderfälle:

- Liegt `finance.websync` im schreibgeschützten Programmordner von Jameica (System-Plugin-Ordner), kann es
  nicht zum Entfernen vorgemerkt werden; dann nennt die Meldung den Ordner, und er muss mit
  Administrator-Rechten gelöscht werden. Ein „Deaktivieren“ ohne Löschen kennt Jameica nicht.
- Wer `finance.websync` selbst deinstalliert (_Datei → Einstellungen → Plugins_), spart den zweiten
  Neustart. Das geht erst **nach** dem Installieren des neuen Mashup, weil die alte Version 0.9.48
  `finance.websync` zwingend voraussetzt.

Das frühere „Rundum-Sorglos-Paket“ gibt es nicht mehr; neue Versionen kommen aus dem
[Plugin-Repository](../README.md#installation-über-das-plugin-repository-empfohlen) oder von den Releases.

## Konten anlegen und abrufen

### Neues non-HBCI-Konto anlegen

„Non-HBCI“ heißt: ein Institut, das Hibiscus nicht über HBCI/FinTS erreicht. Ein solches Konto legt der
Assistent im Menü _Mashup → Neues non-HBCI Konto anlegen_ an: die IBAN eingeben und mit „Prüfen“
automatisch ausfüllen lassen oder das Institut aus der Liste wählen. Geben Sie dort eine deutsche IBAN ein, schlägt der
Assistent ab 1.0.27 die Kontonummer daraus vor; Sie können sie ändern. Danach erscheint das Konto in Hibiscus
und wird wie jedes andere Konto abgerufen. Die Optionen des Kontos (z. B. Benutzername, Support-Paket)
stehen in Hibiscus in den Sync-Optionen des Kontos.

Alle Institute sind im Plugin enthalten; das Nachladen von Institut-Plugins („non-HBCI Plugins online
suchen…“) gibt es nicht mehr. Welche Institute zuletzt geprüft wurden, steht im
[README → Stand der Institute](../README.md#stand-der-institute).

### Welche Umsätze werden abgerufen?

- **Erster Abruf (Komplettabruf):** Hat das Konto noch kein Saldo-Datum oder keine Umsätze, ruft das Plugin
  alle Umsätze ab, die das Institut anbietet (bei PayPal höchstens etwa drei Jahre).
- **Jeder weitere Abruf** beginnt 14 Tage vor dem letzten Abruf (Saldo-Datum), damit auch nachträglich
  gebuchte Umsätze ankommen. Liegt der letzte Abruf sehr lange zurück, beginnt er an der Grenze des Instituts.

### Alle Umsätze neu abrufen

_Vorher ein Backup anlegen_ (Jameica legt im Normalfall selbst eines an).

In Hibiscus in der Kontenliste mit der rechten Maustaste auf das Konto klicken und **Erweitert → Saldo und Datum
zurücksetzen…** wählen. Der nächste Abruf ist dann ein Komplettabruf. Die gespeicherten Umsätze bleiben erhalten.
Vorhandene erkennt das Plugin nur, wenn die Bank sie unverändert liefert. Deshalb danach prüfen, ob etwas doppelt ist, und
im Zweifel das Backup zurückspielen. Umsätze vorher löschen ist nicht nötig: Was die Bank nicht mehr liefert, käme nicht zurück.

### Überweisungen und die Empfängerprüfung

Seit dem 09.10.2025 gleichen Banken vor einer Überweisung den Namen des Empfängers mit der IBAN ab. Die Überweisungen, die das Plugin über die
Bankseiten ausführt ([ING](https://www.ing.de/), [N26](https://n26.com/de-de/), [Openbank](https://www.openbank.de/)), stammen aus der Zeit davor und sind seitdem **ungetestet**. Ob das Plugin eine Warnung der
Bank dabei anzeigt, ist nicht bekannt. Führen Sie Überweisungen deshalb besser direkt bei der Bank aus. Auf Saldo und Umsätze hat das keinen Einfluss.

## Banken und Institute im Einzelnen

<a id="institute-im-einzelnen"></a>

Die folgenden Abschnitte enthalten die Details zu den Instituten aus der README-Tabelle. Der
[Stand der Institute](../README.md#stand-der-institute) nennt zu jeder Bank Stand und kurze Hinweise;
hier stehen die Einzelheiten zum Einrichten oder Abrufen. Die Versions- und Testgeschichte steht in
[ENTWICKLUNG.md](ENTWICKLUNG.md#stand-der-institute-im-einzelnen). Alte Anker mit Aktionstexten bleiben
als Aliase erhalten.

### Advanzia Bank

**Bankseiten:** [Advanzia Bank](https://www.advanzia.com/de-de/privatkunden) · [free.at](https://www.free.at/)

<a id="advanzia-anmeldung-per-app-statt-sms"></a>

#### Anmeldung per App statt SMS

Unter _Datei → Einstellungen → Mashup_ lässt sich bei „Zwei-Faktor-Authentifizierung“ zwischen
„SMS-Versand“ (Standard) und „Authentifizierung über App“ wählen. Die App-Authentifizierung wird nur
verwendet, wenn die Bank sie auf der Anmeldeseite anbietet, also die Smartphone-App aktiviert ist; sonst
bleibt es beim SMS-Versand. Beim Abruf zeigt das Plugin den dreistelligen Code zum Vergleich mit der
Advanzia-App an und wartet auf die Freigabe in der App; das Fenster schließt sich danach von selbst (ab 1.0.20).

### Akbank

**Bankseite:** [Akbank](https://www.akbank.de)

Ab 1.0.24 mit neuem Menüpunkt und Semikolon in der Beschreibung, mit Testversion bestätigt.

### Amazon VISA (Zinia)

**Bankseite:** [Amazon VISA (Zinia)](https://www.amazon.de/visa)

Neu ab 1.0.24 und noch nicht mit echten Konten bestätigt.

- **Kundenkennung** ist die E-Mail-Adresse bei Zinia, **Passwort** die 4-stellige PIN.
- **Kontonummer** sind die letzten 4 Ziffern der Karte. Nach einem Kartentausch tragen Sie dort die neuen Ziffern ein.
- Für Umsätze, die älter als 90 Tage sind, schickt Zinia einen Code per SMS. Das ist meist nur beim ersten Abruf nötig.
- **Umstieg von hibiscus.syncNorthTommy:** Stehen die 4 Ziffern dort im Unterkonto, nutzt dieses Plugin sie ebenfalls. Stellen Sie im Konto
  den Zugangsweg um. Die Umsätze haben dieselben Nummern und sollten nicht doppelt kommen; ein Backup vorher ist trotzdem sinnvoll.

### American Express

**Bankseite:** [American Express](https://www.americanexpress.com/de/)

<a id="american-express-umsätze-aus-einer-csv-datei"></a>

#### Umsätze aus einer CSV-Datei

American Express lässt den Browser, den das Plugin steuert, oft nicht zur Anmeldung zu ([#55](https://github.com/ajoe/hibiscus.mashup/issues/55)).
Das Plugin umgeht diese Prüfung bewusst nicht. Ab Version 1.0.24 können Sie sich stattdessen in Ihrem eigenen Browser anmelden und dem Plugin
die heruntergeladene Datei geben. Mit einer echten Datei hat das ein Nutzer bestätigt ([#62](https://github.com/ajoe/hibiscus.mashup/pull/62#issuecomment-8308653680)).
Mehrere Karten auf einmal gehen ab 1.0.28, das ist mit echten Dateien noch ungetestet.

**Einmal einrichten:** In Hibiscus das Amex-Konto öffnen, _Synchronisierungsoptionen_ anklicken und
„Umsätze aus einer CSV-Datei übernehmen (Anmeldung im eigenen Browser)“ aktivieren.

**Bei jedem Abruf:**

1. Konto wie gewohnt synchronisieren. Es öffnet sich ein Fenster mit der Anleitung.
2. _Seite der Bank öffnen_, anmelden, bei den Umsätzen der Karte den genannten Zeitraum wählen und als CSV herunterladen, am besten **mit allen Details**.
3. Ab 1.0.28 findet das Fenster neue Dateien mit allen Details im Ordner „Downloads“ selbst. Sonst: _CSV-Dateien auswählen …_. Das Fenster zeigt,
   wie viele Umsätze dieser Karte aus welchem Zeitraum darin stehen.
4. Auf Wunsch den offenen Betrag der Karte eintragen, dann _Umsätze übernehmen_.

- **Kontostand:** Die Datei enthält keinen. Ohne Eintrag rechnet das Plugin mit dem bisherigen Kontostand weiter. Beim ersten Import sollten Sie den
  offenen Betrag eintragen, sonst beginnt der Kontostand bei null. Ein Guthaben tragen Sie mit Minus ein.
- **Datei nicht öffnen:** Wählen Sie die Datei so aus, wie Amex sie liefert. Nach dem Speichern mit Excel oder einem ähnlichen Programm kann sie
  unlesbar sein („Umsatz 1 der Datei hat 1 statt 11 Spalten“).
- **Mehrere Karten (ab 1.0.28):** Aktivieren Sie die Option bei jedem Amex-Konto und laden Sie gleich die Dateien aller Karten herunter, jeweils
  mit allen Details. Das Plugin ordnet sie über die Endziffern den Konten zu. Für die übrigen Karten desselben Abrufs öffnet sich dann kein Fenster
  mehr, außer beim ersten Import einer Karte; deren Kontostand rechnet das Plugin aus den neuen Umsätzen weiter.
- **Doppelte Umsätze:** Schon gespeicherte erkennt das Plugin, die Zeiträume dürfen sich also überschneiden.
- **Partnerkarten:** Ihre Umsätze kommen zur Hauptkarte. Hat die Partnerkarte ein eigenes Konto in Hibiscus, werden sie bei der Hauptkarte übergangen;
  rufen Sie dann beide Konten ab. Das klappt nur mit allen Details, weil sonst keine Kartennummer in der Datei steht.
- **Datei löschen:** Das Plugin lässt die Datei liegen. Sie enthält Ihre Umsätze, löschen Sie sie, wenn Sie sie nicht mehr brauchen.

<a id="ayvens-bank-früher-leaseplan-bank"></a>

### Ayvens Bank

**Bankseite:** [Ayvens Bank](https://www.ayvensbank.de)

Neues Online-Banking unter `sparen.ayvensbank.de`; der SMS-Code hat 8 Stellen (ab 1.0.24).

<a id="bank-norwegian-kreditkarte-sparkonto"></a>

### Bank Norwegian

**Bankseite:** [Bank Norwegian](https://www.banknorwegian.de)

Neu ab 1.0.24. Kundenkennung ist die Mobilnummer, Passwort das Geburtsdatum (TT.MM.JJJJ); jede
Anmeldung muss in der App der Bank freigegeben werden. Beim Sparkonto wurden bisher Anmeldung und
Kontostand bestätigt, Umsätze gab es dort keine.

<a id="bank-of-scotland-tagesgeld"></a>

### Bank of Scotland

**Bankseite:** [Bank of Scotland](https://www.bankofscotland.de)

Nur das Tagesgeld wird abgerufen, Festgeld nicht. Manche Konten zeigen keinen Kontostand an; der
Abruf rechnet dann aus den Umsätzen. Altes `hibiscus.scripting.poi`-Add-on kann den Abruf stören.

### Bausparkasse Schwäbisch Hall

**Bankseite:** [Bausparkasse Schwäbisch Hall](https://www.schwaebisch-hall.de)

<a id="bausparkasse-schwäbisch-hall-umstellung-von-mahoe"></a>

#### Umstellung von Mahoe

Bisher rief das Plugin Mahoe die Konten der Bausparkasse ab. Jetzt übernimmt der Abruf von
Hibiscus.Mashup. Beim Start fragt Hibiscus.Mashup, ob die bestehenden Konten umgestellt werden sollen:

- **Ja:** Konto, Vertragsnummer und alle Umsätze bleiben erhalten; nur der Abrufweg wechselt.
- **Nein:** Alles bleibt, wie es ist. Die Frage kommt bei jedem Start wieder, bis die Konten umgestellt sind.

Vor der Umstellung empfehlen wir ein Backup unter _Datei → Backups verwalten_.

**Unterkonto:** Der Kontoassistent fragt das Unterkonto nicht ab. Haben mehrere Verträge dieselbe Kontonummer
(z. B. Bausparvertrag Sparphase und Darlehensphase), tragen Sie es danach in den Kontodaten von Hibiscus im Feld
_Unterkonto_ ein, und zwar als Code und Vertragstyp, getrennt durch `%`, z. B. `T04%Bausparvertrag Sparphase`.
Code und Typ stehen in MEIN KONTO bei den Verträgen. Ohne Unterkonto nimmt der Abruf nur die Kontonummer; ist sie
nicht eindeutig, bricht er mit einem Hinweis ab.

**Kontonummer:** Es ist die Bausparnummer ohne den Buchstaben und die Ziffern dahinter, also nur die Ziffern vor dem
Buchstaben. Die Kundenkennung ist die E-Mail-Adresse oder die Online-Kundennummer aus MEIN KONTO, nicht der VR-Login.
Die BLZ ist 62220000. Der Abruf geht erst ab 1.0.24 und zeigt das laufende Jahr und die zwei davor.

**Wenn ein Konto nicht abgerufen werden kann:** Die anderen Konten derselben Anmeldung werden trotzdem abgerufen. Die
Fehlermeldung erscheint nur bei dem Konto, das nicht geklappt hat. Typische Ursache: falsches Unterkonto oder eine
Vertragsnummer, die MEIN KONTO nicht eindeutig zuordnet.

**Warnungen im Abruf:**

- _„… Umsätze ohne Betrag … ausgelassen“:_ Die Bank hat bei einigen Umsätzen keinen Betrag geliefert. Diese Umsätze fehlen
  im Konto. Prüfen Sie den Zeitraum in MEIN KONTO.
- _„Kontostand und Umsätze … passen nicht zusammen“:_ Die Summe der Umsätze ergibt nicht den Kontostand der Bank. Prüfen
  Sie das Konto, bevor Sie sich auf die Salden verlassen.

**Umstellung und Dubletten:** Eine Umstellung von Mahoe ist nicht rückgängig zu machen. Ein Nutzer hat nach der
Umstellung mit eigenem Konto geprüft: keine doppelten Umsätze.

<a id="bbva-girokonto"></a>

### BBVA

**Bankseite:** [BBVA](https://www.bbva.de)

Nur das Girokonto wird abgerufen, höchstens 89 Tage zurück. Die Anmeldung läuft im sichtbaren
Browserfenster; einen SMS-Code geben Sie dort ein. Tagesgeld und Karten: SyncusGnampfus laut Projekt.

### C24 Bank

**Bankseite:** [C24 Bank](https://banking.c24.de)

Anmeldung per QR-Code mit der C24-App (BLZ 50024024); ab 1.0.27 auch Pockets. Die Abmeldung klappt
erst ab 1.0.24. Alternativ gibt es das C24-Plugin von cinatic (siehe
[Welche Add-ons für Hibiscus gibt es?](#welche-add-ons-für-hibiscus-gibt-es-und-wo-bekomme-ich-sie)).

### Consors Finanz

**Bankseite:** [Consors Finanz](https://www.consorsfinanz.de/)

Neues Portal der Bank (ab 1.0.24). Verlangt die Bank eine Anmeldung in ihrer App, dort anmelden und
den Abruf wiederholen.

### DKB-VISA

**Bankseite:** [Deutsche Kreditbank AG (DKB)](https://www.dkb.de)

<a id="dkb-visa-über-fints-abrufen"></a>

#### Über FinTS abrufen

Hibiscus kann die Karte inzwischen selbst über FinTS abrufen, ohne Browser und Anti-Roboter-Prüfung. Ein Nutzer hat so
umgestellt ([#26](https://github.com/ajoe/hibiscus.mashup/issues/26)).

1. Nötig ist eine Hibiscus-Version mit Kreditkartenabruf über FinTS, derzeit nur als Nightly ab 21.12.2026.
2. Backup anlegen: _Datei → Backups verwalten_.
3. Den Bankzugang (PIN/TAN) der DKB in Hibiscus einmal neu synchronisieren. Hibiscus legt für die Karte ein neues Konto an, das Sie wie
   gewohnt abrufen.
4. Bisherige Umsätze übernehmen: aus dem alten Konto exportieren und in das neue importieren. Danach auf doppelte Umsätze prüfen, vor
   allem im Zeitraum, den beide Konten enthalten.
5. Das alte Konto deaktivieren, sonst ruft das Plugin es weiter ab.

Das alte Konto selbst auf FinTS umzustellen, klappte bei dem Nutzer nicht, es kam immer eine Fehlermeldung.

Mit älteren Hibiscus-Versionen geht der Abruf weiter über dieses Plugin.

<a id="dkb-visa-anti-roboter-prüfung-wird-nicht-fertig"></a>

#### Anti-Roboter-Prüfung wird nicht fertig

Die DKB lässt den Browser beim Anmelden eine Rechenaufgabe lösen (Friendly Captcha). Oft dauert das ein bis zwei Minuten.
Der Anbieter macht die Aufgabe aber schwerer, wenn ihm ein Browser verdächtig vorkommt oder viele Anfragen hintereinander
kommen. Ein vom Plugin gesteuerter Browser kann deshalb an einer Aufgabe hängen, die im normalen Browser Sekunden dauert.

- Mit der Hibiscus-Nightly geht es ganz ohne diese Prüfung: [DKB-VISA über FinTS abrufen](#dkb-visa-über-fints-abrufen).
- Den Abruf **nicht mehrmals hintereinander** wiederholen, sondern später noch einmal versuchen.
- Andere Programme während des Abrufs schließen.
- **Durchlaufen lassen:** Ab 1.0.18 wartet das Plugin bis zu 3 Stunden, solange die Prüfung rechnet (vorher 3 Minuten). Nach
  einer Minute zeigt Jameica dazu ein Fenster, dort lässt sich der Abruf abbrechen. In der Nähe bleiben: Danach will die DKB
  noch die Freigabe in der App. Dauert die Prüfung sehr lange, darf der Rechner nicht in den Ruhezustand gehen.
- Wird die Prüfung auch dann nicht fertig, ist der Rechner dafür zu langsam. Das Plugin umgeht die Prüfung bewusst nicht.

Seit Dezember 2026 melden mehrere Nutzer, dass die Prüfung viel länger dauert, auch mit älteren Plugin-Versionen
([#26](https://github.com/ajoe/hibiscus.mashup/issues/26), [#28](https://github.com/ajoe/hibiscus.mashup/issues/28)). Bei einem war sie je nach
Rechner nach 4 Minuten, 13 bis 23 Minuten oder knapp 2,5 Stunden fertig (die Anmeldung klappte auch danach),
bei anderen nach etwa 95 Sekunden ([#31](https://github.com/ajoe/hibiscus.mashup/issues/31)).

Nach der Prüfung fragt die DKB die Freigabe in der DKB-App an. Ab 1.0.17 zeigt Jameica dann ein Fenster „Freigabe in der
DKB-App“, das sich nach der Freigabe von selbst schließt. Das Plugin wartet bis zu 3 Minuten darauf.

### DWS Altersvorsorge

**Bankseite:** [DWS Altersvorsorge](https://www.dws.de)

Neu ab 1.0.27. Gesamtwert, Bestand und Verwaltungskosten (sie erscheinen als Verkauf) sind mit einem echten Depot bestätigt, Käufe noch nicht.
Die DWS zeigt nur die Umsätze der letzten 3 Jahre.

- Gilt für Altersvorsorgeverträge (z. B. Riester), die Sie unter `online.dws.de` sehen. Normale DWS-Depots führt seit Dezember 2022 MorgenFund;
  sie werden nicht abgerufen.
- **Kundenkennung** ist die Vertragsnummer (ein Buchstabe und 7 Ziffern), **Passwort** die PIN. Alternativ gehen E-Mail-Adresse und Passwort.
- **Kontonummer** sind die Ziffern der Vertragsnummer ohne den Buchstaben. Hibiscus lässt dort nur Ziffern zu.
- **Einzelne Fonds:** Hibiscus kennt nur den Gesamtwert. Bestand, Käufe und Verkäufe zeigt das Plugin
  [hibiscus.depotviewer](https://github.com/littleyoda/hibiscus.depotviewer). Installieren Sie es am besten vor dem ersten Abruf.
- Meldet der Abruf „Nicht übernommen, weil Kauf oder Verkauf unklar ist“, schreiben Sie die genannten Bezeichnungen bitte in
  [#77](https://github.com/ajoe/hibiscus.mashup/issues/77). Gesamtwert und Bestand stimmen trotzdem.
  Spätere Abrufe lesen nur die letzten Wochen. Um ältere Umsätze nachzuholen, setzen Sie beim Konto Saldo und Datum zurück
  (Kontextmenü in der Kontenliste) und rufen erneut ab.

### easybank / Barclays

**Bankseite:** [easybank (früher Barclays)](https://www.easybank.de/)

Kreditkarte und Tagesgeld werden über die easybank-Seiten abgerufen; das Festgeld ist noch offen.
Bei der Kreditkarte kann eine langsame Umsatzseite den Abruf brechen – erst ab 1.0.26 behoben.
Alte Add-ons `hibiscus.scripting.*` können den Abruf stören, siehe
[Alte Add-ons](#alte-add-ons-hibiscusscripting).

### gebührenfrei.de

**Bankseite:** [gebührenfrei.de (Advanzia Bank)](https://www.advanzia.com/de-de/privatkunden)

<a id="gebührenfreide-nur-die-letzten-monate"></a>

#### Nur die letzten Monate

Das neue Kundenportal zeigt Umsätze nur für etwa 6 Monate an, mehr kann das Plugin dort nicht abrufen. Ältere Umsätze stehen in den PDF-Rechnungen im Kundenportal; sie liest das Plugin im neuen Portal nicht. Lag der letzte Abruf länger zurück, bleibt eine Lücke, auf die das Protokoll des Abrufs hinweist. Im Kundenportal muss als Sprache Deutsch eingestellt sein.

### Hanseatic Bank

**Bankseite:** [Hanseatic Bank](https://www.hanseaticbank.de)

Im Fork angepasst, aber noch ungetestet. Mit SyncusGnampfus funktioniert der Abruf laut Projekt
(Stand 02/2026); welche Add-on-Version beim Anlegen gewählt wird, entscheidet, welches Add-on
verwendet wird – siehe [Welche Bank behandelt welches Add-on?](#welche-bank-behandelt-welches-add-on).

<a id="ikano-bank-fleks-horten-tagesgeld"></a>

### Ikano Bank

**Bankseite:** [Ikano Bank](http://www.ikanobank.de)

Neues Portal der Bank (ab 1.0.24), mit Testversion bestätigt. Der Eintrag „Ikano Bank AB (publ)“
gilt nur für das Tagesgeld; die Kreditkarte ist als Ikea Family Visa abrufbar:
[Ikea Family Visa](#ikea-family-visa).

### Ikea Family Visa

**Bankseite:** [Ikea Family Visa (Ikano Bank)](https://ikanobank.de)

Neu ab 1.0.26 und mit einer Testversion von einem Nutzer bestätigt.

- Wählen Sie im Assistenten **Ikea Family Visa (Ikano Bank)**. Der Eintrag „Ikano Bank AB (publ)“ gilt nur für das Tagesgeld, es hat ein anderes Portal.
- **Kundenkennung** ist die E-Mail-Adresse, mit der Sie sich im Onlinebanking der Ikano Bank anmelden. Ein Passwort gibt es nicht.
- **Kontonummer** sind die letzten 4 Ziffern der Karte. Sie zählen nur, wenn zu Ihrem Zugang mehrere Karten gehören.
- **Jeden Abruf** geben Sie in der App zur Karte frei, dafür haben Sie 4 Minuten Zeit. Ein Abruf ohne Handy ist nicht möglich.

### Miles & More

<a id="miles--more-über-fints"></a>

#### Über FinTS

Die Karte kommt seit Oktober 2025 von der Deutschen Bank. Hibiscus ruft sie selbst über FinTS ab; in diesem Plugin ist
sie ab 1.0.24 nicht mehr wählbar. Ein Nutzer hat den Abruf bestätigt ([#59](https://github.com/ajoe/hibiscus.mashup/issues/59)).

1. Nötig ist eine Hibiscus-Version mit Kreditkartenabruf über FinTS, derzeit nur als Nightly ab 21.12.2026.
2. In Hibiscus einen Bankzugang (PIN/TAN) mit BLZ `50070439` und Adresse `fints.miles-and-more-kreditkarte.com` anlegen.
3. Benutzerkennung ist die Deutsche Bank ID, die Freigabe läuft über BestSign.

### N26

**Bankseite:** [N26](https://n26.com/de-de/)

Der Abruf ist mit 1.0.1 im Forum und mit 1.0.25-test3 am 31.12.2026 von einem Nutzer bestätigt.
Die Übersetzung der Buchungstypen (1.0.4) ist noch ungetestet; vorher ein Backup anlegen.
Überweisungen: [Empfängerprüfung ungetestet](#überweisungen-und-die-empfängerprüfung).

### PayPal

**Bankseite:** [PayPal](https://www.paypal.com/de/)

PayPal wird über die **klassische NVP-API** von PayPal abgerufen; so ist der Abruf im Fork getestet. Das
Auslesen der PayPal-Webseite ist noch im Plugin enthalten, aber ungetestet.

**Einrichten:**

1. API-Zugang bei PayPal beantragen
   (<https://www.paypal.com/businessmanage/credentials/apiAccess>) und dort „NVP/SOAP-API-Integration
   (klassisch)“ wählen. PayPal zeigt dann API-Benutzername, API-Passwort und API-Signatur an.
   Eine schon beantragte Signatur lässt sich später unter
   <https://www.paypal.com/businessprofile/mytools/apiaccess/firstparty/signature> wieder anzeigen
   (bei allen drei Feldern „Anzeigen“ klicken).
2. In Hibiscus in den Sync-Optionen des PayPal-Kontos eintragen:
   - „API-Synchronisation aktivieren (kein ScreenScrapping)“: `true`
   - „API-Benutzername“ und „API-Unterschrift“ (die Signatur) – der API-Benutzername ist nicht die
     E-Mail-Adresse des PayPal-Kontos, sondern der von PayPal erzeugte Name; er enthält `_api`
   - „API-Abrufintervall (Std)“: Länge eines Abschnitts in **Stunden**, z. B. `24`
3. Beim Abruf fragt das Plugin nach dem API-Passwort. Ist in Hibiscus das Speichern von PINs eingeschaltet,
   merkt es sich das Passwort; nach einem fehlgeschlagenen Abruf fragt es erneut.

Fehlt einer dieser Werte, bricht der Abruf mit einer Meldung wie „Die API-Unterschrift wurde nicht gesetzt“
oder „Das API-Abrufintervall wurde nicht gesetzt“ ab; einen Rückfall auf die Webseite gibt es dann nicht.

**Abruf-Intervall:** Das Plugin fragt den Zeitraum in Abschnitten dieser Länge ab. PayPal liefert je Anfrage
höchstens **100 Transaktionen**. Enthält ein Abschnitt mehr, meldet PayPal
`Fehler-Code: 11002: The number of results were truncated...`, und der Abruf bricht ab (es werden keine
Umsätze teilweise übernommen). Abhilfe: das Intervall verkleinern, z. B. von `24` auf `12` Stunden.

Anhaltspunkte aus der alten Projektseite: rund `4032` Stunden (etwa ein halbes Jahr) für Privatleute mit
wenigen Umsätzen, `168` Stunden (eine Woche) für kleine Unternehmen, unter `24` Stunden für große. Je kleiner
das Intervall, desto mehr Anfragen braucht ein Abruf und desto länger dauert er – vor allem der erste
Komplettabruf.

<a id="postbank-kreditkarte"></a>

### Postbank

**Bankseite:** [Postbank](http://www.postbank.de)

Erst ab 1.0.28 passt der Abruf zur umgebauten Seite der Bank; mit echtem Zugang ist er noch ungetestet.
Im Plugin werden nur Kreditkarten abgerufen; Girokonten gehen über FinTS direkt in Hibiscus.

**Versuchen Sie es zuerst mit FinTS:** Nach einer Rückmeldung
([#78](https://github.com/ajoe/hibiscus.mashup/issues/78)) lässt sich auch die Kreditkarte so abrufen, ganz ohne dieses Plugin.

- Kundenkennung ist die **Postbank ID** (nicht nur Ziffern).
- Ins Feld „Unterkonto“ gehört die 16-stellige Kartennummer ohne Leerzeichen, vollständig oder so maskiert wie
  im Online-Banking (`1234********5678`).
- Jede Anmeldung kann eine Freigabe mit BestSign verlangen. Die Anfrage geht an Ihr bevorzugtes Gerät.
- Die Bank zeigt höchstens 18 Monate. Hält sie Umsätze zurück, die älter als 90 Tage sind, steht eine Warnung
  im Synchronisations-Protokoll.
- Vorgemerkte Umsätze fehlen, bis die Bank sie gebucht hat.

### Raisin

**Bankseite:** [Raisin](https://www.raisin.com/de-de/)

<a id="raisin-einzelne-tages--und-festgelder"></a>

#### Einzelne Tages- und Festgelder

Das Raisin-Konto selbst wird wie bisher abgerufen. Ab Version 1.0.24 kann jedes Tages- oder Festgeld zusätzlich ein eigenes
Konto in Hibiscus haben. Das ist noch mit keinem echten Konto getestet; Rückmeldungen sind willkommen.

1. Bei Raisin die Anlage öffnen. In der Adresszeile steht hinter `depositId=` die Kennung, z. B. `ABC_111_222_333_444`.
2. In Hibiscus mit dem Assistenten ein weiteres Raisin-Konto anlegen, mit derselben Kontonummer und Kundenkennung (E-Mail-Adresse).
3. In den Kontodaten von Hibiscus die Kennung **ohne Unterstriche** ins Feld _Unterkonto_ eintragen, also `ABC111222333444`, und dem Konto eine
   passende Bezeichnung geben. Das Raisin-Konto selbst behält ein leeres Unterkonto.

**Reihenfolge beachten:** Das Unterkonto vor dem ersten Abruf eintragen, sonst landen die Umsätze des Raisin-Kontos im neuen Konto.

- **Mehrere Konten:** Beim Synchronisieren reicht eine Anmeldung für alle Raisin-Konten mit derselben Kundenkennung.
- **Verlängerung:** Verlängert Raisin ein Festgeld, entsteht nach unserem Stand eine neue Anlage mit neuer Kennung. Dafür ein neues Konto anlegen.
- **Fremdwährung:** Anlagen, die nicht in Euro geführt werden, ruft das Plugin nicht ab.
- **Warnung „Kontostand und Umsätze … passen nicht zusammen“:** Bitte die Umsätze mit der Seite von Raisin vergleichen, vor allem Plus und Minus.

### Revolut Business

**Bankseite:** [Revolut Business](https://www.revolut.com/de-DE/business/)

Ab 1.0.24 ruft Hibiscus.Mashup Kontostand und Umsätze von **Revolut Business** ab. Privatkonten gehen nicht, dafür bietet Revolut keine
solche Schnittstelle. Der Abruf ist neu und noch mit keinem echten Zugang getestet. Bitte melden Sie, ob er klappt.

**Voraussetzung** ist ein Tarif mit Zugriff auf die Business API. Laut Revolut sind das Grow, Scale und Enterprise, nicht Basic.

1. Legen Sie das Konto an ([Anleitung](#neues-non-hbci-konto-anlegen)) und wählen Sie _Revolut Business_. Als Anmeldekennung tragen Sie einen Namen
   für Ihren Schlüssel ein, z. B. `Revolut`. Als Kontonummer nehmen Sie die letzten 10 Ziffern der IBAN.
2. Rufen Sie das Konto ab. Beim ersten Mal öffnet sich ein Fenster mit einem öffentlichen Schlüssel. Klicken Sie auf _Schlüssel kopieren_.
3. Öffnen Sie die [API-Konsole von Revolut](https://developer.revolut.com/docs/guides/api-console/create-key) und legen Sie einen API-Schlüssel an.
   Er braucht nur Leserechte: unter _Accounts_ für _Accounts_ und _Transactions_. Bitte geben Sie ihm keine Rechte für Zahlungen.
4. Fügen Sie dort im Schritt für die Signatur den öffentlichen Schlüssel ein.
5. Kopieren Sie den API-Schlüssel in das Fenster von Hibiscus. Revolut zeigt ihn nur einmal an.

Hibiscus speichert den Schlüssel mit dem Master-Passwort verschlüsselt, auch wenn das Speichern von PINs ausgeschaltet ist.

**Mehrere Währungen:** Jede Währung ist bei Revolut ein eigenes Konto. Legen Sie in Hibiscus für jede ein Konto an, alle mit derselben Anmeldekennung.
Dann reicht ein Schlüssel. Passt die IBAN zu mehreren Konten, fragt der erste Abruf, welches gemeint ist.

**Gebühren** erscheinen als eigener Umsatz. **Offene Zahlungen** kommen erst nach Hibiscus, wenn sie gebucht sind.

**Neuer Schlüssel oder falsches Konto gewählt:** Haken Sie in den Sync-Optionen des Kontos _API-Schlüssel neu eingeben_ an, fragt der nächste
Abruf wieder nach dem Schlüssel. Leeren Sie dort die _Konto-ID bei Revolut_, können Sie das Konto neu wählen.

#### Umstieg von HibiscusRevolut

Das Add-on [HibiscusRevolut](https://github.com/UB-GH/HibiscusRevolut) meldet sich mit `client_id` und `client_secret` an. Diesen Weg führt Revolut
als veraltet. Die alten Angaben helfen hier nicht weiter, Sie brauchen einen neuen API-Schlüssel (siehe oben).

1. Deinstallieren Sie HibiscusRevolut und starten Sie Jameica neu.
2. Öffnen Sie das bisherige Konto in Hibiscus und wählen Sie als Zugangsweg _non-HBCI (Hibiscus.Mashup)_.
3. Tragen Sie im Konto die IBAN und als BIC `REVOLT21XXX` ein, falls sie fehlen. Beides steht in der Revolut-App. An der BIC erkennt Hibiscus.Mashup das Konto.
4. Rufen Sie das Konto ab und richten Sie den Schlüssel ein.

Hat das Konto schon Umsätze, zum Beispiel aus einem CSV-Import, können sie beim ersten Abruf doppelt erscheinen. Legen Sie in dem Fall besser
ein neues Konto an.

<a id="openbank-santander-consumer-bank"></a>

### Openbank/Santander Consumer Bank

**Bankseite:** [Openbank](https://www.openbank.de/)

Im Assistenten „Openbank“ wählen; die frühere Santander Consumer Bank AG heißt jetzt Openbank.
Giro- und Tagesgeldkonten sowie Kreditkarten sind bestätigt; ältere Kreditkarten-Umsätze kommen aus
PDF-Abrechnungen (ab 1.0.20), beim Komplettabruf bis zu 24 Monate zurück. Überweisungen:
[Empfängerprüfung](#überweisungen-und-die-empfängerprüfung).

<a id="tf-bank-kreditkarte-tagesgeld"></a>

### TF Bank

**Bankseite:** [TF Bank](https://tfbank.de/tagesgeldkonto)

Kreditkarte neu ab 1.0.24, mit Testversion bestätigt; das Tagesgeld ist umgebaut und noch ungetestet.

### Trade Republic

**Bankseite:** [Trade Republic](https://traderepublic.com/de-de)

<a id="trade-republic-konto-und-depot"></a>

#### Konto und Depot

Neu ab 1.0.24 und von einem Nutzer bestätigt. Konto und Depot sind in Hibiscus zwei Konten:

1. Unter _Neues non-HBCI-Konto anlegen_ „Trade Republic“ wählen und erst das Girokonto, dann das Depot anlegen.
   Für das Depot den Knopf „Neues Depot“ nehmen und das Feld IBAN leer lassen. Bis 1.0.26 legt „Prüfen“ mit der IBAN immer ein Girokonto an,
   ab 1.0.27 fragt es nach der Kontoart. Den Namen des Kontos zu ändern macht aus einem Girokonto kein Depot.
2. **Kundenkennung** ist bei beiden dieselbe Mobilnummer, **Passwort** Ihre PIN.
3. **Kontonummer** des Girokontos sind die letzten 10 Ziffern der IBAN, beim Depot ist es die Depotnummer. Ab 1.0.27 trägt der
   Assistent sie beim Girokonto selbst ein, sobald Sie die IBAN eingegeben haben. Passt die Nummer zu keinem Ihrer Konten, bricht der
   Abruf ab 1.0.27 ab und nennt die Endziffern der vorhandenen.

**Abruf:** Es öffnet sich ein Browserfenster, das die Anmeldung selbst ausfüllt. Bitte bestätigen Sie sie in der App oder geben Sie den
verlangten Code ein; nach dem Code aus der Authenticator-App ist zusätzlich die Freigabe in der App nötig. Rufen Sie Konto und Depot zusammen ab, genügt eine Anmeldung. Bei einer Mobilnummer mit ausländischer Vorwahl melden Sie
sich im Browserfenster selbst an.

**Wertpapiere:** Hibiscus kennt nur den Gesamtwert des Depots. Einzelne Wertpapiere, Käufe und Verkäufe zeigt das Plugin
[hibiscus.depotviewer](https://github.com/littleyoda/hibiscus.depotviewer). Installieren Sie es am besten **vor** dem ersten Abruf. Kommt es erst
später dazu, setzen Sie beim Depot-Konto Saldo und Datum zurück ([Alle Umsätze neu abrufen](#alle-umsätze-neu-abrufen)), damit auch die früheren
Käufe ankommen. Für Werte ohne aktuellen Kurs (z. B. Private Markets) zählt der durchschnittliche Kaufkurs.

**Gemeinschaftskonto** (ab 1.0.27, noch nicht mit echten Konten bestätigt): Legen Sie es als weiteres Konto „Trade Republic“ an, mit derselben
Mobilnummer und der Kontonummer des Gemeinschaftskontos, ein Depot dazu ebenso mit dessen Depotnummer. Für alle Konten zusammen genügt eine
Anmeldung, der Abruf wechselt selbst zwischen ihnen.

**Umstieg von hibiscus.syncNorthTommy:** Die Umsätze haben dort andere Nummern. Prüfen Sie nach dem ersten Abruf den Übergangszeitraum auf
doppelte Umsätze und legen Sie vorher ein Backup an.

### Ungetestete Institute

Die folgenden Institute sind unverändert aus dem Original übernommen und noch ungetestet.

#### BW-Bank

**Bankseite:** [BW-Bank](https://kso.bw-bank.de/)

Der Abruf ist noch nicht mit einem echten Zugang bestätigt.

#### MercedesCard Visa

**Bankseite:** [MercedesCard Visa](https://www.mercedes-creditcard.de)

Die Kreditkarte wird über die BW-Bank abgerufen und ist noch ungetestet.

#### PAYBACK Visa

**Bankseite:** [PAYBACK Visa](https://www.payback.de)

Die Kreditkarte wird über die BW-Bank abgerufen und ist noch ungetestet.

#### Nexent Bank

**Bankseite:** [Nexent Bank](https://www.nexent.de/)

Früher Credit Europe Bank N.V.; der Abruf ist noch ungetestet.

#### DAB BNP Paribas

**Bankseite:** [DAB BNP Paribas](https://b2b.dab-bank.de/)

Der Abruf kann am HtmlUnit-Konflikt mit `hibiscus.scripting.htmlunit` scheitern.

#### ING

**Bankseite:** [ING](https://www.ing.de/)

Das Plugin führt nur den Saldo ab und Überweisungen aus. Überweisungen: [Empfängerprüfung](#überweisungen-und-die-empfängerprüfung).

#### Suresse Direkt Bank

**Bankseite:** [Suresse Direkt Bank](https://www.suressedirektbank.de)

Der Abruf braucht keinen Browser, sondern die JSON-API.

### Volkswagen Bank

**Bankseiten:** [Volkswagen Bank](http://www.volkswagenbank.de) · [Audi Bank](http://www.audibank.de) ·
[Skoda Bank](https://www.skodabank.de) · [Seat Bank](https://www.seatbank.de/de/home/kontakt.html)

<a id="volkswagen-bank-es-fehlen-umsätze"></a>

#### Es fehlen Umsätze

Vor Version 1.0.17 konnte das Plugin den Abrufzeitraum bei der Volkswagen Bank (auch Audi, Skoda, Seat) nicht mehr setzen und
bekam nur den Zeitraum, den die Bank vorgibt: bei den meisten Konten ab Beginn des Vormonats. Lücken kann es daher geben, wenn
das Konto neu angelegt wurde oder zwischen zwei Abrufen mehr als ein Monat lag.

Spätere Abrufe füllen solche Lücken nicht von selbst, weil sie erst 14 Tage vor dem letzten Abruf beginnen. Mit 1.0.17 holt ein
Komplettabruf die Umsätze nach, siehe [Alle Umsätze neu abrufen](#alle-umsätze-neu-abrufen). **Achtung:** Die Bank liefert
höchstens 15 Monate, bei Kreditkarten 12. Ältere Umsätze, die in Hibiscus gelöscht wurden, kommen nicht zurück. Wer ältere
Umsätze in Hibiscus hat, löscht sie besser nicht und trägt die fehlenden von Hand nach.

### Nicht mehr unterstützt

Die folgenden Institute sind aus Hibiscus.Mashup entfernt und nicht mehr wählbar:

| Institut                | Grund                                                                                                       |
| ----------------------- | ----------------------------------------------------------------------------------------------------------- |
| ADAC Visa, LBB Visa     | Das Kreditkartengeschäft der LBB wurde abgegeben; die alten Anmeldeseiten sind nicht mehr erreichbar.       |
| Openbank S.A. (Spanien) | Das spanische Online-Banking ist nicht mit der deutschen Openbank zu verwechseln; der Abruf wurde entfernt. |
| onvista bank            | Der Geschäftsbetrieb wurde eingestellt.                                                                     |

Miles & More ist ebenfalls nicht mehr im Plugin wählbar, der Abruf über
[FinTS](#miles--more-über-fints) funktioniert aber weiter.

## Anhang: Was aus der FAQ der alten Projektseite wurde

Diese Datei ist eine gekürzte, aktualisierte Übernahme der FAQ von
[hibiscus-mashup.derrichter.de](https://hibiscus-mashup.derrichter.de/) (Abrufstand 16.12.2026), keine
1:1-Kopie. Die Website-FAQ ist weiter erreichbar; der Menüpunkt „FAQ - Häufige Fragen und Antworten“ im
Mashup-Menü (bis 1.0.13 „Ursprüngliche Projektseite (FAQ)“) zeigt seit 1.0.14 auf diese Datei. Ihre
Fußzeile verweist noch auf das eingestellte Forum.

| Website-ID | Website-Titel                                     | im Fork                                                                                                           |
| ---------- | ------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- |
| 101        | Einleitung/Übersicht der FAQ                      | übernimmt das README                                                                                              |
| 75         | Systemvoraussetzungen und notwendige Komponenten  | [Voraussetzungen](#voraussetzungen), angepasst (Java 17, keine Zusatz-Plugins)                                    |
| 77         | Neues non-HBCI-Konto                              | [übernommen](#neues-non-hbci-konto-anlegen); „Plugins online suchen…“ entfällt                                    |
| 78         | Abrufen eines non-HBCI-Kontos                     | [übernommen](#welche-umsätze-werden-abgerufen); Stand der Institute im README                                     |
| 79         | Automatische und manuelle Updates                 | [Umstieg](#umstieg-von-den-originalen-einzel-plugins); „Rundum-Sorglos-Paket“ ersetzt durch das Plugin-Repository |
| 93         | Zurücksetzen eines Kontos / Komplettabruf         | [angepasst](#alle-umsätze-neu-abrufen): manueller Reset entfällt, nur automatischer Komplettabruf                 |
| 94         | Unlimited Strength Java (Fehlermeldungen)         | entfällt: seit Java 11 ist die volle Verschlüsselung ohne Zusatzdatei aktiv, der Fork verlangt Java 17            |
| 95         | non-HBCI Plugins online suchen… (Fehlermeldungen) | entfällt: alle Institute sind im Plugin                                                                           |
| 96         | PayPal-API                                        | [übernommen und ergänzt](#paypal)                                                                                 |
| 97         | Forum-Menü-Platz                                  | ersetzt durch die Menüpunkte „Fehler melden“ und „Support (Forum)“ (ab 1.0.13)                                    |
| 98         | Die Antwort (Forum)                               | ersetzt durch GitHub-Issues und das homebanking-hilfe-Forum                                                       |

Die Liste der Institute und ihre Einschränkungen auf der alten Projektseite (z. B. „nur mit mobileTAN“ bei
Advanzia, AK Bank, LeasePlan, Fidor) sind veraltet; maßgeblich ist der
[Stand der Institute im README](../README.md#stand-der-institute).

**Herkunft und Lizenz:** Die Inhalte beruhen auf den FAQ-Beiträgen von Sebastian Richter (ursprünglicher
Hauptentwickler, siehe [URHEBER-Sebastian-Richter-Projekt.md](URHEBER-Sebastian-Richter-Projekt.md)) und sind teils umformuliert und an den Fork angepasst.
Sie sind nicht Teil des aus dem Bytecode rekonstruierten Quelltexts. Es gelten die CC BY-NC-ND 4.0 und die
[Freigabe von Sebastian Richter vom 04.12.2026](Freigabe-Sebastian-Richter-2026-12-04.md): Weitergabe nur
unentgeltlich und nicht kommerziell, mit Urhebernennung (siehe [LICENSE-Sebastian-Richter-Projekt.md](LICENSE-Sebastian-Richter-Projekt.md)).
