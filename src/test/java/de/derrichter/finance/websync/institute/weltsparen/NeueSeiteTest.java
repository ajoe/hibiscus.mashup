/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die Texte und die Umsatzdatei von Raisin (erfundene Daten). Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.weltsparen;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NeueSeiteTest {
   private static final String ABFRAGE = """
      Willkommen zurück!
      Bitte geben Sie zur Prüfung Ihrer Identität die mTAN ein, die wir Ihnen am 26.12.2026 um 10:00 Uhr an Ihre Mobilfunknummer ***00 gesendet haben.
      Bestätigen
      """;

   @Test
   void textUndMeldungenDerMtanAbfrage() {
      assertTrue(NeueSeite.mtanText(ABFRAGE).startsWith("Bitte geben Sie zur Prüfung"));
      assertTrue(NeueSeite.mtanText("Bestätigen").contains("mTAN per SMS"));
      assertEquals("", NeueSeite.mtanFehler(ABFRAGE));
      assertEquals(
         "Die eingegebene mTAN ist abgelaufen. Bitte fordern Sie eine neue mTAN an.",
         NeueSeite.mtanFehler(ABFRAGE + " Die eingegebene mTAN ist abgelaufen. Bitte fordern Sie eine neue mTAN an.\n")
      );
   }

   @Test
   void leereUmsatzdateiIstKeinFehler() {
      assertDoesNotThrow(() -> NeueSeite.pruefeUmsatzdatei("", 0));
      assertDoesNotThrow(() -> NeueSeite.pruefeUmsatzdatei("\ufeffBuchung;Valuta;Name\n\n", 0));
      assertDoesNotThrow(() -> NeueSeite.pruefeUmsatzdatei("Buchung;Valuta;Name\n2026-12-01;2026-12-01;Beispiel\n", 1));
   }

   @Test
   void unbekannteUmsatzdateiNenntSpaltenAberKeineUmsaetze() {
      Exception fehler = assertThrows(Exception.class, () -> NeueSeite.pruefeUmsatzdatei("Datum;Name\n01.12.2026;Beispielmarkt\n", 0));
      assertTrue(fehler.getMessage().contains("Datum;Name"), fehler.getMessage());
      assertFalse(fehler.getMessage().contains("Beispielmarkt"), fehler.getMessage());
   }
}
