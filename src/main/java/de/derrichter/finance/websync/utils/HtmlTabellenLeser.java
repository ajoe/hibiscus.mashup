/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Liest die erste Tabelle eines HTML-Dokuments als Text (eine Zeile pro Tabellenzeile,
 * die Zellen mit ';' getrennt) – mit dem HtmlUnit-Parser, den das Plugin für die Browser-Abrufe
 * sowieso mitliefert. Er ersetzt die Bibliothek jsoup (581 kB), die der Openbank-Abruf nur für die
 * HTML-Tabelle brauchte, welche die Bank als .xls-Datei schickt. Der Text einer Zelle entspricht
 * jsoups Element.text(): überflüssige Leerschritte zusammengefasst, HTML-Einheiten (z. B. &auml;
 * oder &nbsp;) aufgelöst; verglichen Zelle für Zelle in HtmlTabellenLeserTest.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.List;
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlTableCell;
import org.htmlunit.html.HtmlTableRow;

/**
 * Liest die erste Tabelle eines HTML-Dokuments als Text, so wie der Openbank-Abruf sie von jsoup
 * bekommen hat: jede Tabellenzeile in einer eigenen Zeile, die Zellen durch ';' getrennt (auch nach
 * der letzten Zelle einer Zeile). Kopfzeilen mit &lt;th&gt; liefern – wie bisher – leere Zeilen, weil
 * nur &lt;td&gt; gelesen werden.
 */
public class HtmlTabellenLeser {

   /**
    * Liest die erste Tabelle einer Datei.
    *
    * @param datei
    *            das HTML-Dokument (bei der Openbank heißt die Datei „.xls“, enthält aber eine
    *            HTML-Tabelle)
    * @param zeichensatz
    *            der Zeichensatz der Datei; ein im Dokument deklarierter Zeichensatz wird ignoriert,
    *            wie beim bisherigen Aufruf von jsoup
    * @return den Text der Tabelle, Zellen mit ';' getrennt, eine Zeile pro Tabellenzeile
    * @throws IOException
    *            wenn die Datei nicht gelesen werden kann oder keine Tabelle enthält
    */
   public static String ersteTabelleAlsText(File datei, String zeichensatz) throws IOException {
      return tabelleAlsText(new String(Files.readAllBytes(datei.toPath()), Charset.forName(zeichensatz)));
   }

   /**
    * Liest die erste Tabelle eines HTML-Texts.
    *
    * @param html
    *            der HTML-Text des Dokuments
    * @return den Text der Tabelle, Zellen mit ';' getrennt, eine Zeile pro Tabellenzeile
    * @throws IOException
    *            wenn das Dokument keine Tabelle enthält
    */
   public static String tabelleAlsText(String html) throws IOException {
      try (WebClient browser = new WebClient()) {
         // nur der Text der Tabelle wird gebraucht: keine Skripte, keine Formatvorlagen, kein Netz
         browser.getOptions().setJavaScriptEnabled(false);
         browser.getOptions().setCssEnabled(false);

         HtmlPage seite = browser.loadHtmlCodeIntoCurrentWindow(html);
         List<HtmlElement> tabellen = seite.getByXPath("//table");
         if (tabellen.isEmpty()) {
            throw new IOException("Das Dokument enthält keine Tabelle");
         }

         StringBuilder text = new StringBuilder();
         // „.//tr“ und „.//td“ entsprechen vorher jsoups table.select(„tr“) bzw. row.select(„td“):
         // jeweils alle Unterelemente, also auch die Zeilen einer verschachtelten Tabelle – <th> wird
         // wie bisher ignoriert
         for (HtmlTableRow zeile : tabellen.get(0).<HtmlTableRow>getByXPath(".//tr")) {
            for (HtmlTableCell zelle : zeile.<HtmlTableCell>getByXPath(".//td")) {
               text.append(zellenText(zelle)).append(';');
            }

            text.append('\n');
         }

         return text.toString();
      }
   }

   /**
    * Der Text einer Zelle, so wie jsoup ihn lieferte: HtmlUnit trennt den Inhalt verschachtelter
    * Tabellen und Zeilenumbrüche (auch &lt;br&gt;) mit Tabstop oder Zeilenvorschub, jsoup machte
    * überall Leerschritte daraus. Mehrere Leerschritte in Folge werden auf einen zurückgeführt.
    */
   private static String zellenText(HtmlTableCell zelle) {
      return zelle.asNormalizedText().replaceAll("[\\t\\n\\r]", " ").replaceAll(" {2,}", " ").trim();
   }
}
