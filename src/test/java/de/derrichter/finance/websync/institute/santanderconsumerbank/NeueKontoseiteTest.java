/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die neue Übersicht und Umsatzseite von Santander/Openbank (erfundene Daten). Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.Test;

class NeueKontoseiteTest {
   /** IDs aller Treffer in der nachgebauten Seite. */
   private static List<String> treffer(String pfad) throws Exception {
      try (WebClient client = new WebClient(); InputStream datei = NeueKontoseiteTest.class.getResourceAsStream("/html/openbank-kontoseiten-beispiel.html")) {
         client.getOptions().setJavaScriptEnabled(false);
         HtmlPage seite = client.loadHtmlCodeIntoCurrentWindow(new String(datei.readAllBytes(), StandardCharsets.UTF_8));
         return seite.<DomElement>getByXPath(pfad).stream().map(DomElement::getId).toList();
      }
   }

   @Test
   void meldungWirdNurUeberDasKreuzGeschlossen() throws Exception {
      assertEquals(List.of("kreuz"), treffer(NeueKontoseite.MELDUNG_SCHLIESSEN_PATH), "nie Herunterladen oder Zustimmen");
   }

   @Test
   void knoepfeDerUmsatzseiteSindEindeutig() throws Exception {
      assertEquals(List.of("filter"), treffer(NeueKontoseite.FILTER_PATH));
      assertEquals(List.of("startDate-input"), treffer(NeueKontoseite.STARTDATUM_PATH));
      assertEquals(List.of("anwenden"), treffer(NeueKontoseite.ANWENDEN_PATH), "nicht der gleich aussehende Knopf im Zustimmungsfenster");
      assertEquals(List.of("export"), treffer(NeueKontoseite.EXPORT_PATH));
   }

   @Test
   void betraegeMitVorzeichen() {
      assertEquals(1234.56, NeueKontoseite.betrag("1.234,56\u00a0€"));
      assertEquals(-7.0, NeueKontoseite.betrag("-7,00 €"));
      assertEquals(-0.5, NeueKontoseite.betrag("\u22120,50 €"), "auch das typografische Minus");
      assertNull(NeueKontoseite.betrag(""));
   }

   @Test
   void startdatumHoechstensZweiJahreZurueck() {
      LocalDate heute = LocalDate.of(2026, 12, 24);
      assertEquals(LocalDate.of(2024, 12, 24), NeueKontoseite.fruehestens(LocalDate.of(2020, 1, 1), heute));
      assertEquals(LocalDate.of(2026, 12, 1), NeueKontoseite.fruehestens(LocalDate.of(2026, 12, 1), heute));
   }

   @Test
   void csvAbKopfzeile() throws Exception {
      String csv = "\ufeff\"Buchungsdatum\";\"Wertstellung\";\"Betrag (EUR)\"\n\"01.12.2026\";\"01.12.2026\";\"-1,00\"\n";
      assertTrue(NeueKontoseite.abKopfzeile(csv).startsWith("Buchungsdatum;Wertstellung;Betrag (EUR)\n01.12.2026;"));
   }

   @Test
   void unbekannteKopfzeileNenntSpaltenAberKeineUmsaetze() {
      Exception fehler = assertThrows(Exception.class, () -> NeueKontoseite.abKopfzeile("Konto Beispiel\nDatum;Empfänger;Betrag\n01.12.2026;Beispielmarkt;-1,00\n"));
      assertTrue(fehler.getMessage().contains("Datum;Empfänger;Betrag"), fehler.getMessage());
      assertFalse(fehler.getMessage().contains("Beispielmarkt"), fehler.getMessage());
   }
}
