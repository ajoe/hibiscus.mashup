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
| `lib/commons-io`, `commons-compress`, `commons-validator` | Apache Software Foundation | Apache 2.0 |
| `lib/json` (org.json) | JSON.org | JSON License |
| `lib/jsoup` | Jonathan Hedley | MIT |
| `lib/opencsv` | opencsv-Projekt | Apache 2.0 |
| `lib/iban-commons` (ab 1.0.8) | SpeedBanking (SpeedBankingDe) | Apache 2.0 |
| `lib/word-wrap`, `lib/guava-mini` | Dave Moten | Apache 2.0 |
| `resources/fonts` – Open Sans | Steve Matteson / Google | Apache 2.0 |
| `resources/fonts` – Linux Biolinum | Philipp H. Poll | SIL OFL 1.1 / GPL |
| Teile aus Jameica/Hibiscus-Quellen (laut `lib/*-src_info.xml`) | Olaf Willuhn | GPLv2 |

Lizenztexte und Hinweise liegen unter `src/main/plugin/lib/` bzw. im Plugin-ZIP unter `lib/`.

## Marken und Institutslogos

Die Institutslogos unter `img/institutlogo-*.png` sowie alle Bank- und Produktnamen sind Marken
bzw. eingetragene Markenzeichen ihrer jeweiligen Inhaber. Sie dienen nur zur Kennzeichnung des
jeweiligen Instituts in der Oberfläche. Dieses Projekt steht mit keinem dieser Institute in Verbindung.
