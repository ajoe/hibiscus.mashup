/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.10): Tests für die Fehlertexte der Suresse-Seiten (JsonUtils.getErrorString).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.suresse;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class JsonUtilsTest {

   /** Fehler des Originals, behoben in 1.0.10: {@code replaceAll("\\", "")} war ein ungültiger regulärer Ausdruck. */
   @Test
   void getErrorString() throws Exception {
      assertEquals("Login fehlgeschlagen", JsonUtils.getErrorString("s.prop14=\"Login\\x20fehlgeschlagen\";"));
      assertEquals("a b", JsonUtils.getErrorString("x s.prop14=\"a\\\\ b\"; y"));
   }

   @Test
   void getErrorStringOhneFehlertext() throws Exception {
      assertEquals("NULL", JsonUtils.getErrorString("<html>alles gut</html>"));
   }
}
