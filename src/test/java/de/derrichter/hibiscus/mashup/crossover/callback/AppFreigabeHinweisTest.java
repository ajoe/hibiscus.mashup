/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Test des Hinweisfensters zur App-Freigabe ohne Oberfläche. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.callback;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class AppFreigabeHinweisTest {
   @Test
   void ohneOberflaecheStoertDasFensterDenAbrufNicht() {
      AppFreigabeHinweis hinweis = assertDoesNotThrow(() -> AppFreigabeHinweis.zeige("Titel", "Text", "institutlogo-dkbvisa.png"));
      assertFalse(hinweis.istAbgebrochen());
      assertDoesNotThrow(hinweis::close);
      assertDoesNotThrow(hinweis::close, "zweimal schließen schadet nicht");
   }
}
