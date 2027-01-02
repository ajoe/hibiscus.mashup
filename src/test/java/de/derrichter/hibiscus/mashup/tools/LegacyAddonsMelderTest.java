/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.13): Tests für die Meldung überflüssiger Add-ons hibiscus.scripting.*. Alle
 * Versionsangaben sind erfunden. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
      String text = LegacyAddonsMelder.hinweisText(addons("hibiscus.scripting.selenium", "4.31.0"), Map.of());

      assertTrue(text.contains("hibiscus.scripting.selenium 4.31.0"), text);
      assertTrue(text.contains("Classloader"), text);
      assertTrue(text.contains("einstallieren"), text);
   }

   @Test
   void hinweisOhneVerschattendeAddOnsErwaehntKeinenClassloader() {
      String text = LegacyAddonsMelder.hinweisText(addons("hibiscus.scripting.geckodriver", "0.31.0"), Map.of());

      assertTrue(text.contains("hibiscus.scripting.geckodriver 0.31.0"), text);
      assertFalse(text.contains("Classloader"), text);
      assertTrue(text.contains("einstallieren"), text);
   }

   @Test
   void unbekannteVersionOhneLeerzeichen() {
      assertEquals(
         "hibiscus.scripting.pdfbox, hibiscus.scripting.poi 2.0.27",
         LegacyAddonsMelder.diagnoseZeile(addons("hibiscus.scripting.poi", "2.0.27", "hibiscus.scripting.pdfbox", ""), Map.of())
      );
   }

   @Test
   void sortiertNachNameUndOhneFundeKeine() {
      assertEquals("keine", LegacyAddonsMelder.diagnoseZeile(new LinkedHashMap<>(), Map.of()));
      assertEquals(
         "hibiscus.scripting.htmlunit 2.70.0, hibiscus.scripting.selenium 4.31.0",
         LegacyAddonsMelder.diagnoseZeile(addons("hibiscus.scripting.selenium", "4.31.0", "hibiscus.scripting.htmlunit", "2.70.0"), Map.of())
      );
   }

   // Fork 1.0.20: Add-ons, die ein anderes Plugin noch verlangt, nicht zum Deinstallieren empfehlen

   @Test
   void verlangtesAddOnBleibtInstalliert() {
      String text = LegacyAddonsMelder.hinweisText(
         addons("hibiscus.scripting.htmlunit", "4.4.0"), Map.of("hibiscus.scripting.htmlunit", List.of("beispiel.sync"))
      );

      assertTrue(text.contains("hibiscus.scripting.htmlunit 4.4.0 (verlangt von beispiel.sync)"), text);
      assertTrue(text.contains("installiert lassen"), text);
      assertFalse(text.contains("deinstallieren"), text);
      assertTrue(text.contains("Classloader"), text);
   }

   @Test
   void hinweisTrenntEntbehrlicheUndVerlangteAddOns() {
      String text = LegacyAddonsMelder.hinweisText(
         addons("hibiscus.scripting.htmlunit", "4.4.0", "hibiscus.scripting.poi", "5.3.0"),
         Map.of("hibiscus.scripting.htmlunit", List.of("beispiel.sync"))
      );

      String entbehrlich = text.substring(0, text.indexOf("deinstallieren"));
      assertTrue(entbehrlich.contains("hibiscus.scripting.poi 5.3.0"), text);
      assertFalse(entbehrlich.contains("htmlunit"), text);
      assertTrue(text.contains("htmlunit 4.4.0 (verlangt von beispiel.sync)"), text);
   }

   @Test
   void findetPluginsDieEinAddOnVerlangen(@TempDir Path ordner) throws IOException {
      plugin(ordner, "beispiel.sync", "<import plugin=\"hibiscus.scripting.htmlunit\" version=\"4.4.0+\"/>");
      plugin(ordner, "beispiel.freiwillig", "<import plugin=\"hibiscus.scripting.selenium\" version=\"4.0+\" required=\"false\"/>");
      plugin(ordner, "beispiel.ohne", "");
      plugin(ordner, "hibiscus.scripting.chromedriver", "<import plugin=\"hibiscus.scripting.selenium\" version=\"4.7.0+\"/>");
      Files.createDirectory(ordner.resolve("kein-plugin"));

      Map<String, Collection<String>> verlangt = LegacyAddonsMelder.findVerlangt(
         List.of("hibiscus.scripting.chromedriver", "hibiscus.scripting.htmlunit", "hibiscus.scripting.selenium"), List.of(ordner.toFile())
      );

      assertEquals("{hibiscus.scripting.htmlunit=[beispiel.sync]}", verlangt.toString());
   }

   @Test
   void nichtInstallierteAddOnsUndUnlesbareManifesteZaehlenNicht(@TempDir Path ordner) throws IOException {
      plugin(ordner, "beispiel.sync", "<import plugin=\"hibiscus.scripting.htmlunit\" version=\"4.4.0+\"/>");
      Files.writeString(Files.createDirectory(ordner.resolve("beispiel.kaputt")).resolve("plugin.xml"), "kein XML");

      List<File> wurzeln = List.of(ordner.toFile());
      assertTrue(LegacyAddonsMelder.findVerlangt(List.of("hibiscus.scripting.poi"), wurzeln).isEmpty());
      assertTrue(LegacyAddonsMelder.findVerlangt(List.of(), wurzeln).isEmpty());
   }

   private static void plugin(Path ordner, String name, String imports) throws IOException {
      Files.writeString(
         Files.createDirectory(ordner.resolve(name)).resolve("plugin.xml"),
         "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<plugin name=\"" + name + "\" version=\"1.0.0\">\n"
            + "<requires jameica=\"2.12.0+\">" + imports + "</requires>\n</plugin>\n"
      );
   }
}
