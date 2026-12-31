# JAR-Übersicht für Jameica- und Hibiscus-Archive

**Stand:** 01.01.2027  
**Umfang:** 18 ausgewertete Archive (16 Plugins sowie Jameica und Hibiscus 2.14.0)  
**Zweck:** entwicklerspezifische Referenz dazu, welche JARs ein Plugin oder Archiv mitliefert und welche Version dabei ausgewiesen ist.

## Lesen der Übersicht

- Die Übersicht beschreibt die **Archivinhalte**, nicht eine bestimmte lokale Jameica-Installation. Sie setzt keine Installation voraus.
- Alle JAR-Pfade sind **relativ zum Wurzelverzeichnis des jeweiligen Archivs** angegeben. Bei Plugins steht das Haupt-JAR direkt im Wurzelverzeichnis; Bibliotheken stehen unter `lib/`. Das Jameica-Systemarchiv enthält zusätzlich plattformspezifische Start-JARs und JRE-JARs.
- Bei der Version in der JAR-Tabelle wird zuerst die Angabe im Dateinamen verwendet. Fehlt sie, kommt die Manifest-Version (`Implementation-Version`, `Bundle-Version` oder `Specification-Version`) zum Einsatz. Bei einem Haupt-JAR ohne Manifestangabe dient die Plugin-/Paketversion als Fallback. Abweichende Manifest-Angaben werden im Hinweis genannt.
- `nicht ausgewiesen` bedeutet: Weder Dateiname noch Manifest enthalten eine verwertbare Versionsangabe. Es wird keine Version erfunden.
- `shared="true"` ist der Jameica-Standard. Steht das Attribut in `plugin.xml` nicht, ist das entsprechend gekennzeichnet; PayPal setzt es ausdrücklich. `<classfinder>` steuert die Klassensuche und ist nicht mit der Classloader-Isolation zu verwechseln.
- Bei Abhängigkeiten bedeutet `required="false"` **optional**, alle anderen Importe **verpflichtend**. Die Angaben sind die Deklaration im Archiv und keine Prüfung einer installierten Abhängigkeitsauflösung.
- Das vollständige `hibiscus.server`-Paket ist als Payment-Server kein Einzelplugin und daher nicht Bestandteil dieser Übersicht. Für DataTransfer ist nur die macOS-ARM-Variante erfasst.
- Jameica 2.14.0 und Hibiscus 2.14.0 sind als Basisarchive zusätzlich erfasst. Bei Jameica enthält die JAR-Liste auch die plattformspezifischen Start-JARs und JRE-JARs.

## Kurzüberblick

| Plugin / Archiv | Version | Classloader | Deklarierte Abhängigkeiten | Haupt-JAR / Start-JARs | JARs gesamt / unter `lib/` | Archiv |
|---|---|---|---|---|---:|---|
| `hbci.datatransfer` | 2.4.6 | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.10.0+`; `hibiscus` `2.10.0+` (verpflichtend) | `hbci.datatransfer.jar` (2.4.6) | 24 / 23 | `hbci.datatransfer-2.4.6-macos-arm64.zip` |
| `hibiscus` | 2.14.0 | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.14.0+` | `hibiscus.jar` (2.14.0) | 25 / 24 | `hibiscus-2.14.0.zip` |
| `hibiscus.docmanager` | 0.2.9 | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `1.10+`; `hibiscus` `2.10.17+` (verpflichtend); `hibiscus.mashup` `0.9.40+` (verpflichtend); `hibiscus.scripting.chromedriver` `117.0.5938.88+` (verpflichtend); `hibiscus.scripting.htmlunit` `3.7.0+` (verpflichtend); `hibiscus.scripting.selenium` `3.141.59+` (verpflichtend); `finance.websync` `0.9.82+` (verpflichtend) | `hibiscus.docmanager.jar` (0.2.9) | 3 / 2 | `hibiscus.docmanager-0.2.9.zip` |
| `hibiscus.ly.reports` | 1.3.2 | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.10.0+`; `hibiscus` `2.10.0+` (verpflichtend) | `hibiscus.ly.reports.jar` (1.3.2) | 41 / 40 | `hibiscus.ly.reports-1.3.2.zip` |
| `hibiscus.paypal` | 1.0-nightly | `shared="true"` (explizit im Manifest) | Jameica `2.10.0+`; `hibiscus` `2.10.10+` (verpflichtend) | `hibiscus.paypal.jar` (1.0-nightly) | 1 / 0 | `hibiscus.paypal-1.0-nightly.zip` |
| `hibiscus.soap` | 2.11.0-nightly | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.8.0+`; `jameica.soap` `2.8.0+` (verpflichtend); `hibiscus` `2.8.0+` (verpflichtend) | `hibiscus.soap.jar` (2.11.0-nightly) | 1 / 0 | `hibiscus.soap-2.11.0-nightly.zip` |
| `hibiscus.splittransaction` | 0.4.0 | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.6.0+`; `hibiscus` `2.10.14+` (verpflichtend) | `hibiscus.splittransaction.jar` (0.4.0) | 1 / 0 | `hibiscus.splittransaction-0.4.0.zip` |
| `hibiscus.xmlrpc` | 2.11.0-nightly | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.8.0+`; `jameica.xmlrpc` `2.8.0+` (verpflichtend); `hibiscus` `2.8.0+` (verpflichtend) | `hibiscus.xmlrpc.jar` (2.11.0-nightly) | 1 / 0 | `hibiscus.xmlrpc-2.11.0-nightly.zip` |
| `jameica` | 2.14.0 | System (kein Plugin-Classloader) | keine deklarierten Plugin-Abhängigkeiten | `jameica-linux64.jar` (2.14.0), `jameica-linuxarm64.jar` (2.14.0), `jameica-macos-aarch64.jar` (2.14.0), `jameica-macos64.jar` (2.14.0), `jameica-win-aarch64.jar` (2.14.0), `jameica-win64.jar` (2.14.0), `jameica.jar` (2.14.0) | 64 / 53 | `jameica-2.14.0.zip` |
| `jameica.ca` | 2.11.0-nightly | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.8.0+` | `jameica.ca.jar` (2.11.0-nightly) | 1 / 0 | `jameica.ca-2.11.0-nightly.zip` |
| `jameica.energie` | 1.3.2 | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `1.10+` | `jameica.energie.jar` (1.3.2) | 3 / 2 | `jameica.energie-1.3.2.zip` |
| `jameica.ical` | 2.11.0-nightly | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.8.0+` | `jameica.ical.jar` (2.11.0-nightly) | 4 / 3 | `jameica.ical-2.11.0-nightly.zip` |
| `jameica.messaging` | 2.15.0-nightly | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.8.0+`; `jameica.webadmin` `2.8.0+` (optional); `jameica.xmlrpc` `2.8.0+` (optional); `jameica.soap` `2.8.0+` (optional) | `jameica.messaging.jar` (2.15.0-nightly) | 2 / 1 | `jameica.messaging-2.15.0-nightly.zip` |
| `jameica.sensors` | 2.11.0-nightly | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.8.0+`; `jameica.webadmin` `2.8.0+` (verpflichtend) | `jameica.sensors.jar` (2.11.0-nightly) | 18 / 17 | `jameica.sensors-2.11.0-nightly.zip` |
| `jameica.soap` | 2.11.0-nightly | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.8.0+`; `jameica.webadmin` `2.8.0+` (verpflichtend) | `jameica.soap.jar` (2.11.0-nightly) | 19 / 18 | `jameica.soap-2.11.0-nightly.zip` |
| `jameica.webadmin` | 2.11.0-nightly | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.8.0+` | `jameica.webadmin.jar` (2.11.0-nightly) | 35 / 34 | `jameica.webadmin-2.11.0-nightly.zip` |
| `jameica.xmlrpc` | 2.11.0-nightly | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.8.0+`; `jameica.webadmin` `2.8.0+` (verpflichtend) | `jameica.xmlrpc.jar` (2.11.0-nightly) | 4 / 3 | `jameica.xmlrpc-2.11.0-nightly.zip` |
| `syntax` | 2.10.9 | `shared="true"` (Jameica-Standard; Attribut nicht gesetzt) | Jameica `2.8.0+`; `hibiscus` `2.8.0+` (optional) | `syntax.jar` (2.10.9) | 1 / 0 | `syntax-2.10.9.zip` |

## Analyse: JARs in mehreren Archiven

Die Analyse berücksichtigt die 18 Archive dieser Übersicht. Sie trennt exakt gleiche JARs von gleichnamigen Bibliotheken mit unterschiedlichen Versionsdateien.

### Exakt gleiche JARs

| JAR | Plugin / Archiv | Archiv-Version | JAR-Pfad | JAR-Version |
|---|---|---|---|---|
| `asm-9.9.1.jar` | `hibiscus.ly.reports` | 1.3.2 | `lib/javascript/asm-9.9.1.jar` | 9.9.1 |
| `asm-9.9.1.jar` | `jameica` | 2.14.0 | `lib/javascript/asm-9.9.1.jar` | 9.9.1 |
| `asm-commons-9.9.1.jar` | `hibiscus.ly.reports` | 1.3.2 | `lib/javascript/asm-commons-9.9.1.jar` | 9.9.1 |
| `asm-commons-9.9.1.jar` | `jameica` | 2.14.0 | `lib/javascript/asm-commons-9.9.1.jar` | 9.9.1 |
| `asm-util-9.9.1.jar` | `hibiscus.ly.reports` | 1.3.2 | `lib/javascript/asm-util-9.9.1.jar` | 9.9.1 |
| `asm-util-9.9.1.jar` | `jameica` | 2.14.0 | `lib/javascript/asm-util-9.9.1.jar` | 9.9.1 |
| `javax.annotation-api-1.3.2.jar` | `jameica` | 2.14.0 | `lib/java_ee/javax.annotation-api-1.3.2.jar` | 1.3.2 |
| `javax.annotation-api-1.3.2.jar` | `jameica.webadmin` | 2.11.0-nightly | `lib/javax.annotation-api-1.3.2.jar` | 1.3.2 |
| `javax.xml.soap-api-1.4.0.jar` | `jameica.soap` | 2.11.0-nightly | `lib/javax.xml.soap-api-1.4.0.jar` | 1.4.0 |
| `javax.xml.soap-api-1.4.0.jar` | `jameica.webadmin` | 2.11.0-nightly | `lib/javax.xml.soap-api-1.4.0.jar` | 1.4.0 |
| `nashorn-core-15.7.jar` | `hibiscus.ly.reports` | 1.3.2 | `lib/javascript/nashorn-core-15.7.jar` | 15.7 |
| `nashorn-core-15.7.jar` | `jameica` | 2.14.0 | `lib/javascript/nashorn-core-15.7.jar` | 15.7 |

6 Gruppen haben denselben Dateinamen und dieselbe Version. Die JAR-Dateien innerhalb jeder Gruppe sind zusätzlich inhaltlich identisch (SHA-256 geprüft); die relativen Pfade können sich unterscheiden.

### Gleiche Bibliothek mit unterschiedlichen Versionsdateien

Für diese Tabelle wurde der Dateiname ohne Versions- und Plattformzusatz als Bibliothekskennung verwendet.

| Bibliothek | Plugin / Archiv | JAR-Pfad | JAR-Version |
|---|---|---|---|
| `asm` | `hibiscus.ly.reports` | `lib/javascript/asm-9.9.1.jar` | 9.9.1 |
| `asm` | `jameica` | `lib/javascript/asm-9.9.1.jar` | 9.9.1 |
| `asm` | `jameica.soap` | `lib/asm-5.2.jar` | 5.2 |
| `asm` | `jameica.webadmin` | `lib/asm-9.0.jar` | 9.0 |
| `asm-commons` | `hibiscus.ly.reports` | `lib/javascript/asm-commons-9.9.1.jar` | 9.9.1 |
| `asm-commons` | `jameica` | `lib/javascript/asm-commons-9.9.1.jar` | 9.9.1 |
| `asm-commons` | `jameica.webadmin` | `lib/asm-commons-9.0.jar` | 9.0 |
| `commons-io` | `hbci.datatransfer` | `lib/commons-io-2.22.0.jar` | 2.22.0 |
| `commons-io` | `jameica.webadmin` | `lib/commons-io-2.2.jar` | 2.2 |
| `commons-logging` | `hbci.datatransfer` | `lib/commons-logging-1.3.3.jar` | 1.3.3 |
| `commons-logging` | `jameica` | `lib/jakarta_commons/commons-logging-1.2.jar` | 1.2 |
| `failureaccess` | `hibiscus` | `lib/failureaccess-1.0.1.jar` | 1.0.1 |
| `failureaccess` | `hibiscus.ly.reports` | `lib/failureaccess-1.0.2.jar` | 1.0.2 |
| `fontbox` | `hbci.datatransfer` | `lib/fontbox-3.0.3.jar` | 3.0.3 |
| `fontbox` | `hibiscus` | `lib/pdfbox/fontbox-3.0.2.jar` | 3.0.2 |
| `guava` | `hibiscus` | `lib/guava-31.1-jre.jar` | 31.1-jre |
| `guava` | `hibiscus.ly.reports` | `lib/guava-33.3.1-jre.jar` | 33.3.1-jre |
| `jackson-annotations` | `hibiscus` | `lib/jackson/jackson-annotations-2.14.1.jar` | 2.14.1 |
| `jackson-annotations` | `hibiscus.ly.reports` | `lib/jackson-annotations-2.20.jar` | 2.20 |
| `jackson-annotations` | `jameica.sensors` | `lib/jackson-annotations-2.15.2.jar` | 2.15.2 |
| `jackson-core` | `hibiscus` | `lib/jackson/jackson-core-2.14.1.jar` | 2.14.1 |
| `jackson-core` | `hibiscus.ly.reports` | `lib/jackson-core-2.20.1.jar` | 2.20.1 |
| `jackson-core` | `jameica.sensors` | `lib/jackson-core-2.15.2.jar` | 2.15.2 |
| `jackson-databind` | `hibiscus` | `lib/jackson/jackson-databind-2.14.1.jar` | 2.14.1 |
| `jackson-databind` | `hibiscus.ly.reports` | `lib/jackson-databind-2.20.1.jar` | 2.20.1 |
| `jackson-databind` | `jameica.sensors` | `lib/jackson-databind-2.15.2.jar` | 2.15.2 |
| `jaxb-api` | `jameica` | `lib/java_ee/jaxb-api-2.4.0-b180725.0427.jar` | 2.4.0 |
| `jaxb-api` | `jameica.webadmin` | `lib/jaxb-api-2.3.1.jar` | 2.3.1 |
| `mariadb-java-client` | `jameica` | `lib/mariadb/mariadb-java-client-3.5.1.jar` | 3.5.1 |
| `mariadb-java-client` | `jameica.energie` | `lib/mariadb-java-client-3.1.4.jar` | 3.1.4 |
| `pdfbox` | `hbci.datatransfer` | `lib/pdfbox-3.0.7.jar` | 3.0.7 |
| `pdfbox` | `hibiscus` | `lib/pdfbox/pdfbox-3.0.2.jar` | 3.0.2 |
| `pdfbox-io` | `hbci.datatransfer` | `lib/pdfbox-io-3.0.3.jar` | 3.0.3 |
| `pdfbox-io` | `hibiscus` | `lib/pdfbox/pdfbox-io-3.0.2.jar` | 3.0.2 |
| `slf4j-api` | `hbci.datatransfer` | `lib/slf4j-api-2.0.18.jar` | 2.0.18 |
| `slf4j-api` | `hibiscus` | `lib/slf4j/slf4j-api-1.7.36.jar` | 1.7.36 |
| `slf4j-api` | `hibiscus.ly.reports` | `lib/slf4j-api-2.0.16.jar` | 2.0.16 |
| `slf4j-api` | `jameica.webadmin` | `lib/slf4j-api-2.0.0-alpha1.jar` | 2.0.0-alpha1 |

Insgesamt gibt es in den 18 Archiven 6 exakt gleiche JAR-Gruppen und 15 Bibliotheksfamilien mit abweichenden Versionsdateien. Die unterschiedlichen Versionen sind keine automatisch nachgewiesenen Konflikte. Maßgeblich für eine konkrete Verwendung sind die deklarierten Abhängigkeiten, der Classloader und die tatsächlich installierten JARs.

### Ergänzte Angaben für jverein (außerhalb der 18 Archive)

| Bibliothek | JAR-Pfad im Release-ZIP | Version | Weitere Vorkommen in der 18-Archive-Analyse |
|---|---|---|---|
| `jackson-core` | `jverein/lib/jackson-core.jar` | 2.23.1 | `hibiscus` 2.14.1; `hibiscus.ly.reports` 2.20.1; `jameica.sensors` 2.15.2 |
| `slf4j-api` | `jverein/lib/slf4j-api.jar` | 2.0.20 | `hbci.datatransfer` 2.0.18; `hibiscus` 1.7.36; `hibiscus.ly.reports` 2.0.16; `jameica.webadmin` 2.0.0-alpha1 |

Die beiden Einträge werden nur in dieser Duplikatanalyse berücksichtigt und nicht als weiteres Plugin-Archiv in die Übersicht aufgenommen.

## Details und vollständige JAR-Listen

### `hbci.datatransfer`

**Version:** 2.4.6  
**Quelle:** [https://github.com/istra711/DataTransfer/releases/download/v2.4.6/hbci.datatransfer-2.4.6-macos-arm64.zip](https://github.com/istra711/DataTransfer/releases/download/v2.4.6/hbci.datatransfer-2.4.6-macos-arm64.zip)  
**Archiv:** `hbci.datatransfer-2.4.6-macos-arm64.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.10.0+`; `hibiscus` `2.10.0+` (verpflichtend)  
**Haupt-JAR:** `hbci.datatransfer.jar` (2.4.6)  
**Hinweis:** Plattformspezifische macOS-ARM-Variante; zusätzlich ist `tessdata/deu.traineddata` enthalten.  
**Zusätzlich enthalten:** `tessdata/deu.traineddata`  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `hbci.datatransfer.jar` | `2.4.6` | Plugin-/Paket-Version |
| `lib/commons-io-2.22.0.jar` | `2.22.0` | Dateiname; Manifest-Angaben: `2.22`, `2.22.0` |
| `lib/commons-logging-1.3.3.jar` | `1.3.3` | Dateiname; Manifest-Angaben: `1.3`, `1.3.3` |
| `lib/core-3.5.3.jar` | `3.5.3` | Dateiname |
| `lib/ffmpeg-6.0-1.5.9-macosx-arm64.jar` | `6.0-1.5.9` | Dateiname |
| `lib/ffmpeg-6.0-1.5.9.jar` | `6.0-1.5.9` | Dateiname |
| `lib/fftw-3.3.10-1.5.9.jar` | `3.3.10-1.5.9` | Dateiname |
| `lib/fontbox-3.0.3.jar` | `3.0.3` | Dateiname; Manifest-Angaben: `3.0`, `3.0.3` |
| `lib/jai-imageio-core-1.4.0.jar` | `1.4.0` | Dateiname; Manifest-Angaben: `1.1-mr`, `1.4.0` |
| `lib/javacpp-1.5.9-macosx-arm64.jar` | `1.5.9` | Dateiname |
| `lib/javacpp-1.5.9.jar` | `1.5.9` | Dateiname |
| `lib/javacv-1.5.9.jar` | `1.5.9` | Dateiname |
| `lib/javase-3.5.3.jar` | `3.5.3` | Dateiname |
| `lib/jna-5.18.1.jar` | `5.18.1` | Dateiname; Manifest-Angaben: `5`, `5.18.1`, `5.18.1 (b0)` |
| `lib/jna-platform-5.18.1.jar` | `5.18.1` | Dateiname; Manifest-Angaben: `5`, `5.18.1`, `5.18.1 (b0)` |
| `lib/lept4j-1.24.0.jar` | `1.24.0` | Dateiname |
| `lib/openblas-0.3.23-1.5.9-macosx-arm64.jar` | `0.3.23-1.5.9` | Dateiname |
| `lib/openblas-0.3.23-1.5.9.jar` | `0.3.23-1.5.9` | Dateiname |
| `lib/opencv-4.7.0-1.5.9-macosx-arm64.jar` | `4.7.0-1.5.9` | Dateiname |
| `lib/opencv-4.7.0-1.5.9.jar` | `4.7.0-1.5.9` | Dateiname |
| `lib/pdfbox-3.0.7.jar` | `3.0.7` | Dateiname; Manifest-Angaben: `3.0`, `3.0.7` |
| `lib/pdfbox-io-3.0.3.jar` | `3.0.3` | Dateiname; Manifest-Angaben: `3.0`, `3.0.3` |
| `lib/slf4j-api-2.0.18.jar` | `2.0.18` | Dateiname |
| `lib/tess4j-5.19.0.jar` | `5.19.0` | Dateiname; Manifest-Angaben: `5.19`, `5.19.0` |

### `hibiscus`

**Version:** 2.14.0  
**Quelle:** [https://www.willuhn.de/products/hibiscus/releases/2.14/hibiscus-2.14.0.zip](https://www.willuhn.de/products/hibiscus/releases/2.14/hibiscus-2.14.0.zip)  
**Archiv:** `hibiscus-2.14.0.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.14.0+`  
**Haupt-JAR:** `hibiscus.jar` (2.14.0)  
**Hinweis:** Basis-Plugin; die JAR-Liste enthält das Haupt-JAR und 24 Bibliotheks-JARs.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `hibiscus.jar` | `2.14.0` | Manifest |
| `lib/apache_httpclient/httpclient5-5.2.jar` | `5.2` | Dateiname |
| `lib/apache_httpclient/httpcore5-5.2.jar` | `5.2` | Dateiname |
| `lib/apache_httpclient/httpcore5-h2-5.2.jar` | `5.2` | Dateiname |
| `lib/failureaccess-1.0.1.jar` | `1.0.1` | Dateiname |
| `lib/guava-31.1-jre.jar` | `31.1-jre` | Dateiname; Manifest: `31.1.0.jre` |
| `lib/hbci4j-core-4.1.18.jar` | `4.1.18` | Dateiname |
| `lib/iban_commons/iban-commons-1.8.14.jar` | `1.8.14` | Dateiname |
| `lib/iban_commons/iban-commons-bankdata-1.8.14.jar` | `1.8.14` | Dateiname |
| `lib/iban_commons/iban-commons-de-checkdigit-1.8.14.jar` | `1.8.14` | Dateiname |
| `lib/itext-pdfa-5.5.13.4.jar` | `5.5.13.4` | Dateiname |
| `lib/itextpdf-5.5.13.4.jar` | `5.5.13.4` | Dateiname |
| `lib/jackson/jackson-annotations-2.14.1.jar` | `2.14.1` | Dateiname |
| `lib/jackson/jackson-core-2.14.1.jar` | `2.14.1` | Dateiname |
| `lib/jackson/jackson-databind-2.14.1.jar` | `2.14.1` | Dateiname |
| `lib/obantoo-bin-2.1.12.jar` | `2.1.12` | Dateiname; Manifest: `2.1.12 May 5 2026` |
| `lib/pdfbox/fontbox-3.0.2.jar` | `3.0.2` | Dateiname; Manifest-Angaben: `3.0`, `3.0.2` |
| `lib/pdfbox/pdfbox-3.0.2.jar` | `3.0.2` | Dateiname; Manifest-Angaben: `3.0`, `3.0.2` |
| `lib/pdfbox/pdfbox-io-3.0.2.jar` | `3.0.2` | Dateiname; Manifest-Angaben: `3.0`, `3.0.2` |
| `lib/postgresql-42.5.4.jar` | `42.5.4` | Dateiname; Manifest-Angaben: `4.2`, `42.5.4` |
| `lib/qrcodegen/qrcodegen-1.8.0.jar` | `1.8.0` | Dateiname |
| `lib/slf4j/slf4j-api-1.7.36.jar` | `1.7.36` | Dateiname |
| `lib/super-csv-2.4.0.jar` | `2.4.0` | Dateiname |
| `lib/swtchart/org.eclipse.swtchart.extensions_0.14.0.202301260747.jar` | `0.14.0.202301260747` | Dateiname |
| `lib/swtchart/org.eclipse.swtchart_0.14.0.202301260747.jar` | `0.14.0.202301260747` | Dateiname |

### `hibiscus.docmanager`

**Version:** 0.2.9  
**Quelle:** [https://faiteanu.github.io/hibiscus.docmanager/hibiscus.docmanager.zip](https://faiteanu.github.io/hibiscus.docmanager/hibiscus.docmanager.zip)  
**Archiv:** `hibiscus.docmanager-0.2.9.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `1.10+`; `hibiscus` `2.10.17+` (verpflichtend); `hibiscus.mashup` `0.9.40+` (verpflichtend); `hibiscus.scripting.chromedriver` `117.0.5938.88+` (verpflichtend); `hibiscus.scripting.htmlunit` `3.7.0+` (verpflichtend); `hibiscus.scripting.selenium` `3.141.59+` (verpflichtend); `finance.websync` `0.9.82+` (verpflichtend)  
**Haupt-JAR:** `hibiscus.docmanager.jar` (0.2.9)  
**Hinweis:** Das Manifest verlangt ältere eigenständige Plugins (`hibiscus.scripting.chromedriver`, `hibiscus.scripting.htmlunit`, `hibiscus.scripting.selenium` und `finance.websync`). Sie sind nicht Bestandteil dieses Archivs; die Kompatibilität ist nicht geprüft.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `hibiscus.docmanager.jar` | `0.2.9` | Manifest |
| `lib/SeleniumDownloadHelper-0.4.1-SNAPSHOT.jar` | `0.4.1-SNAPSHOT` | Dateiname |
| `lib/htmlunit-driver-4.9.1.jar` | `4.9.1` | Dateiname |

### `hibiscus.ly.reports`

**Version:** 1.3.2  
**Quelle:** [https://www.open4me.de/hibiscus/hibiscus.ly.reports/hibiscus.ly.reports.zip](https://www.open4me.de/hibiscus/hibiscus.ly.reports/hibiscus.ly.reports.zip)  
**Archiv:** `hibiscus.ly.reports-1.3.2.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.10.0+`; `hibiscus` `2.10.0+` (verpflichtend)  
**Haupt-JAR:** `hibiscus.ly.reports.jar` (1.3.2)  
**Hinweis:** Kann als optionale Abhängigkeit des Depot-Viewers verwendet werden.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `hibiscus.ly.reports.jar` | `1.3.2` | Manifest |
| `lib/algebra-1.5.jar` | `1.5` | Dateiname |
| `lib/annotations-3.0.1.jar` | `3.0.1` | Dateiname |
| `lib/big-math-2.0.0.jar` | `2.0.0` | Dateiname |
| `lib/checker-qual-3.43.0.jar` | `3.43.0` | Dateiname |
| `lib/commons-lang3-3.14.0.jar` | `3.14.0` | Dateiname; Manifest-Angaben: `3.14`, `3.14.0` |
| `lib/commons-net-3.9.0.jar` | `3.9.0` | Dateiname; Manifest-Angaben: `3.9`, `3.9.0` |
| `lib/commons-text-1.12.0.jar` | `1.12.0` | Dateiname; Manifest-Angaben: `1.12`, `1.12.0` |
| `lib/cron-utils-9.2.1.jar` | `9.2.1` | Dateiname |
| `lib/derive4j-annotation-1.1.0.jar` | `1.1.0` | Dateiname; Manifest: `1.1.0.SNAPSHOT` |
| `lib/encode-2.5.6.jar` | `2.5.6` | Dateiname |
| `lib/error_prone_annotations-2.35.1.jar` | `2.35.1` | Dateiname |
| `lib/failureaccess-1.0.2.jar` | `1.0.2` | Dateiname |
| `lib/guava-33.3.1-jre.jar` | `33.3.1-jre` | Dateiname |
| `lib/hubspot-style-1.4.jar` | `1.4` | Dateiname |
| `lib/immutable-collection-encodings-1.4.jar` | `1.4` | Dateiname |
| `lib/immutables-exceptions-1.9.jar` | `1.9` | Dateiname |
| `lib/j2objc-annotations-3.0.0.jar` | `3.0.0` | Dateiname |
| `lib/jackson-annotations-2.20.jar` | `2.20` | Dateiname; Manifest-Angaben: `2.20`, `2.20.0` |
| `lib/jackson-core-2.20.1.jar` | `2.20.1` | Dateiname |
| `lib/jackson-databind-2.20.1.jar` | `2.20.1` | Dateiname |
| `lib/jackson-dataformat-yaml-2.20.1.jar` | `2.20.1` | Dateiname |
| `lib/jackson-datatype-jdk8-2.20.1.jar` | `2.20.1` | Dateiname |
| `lib/java-ipv6-0.17.jar` | `0.17` | Dateiname |
| `lib/javascript/asm-9.9.1.jar` | `9.9.1` | Dateiname |
| `lib/javascript/asm-commons-9.9.1.jar` | `9.9.1` | Dateiname |
| `lib/javascript/asm-util-9.9.1.jar` | `9.9.1` | Dateiname |
| `lib/javascript/nashorn-core-15.7.jar` | `15.7` | Dateiname |
| `lib/javassist-3.30.2-GA.jar` | `3.30.2-GA` | Dateiname; Manifest-Angaben: `3.30`, `3.30.2.GA` |
| `lib/jinjava-2.8.3.jar` | `2.8.3` | Dateiname; Manifest-Angaben: `2.8`, `2.8.3` |
| `lib/jsr305-3.0.2.jar` | `3.0.2` | Dateiname |
| `lib/listenablefuture-9999.0-empty-to-avoid-conflict-with-guava.jar` | `9999.0` | Dateiname |
| `lib/ngrok-java-1.1.1.jar` | `1.1.1` | Dateiname |
| `lib/ngrok-java-native-1.1.1-linux-aarch_64.jar` | `1.1.1` | Dateiname |
| `lib/ngrok-java-native-1.1.1-linux-x86_64.jar` | `1.1.1` | Dateiname |
| `lib/ngrok-java-native-1.1.1-osx-aarch_64.jar` | `1.1.1` | Dateiname |
| `lib/ngrok-java-native-1.1.1-osx-x86_64.jar` | `1.1.1` | Dateiname |
| `lib/ngrok-java-native-1.1.1-windows-x86_64.jar` | `1.1.1` | Dateiname |
| `lib/re2j-1.2.jar` | `1.2` | Dateiname |
| `lib/slf4j-api-2.0.16.jar` | `2.0.16` | Dateiname |
| `lib/snakeyaml-2.4.jar` | `2.4` | Dateiname; Manifest: `2.4.0` |

### `hibiscus.paypal`

**Version:** 1.0-nightly  
**Quelle:** [https://www.willuhn.de/products/hibiscus/releases/nightly/hibiscus.paypal-1.0-nightly.zip](https://www.willuhn.de/products/hibiscus/releases/nightly/hibiscus.paypal-1.0-nightly.zip)  
**Archiv:** `hibiscus.paypal-1.0-nightly.zip`  
**Classloader:** `shared="true"` (explizit im Manifest)  
**Abhängigkeiten:** Jameica `2.10.0+`; `hibiscus` `2.10.10+` (verpflichtend)  
**Haupt-JAR:** `hibiscus.paypal.jar` (1.0-nightly)  
**Hinweis:** Das `shared`-Attribut ist im Manifest ausdrücklich auf `true` gesetzt.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `hibiscus.paypal.jar` | `1.0-nightly` | Manifest |

### `hibiscus.soap`

**Version:** 2.11.0-nightly  
**Quelle:** [https://www.willuhn.de/products/hibiscus/releases/nightly/hibiscus.soap-2.11.0-nightly.zip](https://www.willuhn.de/products/hibiscus/releases/nightly/hibiscus.soap-2.11.0-nightly.zip)  
**Archiv:** `hibiscus.soap-2.11.0-nightly.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.8.0+`; `jameica.soap` `2.8.0+` (verpflichtend); `hibiscus` `2.8.0+` (verpflichtend)  
**Haupt-JAR:** `hibiscus.soap.jar` (2.11.0-nightly)  
**Hinweis:** Deklarierte Abhängigkeit von `jameica.soap`.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `hibiscus.soap.jar` | `2.11.0-nightly` | Manifest |

### `hibiscus.splittransaction`

**Version:** 0.4.0  
**Quelle:** [https://hibiscus.tvbrowser.org/download/hibiscus.splittransaction.zip](https://hibiscus.tvbrowser.org/download/hibiscus.splittransaction.zip)  
**Archiv:** `hibiscus.splittransaction-0.4.0.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.6.0+`; `hibiscus` `2.10.14+` (verpflichtend)  
**Haupt-JAR:** `hibiscus.splittransaction.jar` (0.4.0)  
**Hinweis:** Das Manifest verlangt Hibiscus `2.10.14+` oder neuer.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `hibiscus.splittransaction.jar` | `0.4.0` | Manifest |

### `hibiscus.xmlrpc`

**Version:** 2.11.0-nightly  
**Quelle:** [https://www.willuhn.de/products/hibiscus/releases/nightly/hibiscus.xmlrpc-2.11.0-nightly.zip](https://www.willuhn.de/products/hibiscus/releases/nightly/hibiscus.xmlrpc-2.11.0-nightly.zip)  
**Archiv:** `hibiscus.xmlrpc-2.11.0-nightly.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.8.0+`; `jameica.xmlrpc` `2.8.0+` (verpflichtend); `hibiscus` `2.8.0+` (verpflichtend)  
**Haupt-JAR:** `hibiscus.xmlrpc.jar` (2.11.0-nightly)  
**Hinweis:** Deklarierte Abhängigkeit von `jameica.xmlrpc`.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `hibiscus.xmlrpc.jar` | `2.11.0-nightly` | Manifest |

### `jameica`

**Version:** 2.14.0  
**Quelle:** [https://www.willuhn.de/products/jameica/releases/2.14/jameica/jameica-2.14.0.zip](https://www.willuhn.de/products/jameica/releases/2.14/jameica/jameica-2.14.0.zip)  
**Archiv:** `jameica-2.14.0.zip`  
**Classloader:** System (kein Plugin-Classloader)  
**Abhängigkeiten:** keine deklarierten Plugin-Abhängigkeiten  
**Haupt-/Start-JARs:** `jameica.jar` (2.14.0) sowie die sechs plattformspezifischen Start-JARs `jameica-linux64.jar`, `jameica-linuxarm64.jar`, `jameica-macos-aarch64.jar`, `jameica-macos64.jar`, `jameica-win-aarch64.jar` und `jameica-win64.jar` (jeweils 2.14.0)  
**Hinweis:** Systemarchiv; zusätzlich zu `jameica.jar` sind sechs plattformspezifische Start-JARs, vier JRE-JARs und plattformspezifische SWT-JARs enthalten. Nicht-JAR-Dateien sind in der JAR-Liste nicht aufgeführt.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `jameica-linux64.jar` | `2.14.0` | Manifest |
| `jameica-linuxarm64.jar` | `2.14.0` | Manifest |
| `jameica-macos-aarch64.jar` | `2.14.0` | Manifest |
| `jameica-macos64.jar` | `2.14.0` | Manifest |
| `jameica-win-aarch64.jar` | `2.14.0` | Manifest |
| `jameica-win64.jar` | `2.14.0` | Manifest |
| `jameica.jar` | `2.14.0` | Manifest |
| `jre-macos64/Contents/Home/lib/jrt-fs.jar` | `21.0.13.1` | Manifest; Manifest-Angaben: `21`, `21.0.13.1` |
| `jre-macosaarch64/Contents/Home/lib/jrt-fs.jar` | `25.0.5.1` | Manifest; Manifest-Angaben: `25`, `25.0.5.1` |
| `jre-win64/lib/jrt-fs.jar` | `21.0.13.1` | Manifest; Manifest-Angaben: `21`, `21.0.13.1` |
| `jre-winaarch64/lib/jrt-fs.jar` | `21.0.12.1` | Manifest; Manifest-Angaben: `21`, `21.0.12.1` |
| `lib/apache_xmlrpc/ws-commons-util-1.0.2.jar` | `1.0.2` | Dateiname |
| `lib/apache_xmlrpc/xmlrpc-client-3.1.3.jar` | `3.1.3` | Dateiname; Manifest-Angaben: `2003-06-30`, `3.1.3` |
| `lib/apache_xmlrpc/xmlrpc-common-3.1.3.jar` | `3.1.3` | Dateiname; Manifest-Angaben: `2003-06-30`, `3.1.3` |
| `lib/bouncycastle/bcpkix-jdk18on-1.72.jar` | `1.72` | Dateiname; Manifest-Angaben: `1.1`, `1.72`, `1.72.0` |
| `lib/bouncycastle/bcprov-jdk18on-1.72.jar` | `1.72` | Dateiname; Manifest-Angaben: `1.1`, `1.72`, `1.72.0` |
| `lib/bouncycastle/bcutil-jdk18on-1.72.jar` | `1.72` | Dateiname; Manifest-Angaben: `1.1`, `1.72`, `1.72.0` |
| `lib/de_willuhn_ds/de_willuhn_ds.jar` | `2.14` | Manifest |
| `lib/de_willuhn_util/de_willuhn_util.jar` | `2.10` | Manifest |
| `lib/h2/h2-1.4.199.jar` | `1.4.199` | Dateiname |
| `lib/h2/h2v2-2.5.252.jar` | `2.5.252` | Dateiname |
| `lib/jakarta_commons/commons-cli-1.3.1.jar` | `1.3.1` | Dateiname |
| `lib/jakarta_commons/commons-collections-3.2.2.jar` | `3.2.2` | Dateiname |
| `lib/jakarta_commons/commons-lang-2.6.jar` | `2.6` | Dateiname |
| `lib/jakarta_commons/commons-logging-1.2.jar` | `1.2` | Dateiname; Manifest-Angaben: `1.2`, `1.2.0` |
| `lib/jakarta_ee/angus-activation-2.0.2.jar` | `2.0.2` | Dateiname; Manifest-Angaben: `2.0.2`, `2.1` |
| `lib/jakarta_ee/istack-commons-runtime-4.1.2.jar` | `4.1.2` | Dateiname |
| `lib/jakarta_ee/jakarta.activation-api-2.1.3.jar` | `2.1.3` | Dateiname; Manifest-Angaben: `2.1`, `2.1.3` |
| `lib/jakarta_ee/jakarta.xml.bind-api-4.0.2.jar` | `4.0.2` | Dateiname; Manifest-Angaben: `4.0`, `4.0.2` |
| `lib/jakarta_ee/jaxb-core-4.0.5.jar` | `4.0.5` | Dateiname; Manifest-Angaben: `4.0`, `4.0.5`, `4.0.5 - cb19596` |
| `lib/jakarta_ee/jaxb-runtime-4.0.5.jar` | `4.0.5` | Dateiname; Manifest-Angaben: `4.0`, `4.0.5`, `4.0.5 - cb19596` |
| `lib/jakarta_ee/txw2-4.0.5.jar` | `4.0.5` | Dateiname; Manifest-Angaben: `4.0`, `4.0.5 - cb19596` |
| `lib/java_ee/activation-1.1.1.jar` | `1.1.1` | Dateiname; Manifest-Angaben: `1.1`, `1.1.1` |
| `lib/java_ee/istack-commons-runtime-3.0.5.jar` | `3.0.5` | Dateiname |
| `lib/java_ee/javax.annotation-api-1.3.2.jar` | `1.3.2` | Dateiname; Manifest-Angaben: `1.3`, `1.3.2` |
| `lib/java_ee/jaxb-api-2.4.0-b180725.0427.jar` | `2.4.0` | Dateiname; Manifest-Angaben: `2.3.0`, `2.4.0-b180725.0427`, `2.4.0.b1807250427` |
| `lib/java_ee/jaxb-runtime-2.4.0-b180725.0644.jar` | `2.4.0` | Dateiname; Manifest-Angaben: `2.4`, `2.4.0-b180725.0644` |
| `lib/java_ee/txw2-2.4.0-b180725.0644.jar` | `2.4.0` | Dateiname; Manifest-Angaben: `2.4`, `2.4.0-b180725.0644` |
| `lib/javascript/asm-9.9.1.jar` | `9.9.1` | Dateiname |
| `lib/javascript/asm-commons-9.9.1.jar` | `9.9.1` | Dateiname |
| `lib/javascript/asm-util-9.9.1.jar` | `9.9.1` | Dateiname |
| `lib/javascript/nashorn-core-15.7.jar` | `15.7` | Dateiname |
| `lib/mariadb/mariadb-java-client-3.5.1.jar` | `3.5.1` | Dateiname |
| `lib/mckoi/mckoisqldb-1.0.5.jar` | `1.0.5` | Dateiname |
| `lib/mysql/mysql-connector-j-9.2.0.jar` | `9.2.0` | Dateiname; Manifest-Angaben: `4.2`, `9.2.0` |
| `lib/nanoxml/nanoxml-2.2.3.jar` | `2.2.3` | Dateiname |
| `lib/paperclips/net.sf.paperclips.ui_1.0.4.jar` | `1.0.4` | Dateiname; Manifest: `1.0.4.200908120926` |
| `lib/paperclips/net.sf.paperclips_1.0.4.jar` | `1.0.4` | Dateiname; Manifest: `1.0.4.200908120926` |
| `lib/splash.jar` | `nicht ausgewiesen` | —; keine Versionsangabe im Dateinamen oder Manifest |
| `lib/swt/com.ibm.icu_52.1.0.v201404241930.jar` | `52.1.0` | Dateiname; Manifest-Angaben: `52.1.0.v20140218`, `52.1.0.v201404241930` |
| `lib/swt/linux-arm64/swt.jar` | `3.131.0.v20250820-1556` | Manifest |
| `lib/swt/linux64/swt.jar` | `3.131.0.v20250820-1556` | Manifest |
| `lib/swt/macos-aarch64/swt.jar` | `3.131.0.v20250820-1556` | Manifest |
| `lib/swt/macos64/swt.jar` | `3.131.0.v20250820-1556` | Manifest |
| `lib/swt/org.eclipse.core.commands-3.10.300.jar` | `3.10.300` | Dateiname; Manifest: `3.10.300.v20221024-2137` |
| `lib/swt/org.eclipse.equinox.common-3.17.0.jar` | `3.17.0` | Dateiname; Manifest: `3.17.0.v20221108-1156` |
| `lib/swt/org.eclipse.jface-3.28.0.jar` | `3.28.0` | Dateiname; Manifest: `3.28.0.v20221024-1426` |
| `lib/swt/org.eclipse.osgi-3.18.200.jar` | `3.18.200` | Dateiname; Manifest: `3.18.200.v20221116-1324` |
| `lib/swt/org.eclipse.ui.forms_3.6.100.v20140422-1825.jar` | `3.6.100` | Dateiname; Manifest: `3.6.100.v20140422-1825` |
| `lib/swt/win-aarch64/swt.jar` | `3.135.0.v20260819-1952` | Manifest |
| `lib/swt/win64/swt.jar` | `3.131.0.v20250820-1556` | Manifest |
| `lib/swtcalendar/swtcalendar.jar` | `nicht ausgewiesen` | —; keine Versionsangabe im Dateinamen oder Manifest |
| `lib/velocity/oro-2.0.8.jar` | `2.0.8` | Dateiname; Manifest-Angaben: `2.0.8`, `2.0.8 2003-12-28 11:00:13` |
| `lib/velocity/velocity-1.7.jar` | `1.7` | Dateiname |

### `jameica.ca`

**Version:** 2.11.0-nightly  
**Quelle:** [https://www.willuhn.de/products/jameica/releases/nightly/jameica.ca-2.11.0-nightly.zip](https://www.willuhn.de/products/jameica/releases/nightly/jameica.ca-2.11.0-nightly.zip)  
**Archiv:** `jameica.ca-2.11.0-nightly.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.8.0+`  
**Haupt-JAR:** `jameica.ca.jar` (2.11.0-nightly)  
**Hinweis:** Werkzeug für SSL-Zertifikate; kein deklarierter Hibiscus-Import.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `jameica.ca.jar` | `2.11.0-nightly` | Manifest |

### `jameica.energie`

**Version:** 1.3.2  
**Quelle:** [https://github.com/christophritterbach/StromWasserGas/releases/download/Rel_1.3.2-4/jameica.energie.zip](https://github.com/christophritterbach/StromWasserGas/releases/download/Rel_1.3.2-4/jameica.energie.zip)  
**Archiv:** `jameica.energie-1.3.2.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `1.10+`  
**Haupt-JAR:** `jameica.energie.jar` (1.3.2)  
**Hinweis:** Eigenständiges Jameica-Plugin ohne aktiven Hibiscus-Import. Die `plugin.xml` enthält noch eine Platzhalter-URL; die Quelle dieses Archivs ist der GitHub-Release-Link.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `jameica.energie.jar` | `1.3.2` | Manifest |
| `lib/mariadb-java-client-3.1.4.jar` | `3.1.4` | Dateiname |
| `lib/mysql-connector-java-5.1.49.jar` | `5.1.49` | Dateiname; Manifest-Angaben: `4.2`, `5.1.49` |

### `jameica.ical`

**Version:** 2.11.0-nightly  
**Quelle:** [https://www.willuhn.de/products/jameica/releases/nightly/jameica.ical-2.11.0-nightly.zip](https://www.willuhn.de/products/jameica/releases/nightly/jameica.ical-2.11.0-nightly.zip)  
**Archiv:** `jameica.ical-2.11.0-nightly.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.8.0+`  
**Haupt-JAR:** `jameica.ical.jar` (2.11.0-nightly)  
**Hinweis:** Export von Terminen; im Manifest sind keine Plugin-Importe deklariert.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `jameica.ical.jar` | `2.11.0-nightly` | Manifest |
| `lib/ical4j/backport-util-concurrent-3.1.jar` | `3.1` | Dateiname |
| `lib/ical4j/commons-codec-1.15.jar` | `1.15` | Dateiname; Manifest-Angaben: `1.15`, `1.15.0` |
| `lib/ical4j/ical4j-1.0-rc3.jar` | `1.0-rc3` | Dateiname; Manifest: `1.0.0.rc3` |

### `jameica.messaging`

**Version:** 2.15.0-nightly  
**Quelle:** [https://www.willuhn.de/products/jameica/releases/nightly/jameica.messaging-2.15.0-nightly.zip](https://www.willuhn.de/products/jameica/releases/nightly/jameica.messaging-2.15.0-nightly.zip)  
**Archiv:** `jameica.messaging-2.15.0-nightly.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.8.0+`; `jameica.webadmin` `2.8.0+` (optional); `jameica.xmlrpc` `2.8.0+` (optional); `jameica.soap` `2.8.0+` (optional)  
**Haupt-JAR:** `jameica.messaging.jar` (2.15.0-nightly)  
**Hinweis:** Die Importe auf Webadmin, XML-RPC und SOAP sind optional (`required="false"`).  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `jameica.messaging.jar` | `2.15.0-nightly` | Manifest |
| `lib/de_willuhn_fs.jar` | `2.10` | Manifest |

### `jameica.sensors`

**Version:** 2.11.0-nightly  
**Quelle:** [https://www.willuhn.de/products/jameica/releases/nightly/jameica.sensors-2.11.0-nightly.zip](https://www.willuhn.de/products/jameica/releases/nightly/jameica.sensors-2.11.0-nightly.zip)  
**Archiv:** `jameica.sensors-2.11.0-nightly.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.8.0+`; `jameica.webadmin` `2.8.0+` (verpflichtend)  
**Haupt-JAR:** `jameica.sensors.jar` (2.11.0-nightly)  
**Hinweis:** Deklarierte Abhängigkeit von `jameica.webadmin`.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `jameica.sensors.jar` | `2.11.0-nightly` | Manifest |
| `lib/FastInfoset-1.2.15.jar` | `1.2.15` | Dateiname; Manifest-Angaben: `1.0`, `1.2.15` |
| `lib/antlr-2.7.7.jar` | `2.7.7` | Dateiname |
| `lib/byte-buddy-1.12.18.jar` | `1.12.18` | Dateiname |
| `lib/classmate-1.5.1.jar` | `1.5.1` | Dateiname |
| `lib/hibernate-commons-annotations-5.1.2.Final.jar` | `5.1.2.Final` | Dateiname |
| `lib/hibernate-core-5.6.15.Final.jar` | `5.6.15.Final` | Dateiname |
| `lib/jackson-annotations-2.15.2.jar` | `2.15.2` | Dateiname |
| `lib/jackson-core-2.15.2.jar` | `2.15.2` | Dateiname |
| `lib/jackson-databind-2.15.2.jar` | `2.15.2` | Dateiname |
| `lib/jandex-2.4.2.Final.jar` | `2.4.2.Final` | Dateiname |
| `lib/javax.mail-1.6.2.jar` | `1.6.2` | Dateiname; Manifest-Angaben: `1.6`, `1.6.2` |
| `lib/javax.persistence-api-2.2.jar` | `2.2` | Dateiname |
| `lib/jboss-logging-3.4.3.Final.jar` | `3.4.3.Final` | Dateiname; Manifest-Angaben: `3.4`, `3.4.3.Final` |
| `lib/jboss-transaction-api_1.2_spec-1.1.1.Final.jar` | `1.1.1.Final` | Dateiname; Manifest-Angaben: `1.1.1.Final`, `1.2` |
| `lib/org.eclipse.paho.client.mqttv3-1.2.5.jar` | `1.2.5` | Dateiname |
| `lib/rrd4j-3.3.1.jar` | `3.3.1` | Dateiname |
| `lib/stax-ex-1.8.jar` | `1.8` | Dateiname; Manifest-Angaben: `1.8`, `1.8.0` |

### `jameica.soap`

**Version:** 2.11.0-nightly  
**Quelle:** [https://www.willuhn.de/products/jameica/releases/nightly/jameica.soap-2.11.0-nightly.zip](https://www.willuhn.de/products/jameica/releases/nightly/jameica.soap-2.11.0-nightly.zip)  
**Archiv:** `jameica.soap-2.11.0-nightly.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.8.0+`; `jameica.webadmin` `2.8.0+` (verpflichtend)  
**Haupt-JAR:** `jameica.soap.jar` (2.11.0-nightly)  
**Hinweis:** Deklarierte Abhängigkeit von `jameica.webadmin`.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `jameica.soap.jar` | `2.11.0-nightly` | Manifest |
| `lib/asm-5.2.jar` | `5.2` | Dateiname |
| `lib/cxf-core-3.2.6.jar` | `3.2.6` | Dateiname |
| `lib/cxf-rt-bindings-soap-3.2.6.jar` | `3.2.6` | Dateiname |
| `lib/cxf-rt-bindings-xml-3.2.6.jar` | `3.2.6` | Dateiname |
| `lib/cxf-rt-databinding-jaxb-3.2.6.jar` | `3.2.6` | Dateiname |
| `lib/cxf-rt-frontend-jaxws-3.2.6.jar` | `3.2.6` | Dateiname |
| `lib/cxf-rt-frontend-simple-3.2.6.jar` | `3.2.6` | Dateiname |
| `lib/cxf-rt-transports-http-3.2.6.jar` | `3.2.6` | Dateiname |
| `lib/cxf-rt-ws-addr-3.2.6.jar` | `3.2.6` | Dateiname |
| `lib/cxf-rt-ws-policy-3.2.6.jar` | `3.2.6` | Dateiname |
| `lib/cxf-rt-wsdl-3.2.6.jar` | `3.2.6` | Dateiname |
| `lib/javax.xml.soap-api-1.4.0.jar` | `1.4.0` | Dateiname; Manifest-Angaben: `1.4`, `1.4.0` |
| `lib/neethi-3.1.1.jar` | `3.1.1` | Dateiname |
| `lib/stax2-api-4.1.jar` | `4.1` | Dateiname; Manifest-Angaben: `4.1`, `4.1.0` |
| `lib/woodstox-core-5.1.0.jar` | `5.1.0` | Dateiname |
| `lib/wsdl4j-1.6.3.jar` | `1.6.3` | Dateiname; Manifest-Angaben: `1.2`, `1.6.3` |
| `lib/xml-resolver-1.2.jar` | `1.2` | Dateiname |
| `lib/xmlschema-core-2.2.3.jar` | `2.2.3` | Dateiname |

### `jameica.webadmin`

**Version:** 2.11.0-nightly  
**Quelle:** [https://www.willuhn.de/products/jameica/releases/nightly/jameica.webadmin-2.11.0-nightly.zip](https://www.willuhn.de/products/jameica/releases/nightly/jameica.webadmin-2.11.0-nightly.zip)  
**Archiv:** `jameica.webadmin-2.11.0-nightly.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.8.0+`  
**Haupt-JAR:** `jameica.webadmin.jar` (2.11.0-nightly)  
**Hinweis:** Keine Plugin-Importe deklariert.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `jameica.webadmin.jar` | `2.11.0-nightly` | Manifest |
| `lib/apache-el-8.5.54.jar` | `8.5.54` | Dateiname; Manifest-Angaben: `3.0`, `8.5.54` |
| `lib/apache-jsp-8.5.54.jar` | `8.5.54` | Dateiname; Manifest-Angaben: `2.3`, `8.5.54` |
| `lib/apache-jsp-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/asm-9.0.jar` | `9.0` | Dateiname; Manifest-Angaben: `9.0`, `9.0.0` |
| `lib/asm-analysis-9.0.jar` | `9.0` | Dateiname; Manifest-Angaben: `9.0`, `9.0.0` |
| `lib/asm-commons-9.0.jar` | `9.0` | Dateiname; Manifest-Angaben: `9.0`, `9.0.0` |
| `lib/asm-tree-9.0.jar` | `9.0` | Dateiname; Manifest-Angaben: `9.0`, `9.0.0` |
| `lib/commons-fileupload-1.4.jar` | `1.4` | Dateiname; Manifest-Angaben: `1.4`, `1.4.0` |
| `lib/commons-io-2.2.jar` | `2.2` | Dateiname; Manifest-Angaben: `2.2`, `2.2.0` |
| `lib/ecj-3.19.0.jar` | `3.19.0` | Dateiname; Manifest: `3.19.0.v20190903-0936` |
| `lib/javax.activation-api-1.2.0.jar` | `1.2.0` | Dateiname; Manifest-Angaben: `1.2`, `1.2.0` |
| `lib/javax.annotation-api-1.3.2.jar` | `1.3.2` | Dateiname; Manifest-Angaben: `1.3`, `1.3.2` |
| `lib/javax.jws-api-1.1.jar` | `1.1` | Dateiname |
| `lib/javax.servlet-api-3.1.0.jar` | `3.1.0` | Dateiname; Manifest-Angaben: `3.1`, `3.1.0` |
| `lib/javax.xml.soap-api-1.4.0.jar` | `1.4.0` | Dateiname; Manifest-Angaben: `1.4`, `1.4.0` |
| `lib/jaxb-api-2.3.1.jar` | `2.3.1` | Dateiname; Manifest-Angaben: `2.3.0`, `2.3.1` |
| `lib/jaxws-api-2.3.1.jar` | `2.3.1` | Dateiname; Manifest: `0` |
| `lib/jetty-annotations-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-deploy-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-http-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-io-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-jndi-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-plus-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-schemas-3.1.2.jar` | `3.1.2` | Dateiname |
| `lib/jetty-security-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-server-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-servlet-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-util-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-util-ajax-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-webapp-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/jetty-xml-9.4.38.v20210224.jar` | `9.4.38` | Dateiname; Manifest: `9.4.38.v20210224` |
| `lib/json-20210307.jar` | `20210307` | Dateiname; Manifest: `20210307.0.0` |
| `lib/slf4j-api-2.0.0-alpha1.jar` | `2.0.0-alpha1` | Dateiname; Manifest-Angaben: `2.0.0-alpha1`, `2.0.0.alpha1` |
| `lib/slf4j-jdk14-2.0.0-alpha1.jar` | `2.0.0-alpha1` | Dateiname; Manifest-Angaben: `2.0.0-alpha1`, `2.0.0.alpha1` |

### `jameica.xmlrpc`

**Version:** 2.11.0-nightly  
**Quelle:** [https://www.willuhn.de/products/jameica/releases/nightly/jameica.xmlrpc-2.11.0-nightly.zip](https://www.willuhn.de/products/jameica/releases/nightly/jameica.xmlrpc-2.11.0-nightly.zip)  
**Archiv:** `jameica.xmlrpc-2.11.0-nightly.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.8.0+`; `jameica.webadmin` `2.8.0+` (verpflichtend)  
**Haupt-JAR:** `jameica.xmlrpc.jar` (2.11.0-nightly)  
**Hinweis:** Deklarierte Abhängigkeit von `jameica.webadmin`.  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `jameica.xmlrpc.jar` | `2.11.0-nightly` | Manifest |
| `lib/resolver.jar` | `1.1` | Manifest |
| `lib/serializer.jar` | `2.7.0` | Manifest; Manifest-Angaben: `1.0`, `2.7.0` |
| `lib/xmlrpc-server-3.1.jar` | `3.1` | Dateiname; Manifest-Angaben: `2003-06-30`, `3.1` |

### `syntax`

**Version:** 2.10.9  
**Quelle:** [https://www.willuhn.de/products/syntax/releases/2.10/syntax-2.10.9.zip](https://www.willuhn.de/products/syntax/releases/2.10/syntax-2.10.9.zip)  
**Archiv:** `syntax-2.10.9.zip`  
**Classloader:** `shared="true"` (Jameica-Standard; Attribut nicht gesetzt)  
**Abhängigkeiten:** Jameica `2.8.0+`; `hibiscus` `2.8.0+` (optional)  
**Haupt-JAR:** `syntax.jar` (2.10.9)  
**Hinweis:** Der Hibiscus-Import ist optional (`required="false"`).  

#### Vollständige JAR-Liste

| JAR-Pfad (relativ zum Archiv) | Version | Versionsquelle / Hinweis |
|---|---|---|
| `syntax.jar` | `2.10.9` | Manifest |

---

Die Liste bildet den Stand der ausgewerteten Archive ab. Sie ersetzt keine Prüfung der versionsspezifischen Kompatibilität oder des Classloader-Verhaltens bei einer konkreten Verwendung.
