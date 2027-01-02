/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests dafür, wann die IBAN-Prüfung nach der Kontoart fragt. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.dialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.institute.traderepublic.InstitutOptions;
import de.derrichter.hibiscus.mashup.crossover.interact.MashupChecker;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class KontoartDialogTest {
   @Test
   void fragtNurBeiInstitutenMitZweiKontoarten() throws Exception {
      Set<String> institute = new TreeSet<>();
      for (Class<?> institut : MashupChecker.getWebSyncInstituteParameter()) {
         if (KontoartDialog.hatZwei((String)institut.getField("ACCOUNTTYPE1").get(null), (String)institut.getField("ACCOUNTTYPE2").get(null))) {
            institute.add(institut.getPackageName().replaceFirst(".*\\.", ""));
         }
      }
      assertEquals(Set.of("banknorwegian", "tfbank", "traderepublic"), institute);
   }

   @Test
   void ohneZweiteKontoartBleibtEsBeiDerErsten() throws Exception {
      assertEquals(KontoartDialog.ERSTE, KontoartDialog.frage("Musterbank", "Girokonto", ""));
      assertEquals(KontoartDialog.ERSTE, KontoartDialog.frage("Musterbank", "", "Kreditkartenkonto"));
      assertEquals(KontoartDialog.ERSTE, KontoartDialog.frage("Musterbank", null, null));
   }

   @Test
   void nenntBankUndBeideKontoarten() {
      String text = KontoartDialog.text(InstitutOptions.LONG_NAME, InstitutOptions.ACCOUNTTYPE1, InstitutOptions.ACCOUNTTYPE2);
      assertTrue(text.contains("Trade Republic") && text.contains("Girokonto") && text.contains("Depot"));
   }
}
