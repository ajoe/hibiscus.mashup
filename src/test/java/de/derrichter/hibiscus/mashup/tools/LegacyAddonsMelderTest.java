/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.13): Tests für die Meldung überflüssiger Add-ons hibiscus.scripting.*. Alle
 * Versionsangaben sind erfunden. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class LegacyAddonsMelderTest {

   private static Map<String, String> addons(Object... nameUndVersion) {
      Map<String, String> werte = new TreeMap<>();
      for (int i = 0; i < nameUndVersion.length; i += 2) {
         werte.put((String)nameUndVersion[i], (String)nameUndVersion[i + 1]);
      }

      return werte;
   }

   @Test
   void verschattendeAddOnsSindBenannt() {
      assertTrue(LegacyAddonsMelder.VERSCHATTEND.contains("hibiscus.scripting.selenium"));
      assertTrue(LegacyAddonsMelder.hatVerschattende(List.of("hibiscus.scripting.htmlunit")));
      assertFalse(LegacyAddonsMelder.hatVerschattende(List.of("hibiscus.scripting.chromedriver")));
      assertFalse(LegacyAddonsMelder.hatVerschattende(List.of()));
   }

   @Test
   void hinweisNenntAddOnVersionUndDenClassloader() {
      String text = LegacyAddonsMelder.hinweisText(addons("hibiscus.scripting.selenium", "4.31.0"));

      assertTrue(text.contains("hibiscus.scripting.selenium 4.31.0"), text);
      assertTrue(text.contains("Classloader"), text);
      assertTrue(text.contains("einstallieren"), text);
   }

   @Test
   void hinweisOhneVerschattendeAddOnsErwaehntKeinenClassloader() {
      String text = LegacyAddonsMelder.hinweisText(addons("hibiscus.scripting.geckodriver", "0.31.0"));

      assertTrue(text.contains("hibiscus.scripting.geckodriver 0.31.0"), text);
      assertFalse(text.contains("Classloader"), text);
      assertTrue(text.contains("einstallieren"), text);
   }

   @Test
   void unbekannteVersionOhneLeerzeichen() {
      assertEquals(
         "hibiscus.scripting.pdfbox, hibiscus.scripting.poi 2.0.27",
         LegacyAddonsMelder.diagnoseZeile(addons("hibiscus.scripting.poi", "2.0.27", "hibiscus.scripting.pdfbox", ""))
      );
   }

   @Test
   void sortiertNachNameUndOhneFundeKeine() {
      assertEquals("keine", LegacyAddonsMelder.diagnoseZeile(new LinkedHashMap<>()));
      assertEquals(
         "hibiscus.scripting.htmlunit 2.70.0, hibiscus.scripting.selenium 4.31.0",
         LegacyAddonsMelder.diagnoseZeile(addons("hibiscus.scripting.selenium", "4.31.0", "hibiscus.scripting.htmlunit", "2.70.0"))
      );
   }
}
