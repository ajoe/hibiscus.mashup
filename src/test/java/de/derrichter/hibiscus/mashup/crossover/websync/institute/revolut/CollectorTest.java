/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Test der Kontoerkennung für Revolut Business. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.revolut;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CollectorTest {
   @Test
   void erkenntKontenAnBankleitzahlOderBic() {
      assertTrue(Collector.istRevolut("00032500", null));
      assertTrue(Collector.istRevolut("12345678", "REVOLT21XXX"));
      assertTrue(Collector.istRevolut(null, "revodeb2"));
      assertFalse(Collector.istRevolut("12345678", "GENODEF1ABC"));
      assertFalse(Collector.istRevolut(null, null));
   }
}
