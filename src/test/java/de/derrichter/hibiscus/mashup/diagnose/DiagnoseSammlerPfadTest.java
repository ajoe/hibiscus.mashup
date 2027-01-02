/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.13): Tests für die Herkunftsangabe von Selenium im Diagnose-Bericht. Die Pfade sind
 * erfunden, nur der echte Benutzerordner des Rechners stammt aus dem System. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.commons.lang3.ArrayUtils;
import org.junit.jupiter.api.Test;

class DiagnoseSammlerPfadTest {

   @Test
   void benutzerordnerWirdDurchTildeErsetzt() {
      assertEquals(
         "~/.jameica/plugins/hibiscus.scripting.selenium/lib/selenium-api-4.31.0.jar",
         DiagnoseSammler.pfadOhneBenutzerordner("/home/hilde/.jameica/plugins/hibiscus.scripting.selenium/lib/selenium-api-4.31.0.jar", "/home/hilde")
      );
      assertEquals(
         "~\\plugins\\hibiscus.mashup\\lib\\selenium-api-4.55.0.jar",
         DiagnoseSammler.pfadOhneBenutzerordner("C:\\Users\\Hilde\\plugins\\hibiscus.mashup\\lib\\selenium-api-4.55.0.jar", "C:\\Users\\Hilde")
      );
   }

   @Test
   void pfadAusserhalbDesBenutzerordnersBleibtUnveraendert() {
      assertEquals("/opt/jameica/plugins/hibiscus.mashup", DiagnoseSammler.pfadOhneBenutzerordner("/opt/jameica/plugins/hibiscus.mashup", "/home/hilde"));
      assertEquals("/tmp/x.jar", DiagnoseSammler.pfadOhneBenutzerordner("/tmp/x.jar", ""));
      assertEquals("/tmp/x.jar", DiagnoseSammler.pfadOhneBenutzerordner("/tmp/x.jar", null));
   }

   @Test
   void logWirdInJedemZeichensatzGelesen() {
      String utf8 = "[INFO] Prüfe Konto von Jürgen Muster …\n";
      String ansi = "[INFO] Synchronisiere „Umsätze“\r\n";
      byte[] log = ArrayUtils.addAll(utf8.getBytes(StandardCharsets.UTF_8), ansi.getBytes(Charset.forName("windows-1252")));

      assertEquals(List.of(utf8.trim(), ansi.trim()), DiagnoseSammler.zeilen(log));
   }

   @Test
   void herkunftVomBenutzerordnerBefreit() {
      String quelle = DiagnoseSammler.quelle(org.openqa.selenium.BuildInfo.class);

      // Entweder gar keine Angabe oder die Ergänzung „ (geladen aus …)“ – beides ohne Benutzerordner
      assertTrue(quelle.isEmpty() || quelle.startsWith(" (geladen aus ") && quelle.endsWith(")"), quelle);
      assertFalse(quelle.contains(System.getProperty("user.home")), quelle);
   }
}
