/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): Tests für die Eingaben in Berichts- und Rundgangsfenster (erfundene Daten).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.dialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FensterEingabenTest {
   @Test
   void entferntEinWortUeberall() {
      assertEquals("[entfernt] zahlt an [entfernt] (a.b)", BerichtFenster.entferne("Müller zahlt an MÜLLER (a.b)", " müller "));
      assertEquals("axb [entfernt]", BerichtFenster.entferne("axb a.b", "a.b"));
      assertEquals("bleibt", BerichtFenster.entferne("bleibt", " "));
   }

   @Test
   void prueftDieAdresseDerBank() {
      assertEquals("https://www.bank.example/login", RundgangFenster.pruefe(" www.bank.example/login "));
      assertEquals("http://localhost:8080/", RundgangFenster.pruefe("http://localhost:8080/"));
      assertEquals("", RundgangFenster.pruefe("https://"));
      assertEquals("", RundgangFenster.pruefe("meine bank"));
      assertEquals("", RundgangFenster.pruefe("file:///etc/hosts"));
   }
}
