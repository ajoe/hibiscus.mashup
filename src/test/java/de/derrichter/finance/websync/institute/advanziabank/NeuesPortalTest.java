/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Lesen des neuen Advanzia-Kundenportals (erfundene Daten). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.derrichter.finance.websync.institute.advanziabank.NeuesPortal.Umsatz;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.JavascriptExecutor;

class NeuesPortalTest {
   /** Nachgebautes Portal: beantwortet Abrufe über {@link NeuesPortal#ABRUF_SKRIPT} mit einer festen Antwort. */
   private record Portal(String antwort) implements JavascriptExecutor {
      @Override
      public Object executeScript(String skript, Object... args) {
         throw new UnsupportedOperationException();
      }

      @Override
      public Object executeAsyncScript(String skript, Object... args) {
         assertEquals(NeuesPortal.ABRUF_SKRIPT, skript);
         return antwort;
      }
   }

   @Test
   void abrufFehlerWerdenZurAusnahme() throws Exception {
      assertEquals("{}", NeuesPortal.quelle(new Portal("{}")).json("/api/x"));
      Exception fehler = assertThrows(KartenUmsaetze.Abruffehler.class, () -> NeuesPortal.quelle(new Portal("FEHLER HTTP 401 für /api/x")).json("/api/x"));
      assertEquals("HTTP 401 für /api/x", fehler.getMessage());
      Exception ohneKennung = assertThrows(KartenUmsaetze.Abruffehler.class,
         () -> NeuesPortal.quelle(new Portal("FEHLER HTTP 500 für /api/accounts/k-1/statements/r-1/download")).json("/api/accounts/k-1/statements/r-1/download"));
      assertEquals("HTTP 500 für /api/accounts/…/statements/…/download", ohneKennung.getMessage());
      String keinPdf = Base64.getEncoder().encodeToString("kein PDF".getBytes(java.nio.charset.StandardCharsets.UTF_8));
      assertThrows(Exception.class, () -> NeuesPortal.quelle(new Portal(keinPdf)).pdfText("/api/x"));
   }

   @Test
   void betraegeMitVorzeichen() {
      assertEquals(List.of(-1234.56, 5000.0, 3765.44), NeuesPortal.betraege("Saldo-1.234,56 €5.000,00 €Verfügbar3.765,44 €"));
      assertEquals(List.of(-9.99, 9.99), NeuesPortal.betraege("\u22129,99 € +9,99 €"), "auch das typografische Minus");
   }

   @Test
   void saldoUndVerfuegbarerBetrag() {
      assertEquals(List.of(-1234.56, 3765.44), NeuesPortal.salden(NeuesPortal.betraege("Saldo-1.234,56 €5.000,00 €Verfügbar3.765,44 €")));
      assertEquals(List.of(0.0, 5000.0), NeuesPortal.salden(NeuesPortal.betraege("Saldo5.000,00 €Verfügbar5.000,00 €")), "ohne offenen Saldo steht dort nur der Kreditrahmen");
      assertEquals(List.of(-0.1, 4999.9), NeuesPortal.salden(List.of(5000.0, 4999.9)));
      assertEquals(List.of(-12.3, 4987.7), NeuesPortal.salden(List.of(-12.3, 4987.7)));
      assertEquals(List.of(-12.3, Double.NaN), NeuesPortal.salden(List.of(-12.3)));
      assertEquals(List.of(), NeuesPortal.salden(List.of(5000.0)), "ein einzelner Kreditrahmen ist kein Saldo");
      assertEquals(List.of(), NeuesPortal.salden(List.of()));
   }

   @Test
   void tabelleHatDieSpaltenVonWebPull() {
      List<Object> zeile = NeuesPortal.alsTabelle(List.of(
         new Umsatz(LocalDate.of(2027, 1, 5), -12.30, "Beispielmarkt", "Betrag Fremdwährung: -13,00 USD\nWechselkurs: 1,0569")
      )).get(0);
      assertEquals(20, zeile.size());
      assertEquals(-12.30, zeile.get(2));
      assertEquals("Beispielmarkt", zeile.get(6));
      assertEquals("Betrag Fremdwährung: -13,00 USD\nWechselkurs: 1,0569", zeile.get(12));
      assertEquals("", zeile.get(11));
      assertEquals("", zeile.get(13));
      assertEquals(1, zeile.get(18));
      assertEquals(Boolean.FALSE, zeile.get(19));
   }
}
