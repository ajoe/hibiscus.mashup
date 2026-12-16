/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Tests für HtmlTabellenLeser (jsoup-Ersatz mit dem HtmlUnit-Parser).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe
 * LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verglichen mit jsoup 1.24.1, das der Openbank-Abruf bisher benutzte (13 Dokumentvarianten:
 * Zeichensätze, verschachtelte Tabellen, kaputtes HTML, Zeilenumbrüche – alle Zellen gleich, nur das
 * Dokument ohne Tabelle wirft jetzt eine IOException statt einer NullPointerException). Alle Daten
 * sind frei erfunden.
 */
class HtmlTabellenLeserTest {

   /** erfundener Auszug, wie ihn die Openbank als „.xls“ schickt: HTML mit zwei Tabellen */
   private static File fixture() {
      URL quelle = HtmlTabellenLeserTest.class.getResource("/html/openbank-auszug-beispiel.html");
      if (quelle == null) {
         throw new IllegalStateException("Test-Datei html/openbank-auszug-beispiel.html fehlt");
      }
      try {
         return new File(quelle.toURI());
      } catch (URISyntaxException e) {
         throw new IllegalStateException("Test-Datei html/openbank-auszug-beispiel.html nicht lesbar", e);
      }
   }

   @Test
   void ersteTabelleDerBeispieldatei() throws IOException {
      // Kopfzeile mit <th> liefert wie bisher eine leere Zeile, die zweite Tabelle wird ignoriert,
      // &nbsp;, <br> und <span> werden zu Leerschritten, eine leere Zelle bleibt leer
      assertEquals(String.join("\n", "",
         "02.01.2026;Gehalt Januar;2.450,00 €;",
         "05.01.2026;Miete Winter;-890,00€;",
         "07.01.2026;Kauf Müller & Söhne;-12,34;",
         "10.01.2026;;0,00;") + "\n",
         HtmlTabellenLeser.ersteTabelleAlsText(fixture(), "utf-8"));
   }

   @Test
   void zweiterZeichensatz(@TempDir Path ordner) throws IOException {
      // die Openbank-Dateien kommen in ISO-8859-15; der deklarierte Zeichensatz wird ignoriert
      String html = "<html><body><table><tr><td>Grüße von Müller</td></tr></table></body></html>";
      File datei = ordner.resolve("iso.html").toFile();
      Files.write(datei.toPath(), html.getBytes(Charset.forName("ISO-8859-15")));

      assertEquals("Grüße von Müller;",
         HtmlTabellenLeser.ersteTabelleAlsText(datei, "ISO-8859-15").trim());
   }

   @Test
   void nurDieErsteTabelle() throws IOException {
      String html = "<html><body><table><tr><td>erste</td></tr></table>"
         + "<table><tr><td>zweite</td></tr></table></body></html>";

      assertEquals("erste;", HtmlTabellenLeser.tabelleAlsText(html).trim());
   }

   @Test
   void verschachtelteTabelle() throws IOException {
      // wie jsoup: „.//td“ erwischt auch die Zellen der inneren Tabelle, und ihre Zeile erscheint
      // zusätzlich – beides machte jsoup mit table.select(„tr“) und row.select(„td“) genau so
      String html = "<html><body><table><tr><td>außen<table><tr><td>innen</td></tr></table></td>"
         + "<td>rechts</td></tr></table></body></html>";

      assertEquals("außen innen;innen;rechts;\ninnen;", HtmlTabellenLeser.tabelleAlsText(html).trim());
   }

   @Test
   void umbruecheUndLeerschritte() throws IOException {
      String html = "<html><body><table><tr>"
         + "<td>mit<br>Umbruch</td><td>  zu   viel  </td><td>Tab\tzwischen\tWorten</td>"
         + "</tr></table></body></html>";

      assertEquals("mit Umbruch;zu viel;Tab zwischen Worten;",
         HtmlTabellenLeser.tabelleAlsText(html).trim());
   }

   @Test
   void ohneTabelle() {
      IOException fehler = assertThrows(IOException.class,
         () -> HtmlTabellenLeser.tabelleAlsText("<html><body><p>keine Tabelle</p></body></html>"));
      // jsoup warf an dieser Stelle eine NullPointerException – jetzt eine lesbare Meldung
      assertEquals("Das Dokument enthält keine Tabelle", fehler.getMessage());
   }

   @Test
   void leererText() {
      assertThrows(IOException.class, () -> HtmlTabellenLeser.tabelleAlsText(""));
   }
}
