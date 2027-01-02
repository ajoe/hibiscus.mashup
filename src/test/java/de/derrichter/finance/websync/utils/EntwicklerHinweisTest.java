/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.14): sichert den Wortlaut des einheitlichen Hinweises, den die Institute-Meldungen
 * seit 1.0.14 statt „den Entwickler im Forum informieren“ zeigen.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class EntwicklerHinweisTest {

   /**
    * Der Satz steht genauso im ChangeLog und in ENTWICKLUNG.md (Abschnitt „Änderungen gegenüber den
    * Original-Plugins“). Wer ihn ändert, ändert hier mit – und denkt an die americanexpress-Stelle,
    * wo Suchtext und Ersatztext von {@code replace(…)} wörtlich gleich bleiben müssen.
    */
   @Test
   void wortlaut() {
      assertEquals("Bitte informieren Sie die Entwickler im Github-Projekt 'hibiscus.mashup'. "
         + "Danke für Ihre Mithilfe.", EntwicklerHinweis.TEXT);
   }

   /** Das Support-Forum des Originals ist eingestellt; der Hinweis darf nicht mehr dorthin schicken. */
   @Test
   void verweistNichtAufDasForum() {
      assertFalse(EntwicklerHinweis.TEXT.contains("Forum"));
   }
}
