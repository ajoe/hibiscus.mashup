/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für den Abruf des Advanzia-Tagesgelds aus dem neuen Kundenportal (erfundene Daten). Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.derrichter.finance.websync.institute.advanziabank.TagesgeldPortal.Buchung;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TagesgeldPortalTest {
   private final Map<String, String> antworten = new HashMap<>();
   private final List<String> abgerufen = new ArrayList<>();
   private final List<String> meldungen = new ArrayList<>();

   private final KartenUmsaetze.Quelle quelle = new KartenUmsaetze.Quelle() {
      @Override
      public String json(String pfad) throws Exception {
         abgerufen.add(pfad);
         String antwort = antworten.get(pfad);
         if (antwort == null) {
            throw new KartenUmsaetze.Abruffehler("HTTP 500 für " + pfad);
         }
         return antwort;
      }

      @Override
      public String pdfText(String pfad) {
         throw new UnsupportedOperationException();
      }
   };

   private static String buchung(String datum, String typ, double betrag, String referenz) {
      return "{\"transactionDate\":\"" + datum + "T00:00:00\",\"type\":\"" + typ + "\",\"amount\":" + betrag + ",\"referenceNumber\":\"" + referenz
         + "\",\"text\":\"1002\",\"currency\":\"EUR\"}";
   }

   private static String antwort(String... buchungen) {
      return "{\"transactions\":[" + String.join(",", buchungen) + "],\"months\":[],\"mostRecent\":false}";
   }

   @Test
   void liestJahrFuerJahrUndUebernimmtVorzeichenUndReferenz() throws Exception {
      antworten.put("/api/deposit/transactions/2025/11/2025/12", antwort(
         buchung("2025-12-01", "interest", 72.94, "Z1"),
         buchung("2025-11-02", "interest", 1.00, "ZU-FRUEH")
      ));
      antworten.put("/api/deposit/transactions/2026/1/2026/2", antwort(
         buchung("2026-02-03", "debit", -825.88, "A1"),
         buchung("2026-01-20", "credit", 5000.0, "E2"),
         buchung("2026-01-20", "credit", 5000.0, "E1"),
         buchung("2026-01-01", "interest", -45.44, "S1"),
         buchung("2026-01-01", "interest", 45.44, "S1"),
         buchung("2026-01-01", "tax", -3.00, "T1")
      ));

      List<Buchung> buchungen = TagesgeldPortal.leseBuchungen(quelle, LocalDate.of(2025, 11, 15), LocalDate.of(2026, 2, 10), meldungen::add);

      assertEquals(
         List.of(
            new Buchung(LocalDate.of(2025, 12, 1), 72.94, "Zinsertrag", "Z1"),
            new Buchung(LocalDate.of(2026, 2, 3), -825.88, "Auszahlung", "A1"),
            new Buchung(LocalDate.of(2026, 1, 20), 5000.0, "Einzahlung", "E2"),
            new Buchung(LocalDate.of(2026, 1, 20), 5000.0, "Einzahlung", "E1"),
            new Buchung(LocalDate.of(2026, 1, 1), -45.44, "Zinsertrag", "S1"),
            new Buchung(LocalDate.of(2026, 1, 1), 45.44, "Zinsertrag", "S1"),
            new Buchung(LocalDate.of(2026, 1, 1), -3.00, "Steuer", "T1")
         ),
         buchungen
      );
      assertEquals(List.of("/api/deposit/transactions/2025/11/2025/12", "/api/deposit/transactions/2026/1/2026/2"), abgerufen);
      assertEquals(List.of(), meldungen);
   }

   @Test
   void unbekannterTypWirdAlsSonstigeUebernommenUndGemeldet() throws Exception {
      antworten.put("/api/deposit/transactions/2026/12/2026/12", antwort(buchung("2026-12-05", "bonus", 2.0, "B1"), buchung("2026-12-06", "", 1.0, "B2")));
      List<Buchung> buchungen = TagesgeldPortal.leseBuchungen(quelle, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 26), meldungen::add);
      assertEquals(List.of("Sonstige", "Sonstige"), buchungen.stream().map(Buchung::zweck).toList());
      assertEquals(List.of("Unbekannte Buchungsart 'bonus' als 'Sonstige' übernommen", "Unbekannte Buchungsart '' als 'Sonstige' übernommen"), meldungen);
   }

   @Test
   void fehlerDerSchnittstelleBrichtAb() {
      assertThrows(KartenUmsaetze.Abruffehler.class,
         () -> TagesgeldPortal.leseBuchungen(quelle, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 26), meldungen::add));
   }

   @Test
   void saldoAusDenKontodaten() throws Exception {
      antworten.put("/api/deposit/accounts/details", "{\"currentBalance\":1,\"currencyIso3\":\"EUR\"}");
      assertEquals(1.0, TagesgeldPortal.leseSaldo(quelle));
      antworten.put("/api/deposit/accounts/details", "{\"currentBalance\":1,\"currencyIso3\":\"USD\"}");
      assertThrows(Exception.class, () -> TagesgeldPortal.leseSaldo(quelle));
   }

   @Test
   void tabelleMitKundenreferenz() {
      List<Object> zeile = TagesgeldPortal.alsTabelle(List.of(new Buchung(LocalDate.of(2026, 1, 20), 5000.0, "Einzahlung", "E1"))).get(0);
      assertEquals(20, zeile.size());
      assertEquals(5000.0, zeile.get(2));
      assertEquals("Einzahlung", zeile.get(5));
      assertEquals("Einzahlung", zeile.get(6));
      assertEquals("E1", zeile.get(14));
      assertEquals(1, zeile.get(18));
   }
}
