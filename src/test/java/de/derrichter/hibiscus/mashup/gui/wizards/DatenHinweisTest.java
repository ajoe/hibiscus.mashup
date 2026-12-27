/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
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
   void nurConsorsFinanzWeistAufFehlendeDatenHin() {
      for (Class<?> institut : MashupChecker.getWebSyncInstituteParameter()) {
         boolean erwartet = institut == InstitutOptions.class;
         assertEquals(erwartet, DatenHinweis.text(institut).contains("Daten zu dieser Bank übermitteln"), institut.getName());
         assertEquals(erwartet, !DatenHinweis.zusatz(institut).isEmpty(), institut.getName());
      }
   }
}
