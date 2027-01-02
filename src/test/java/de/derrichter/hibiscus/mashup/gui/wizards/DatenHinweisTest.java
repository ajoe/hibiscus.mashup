/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests dafür, dass Consors Finanz wählbar ist und auf fehlende Daten hinweist. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.wizards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.institute.consorsfinanzbnpparibas.InstitutOptions;
import de.derrichter.hibiscus.mashup.crossover.interact.MashupChecker;
import de.derrichter.hibiscus.mashup.crossover.websync.institute.consorsfinanzbnpparibas.Collector;
import org.junit.jupiter.api.Test;

class DatenHinweisTest {
   @Test
   void consorsFinanzIstEingetragen() {
      assertTrue(MashupChecker.getWebSyncInstituteParameter().contains(InstitutOptions.class));
      assertTrue(MashupChecker.getPinTanWebSyncCollectors().stream().anyMatch(institut -> institut instanceof Collector));
   }

   @Test
   void keinInstitutWeistAufFehlendeDatenHin() {
      for (Class<?> institut : MashupChecker.getWebSyncInstituteParameter()) {
         assertEquals("", DatenHinweis.text(institut), institut.getName());
         assertEquals("", DatenHinweis.zusatz(institut), institut.getName());
      }
   }
}
