/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.19): Tests für die Beschreibung eines Fehlers, die Schritte des Abrufs und die Melde-Adressen (erfundene Daten).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FehlerstelleTest {
   private static final String JOB = "de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeJobKontoauszug.execute";
   private static final String INSTITUT = "de.derrichter.finance.websync.institute.beispiel.WebPull.getTransData";

   private static String zeile(String zeit, String stufe, String quelle, String text) {
      return "[Wed Dec 16 " + zeit + " CET 2026][" + stufe + "][bg-task:Worker][" + quelle + "] " + text;
   }

   @Test
   void schritteSeitBeginnDesLetztenAbrufs() {
      List<String> log = List.of(
         zeile("12:00:00", "INFO", JOB, "Synchronisierung der 'Umsätze/Kontoauszug' gestartet über Backend: X"),
         zeile("12:00:01", "INFO", INSTITUT, "alter Abruf"),
         zeile("12:10:00", "INFO", JOB, "Synchronisierung der 'Umsätze/Kontoauszug' gestartet über Backend: X"),
         zeile("12:10:01", "INFO", "de.willuhn.jameica.Foo.bar", "fremd"),
         zeile("12:10:02", "DEBUG", INSTITUT, "Einzelheit"),
         zeile("12:10:03", "INFO", INSTITUT, "Seite: https://bank.example.org/a?sitzung=geheim (offen)"),
         zeile("12:10:04", "INFO", INSTITUT, "Passwort-Reset zur Anmeldekennung erik*******"),
         zeile("12:10:05", "WARN", INSTITUT, "kein Saldo"),
         "\tat de.derrichter.finance.X.y(X.java:1)"
      );
      List<String> schritte = DiagnoseLogAuszug.schritte(log, 10);
      assertEquals(3, schritte.size(), schritte.toString());
      assertEquals("12:10:03 Seite: https://bank.example.org/a?… (offen)", schritte.get(1));
      assertEquals("12:10:05 WARN kein Saldo", schritte.get(2));
      assertEquals(1, DiagnoseLogAuszug.schritte(log, 1).size());
   }

   @Test
   void beschreibungOhneNamenUndStacktrace() {
      String text = Fehlerstelle.beschreibe(
         "27.12.2026 10:00:00", "Beispielbank, BLZ 10000000", "chrome 159.0", "Konto von Erika Beispielfrau fehlt\n\tat de.derrichter.X.y(X.java:1)",
         List.of("10:00:00 Anmeldung für Erika"), "Seite https://bank.example.org/", List.of("Erika", "Beispielfrau")
      );
      assertFalse(text.contains("Erika") || text.contains("Beispielfrau") || text.contains("X.java"), text);
      assertTrue(text.contains("Institut: Beispielbank") && text.contains("Browser: chrome 159.0") && text.contains("Seite https://bank.example.org/"), text);
   }

   @Test
   void meldeAdressen() {
      Map<String, String> umgebung = Map.of("Hibiscus Mashup", "1.0.19 (Build 1)", "Jameica", "2.14.0", "Hibiscus", "2.14.0", "Java", "21", "Betriebssystem", "Windows 11");
      String neu = MeldeAdresse.neu("Raisin (früher WeltSparen)", umgebung);
      assertTrue(neu.startsWith("https://github.com/ajoe/hibiscus.mashup/issues/new?template=fehler.yml&title=%5BRaisin+"), neu);
      assertTrue(neu.contains("&plugin=1.0.19+%28Build+1%29&umgebung=Jameica+2.14.0%2C+Hibiscus+2.14.0"), neu);
      assertFalse(MeldeAdresse.neu("", umgebung).contains("institut="));
      assertEquals("https://github.com/ajoe/hibiscus.mashup/issues?q=is%3Aissue+Raisin", MeldeAdresse.vorhandene("Raisin (früher WeltSparen)"));
      assertEquals("https://github.com/ajoe/hibiscus.mashup/issues", MeldeAdresse.vorhandene(""));
   }
}
