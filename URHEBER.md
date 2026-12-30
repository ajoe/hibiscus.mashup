# Urheber und Herkunft

## Originalprojekt

```
Originalprojekt: The Hibiscus-Mashup Project
Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
```

| Bestandteil | Original-Version | Urheber |
|---|---|---|
| Hibiscus Mashup (`hibiscus.mashup`) – non-HBCI Onlinebanking-Addon für Hibiscus | 0.9.48, Build 625 | Sebastian Richter |
| Finance.Websync (`finance.websync`) – Web-Scraping-Bibliothek für Online-Banking | 0.9.83, Build 1177 | Sebastian Richter |

Sebastian Richter ist Gründer und ursprünglicher Hauptentwickler des gesamten Codes unter
`de.derrichter.*`, der Datenbank-Skripte (`sql/`, `updates/`) und der Plugin-Konfiguration.
Seine Nennung bedeutet **keine** Beteiligung, Unterstützung oder Empfehlung dieses Forks.
Für diesen Fork leistet er keinen Support.

Grundlage der Weiterverwendung: Freigabe vom 04.12.2026, siehe
[`docs/Freigabe-Sebastian-Richter-2026-12-04.md`](docs/Freigabe-Sebastian-Richter-2026-12-04.md)
und [`LICENSE.md`](LICENSE.md).

## Dieser Fork

* **Weiterentwicklung/Fork:** hibiscus.mashup-finance.websync
* Inhalt: Zusammenführung beider Plugins zu einem Jameica-Plugin, Maven-Build, aus dem Bytecode
  rekonstruierter Quelltext (Vineflower 1.12.0), Fehlerbehebungen. Änderungen sind im Code mit
  `// Fork:` markiert und in [`ENTWICKLUNG.md`](ENTWICKLUNG.md) aufgelistet.
* **C24 Bank** (ab 1.0.22, Pakete `…institute.c24`): nach dem Plugin
  [HibiscusC24](https://github.com/cinatic/SyncusGnampfusCehTwentyFortus) von **cinatic**, für Selenium umgeschrieben.
  Übernommen mit dessen Erlaubnis vom 27.12.2026
  ([Anfrage und Antwort](https://github.com/cinatic/SyncusGnampfusCehTwentyFortus/issues/1)), hier unter den Bedingungen dieses Forks
  ([`LICENSE.md`](LICENSE.md)). Ein Zeilenvergleich mit SyncusGnampfus (GPL 2.0), an dem sich HibiscusC24 orientiert, ergab keine
  übernommenen Codezeilen.

## Urhebervermerk in den Dateien

* **Java-Quelltexte** (`src/main/java`, `src/main/updates`): Kopfkommentar nach der Vorlage des
  Autors in jeder Datei.
* **`plugin.xml`, `pom.xml`**: XML-Kommentar mit demselben Vermerk.
* **Dateien ohne Kommentarmöglichkeit** – Bilder (`img/`), Datenbank-Skripte (`sql/`), kompilierte
  Klassen (`hibiscus.mashup.jar`, `updates/*.class`), Chrome-Erweiterungen und Schriften
  (`resources/`): Der Vermerk gilt über diese Datei, die im Plugin-ZIP neben ihnen liegt.

## Fremde Bestandteile (nicht von Sebastian Richter)

Für sie gelten ausschließlich ihre eigenen Lizenzen; die Freigabe vom 04.12.2026 erfasst sie nicht.

| Bestandteil | Urheber | Lizenz |
|---|---|---|
| `org.eclipse.wb.swt.SWTResourceManager` (im JAR) | Google, Inc. (Eclipse WindowBuilder) | EPL 1.0 |
| `lib/selenium-*` | Selenium Project (SeleniumHQ) | Apache 2.0 |
| `lib/htmlunit-*`, `lib/neko-htmlunit` | HtmlUnit-Projekt | Apache 2.0 |
| `lib/poi-*`, `lib/xmlbeans`, `lib/SparseBitSet` | Apache Software Foundation | Apache 2.0 |
| `lib/curvesapi` (Abhängigkeit von POI) | curvesapi (virtuald) | BSD 3-Clause |
| `lib/commons-io`, `commons-compress`, `commons-lang3`, `commons-text`, `commons-codec`, `commons-collections4` | Apache Software Foundation | Apache 2.0 |
| `lib/httpclient`, `httpcore`, `httpmime` | Apache Software Foundation | Apache 2.0 |
| `lib/log4j-api` | Apache Software Foundation | Apache 2.0 |
| `lib/json-*.jar` (org.json; Lizenztext in `lib/json-java/`) | JSON-java-Projekt (org.json) | Public Domain |
| `lib/opencsv` | opencsv-Projekt | Apache 2.0 |
| `lib/iban-commons` (ab 1.0.8) | SpeedBanking (SpeedBankingDe) | Apache 2.0 |
| `lib/annotations` (JetBrains), `lib/jspecify` | JetBrains / JSpecify-Autoren | Apache 2.0 |
| `resources/fonts` – Open Sans | Steve Matteson / Google | Apache 2.0 |
| `resources/fonts` – Linux Biolinum | Philipp H. Poll | GPL mit Font-Exception und SIL OFL 1.1 |
| Teile aus Jameica/Hibiscus-Quellen (laut `lib/*-src_info.xml`) | Olaf Willuhn | GPLv2 |

Die seit 1.0.9 entfernten Bibliotheken `jsoup`, `commons-validator`, `word-wrap` und `guava-mini` kommen
nicht mehr im Plugin vor. Die Lizenzen der mitgelieferten Jars stehen in deren `META-INF/LICENSE*`
 bzw. in den `lib/*_info.xml`-Dateien; die Angaben oben stammen aus den Jars und den Projektseiten der
Bibliothek.

Lizenztexte und Hinweise liegen unter `src/main/plugin/lib/` bzw. im Plugin-ZIP unter `lib/`.

## Nachgelesene Schnittstellen (kein übernommener Code)

Für Trade Republic und Amazon VISA (Zinia) (ab 1.0.24) wurden Ablauf und Datenformate in offenen Projekten nachgelesen, u. a.
[hibiscus.syncNorthTommy](https://github.com/NorthTommy/hibiscus.syncNorthTommy) (GPL). Der Code hier ist eigenständig geschrieben.

## Marken und Institutslogos

Die Institutslogos unter `img/institutlogo-*.png` sowie alle Bank- und Produktnamen sind Marken
bzw. eingetragene Markenzeichen ihrer jeweiligen Inhaber. Sie dienen nur zur Kennzeichnung des
jeweiligen Instituts in der Oberfläche. Dieses Projekt steht mit keinem dieser Institute in Verbindung.
