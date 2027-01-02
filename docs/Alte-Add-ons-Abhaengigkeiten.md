# Wer braucht die Plugins aus dem alten Repository noch?

Stand: 27.12.2026

Das Plugin-Repository des Originalprojekts, [`scripting-updates.derrichter.de`](https://scripting-updates.derrichter.de/repository.xml),
wird bald abgeschaltet. Diese Aufstellung zeigt, welche anderen Jameica-Plugins die Plugins von dort noch verlangen.
Was Nutzer tun sollten, steht in der [FAQ](FAQ.md#alte-add-ons-hibiscusscripting).

**Kurz:** Von den gepflegten fremden Plugins verlangen nur noch zwei etwas von dort, nämlich `hibiscus.scripting.htmlunit`.
Dafür gibt es bereits ein Ersatz-Repository.

## Nach Plugin im alten Repository

| Plugin                                                                                                                        | Version        | verlangt von                                                                      | nach dem Umstieg auf diesen Fork entbehrlich?       |
| ----------------------------------------------------------------------------------------------------------------------------- | -------------- | --------------------------------------------------------------------------------- | --------------------------------------------------- |
| `hibiscus.scripting.htmlunit` ([plugin.xml](https://scripting-updates.derrichter.de/updates/htmlunit/plugin.xml))             | 4.4.0          | SyncusGnampfus, hibiscus.syncNorthTommy, hibiscus.docmanager, hibiscus.ly.toolkit | nur, wenn keines dieser Plugins installiert ist     |
| `hibiscus.scripting.selenium` ([plugin.xml](https://scripting-updates.derrichter.de/updates/selenium/plugin.xml))             | 4.31.0         | hibiscus.docmanager, hibiscus.ly.toolkit                                          | ja, außer bei diesen beiden                         |
| `hibiscus.scripting.chromedriver` ([plugin.xml](https://scripting-updates.derrichter.de/updates/chromedriver/plugin.xml))     | 143.0.7499.169 | hibiscus.docmanager, hibiscus.ly.toolkit                                          | ja, außer bei diesen beiden                         |
| `hibiscus.scripting.poi` ([plugin.xml](https://scripting-updates.derrichter.de/updates/poi/plugin.xml))                       | 5.3.0          | keines gefunden                                                                   | ja                                                  |
| `hibiscus.scripting.pdfbox` ([plugin.xml](https://scripting-updates.derrichter.de/updates/pdfbox/plugin.xml))                 | 3.0.3          | keines gefunden                                                                   | ja                                                  |
| `hibiscus.scripting.geckodriver` ([plugin.xml](https://scripting-updates.derrichter.de/updates/geckodriver/plugin.xml))       | 0.35.0         | keines gefunden                                                                   | ja                                                  |
| `hibiscus.scripting.browserupproxy` ([plugin.xml](https://scripting-updates.derrichter.de/updates/browserupproxy/plugin.xml)) | 2.2.19         | keines gefunden                                                                   | ja                                                  |
| `finance.websync` ([plugin.xml](https://scripting-updates.derrichter.de/updates/finance.websync/plugin.xml))                  | 0.9.83         | hibiscus.docmanager, hibiscus.ly.toolkit                                          | steckt im Fork, der das alte Plugin selbst entfernt |
| `hibiscus.mashup` ([plugin.xml](https://scripting-updates.derrichter.de/updates/hibiscus.mashup/plugin.xml))                  | 0.9.48         | hibiscus.docmanager                                                               | wird durch den Fork ersetzt                         |

`chromedriver`, `geckodriver` und `browserupproxy` verlangen selbst `hibiscus.scripting.selenium` und müssen deshalb
vor `selenium` deinstalliert werden. Die Links in dieser Tabelle funktionieren nur bis zur Abschaltung.

## Nach fremdem Plugin

| Plugin                                                                           | geprüfte Version | Abhängigkeiten in der `plugin.xml`                                                                                                                                                               | Zustand                                                                                                                                                                                                                |
| -------------------------------------------------------------------------------- | ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [SyncusGnampfus](https://github.com/gnampf1/SyncusGnampfus)                      | 0.17.0           | [`htmlunit` 4.4.0+](https://github.com/gnampf1/SyncusGnampfus/blob/c9afb070911cda5fea27beec91a90274d011f1c3/plugin.xml#L21)                                                                      | gepflegt (November 2026)                                                                                                                                                                                               |
| [hibiscus.syncNorthTommy](https://github.com/NorthTommy/hibiscus.syncNorthTommy) | 0.6.0            | [`htmlunit` 4.4.0+](https://github.com/NorthTommy/hibiscus.syncNorthTommy/blob/35878cb38512b59f6f7b088b364160c100d1423b/plugin.xml#L21)                                                          | gepflegt (Dezember 2026)                                                                                                                                                                                               |
| [hibiscus.docmanager](https://github.com/faiteanu/hibiscus.docmanager)           | 0.2.9            | [`hibiscus.mashup`, `chromedriver`, `htmlunit`, `selenium`, `finance.websync`](https://github.com/faiteanu/hibiscus.docmanager/blob/4adb7205ddba4c2142c17ef92544fba4aae23b1c/plugin.xml#L16-L20) | läuft mit dem Fork nicht mehr; Einzelheiten und Antwort des Autors in [faiteanu/hibiscus.docmanager#17](https://github.com/faiteanu/hibiscus.docmanager/issues/17)                                                     |
| [hibiscus.ly.toolkit](https://github.com/littleyoda/hibiscus.ly.toolkit)         | 1.0.7            | [`selenium`, `htmlunit`, `chromedriver`, `finance.websync`](https://github.com/littleyoda/hibiscus.ly.toolkit/blob/bf07e8a26bbcc2b30eafdab198c3887407e1df4f/plugin.xml#L15-L18)                  | läuft mit dem Fork nicht mehr; wird laut Autor derzeit von keinem Plugin genutzt ([littleyoda/hibiscus.ly.toolkit#1](https://github.com/littleyoda/hibiscus.ly.toolkit/issues/1))                                      |
| [hibiscus.depotviewer](https://github.com/littleyoda/hibiscus.depotviewer)       | 1.2.7            | [keine mehr](https://github.com/littleyoda/hibiscus.depotviewer/blob/ef4d8aa2bd2182d83e0ece719bd46104fdeaee0a/plugin.xml)                                                                        | nicht betroffen, bringt HtmlUnit 5.3.0 selbst mit. Version 0.7.3 verlangte das Add-on noch ([Beispiel](https://github.com/faiteanu/hibiscus.depotviewer/blob/398e8689350d191c566cc60a6665b34131faa839/plugin.xml#L15)) |

Fehlt in einem `<import>` die Angabe `required`, ist das Plugin für Jameica Pflicht.

## Ersatz für `hibiscus.scripting.htmlunit`

Der Autor von SyncusGnampfus bietet ein Add-on mit gleichem Namen und gleicher Version (4.4.0) an:

- Repository für Jameica: `https://www.gnampf.cyou/hibiscus`
- [Projekt](https://github.com/gnampf1/Jameica.hibiscus.scripting.htmlunit) und
  [plugin.xml](https://github.com/gnampf1/Jameica.hibiscus.scripting.htmlunit/blob/755e29f96c8d9f0fec90395833db959aaff3ac7d/plugin.xml)

## Folge: zwei Fassungen von HtmlUnit

Ist das Add-on neben diesem Fork installiert, liegen HtmlUnit 4.4.0 und die im Fork enthaltene 5.x im gemeinsamen
Klassenlader von Jameica, und die ältere Fassung kann gewinnen. Bei einem Nutzer ist das passiert, der Abruf der Ikano Bank scheiterte unter
anderem daran ([#40](https://github.com/ajoe/hibiscus.mashup/issues/40)). Betroffen sind nur Abrufe mit HtmlUnit: easybank Tagesgeld, Ikano Bank und
Consors Finanz (beide bis 1.0.23), DAB BNP Paribas und PayPal. Ab 1.0.20 warnt das Plugin beim Abruf davor. Eine Lösung für beide Plugins nebeneinander gibt es noch nicht.

## Wie geprüft wurde

- `plugin.xml` aus 69 durchsuchten GitHub-Repositories (57 Dateien, auch Forks): die auf GitHub liegenden Projekte aus der
  [Plugin-Liste](https://www.willuhn.de/wiki/doku.php?id=start#alle_bekannten_jameica-plugins) und der
  Seite [„Scripting“](https://www.willuhn.de/wiki/doku.php?id=support:list:banken:scripting) im Jameica-Wiki, dazu Treffer der
  Repository-Suche nach Jameica und Hibiscus. Ausgewertet wurde jeweils der Standard-Branch.
- GitHub-Codesuche nach den Namen aller sieben Add-ons.
- Nicht erfasst: Plugins außerhalb von GitHub, ältere Versionen der Plugins und eigene Skripte von Nutzern, die die
  Add-ons über Hibiscus-Scripting verwenden.

Frühere Analyse zu `finance.websync` und `hibiscus.mashup`: [Issue #7](https://github.com/ajoe/hibiscus.mashup/issues/7).
