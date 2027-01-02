/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die PayPal-Hilfsfunktionen (Übersetzungen, Prüfung der NVP-Antwort).
 * Fälle, die einen Dialog öffnen würden, sind ausgenommen. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.paypal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ApiUtilsTest {

   /** Fork 1.0.25: Beginn des Abrufs in UTC, wie ihn PayPal bekommt; geprüft auch an beiden Tagen der Zeitumstellung. */
   @ParameterizedTest(name = "{0} -> {1}")
   @CsvSource({
      "2026-12-16, 2026-12-15T22:00:00Z",
      "2026-07-01, 2026-06-30T20:00:00Z",
      "2026-03-29, 2026-03-28T22:00:00Z",
      "2026-03-30, 2026-03-29T20:00:00Z",
      "2026-10-25, 2026-10-24T20:00:00Z",
      "2026-10-26, 2026-10-25T22:00:00Z",
   })
   void abrufBeginn(LocalDate tag, Instant erwartet) {
      assertEquals(erwartet, ApiUtils.abrufBeginn(tag.atStartOfDay(ZoneId.of("Europe/Berlin")).toInstant()));
   }

   @ParameterizedTest(name = "{1}: {0} -> {3}")
   @CsvSource(delimiter = '|', value = {
      "Transfer                     | Typ    | Bank Account (direct debit) | Einzahlung vom Bankkonto (Lastschrift)",
      "Transfer                     | Typ    | Credit Card                 | Belastung von Kreditkarte",
      "Payment                      | Typ    | ''                          | Zahlung (diverse)",
      "Currency Conversion (credit) | Typ    | ''                          | Währungsumrechnung",
      "Donation                     | Typ    | ''                          | Spenden",
      "Refund                       | Typ    | ''                          | Rückzahlung",
      "From Euro                    | Name   | ''                          | von Euro",
      "Bank Account (giropay)       | Name   | ''                          | Bankkonto (giropay)",
      "Completed                    | Status | ''                          | Abgeschlossen",
      "Refunded                     | Status | ''                          | Zurückgezahlt",
      "Payment                      | Andere | ''                          | Payment",
   })
   void translateTransactions(String engText, String art, String linkText, String erwartet) throws Exception {
      assertEquals(erwartet, ApiUtils.translateTransactions(engText, art, linkText));
   }

   @Test
   void translateApiErrors() throws Exception {
      assertTrue(ApiUtils.translateAPIerrors("10002", "Username/Password is incorrect").contains("API-Passwort nicht korrekt"));
      assertTrue(ApiUtils.translateAPIerrors("10001", "Internal Error").startsWith("Interner Fehler"));
   }

   @Test
   void erfolgreicheAntwort() throws Exception {
      assertNull(ApiUtils.checkApiResponse("TIMESTAMP=2026%2d12%2d15T21%3a00%3a00Z&CORRELATIONID=abc&ACK=Success&VERSION=204&BUILD=1", "Test"));
   }

   @Test
   void antwortOhneStatus() {
      Exception e = assertThrows(Exception.class, () -> ApiUtils.checkApiResponse("<html>Wartung</html>", "Test"));
      assertTrue(e.getMessage().contains("keinen Abrufstatus"), e.getMessage());
   }

   /**
    * Fehler des Originals, behoben in 1.0.10: {@code replaceAll("\\", "")} war als regulärer Ausdruck
    * ungültig, daher scheiterte getErrorString immer, sobald die Seite "s.prop14=" enthielt.
    */
   @Test
   void getErrorString() throws Exception {
      assertEquals("Login fehlgeschlagen", ApiUtils.getErrorString("s.prop14=\"Login\\x20fehlgeschlagen\";"));
   }

   @Test
   void getErrorStringOhneFehlertext() throws Exception {
      assertEquals("NULL", ApiUtils.getErrorString("<html>alles gut</html>"));
   }
}
