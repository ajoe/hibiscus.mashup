/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.22): Test, dass gespeicherte Passwörter nach dem Umbenennen eines Instituts auffindbar bleiben.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.interact;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class PasswortSchluesselTest {
   /** Stand 1.0.22. Schlägt der Test nach einem Umbenennen fehl: den alten Namen in PasswortSchluessel eintragen, nicht hier ändern. Fork 1.0.25: lbb, miles&more und openbank sind entfernt. */
   private static final List<String> VERGEBEN = List.of(
      "advanzia", "akbank", "amazonzinia", "amex", "banknorwegian", "bankofscotland", "barclays", "bbva", "bw-bank", "c24", "consorsfinanz", "crediteuropebank", "dab", "dkb-visa", "dwsaltersvorsorge",
      "hanseaticbank", "ikanobank", "ikeafamilyvisa", "ing", "leaseplanbank", "n26", "postbank", "santander", "schwäbisch hall",
      "tfbank", "traderepublic", "vwbank", "weltsparen"
   );

   @Test
   void schluesselAllerInstituteBleibenGleich() {
      TreeSet<String> namen = new TreeSet<>();
      for (KontoSyncHandler institut : MashupChecker.getPinTanWebSyncCollectors()) {
         namen.add(PasswortSchluessel.name(institut.getShortName()));
      }
      assertEquals(new TreeSet<>(VERGEBEN), namen);
   }

   @Test
   void umbenannteBankenBehaltenIhrenSchluessel() {
      assertEquals("weltsparen", PasswortSchluessel.name("Raisin"));
      assertEquals("weltsparen", PasswortSchluessel.name("WeltSparen"));
      assertEquals("leaseplanbank", PasswortSchluessel.name("AyvensBank"));
      assertEquals("barclays", PasswortSchluessel.name("easybank"));
      assertEquals("crediteuropebank", PasswortSchluessel.name("NexentBank"));
   assertEquals("santander", PasswortSchluessel.name("Openbank")); // Fork 1.0.28: neuer Kurzname, alter Schlüssel bleibt
   assertEquals("santander", PasswortSchluessel.name("Santander"));
   }
}
